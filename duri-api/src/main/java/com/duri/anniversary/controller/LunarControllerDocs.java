package com.duri.anniversary.controller;

import com.duri.anniversary.dto.LunarDto;
import com.duri.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * 음력 API 문서
 */
@Tag(name = "음력", description = "음력 날짜 입력 화면용 달력 표")
public interface LunarControllerDocs {

  /**
   * 음력 해의 달 목록
   *
   * @param year 음력 해
   * @return 달 목록
   */
  @Operation(summary = "음력 해의 달 목록",
      description = "윤달을 포함해 12개 또는 13개. 양력 날짜는 startDate + (일 - 1). "
          + "1900~2100년 밖이면 400 VALIDATION_INVALID_REQUEST.")
  BaseResponse<List<LunarDto.MonthResponse>> getLunarMonthList(
      @Parameter(description = "음력 해", example = "2025") int year);
}
