package com.duri.couple.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.anniversary.service.AnniversaryService;
import com.duri.comment.dto.CommentDto;
import com.duri.comment.service.CommentService;
import com.duri.domain.entity.EventScope;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.RepeatFrequency;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.duri.wish.dto.WishDto;
import com.duri.wish.service.WishService;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("해제 커플 데이터 정리 테스트")
class CoupleDataPurgeServiceTest extends IntegrationTestSupport {

  private static final Instant START = Instant.parse("2026-12-24T09:00:00Z");

  @Autowired
  private CoupleDataPurgeService purgeService;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private EventService eventService;

  @Autowired
  private AnniversaryService anniversaryService;

  @Autowired
  private CommentService commentService;

  @Autowired
  private WishService wishService;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  private long[] coupleWithEvent() {
    User first = testUsers.create("가");
    User second = testUsers.create("나");
    Long coupleId = coupleService.acceptInvite(second.getId(),
        coupleService.issueInvite(first.getId()).code()).id();
    Long eventId = eventService.insertEvent(first.getId(), new EventDto.CreateRequest(
        EventVisibility.PRIVATE, "일정", null, null, false, START, START.plusSeconds(3600),
        null, null, "Asia/Seoul", new EventDto.Repeat(RepeatFrequency.WEEKLY, null))).id();
    // 회차 예외도 함께 지워지는지 보려고 한 회차를 지운다
    eventService.deleteEvent(first.getId(), eventId, EventScope.THIS,
        START.plus(7, ChronoUnit.DAYS));
    commentService.insertComment(first.getId(), eventId, START,
        CommentDto.CommentRequest.of("메모"));
    anniversaryService.insertAnniversary(second.getId(),
        new AnniversaryDto.UpsertRequest("기념일", LocalDate.of(2026, 5, 2), false, true));
    // 일정에 연결된 위시 항목도 함께 지워지는지 본다
    wishService.insertWishEvent(second.getId(),
        wishService.insertWish(first.getId(),
            new WishDto.UpsertRequest("가고 싶은 곳", null, null, null)).id(),
        new EventDto.CreateRequest(EventVisibility.SHARED, "위시 일정", null, null, false, START,
            START.plusSeconds(3600), null, null, "Asia/Seoul", null));
    return new long[] {coupleId, eventId, first.getId()};
  }

  private void disconnectedDaysAgo(long[] fixture, int days) {
    coupleService.disconnect(fixture[2]);
    jdbcTemplate.update("UPDATE couple SET disconnected_at = ? WHERE id = ?",
        Timestamp.from(Instant.now().minus(days, ChronoUnit.DAYS)), fixture[0]);
  }

  private boolean eventExists(long[] fixture) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM event WHERE id = ?", Integer.class, fixture[1]);
    return count != null && count > 0;
  }

  private boolean exceptionExists(long[] fixture) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM event_exception WHERE event_id = ?", Integer.class, fixture[1]);
    return count != null && count > 0;
  }

  private boolean commentExists(long[] fixture) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM event_comment WHERE event_id = ?", Integer.class, fixture[1]);
    return count != null && count > 0;
  }

  private boolean wishExists(long[] fixture) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM wish_item WHERE couple_id = ?", Integer.class, fixture[0]);
    return count != null && count > 0;
  }

  private boolean anniversaryExists(long[] fixture) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM anniversary WHERE couple_id = ?", Integer.class, fixture[0]);
    return count != null && count > 0;
  }

  @Test
  @DisplayName("해제 30일이 지난 커플의 일정·댓글·기념일만 지운다")
  void purgeExpired() {
    long[] expired = coupleWithEvent();
    disconnectedDaysAgo(expired, 31);
    long[] inGrace = coupleWithEvent();
    disconnectedDaysAgo(inGrace, 29);
    long[] active = coupleWithEvent();

    purgeService.purgeExpired();

    assertThat(eventExists(expired)).isFalse();
    assertThat(eventExists(inGrace)).isTrue();
    assertThat(eventExists(active)).isTrue();
    assertThat(exceptionExists(expired)).isFalse();
    assertThat(exceptionExists(inGrace)).isTrue();
    assertThat(commentExists(expired)).isFalse();
    assertThat(commentExists(inGrace)).isTrue();
    assertThat(anniversaryExists(expired)).isFalse();
    assertThat(anniversaryExists(inGrace)).isTrue();
    assertThat(anniversaryExists(active)).isTrue();
    assertThat(wishExists(expired)).isFalse();
    assertThat(wishExists(inGrace)).isTrue();
    assertThat(wishExists(active)).isTrue();
  }
}
