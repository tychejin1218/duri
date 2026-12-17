package com.duri.holiday.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("공휴일 API 테스트")
class HolidayControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  private MockMvc mockMvc;
  private String bearer;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    bearer = testUsers.bearer(testUsers.create("민수"));
  }

  private ResultActions getHolidays(String from, String to) throws Exception {
    return mockMvc.perform(get("/holidays").param("from", from).param("to", to)
        .header(HttpHeaders.AUTHORIZATION, bearer));
  }

  @Test
  @DisplayName("해를 넘는 기간 - 시작일·종료일 포함")
  void acrossYears() throws Exception {
    getHolidays("2027-12-25", "2028-01-01")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(3))
        .andExpect(jsonPath("$.data[0].date").value("2027-12-25"))
        .andExpect(jsonPath("$.data[1].name").value("대체공휴일(성탄절)"))
        .andExpect(jsonPath("$.data[2].date").value("2028-01-01"));
  }

  @Test
  @DisplayName("목록 파일의 선거일이 나온다")
  void extraHolidayFile() throws Exception {
    getHolidays("2026-06-01", "2026-06-05")
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].date").value("2026-06-03"))
        .andExpect(jsonPath("$.data[0].name").value("지방선거일"));
  }

  @Test
  @DisplayName("기간 오류 400, 지원하지 않는 해는 빈 목록, 인증 없음 401")
  void invalidRangeAndAuth() throws Exception {
    getHolidays("2027-02-02", "2027-02-01").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_INVALID_REQUEST"));
    getHolidays("2026-01-01", "2027-12-31").andExpect(status().isBadRequest());
    getHolidays("1990-01-01", "1990-12-31").andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(0));
    mockMvc.perform(get("/holidays").param("from", "2027-01-01").param("to", "2027-01-31"))
        .andExpect(status().isUnauthorized());
  }
}
