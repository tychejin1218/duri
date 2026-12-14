package com.duri.couple.service;

import com.duri.domain.entity.Couple;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 연결 해제 후 재연결 유예(30일)가 끝난 커플의 공유 데이터 삭제
 *
 * <p>지금은 일정만 지운다. 기념일·댓글이 생기면 여기에 더한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoupleDataPurgeService {

  private final CoupleRepository coupleRepository;
  private final EventRepository eventRepository;
  private final Clock clock;

  /**
   * 매일 04:00 UTC 에 실행
   */
  @Scheduled(cron = "0 0 4 * * *", zone = "UTC")
  public void purgeOnSchedule() {
    int deleted = purgeExpired();
    if (deleted > 0) {
      log.info("해제 유예가 끝난 커플의 일정 {}건 삭제", deleted);
    }
  }

  /**
   * 유예가 끝난 커플의 일정을 물리 삭제
   *
   * @return 삭제한 일정 수
   */
  @Transactional
  public int purgeExpired() {
    Instant cutoff = clock.instant().minus(Couple.RECONNECT_GRACE_PERIOD);
    List<Long> coupleIds = coupleRepository.findIdsDisconnectedBefore(cutoff);
    if (coupleIds.isEmpty()) {
      return 0;
    }
    return eventRepository.deleteAllByCoupleIdIn(coupleIds);
  }
}
