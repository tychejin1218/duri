package com.duri.holiday.controller;

import com.duri.common.response.BaseResponse;
import com.duri.holiday.dto.HolidayDto;
import com.duri.holiday.service.HolidayService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공휴일 컨트롤러
 */
@RestController
@RequestMapping("/holidays")
@RequiredArgsConstructor
public class HolidayController implements HolidayControllerDocs {

  private final HolidayService holidayService;

  @Override
  @GetMapping
  public BaseResponse<List<HolidayDto.HolidayResponse>> getHolidayList(
      @RequestParam LocalDate from, @RequestParam LocalDate to) {
    return BaseResponse.ok(holidayService.getHolidayList(from, to));
  }
}
