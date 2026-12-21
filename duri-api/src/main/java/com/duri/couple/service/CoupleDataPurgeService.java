package com.duri.couple.service;

import com.duri.domain.entity.Couple;
import com.duri.domain.repository.AnniversaryRepository;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventCommentRepository;
import com.duri.domain.repository.EventExceptionRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.domain.repository.WishItemRepository;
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
 * <p>일정·회차 예외·댓글, 직접 추가한 기념일, 위시 항목을 지운다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoupleDataPurgeService {

  private final CoupleRepository coupleRepository;
  private final EventRepository eventRepository;
  private final EventExceptionRepository eventExceptionRepository;
  private final EventCommentRepository eventCommentRepository;
  private final AnniversaryRepository anniversaryRepository;
  private final WishItemRepository wishItemRepository;
  private final Clock clock;

  /**
   * 매일 04:00 UTC 에 실행
   */
  @Scheduled(cron = "0 0 4 * * *", zone = "UTC")
  public void purgeOnSchedule() {
    int deleted = purgeExpired();
    if (deleted > 0) {
      log.info("해제 유예가 끝난 커플의 일정·댓글·기념일·위시 {}건 삭제", deleted);
    }
  }

  /**
   * 유예가 끝난 커플의 일정·기념일을 물리 삭제
   *
   * @return 삭제한 행 수
   */
  @Transactional
  public int purgeExpired() {
    Instant cutoff = clock.instant().minus(Couple.RECONNECT_GRACE_PERIOD);
    List<Long> coupleIds = coupleRepository.findIdsDisconnectedBefore(cutoff);
    if (coupleIds.isEmpty()) {
      return 0;
    }
    // 예외·위시 항목이 일정을 참조하므로 먼저 지운다
    return wishItemRepository.deleteAllByCoupleIdIn(coupleIds)
        + eventExceptionRepository.deleteAllByCoupleIdIn(coupleIds)
        + eventCommentRepository.deleteAllByCoupleIdIn(coupleIds)
        + eventRepository.deleteAllByCoupleIdIn(coupleIds)
        + anniversaryRepository.deleteAllByCoupleIdIn(coupleIds);
  }
}
