package com.duri.holiday.controller;

import com.duri.common.response.BaseResponse;
import com.duri.holiday.dto.HolidayDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;

/**
 * 공휴일 API 문서
 */
@Tag(name = "공휴일", description = "한국 공휴일과 대체공휴일")
public interface HolidayControllerDocs {

  /**
   * 기간 안의 공휴일
   *
   * @param from 시작일
   * @param to   종료일
   * @return 날짜순 공휴일
   */
  @Operation(summary = "기간 안의 공휴일",
      description = "날짜순. 대체공휴일·선거일·임시공휴일 포함, 같은 날 둘이면 둘 다. 2014~2100년 밖의 해는 빈 목록. "
          + "400일을 넘거나 끝이 앞서면 400 VALIDATION_INVALID_REQUEST.")
  BaseResponse<List<HolidayDto.HolidayResponse>> getHolidayList(
      @Parameter(description = "시작일 (포함)", example = "2027-01-31") LocalDate from,
      @Parameter(description = "종료일 (포함)", example = "2027-03-13") LocalDate to);
}
