package com.duri.event.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventScope;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.RepeatFrequency;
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

@DisplayName("반복 일정 서비스 테스트")
class RecurringEventServiceTest extends IntegrationTestSupport {

  /** 2026-12-03(목) 19:00 서울 */
  private static final Instant START = Instant.parse("2026-12-03T10:00:00Z");
  private static final Instant FROM = Instant.parse("2026-11-29T15:00:00Z");
  private static final Instant TO = Instant.parse("2027-01-10T15:00:00Z");
  private static final long WEEK = 7;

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
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private static Instant weeks(long count) {
    return START.plus(count * WEEK, ChronoUnit.DAYS);
  }

  private EventDto.EventResponse weekly(EventVisibility visibility, String title) {
    return eventService.insertEvent(minsu.getId(), new EventDto.CreateRequest(visibility, title,
        null, null, false, START, START.plus(2, ChronoUnit.HOURS), null, null, "Asia/Seoul",
        new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));
  }

  private static EventDto.UpdateRequest edit(EventDto.EventResponse event, String title,
      Instant start, EventDto.Repeat repeat) {
    return new EventDto.UpdateRequest(event.version(), event.visibility(), title, null, null,
        false, start, start.plus(2, ChronoUnit.HOURS), null, null, "Asia/Seoul", repeat);
  }

  private List<EventDto.EventResponse> list(User viewer) {
    return eventService.getEventList(viewer.getId(), FROM, TO);
  }

  @Test
  @DisplayName("목록 - 매주 회차로 펼치고 회차마다 원래 시작과 규칙을 준다")
  void getEventList_expands() {
    EventDto.EventResponse created = weekly(EventVisibility.SHARED, "요가");

    List<EventDto.EventResponse> list = list(minsu);

    assertThat(created.occurrence()).isEqualTo(START);
    assertThat(list).extracting(EventDto.EventResponse::startAt)
        .containsExactly(weeks(0), weeks(1), weeks(2), weeks(3), weeks(4), weeks(5));
    assertThat(list).allSatisfy(e -> {
      assertThat(e.id()).isEqualTo(created.id());
      assertThat(e.occurrence()).isEqualTo(e.startAt());
      assertThat(e.repeat().frequency()).isEqualTo(RepeatFrequency.WEEKLY);
    });
  }

  @Test
  @DisplayName("공개 범위 - 상대의 바쁨 반복 일정은 회차마다 가리고, 비공개는 안 보인다")
  void getEventList_visibility() {
    weekly(EventVisibility.BUSY, "병원");
    weekly(EventVisibility.PRIVATE, "비밀");

    List<EventDto.EventResponse> list = list(jieun);

    assertThat(list).hasSize(6).allSatisfy(e -> {
      assertThat(e.busy()).isTrue();
      assertThat(e.title()).isNull();
    });
  }

  @Test
  @DisplayName("이 일정만 수정 - 그 회차만 바뀌고 시리즈 버전이 오른다, 같은 버전 재수정은 409")
  void updateThis() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");
    Instant second = weeks(1);

    EventDto.EventResponse changed = eventService.updateEvent(jieun.getId(), series.id(),
        EventScope.THIS, second, edit(series, "요가 (늦게)", second.plus(1, ChronoUnit.HOURS),
            new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));

    assertThat(changed.exception()).isTrue();
    assertThat(changed.occurrence()).isEqualTo(second);
    assertThat(changed.version()).isEqualTo(series.version() + 1);
    List<EventDto.EventResponse> list = list(minsu);
    assertThat(list).extracting(EventDto.EventResponse::title)
        .containsExactly("요가", "요가 (늦게)", "요가", "요가", "요가", "요가");
    assertThat(list.get(1).startAt()).isEqualTo(second.plus(1, ChronoUnit.HOURS));
    assertThat(eventService.getEvent(minsu.getId(), series.id(), second).title())
        .isEqualTo("요가 (늦게)");
    EventDto.UpdateRequest stale = edit(series, "또", second, series.repeat());
    assertThatThrownBy(() -> eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.THIS, weeks(2), stale))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.RESOURCE_CONFLICT));
  }

  @Test
  @DisplayName("이 일정만 - 반복 규칙을 바꾸면 400, 없는 회차는 404")
  void updateThis_invalid() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");
    Long userId = minsu.getId();
    EventDto.UpdateRequest daily = edit(series, "요가", weeks(1),
        new EventDto.Repeat(RepeatFrequency.DAILY, null));
    EventDto.UpdateRequest same = edit(series, "요가", weeks(1), series.repeat());
    Instant notOccurrence = weeks(1).plus(1, ChronoUnit.HOURS);

    assertThatThrownBy(() -> eventService.updateEvent(userId, series.id(), EventScope.THIS,
        weeks(1), daily))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_SCOPE_INVALID));
    assertThatThrownBy(() -> eventService.updateEvent(userId, series.id(), EventScope.THIS,
        notOccurrence, same))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND));
  }

  @Test
  @DisplayName("이후 일정 모두 수정 - 옛 시리즈는 전날까지, 새 시리즈가 그 회차부터")
  void updateFollowing() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");
    eventService.deleteEvent(minsu.getId(), series.id(), EventScope.THIS, weeks(4));
    EventDto.EventResponse current = eventService.getEvent(minsu.getId(), series.id(), null);

    EventDto.EventResponse next = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.FOLLOWING, weeks(2), edit(current, "필라테스", weeks(2),
            new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));

    assertThat(next.id()).isNotEqualTo(series.id());
    assertThat(next.startAt()).isEqualTo(weeks(2));
    List<EventDto.EventResponse> list = list(minsu);
    assertThat(list).extracting(EventDto.EventResponse::title)
        .containsExactly("요가", "요가", "필라테스", "필라테스", "필라테스", "필라테스");
    EventDto.EventResponse old = eventService.getEvent(minsu.getId(), series.id(), null);
    assertThat(old.repeat().until()).isEqualTo(LocalDate.of(2026, 12, 16));
  }

  @Test
  @DisplayName("이후 일정 모두를 첫 회차에서 고르면 전체 수정과 같다")
  void updateFollowing_firstIsAll() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");

    EventDto.EventResponse updated = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.FOLLOWING, START, edit(series, "필라테스", START, series.repeat()));

    assertThat(updated.id()).isEqualTo(series.id());
    assertThat(list(minsu)).extracting(EventDto.EventResponse::title).containsOnly("필라테스");
  }

  @Test
  @DisplayName("전체 수정 - 편집한 회차의 날짜 변화만큼 시리즈를 옮기고 예외를 지운다")
  void updateAll_shiftsSeries() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");
    eventService.deleteEvent(minsu.getId(), series.id(), EventScope.THIS, weeks(3));
    EventDto.EventResponse current = eventService.getEvent(minsu.getId(), series.id(), null);
    Instant oneDayLaterAt20 = weeks(2).plus(25, ChronoUnit.HOURS);

    EventDto.EventResponse updated = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.ALL, weeks(2), edit(current, "요가", oneDayLaterAt20, current.repeat()));

    assertThat(updated.startAt()).isEqualTo(START.plus(25, ChronoUnit.HOURS));
    assertThat(list(minsu)).hasSize(6).extracting(EventDto.EventResponse::exception)
        .containsOnly(false);
  }

  @Test
  @DisplayName("전체 수정에서 반복을 끄면 편집한 회차 값의 단일 일정")
  void updateAll_stopRepeat() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");

    EventDto.EventResponse updated = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.ALL, weeks(2), edit(series, "한 번만", weeks(2), null));

    assertThat(updated.repeat()).isNull();
    assertThat(updated.occurrence()).isNull();
    assertThat(list(minsu)).extracting(EventDto.EventResponse::startAt)
        .containsExactly(weeks(2));
  }

  @Test
  @DisplayName("삭제 - 이 일정만, 이후 일정 모두, 지운 회차 조회는 404")
  void delete_scopes() {
    EventDto.EventResponse series = weekly(EventVisibility.SHARED, "요가");
    Long userId = jieun.getId();

    eventService.deleteEvent(userId, series.id(), EventScope.THIS, weeks(1));
    eventService.deleteEvent(userId, series.id(), EventScope.FOLLOWING, weeks(4));

    assertThat(list(minsu)).extracting(EventDto.EventResponse::startAt)
        .containsExactly(weeks(0), weeks(2), weeks(3));
    Instant cancelled = weeks(1);
    assertThatThrownBy(() -> eventService.getEvent(userId, series.id(), cancelled))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND));
    eventService.deleteEvent(userId, series.id(), EventScope.FOLLOWING, START);
    assertThat(list(minsu)).isEmpty();
  }

  @Test
  @DisplayName("상대는 우리 일정이 아닌 반복 일정을 지울 수 없고, 종료 날짜가 시작보다 앞서면 400")
  void permissionAndRepeatValidation() {
    EventDto.EventResponse busy = weekly(EventVisibility.BUSY, "병원");
    Long partnerId = jieun.getId();
    EventDto.CreateRequest reversed = new EventDto.CreateRequest(EventVisibility.SHARED, "a",
        null, null, false, START, START, null, null, "Asia/Seoul",
        new EventDto.Repeat(RepeatFrequency.DAILY, LocalDate.of(2026, 12, 2)));
    Long userId = minsu.getId();

    assertThatThrownBy(() -> eventService.deleteEvent(partnerId, busy.id(), EventScope.THIS,
        weeks(1)))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_FORBIDDEN));
    assertThatThrownBy(() -> eventService.insertEvent(userId, reversed))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_REPEAT_INVALID));
  }
}
