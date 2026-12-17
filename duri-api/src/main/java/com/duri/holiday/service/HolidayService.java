package com.duri.holiday.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.holiday.dto.HolidayDto;
import com.duri.holiday.service.HolidayCalculator.Holiday;
import com.duri.holiday.support.HolidayProperties;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

/**
 * 공휴일 서비스
 */
@Service
public class HolidayService {

  private static final long MAX_RANGE_DAYS = 400;

  private final HolidayCalculator calculator;

  /**
   * 생성자
   *
   * @param properties 선거일·임시공휴일 목록
   */
  public HolidayService(HolidayProperties properties) {
    this.calculator = new HolidayCalculator(properties.extra().stream()
        .map(extra -> new Holiday(extra.date(), extra.name()))
        .toList());
  }

  /**
   * 기간 안의 공휴일
   *
   * @param from 시작일 (포함)
   * @param to   종료일 (포함)
   * @return 날짜순 공휴일
   */
  public List<HolidayDto.HolidayResponse> getHolidayList(LocalDate from, LocalDate to) {
    if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST,
          "조회 기간이 올바르지 않습니다. 최대 400일까지 조회할 수 있습니다.");
    }
    return IntStream.rangeClosed(from.getYear(), to.getYear())
        .mapToObj(calculator::holidays)
        .flatMap(List::stream)
        .filter(holiday -> !holiday.date().isBefore(from) && !holiday.date().isAfter(to))
        .map(HolidayDto.HolidayResponse::from)
        .toList();
  }
}
