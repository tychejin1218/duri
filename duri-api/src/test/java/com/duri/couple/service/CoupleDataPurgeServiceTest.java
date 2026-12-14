package com.duri.couple.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.sql.Timestamp;
import java.time.Instant;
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
  private TestUsers testUsers;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  private long[] coupleWithEvent() {
    User first = testUsers.create("가");
    User second = testUsers.create("나");
    Long coupleId = coupleService.acceptInvite(second.getId(),
        coupleService.issueInvite(first.getId()).code()).id();
    Long eventId = eventService.insertEvent(first.getId(), new EventDto.CreateRequest(
        EventVisibility.PRIVATE, "일정", null, null, false, START, START, null, null,
        "Asia/Seoul")).id();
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

  @Test
  @DisplayName("해제 30일이 지난 커플의 일정만 지운다")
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
  }
}
