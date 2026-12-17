package com.duri.anniversary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.AnniversaryType;
import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("기념일 서비스 테스트")
class AnniversaryServiceTest extends IntegrationTestSupport {

  @Autowired
  private AnniversaryService anniversaryService;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private TestUsers testUsers;

  private User minsu;
  private User jieun;
  private LocalDate today;

  @BeforeEach
  void connectCouple() {
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
    today = LocalDate.now(ZoneId.of("Asia/Seoul"));
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private static AnniversaryDto.UpsertRequest request(String title, LocalDate date,
      boolean repeat) {
    return new AnniversaryDto.UpsertRequest(title, date, false, repeat);
  }

  @Test
  @DisplayName("목록 - 사귄 날 기준 자동 기념일과 남은 날")
  void getAnniversaryList_auto() {
    coupleService.updateStartedOn(minsu.getId(), today.minusDays(89));

    List<AnniversaryDto.OccurrenceResponse> list =
        anniversaryService.getAnniversaryList(minsu.getId(), today, today.plusDays(30));

    assertThat(list).hasSize(1);
    assertThat(list.get(0).type()).isEqualTo(AnniversaryType.AUTO);
    assertThat(list.get(0).title()).isEqualTo("100일");
    assertThat(list.get(0).date()).isEqualTo(today.plusDays(10));
    assertThat(list.get(0).daysLeft()).isEqualTo(10);
  }

  @Test
  @DisplayName("추가·조회·상대 수정·삭제")
  void crud() {
    AnniversaryDto.AnniversaryResponse created = anniversaryService.insertAnniversary(
        minsu.getId(), request("  첫 여행 ", today.plusDays(3), true));
    assertThat(created.title()).isEqualTo("첫 여행");

    AnniversaryDto.AnniversaryResponse updated = anniversaryService.updateAnniversary(
        jieun.getId(), created.id(), request("첫 제주 여행", today.plusDays(4), false));
    assertThat(anniversaryService.getAnniversary(minsu.getId(), created.id()))
        .isEqualTo(updated);

    List<AnniversaryDto.OccurrenceResponse> list =
        anniversaryService.getAnniversaryList(jieun.getId(), today, today.plusDays(10));
    assertThat(list).extracting(AnniversaryDto.OccurrenceResponse::title)
        .containsExactly("첫 제주 여행");
    assertThat(list.get(0).id()).isEqualTo(created.id());
    assertThat(list.get(0).daysLeft()).isEqualTo(4);

    anniversaryService.deleteAnniversary(jieun.getId(), created.id());
    assertThat(anniversaryService.getAnniversaryList(minsu.getId(), today, today.plusDays(10)))
        .isEmpty();
    Long id = created.id();
    assertThatThrownBy(() -> anniversaryService.getAnniversary(minsu.getId(), id))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.ANNIVERSARY_NOT_FOUND));
  }

  @Test
  @DisplayName("다른 커플의 기념일은 404, 커플이 없으면 COUPLE_NOT_FOUND")
  void otherCoupleAndNoCouple() {
    Long id = anniversaryService.insertAnniversary(minsu.getId(),
        request("우리끼리", today, false)).id();
    User stranger = testUsers.create("남");
    User strangerPartner = testUsers.create("남의 상대");
    coupleService.acceptInvite(strangerPartner.getId(),
        coupleService.issueInvite(stranger.getId()).code());
    User single = testUsers.create("혼자");
    AnniversaryDto.UpsertRequest change = request("바꿈", today, false);

    assertThatThrownBy(() -> anniversaryService.updateAnniversary(stranger.getId(), id, change))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.ANNIVERSARY_NOT_FOUND));
    assertThatThrownBy(() -> anniversaryService.insertAnniversary(single.getId(), change))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_NOT_FOUND));
  }

  @Test
  @DisplayName("기간이 거꾸로거나 400일을 넘으면 오류")
  void invalidRange() {
    Long userId = minsu.getId();
    LocalDate tooFar = today.plusDays(401);
    LocalDate yesterday = today.minusDays(1);

    assertThatThrownBy(() -> anniversaryService.getAnniversaryList(userId, today, tooFar))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.ANNIVERSARY_RANGE_INVALID));
    assertThatThrownBy(() -> anniversaryService.getAnniversaryList(userId, today, yesterday))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.ANNIVERSARY_RANGE_INVALID));
  }
}
