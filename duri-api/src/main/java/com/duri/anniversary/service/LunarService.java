package com.duri.anniversary.service;

import com.duri.anniversary.dto.LunarDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.common.util.LunarCalendars;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 음력 서비스
 */
@Service
public class LunarService {

  /**
   * 음력 해의 달 목록
   *
   * @param year 음력 해 (1900~2100)
   * @return 달 목록
   */
  public List<LunarDto.MonthResponse> getLunarMonthList(int year) {
    if (!LunarCalendars.isSupportedYear(year)) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST,
          "음력은 1900년부터 2100년까지 지원합니다.");
    }
    return LunarCalendars.months(year).stream().map(LunarDto.MonthResponse::from).toList();
  }
}
