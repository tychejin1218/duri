package com.duri.anniversary.controller;

import com.duri.anniversary.dto.LunarDto;
import com.duri.anniversary.service.LunarService;
import com.duri.common.response.BaseResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 음력 컨트롤러
 */
@RestController
@RequestMapping("/lunar")
@RequiredArgsConstructor
public class LunarController implements LunarControllerDocs {

  private final LunarService lunarService;

  @Override
  @GetMapping("/years/{year}")
  public BaseResponse<List<LunarDto.MonthResponse>> getLunarMonthList(@PathVariable int year) {
    return BaseResponse.ok(lunarService.getLunarMonthList(year));
  }
}
