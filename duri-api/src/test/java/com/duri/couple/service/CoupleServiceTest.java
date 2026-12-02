package com.duri.couple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.dto.CoupleDto;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.CoupleStatus;
import com.duri.domain.entity.User;
import com.duri.domain.repository.CoupleRepository;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("커플 서비스 테스트")
class CoupleServiceTest extends IntegrationTestSupport {

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private CoupleRepository coupleRepository;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  private static LocalDate todayInSeoul() {
    return LocalDate.now(ZoneId.of("Asia/Seoul"));
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private CoupleDto.CoupleResponse connect(User inviter, User accepter) {
    String code = coupleService.issueInvite(inviter.getId()).code();
    return coupleService.acceptInvite(accepter.getId(), code);
  }

  @Test
  @DisplayName("초대 코드 발급 - 유효한 코드가 있으면 같은 코드")
  void issueInvite_idempotent() {
    User user = testUsers.create("민수");

    CoupleDto.InviteResponse first = coupleService.issueInvite(user.getId());
    CoupleDto.InviteResponse second = coupleService.issueInvite(user.getId());

    assertThat(second.code()).isEqualTo(first.code());
    assertThat(first.expiresAt()).isAfter(Instant.now().plus(23, ChronoUnit.HOURS));
  }

  @Test
  @DisplayName("초대 수락 - 두 사람이 연결되고 서로 상대로 보인다")
  void acceptInvite_success() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");

    CoupleDto.CoupleResponse accepted = connect(minsu, jieun);

    assertThat(accepted.partner().nickname()).isEqualTo("민수");
    assertThat(accepted.dday()).isNull();
    assertThat(coupleService.getMyCouple(minsu.getId()).partner().nickname()).isEqualTo("지은");
    Couple couple = coupleRepository.findById(accepted.id()).orElseThrow();
    assertThat(couple.getFirstUserId()).isLessThan(couple.getSecondUserId());
  }

  @Test
  @DisplayName("초대 수락 - 소문자·공백이 섞여도 같은 코드")
  void acceptInvite_normalizesCode() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    String code = coupleService.issueInvite(minsu.getId()).code();

    CoupleDto.CoupleResponse accepted =
        coupleService.acceptInvite(jieun.getId(), " " + code.toLowerCase() + " ");

    assertThat(accepted.partner().id()).isEqualTo(minsu.getId());
  }

  @Test
  @DisplayName("초대 수락 - 내 코드, 없는 코드, 만료된 코드, 사용된 코드")
  void acceptInvite_invalidCodes() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    User third = testUsers.create("셋째");
    String code = coupleService.issueInvite(minsu.getId()).code();

    assertThatThrownBy(() -> coupleService.acceptInvite(minsu.getId(), code))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_INVITE_SELF));
    assertThatThrownBy(() -> coupleService.acceptInvite(jieun.getId(), "ZZZZZZ"))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_INVITE_NOT_FOUND));

    jdbcTemplate.update("UPDATE couple_invite SET expires_at = ? WHERE code = ?",
        Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES)), code);
    assertThatThrownBy(() -> coupleService.acceptInvite(jieun.getId(), code))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_INVITE_EXPIRED));

    String fresh = coupleService.issueInvite(minsu.getId()).code();
    coupleService.acceptInvite(jieun.getId(), fresh);
    assertThatThrownBy(() -> coupleService.acceptInvite(third.getId(), fresh))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_INVITE_EXPIRED));
  }

  @Test
  @DisplayName("초대 수락 - 어느 쪽이든 이미 연결돼 있으면 409")
  void acceptInvite_alreadyConnected() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    User other = testUsers.create("다른 사람");
    User otherPartner = testUsers.create("다른 사람 짝");
    connect(other, otherPartner);
    String code = coupleService.issueInvite(minsu.getId()).code();

    assertThatThrownBy(() -> coupleService.acceptInvite(other.getId(), code))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_ALREADY_CONNECTED));

    connect(minsu, jieun);
    assertThatThrownBy(() -> coupleService.issueInvite(minsu.getId()))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_ALREADY_CONNECTED));
  }

  @Test
  @DisplayName("초대 수락 - 10번 틀리면 그다음은 맞는 코드여도 429")
  void acceptInvite_attemptLimit() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    String code = coupleService.issueInvite(minsu.getId()).code();

    for (int i = 0; i < CoupleService.MAX_INVITE_FAILURES; i++) {
      assertThatThrownBy(() -> coupleService.acceptInvite(jieun.getId(), "ZZZZZZ"))
          .isInstanceOf(ApiException.class);
    }

    assertThatThrownBy(() -> coupleService.acceptInvite(jieun.getId(), code))
        .satisfies(e -> assertThat(statusOf(e))
            .isEqualTo(ApiStatus.COUPLE_INVITE_ATTEMPT_LIMIT_EXCEEDED));
  }

  @Test
  @DisplayName("사귄 날 - D-day 는 사귄 날이 1일, 오늘 이후는 거부")
  void updateStartedOn() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    connect(minsu, jieun);

    CoupleDto.CoupleResponse updated =
        coupleService.updateStartedOn(minsu.getId(), todayInSeoul().minusDays(99));

    assertThat(updated.dday()).isEqualTo(100);
    assertThat(coupleService.getMyCouple(jieun.getId()).dday()).isEqualTo(100);
    assertThatThrownBy(() -> coupleService.updateStartedOn(minsu.getId(), todayInSeoul().plusDays(1)))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.VALIDATION_INVALID_REQUEST));
  }

  @Test
  @DisplayName("연결 해제 - 두 사람 모두 커플이 없어지고, 30일 안에 다시 연결하면 사귄 날이 복구된다")
  void disconnect_thenReconnectWithinGrace() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    Long coupleId = connect(minsu, jieun).id();
    coupleService.updateStartedOn(minsu.getId(), todayInSeoul().minusDays(9));

    coupleService.disconnect(jieun.getId());

    assertThat(coupleService.getMyCouple(minsu.getId())).isNull();
    assertThat(coupleService.getMyCouple(jieun.getId())).isNull();
    CoupleDto.CoupleResponse reconnected = connect(jieun, minsu);
    assertThat(reconnected.id()).isEqualTo(coupleId);
    assertThat(reconnected.dday()).isEqualTo(10);
  }

  @Test
  @DisplayName("연결 해제 - 30일이 지나 다시 연결하면 새 커플")
  void disconnect_thenReconnectAfterGrace() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    Long coupleId = connect(minsu, jieun).id();
    coupleService.updateStartedOn(minsu.getId(), todayInSeoul().minusDays(9));
    coupleService.disconnect(minsu.getId());
    jdbcTemplate.update("UPDATE couple SET disconnected_at = ? WHERE id = ?",
        Timestamp.from(Instant.now().minus(31, ChronoUnit.DAYS)), coupleId);

    CoupleDto.CoupleResponse reconnected = connect(minsu, jieun);

    assertThat(reconnected.id()).isNotEqualTo(coupleId);
    assertThat(reconnected.startedOn()).isNull();
  }

  @Test
  @DisplayName("연결 해제·사귄 날 - 커플이 없으면 404")
  void withoutCouple_notFound() {
    User alone = testUsers.create("혼자");

    assertThat(coupleService.getMyCouple(alone.getId())).isNull();
    assertThatThrownBy(() -> coupleService.disconnect(alone.getId()))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_NOT_FOUND));
  }

  @Test
  @DisplayName("DB 보장 - 같은 사용자의 ACTIVE 커플 두 개는 저장되지 않는다")
  void database_preventsTwoActiveCouples() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    User third = testUsers.create("셋째");
    coupleRepository.saveAndFlush(Couple.connect(minsu.getId(), jieun.getId(), Instant.now()));

    assertThatThrownBy(() -> coupleRepository.saveAndFlush(
        Couple.connect(third.getId(), minsu.getId(), Instant.now())))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("동시 수락 - 같은 초대를 두 사람이 동시에 수락하면 한 명만 연결된다")
  void acceptInvite_concurrent() throws InterruptedException {
    User inviter = testUsers.create("초대한 사람");
    List<User> accepters = List.of(testUsers.create("B"), testUsers.create("C"));
    String code = coupleService.issueInvite(inviter.getId()).code();
    List<Object> results = Collections.synchronizedList(new ArrayList<>());
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService executor = Executors.newFixedThreadPool(accepters.size());

    for (User accepter : accepters) {
      executor.submit(() -> {
        try {
          start.await();
          results.add(coupleService.acceptInvite(accepter.getId(), code));
        } catch (Exception e) {
          results.add(e);
        }
        return null;
      });
    }
    start.countDown();
    executor.shutdown();
    assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

    assertThat(results).hasSize(2);
    assertThat(results).filteredOn(CoupleDto.CoupleResponse.class::isInstance).hasSize(1);
    assertThat(coupleRepository.findActiveByUserId(inviter.getId()))
        .get().extracting(Couple::getStatus).isEqualTo(CoupleStatus.ACTIVE);
  }
}
