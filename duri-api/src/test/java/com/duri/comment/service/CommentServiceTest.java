package com.duri.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.comment.dto.CommentDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventScope;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.RepeatFrequency;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("일정 댓글 서비스 테스트")
class CommentServiceTest extends IntegrationTestSupport {

  /** 2026-12-03(목) 19:00 서울 */
  private static final Instant START = Instant.parse("2026-12-03T10:00:00Z");

  @Autowired
  private CommentService commentService;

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
    return START.plus(count * 7, ChronoUnit.DAYS);
  }

  private EventDto.EventResponse event(EventVisibility visibility, EventDto.Repeat repeat) {
    return eventService.insertEvent(minsu.getId(), new EventDto.CreateRequest(visibility, "요가",
        null, null, false, START, START.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul",
        repeat));
  }

  private EventDto.EventResponse weekly() {
    return event(EventVisibility.SHARED, new EventDto.Repeat(RepeatFrequency.WEEKLY, null));
  }

  private static EventDto.UpdateRequest edit(EventDto.EventResponse event, Instant start,
      EventDto.Repeat repeat) {
    return new EventDto.UpdateRequest(event.version(), event.visibility(), event.title(), null,
        null, false, start, start.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul", repeat);
  }

  private CommentDto.CommentResponse write(User user, Long eventId, Instant occurrence,
      String content) {
    return commentService.insertComment(user.getId(), eventId, occurrence,
        CommentDto.CommentRequest.of(content));
  }

  private List<String> contents(User viewer, Long eventId, Instant occurrence) {
    return commentService.getCommentList(viewer.getId(), eventId, occurrence).stream()
        .map(CommentDto.CommentResponse::content).toList();
  }

  @Test
  @DisplayName("우리 일정 - 두 사람 모두 쓰고 오래된 순으로 본다, 앞뒤 공백은 지운다")
  void shared_bothWriteAndRead() {
    Long eventId = event(EventVisibility.SHARED, null).id();

    write(minsu, eventId, null, "  7시 괜찮아?  ");
    CommentDto.CommentResponse reply = write(jieun, eventId, null, "좋아");

    assertThat(contents(minsu, eventId, null)).containsExactly("7시 괜찮아?", "좋아");
    assertThat(reply.mine()).isTrue();
    assertThat(reply.edited()).isFalse();
    assertThat(commentService.getCommentList(minsu.getId(), eventId, null).get(1).mine())
        .isFalse();
  }

  @Test
  @DisplayName("공개 범위 - 전체 공개는 상대도 쓰고, 바쁨은 403, 비공개는 404, 바쁨으로 바꾸면 상대는 못 본다")
  void visibility() {
    Long publicId = event(EventVisibility.PUBLIC, null).id();
    Long busyId = event(EventVisibility.BUSY, null).id();
    Long privateId = event(EventVisibility.PRIVATE, null).id();

    write(jieun, publicId, null, "나도 갈래");
    write(minsu, busyId, null, "내 메모");
    write(minsu, privateId, null, "비밀 메모");

    assertThat(contents(minsu, publicId, null)).containsExactly("나도 갈래");
    assertThat(contents(minsu, busyId, null)).containsExactly("내 메모");
    assertThatThrownBy(() -> contents(jieun, busyId, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_FORBIDDEN));
    assertThatThrownBy(() -> write(jieun, busyId, null, "뭐야?"))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_FORBIDDEN));
    assertThatThrownBy(() -> contents(jieun, privateId, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_NOT_FOUND));

    EventDto.EventResponse publicEvent = eventService.getEvent(minsu.getId(), publicId, null);
    eventService.updateEvent(minsu.getId(), publicId, null, null, new EventDto.UpdateRequest(
        publicEvent.version(), EventVisibility.BUSY, "요가", null, null, false, START,
        START.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul", null));
    assertThatThrownBy(() -> contents(jieun, publicId, null))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_FORBIDDEN));
  }

  @Test
  @DisplayName("반복 일정 - 회차마다 따로, occurrence 없으면 첫 회차, 취소한 회차는 404")
  void recurring_perOccurrence() {
    Long eventId = weekly().id();

    write(minsu, eventId, weeks(1), "이번 주는 늦어");
    write(jieun, eventId, weeks(2), "다음 주는 쉬자");
    write(jieun, eventId, null, "첫 수업");
    eventService.deleteEvent(minsu.getId(), eventId, EventScope.THIS, weeks(3));

    assertThat(contents(minsu, eventId, weeks(1))).containsExactly("이번 주는 늦어");
    assertThat(contents(minsu, eventId, weeks(2))).containsExactly("다음 주는 쉬자");
    assertThat(contents(minsu, eventId, weeks(0))).containsExactly("첫 수업");
    assertThatThrownBy(() -> contents(minsu, eventId, weeks(3)))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND));
    assertThatThrownBy(() -> write(minsu, eventId, weeks(1).plusSeconds(60), "엉뚱한 회차"))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND));
  }

  @Test
  @DisplayName("수정·삭제 - 작성자만, 상대 댓글은 403, 없는 댓글은 404")
  void updateAndDelete_authorOnly() throws InterruptedException {
    Long eventId = event(EventVisibility.SHARED, null).id();
    Long mine = write(minsu, eventId, null, "7시").id();
    Long hers = write(jieun, eventId, null, "좋아").id();
    Thread.sleep(5);

    CommentDto.CommentResponse edited = commentService.updateComment(minsu.getId(), mine,
        CommentDto.CommentRequest.of("7시 반"));
    commentService.deleteComment(jieun.getId(), hers);

    assertThat(edited.content()).isEqualTo("7시 반");
    assertThat(edited.edited()).isTrue();
    assertThat(contents(jieun, eventId, null)).containsExactly("7시 반");
    assertThatThrownBy(() -> commentService.updateComment(jieun.getId(), mine,
        CommentDto.CommentRequest.of("8시")))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_FORBIDDEN));
    assertThatThrownBy(() -> commentService.deleteComment(jieun.getId(), mine))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_FORBIDDEN));
    assertThatThrownBy(() -> commentService.deleteComment(jieun.getId(), hers))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_NOT_FOUND));
  }

  @Test
  @DisplayName("상대 댓글이 달린 일정을 바쁨으로 바꾸면 상대는 자기 댓글도 고칠 수 없다 (404)")
  void hiddenEvent_commentNotFound() {
    EventDto.EventResponse created = event(EventVisibility.PUBLIC, null);
    Long hers = write(jieun, created.id(), null, "나도").id();

    eventService.updateEvent(minsu.getId(), created.id(), null, null, new EventDto.UpdateRequest(
        created.version(), EventVisibility.PRIVATE, "요가", null, null, false, START,
        START.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul", null));

    assertThatThrownBy(() -> commentService.deleteComment(jieun.getId(), hers))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COMMENT_NOT_FOUND));
  }

  @Test
  @DisplayName("이후 일정 모두 수정 - 자른 회차 이후 댓글은 새 시리즈의 같은 순번 회차로 간다")
  void following_movesComments() {
    EventDto.EventResponse series = weekly();
    write(minsu, series.id(), weeks(1), "1주차");
    write(minsu, series.id(), weeks(2), "2주차");
    write(minsu, series.id(), weeks(3), "3주차");
    EventDto.EventResponse target = eventService.getEvent(minsu.getId(), series.id(), weeks(2));

    Instant later = weeks(2).plus(1, ChronoUnit.HOURS);
    EventDto.EventResponse next = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.FOLLOWING, weeks(2),
        edit(target, later, new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));

    assertThat(contents(minsu, series.id(), weeks(1))).containsExactly("1주차");
    assertThat(contents(minsu, next.id(), later)).containsExactly("2주차");
    assertThat(contents(minsu, next.id(), later.plus(7, ChronoUnit.DAYS)))
        .containsExactly("3주차");
  }

  @Test
  @DisplayName("전체 수정 - 시작이 옮겨지면 키를 같이 밀고, 반복을 끄면 편집한 회차 댓글만 남는다")
  void all_shiftsAndCollapses() {
    EventDto.EventResponse series = weekly();
    write(minsu, series.id(), weeks(0), "첫 주");
    write(minsu, series.id(), weeks(1), "둘째 주");
    EventDto.EventResponse first = eventService.getEvent(minsu.getId(), series.id(), weeks(0));

    Instant later = START.plus(30, ChronoUnit.MINUTES);
    EventDto.EventResponse moved = eventService.updateEvent(minsu.getId(), series.id(),
        EventScope.ALL, weeks(0),
        edit(first, later, new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));

    assertThat(contents(minsu, series.id(), later)).containsExactly("첫 주");
    assertThat(contents(minsu, series.id(), later.plus(7, ChronoUnit.DAYS)))
        .containsExactly("둘째 주");

    Instant secondWeek = later.plus(7, ChronoUnit.DAYS);
    EventDto.EventResponse second = eventService.getEvent(minsu.getId(), series.id(), secondWeek);
    eventService.updateEvent(minsu.getId(), series.id(), EventScope.ALL, secondWeek,
        edit(second, secondWeek, null));

    assertThat(moved.repeat()).isNotNull();
    assertThat(contents(minsu, series.id(), null)).containsExactly("둘째 주");
  }

  @Test
  @DisplayName("반복 아닌 일정을 반복으로 바꾸면 댓글은 첫 회차로 간다")
  void single_toRecurring() {
    EventDto.EventResponse single = event(EventVisibility.SHARED, null);
    write(jieun, single.id(), null, "매주 하자");

    eventService.updateEvent(minsu.getId(), single.id(), null, null,
        edit(single, START, new EventDto.Repeat(RepeatFrequency.WEEKLY, null)));

    assertThat(contents(minsu, single.id(), START)).containsExactly("매주 하자");
    assertThat(contents(minsu, single.id(), weeks(1))).isEmpty();
  }
}
