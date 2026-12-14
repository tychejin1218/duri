package com.duri.event.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Event;
import com.duri.event.dto.EventDto;
import java.time.DateTimeException;
import java.time.ZoneId;

/**
 * 요청의 시간 값을 저장할 모양으로 정규화
 *
 * <p>종일 일정은 일정 타임존의 시작일 0시 ~ 끝 다음날 0시를 조회용 경계로 계산한다.
 */
final class EventTimes {

  private EventTimes() {
  }

  /**
   * 시간 정규화
   *
   * @param request 생성·수정 요청
   * @return 정규화된 시간
   * @throws ApiException 타임존이 잘못됐거나, 값이 빠졌거나, 끝이 시작보다 앞설 때
   */
  static Event.Times of(EventDto.CreateRequest request) {
    ZoneId zone = zoneOf(request.timezone());
    return request.allDay() ? allDay(request, zone) : timed(request, zone);
  }

  private static Event.Times allDay(EventDto.CreateRequest request, ZoneId zone) {
    if (request.startDate() == null || request.endDate() == null) {
      throw new ApiException(ApiStatus.EVENT_TIME_INVALID, "종일 일정은 시작일과 끝 날짜가 필요합니다.");
    }
    if (request.endDate().isBefore(request.startDate())) {
      throw new ApiException(ApiStatus.EVENT_TIME_INVALID);
    }
    return new Event.Times(true,
        request.startDate().atStartOfDay(zone).toInstant(),
        request.endDate().plusDays(1).atStartOfDay(zone).toInstant(),
        request.startDate(), request.endDate(), zone.getId());
  }

  private static Event.Times timed(EventDto.CreateRequest request, ZoneId zone) {
    if (request.startAt() == null || request.endAt() == null) {
      throw new ApiException(ApiStatus.EVENT_TIME_INVALID, "시작과 끝 시각이 필요합니다.");
    }
    if (request.endAt().isBefore(request.startAt())) {
      throw new ApiException(ApiStatus.EVENT_TIME_INVALID);
    }
    return new Event.Times(false, request.startAt(), request.endAt(), null, null, zone.getId());
  }

  private static ZoneId zoneOf(String timezone) {
    try {
      return ZoneId.of(timezone);
    } catch (DateTimeException e) {
      throw new ApiException(ApiStatus.VALIDATION_TIMEZONE_INVALID, e);
    }
  }
}
