package com.duri.event.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("일정 서비스 테스트")
class EventServiceTest extends IntegrationTestSupport {

  private static final Instant START = Instant.parse("2026-12-24T09:00:00Z");
  private static final Instant FROM = Instant.parse("2026-12-01T00:00:00Z");
  private static final Instant TO = Instant.parse("2027-01-01T00:00:00Z");

  @Autowired
  private EventService eventService;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private TestUsers testUsers;

  private User minsu;
  private User jieun;

  @BeforeEach
  void connectCouple() {
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    String code = coupleService.issueInvite(minsu.getId()).code();
    coupleService.acceptInvite(jieun.getId(), code);
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private static EventDto.CreateRequest timed(EventVisibility visibility, String title) {
    return new EventDto.CreateRequest(visibility, title, "메모", "성수동", false,
        START, START.plus(2, ChronoUnit.HOURS), null, null, "Asia/Seoul", null);
  }

  private static EventDto.UpdateRequest updateOf(EventDto.EventResponse event,
      EventVisibility visibility, String title) {
    return new EventDto.UpdateRequest(event.version(), visibility, title, null, null, false,
        event.startAt(), event.endAt(), null, null, "Asia/Seoul", null);
  }

  private EventDto.EventResponse create(User owner, EventVisibility visibility) {
    return eventService.insertEvent(owner.getId(), timed(visibility, visibility.name() + " 일정"));
  }

  @Test
  @DisplayName("시간 일정 생성 - 값이 그대로 저장되고 내 일정으로 보인다")
  void insertEvent_timed() {
    EventDto.EventResponse event = eventService.insertEvent(minsu.getId(),
        timed(EventVisibility.SHARED, "  저녁 데이트  "));

    assertThat(event.title()).isEqualTo("저녁 데이트");
    assertThat(event.startAt()).isEqualTo(START);
    assertThat(event.endAt()).isEqualTo(START.plus(2, ChronoUnit.HOURS));
    assertThat(event.mine()).isTrue();
    assertThat(event.editable()).isTrue();
    assertThat(event.version()).isZero();
  }

  @Test
  @DisplayName("종일 일정 생성 - 일정 타임존의 0시 ~ 끝 다음날 0시로 경계를 계산")
  void insertEvent_allDay() {
    EventDto.EventResponse event = eventService.insertEvent(minsu.getId(),
        new EventDto.CreateRequest(EventVisibility.PUBLIC, "여행", null, " ", true, null, null,
            LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25), "Asia/Seoul", null));

    assertThat(event.startAt()).isEqualTo(Instant.parse("2026-12-23T15:00:00Z"));
    assertThat(event.endAt()).isEqualTo(Instant.parse("2026-12-25T15:00:00Z"));
    assertThat(event.startDate()).isEqualTo(LocalDate.of(2026, 12, 24));
    assertThat(event.endDate()).isEqualTo(LocalDate.of(2026, 12, 25));
    assertThat(event.location()).isNull();
  }

  @Test
  @DisplayName("입력 오류 - 끝이 시작보다 앞섬, 종일 날짜 누락, 잘못된 타임존")
  void insertEvent_invalidTimes() {
    Long userId = minsu.getId();
    EventDto.CreateRequest reversed = new EventDto.CreateRequest(EventVisibility.SHARED, "a",
        null, null, false, START, START.minusSeconds(1), null, null, "Asia/Seoul", null);
    EventDto.CreateRequest missingDate = new EventDto.CreateRequest(EventVisibility.SHARED, "a",
        null, null, true, null, null, LocalDate.of(2026, 12, 24), null, "Asia/Seoul", null);
    EventDto.CreateRequest badZone = new EventDto.CreateRequest(EventVisibility.SHARED, "a",
        null, null, false, START, START, null, null, "Mars/Base", null);

    assertThatThrownBy(() -> eventService.insertEvent(userId, reversed))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_TIME_INVALID));
    assertThatThrownBy(() -> eventService.insertEvent(userId, missingDate))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_TIME_INVALID));
    assertThatThrownBy(() -> eventService.insertEvent(userId, badZone))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.VALIDATION_TIMEZONE_INVALID));
  }

  @Test
  @DisplayName("커플이 없으면 일정을 만들 수 없다")
  void insertEvent_noCouple() {
    User single = testUsers.create("혼자");
    EventDto.CreateRequest request = timed(EventVisibility.PRIVATE, "a");

    assertThatThrownBy(() -> eventService.insertEvent(single.getId(), request))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_NOT_FOUND));
  }

  @Test
  @DisplayName("목록 공개 범위 - 상대의 PRIVATE 는 빠지고 BUSY 는 가려진다")
  void getEventList_visibility() {
    create(minsu, EventVisibility.SHARED);
    create(minsu, EventVisibility.PUBLIC);
    create(minsu, EventVisibility.BUSY);
    create(minsu, EventVisibility.PRIVATE);

    List<EventDto.EventResponse> mine = eventService.getEventList(minsu.getId(), FROM, TO);
    List<EventDto.EventResponse> partners = eventService.getEventList(jieun.getId(), FROM, TO);

    assertThat(mine).hasSize(4).allMatch(EventDto.EventResponse::mine);
    assertThat(partners).extracting(EventDto.EventResponse::visibility)
        .containsExactlyInAnyOrder(EventVisibility.SHARED, EventVisibility.PUBLIC,
            EventVisibility.BUSY);
    EventDto.EventResponse busy = partners.stream()
        .filter(EventDto.EventResponse::busy).findFirst().orElseThrow();
    assertThat(busy.title()).isNull();
    assertThat(busy.location()).isNull();
    assertThat(busy.description()).isNull();
    assertThat(busy.startAt()).isEqualTo(START);
    assertThat(partners).filteredOn(EventDto.EventResponse::editable)
        .extracting(EventDto.EventResponse::visibility)
        .containsExactly(EventVisibility.SHARED);
  }

  @Test
  @DisplayName("목록 - 기간과 겹치는 일정만, 다른 커플 일정은 안 보인다")
  void getEventList_rangeAndCouple() {
    create(minsu, EventVisibility.SHARED);
    User other = testUsers.create("다른");
    User otherPartner = testUsers.create("다른 상대");
    coupleService.acceptInvite(otherPartner.getId(),
        coupleService.issueInvite(other.getId()).code());
    create(other, EventVisibility.SHARED);

    assertThat(eventService.getEventList(minsu.getId(), FROM, TO)).hasSize(1);
    assertThat(eventService.getEventList(minsu.getId(),
        START.plus(2, ChronoUnit.HOURS), START.plus(3, ChronoUnit.HOURS))).isEmpty();
    assertThat(eventService.getEventList(minsu.getId(),
        START.minusSeconds(1), START.plusSeconds(1))).hasSize(1);
  }

  @Test
  @DisplayName("목록 - 기간이 62일을 넘거나 거꾸로면 오류")
  void getEventList_invalidRange() {
    Long userId = minsu.getId();
    Instant tooFar = FROM.plus(63, ChronoUnit.DAYS);

    assertThatThrownBy(() -> eventService.getEventList(userId, FROM, tooFar))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_RANGE_INVALID));
    assertThatThrownBy(() -> eventService.getEventList(userId, TO, FROM))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_RANGE_INVALID));
  }

  @Test
  @DisplayName("상세 - 상대의 PRIVATE 와 다른 커플 일정은 404")
  void getEvent_hidden() {
    Long privateId = create(minsu, EventVisibility.PRIVATE).id();
    User stranger = testUsers.create("남");
    User strangerPartner = testUsers.create("남의 상대");
    coupleService.acceptInvite(strangerPartner.getId(),
        coupleService.issueInvite(stranger.getId()).code());
    Long sharedId = create(minsu, EventVisibility.SHARED).id();

    assertThat(eventService.getEvent(minsu.getId(), privateId, null).title())
        .isEqualTo("PRIVATE 일정");
    assertThatThrownBy(() -> eventService.getEvent(jieun.getId(), privateId, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_NOT_FOUND));
    assertThatThrownBy(() -> eventService.getEvent(stranger.getId(), sharedId, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_NOT_FOUND));
  }

  @Test
  @DisplayName("수정 - 상대는 SHARED 일정을 고칠 수 있지만 공개 범위는 못 바꾼다")
  void updateEvent_partnerShared() {
    EventDto.EventResponse shared = create(minsu, EventVisibility.SHARED);

    EventDto.EventResponse updated = eventService.updateEvent(jieun.getId(), shared.id(),
        null, null, updateOf(shared, EventVisibility.SHARED, "바뀐 제목"));

    assertThat(updated.title()).isEqualTo("바뀐 제목");
    assertThat(updated.version()).isEqualTo(shared.version() + 1);
    assertThat(updated.mine()).isFalse();
    EventDto.UpdateRequest toPrivate = updateOf(updated, EventVisibility.PRIVATE, "숨김");
    assertThatThrownBy(() -> eventService.updateEvent(jieun.getId(), shared.id(), null, null,
        toPrivate))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_FORBIDDEN));
  }

  @Test
  @DisplayName("수정·삭제 - 상대는 PUBLIC·BUSY 일정을 고치거나 지울 수 없다")
  void updateEvent_partnerForbidden() {
    EventDto.EventResponse publicEvent = create(minsu, EventVisibility.PUBLIC);
    EventDto.EventResponse busyEvent = create(minsu, EventVisibility.BUSY);
    Long partnerId = jieun.getId();
    EventDto.UpdateRequest request = updateOf(publicEvent, EventVisibility.PUBLIC, "a");

    assertThatThrownBy(() -> eventService.updateEvent(partnerId, publicEvent.id(), null, null,
        request))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_FORBIDDEN));
    assertThatThrownBy(() -> eventService.deleteEvent(partnerId, busyEvent.id(), null, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_FORBIDDEN));
  }

  @Test
  @DisplayName("수정 - 작성자는 공개 범위를 바꿀 수 있다")
  void updateEvent_ownerChangesVisibility() {
    EventDto.EventResponse event = create(minsu, EventVisibility.PUBLIC);

    eventService.updateEvent(minsu.getId(), event.id(), null, null,
        updateOf(event, EventVisibility.PRIVATE, "비밀"));

    assertThat(eventService.getEventList(jieun.getId(), FROM, TO)).isEmpty();
  }

  @Test
  @DisplayName("수정 - 읽어 온 버전이 다르면 409")
  void updateEvent_versionConflict() {
    EventDto.EventResponse shared = create(minsu, EventVisibility.SHARED);
    eventService.updateEvent(minsu.getId(), shared.id(), null, null,
        updateOf(shared, EventVisibility.SHARED, "먼저 고침"));
    EventDto.UpdateRequest stale = updateOf(shared, EventVisibility.SHARED, "나중에 고침");

    assertThatThrownBy(() -> eventService.updateEvent(jieun.getId(), shared.id(), null, null,
        stale))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.RESOURCE_CONFLICT));
  }

  @Test
  @DisplayName("삭제 - 상대가 SHARED 일정을 지우면 둘 다 목록에서 사라진다")
  void deleteEvent_shared() {
    EventDto.EventResponse shared = create(minsu, EventVisibility.SHARED);

    eventService.deleteEvent(jieun.getId(), shared.id(), null, null);

    assertThat(eventService.getEventList(minsu.getId(), FROM, TO)).isEmpty();
    assertThatThrownBy(() -> eventService.getEvent(minsu.getId(), shared.id(), null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_NOT_FOUND));
  }
}
