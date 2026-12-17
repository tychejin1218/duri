package com.duri.anniversary.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("기념일 API 테스트")
class AnniversaryControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private CoupleService coupleService;

  private MockMvc mockMvc;
  private User minsu;
  private User jieun;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
  }

  @Test
  @DisplayName("추가 → 목록 → 수정 → 삭제")
  void anniversaryFlow() throws Exception {
    String created = mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"첫 여행\",\"date\":\"2026-05-02\""
                + ",\"lunar\":false,\"repeatYearly\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("첫 여행"))
        .andReturn().getResponse().getContentAsString();
    Integer id = JsonPath.read(created, "$.data.id");

    mockMvc.perform(get("/anniversaries").param("from", "2027-01-01").param("to", "2027-12-31")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].type").value("CUSTOM"))
        .andExpect(jsonPath("$.data[0].date").value("2027-05-02"))
        .andExpect(jsonPath("$.data[0].daysLeft").isNumber());

    mockMvc.perform(patch("/anniversaries/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"첫 제주 여행\",\"date\":\"2026-05-03\""
                + ",\"lunar\":false,\"repeatYearly\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.repeatYearly").value(false));

    mockMvc.perform(delete("/anniversaries/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk());
    mockMvc.perform(get("/anniversaries/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("ANNIVERSARY_NOT_FOUND"));
  }

  @Test
  @DisplayName("검증 오류와 인증 없음")
  void validationAndAuth() throws Exception {
    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\" \",\"date\":\"2026-05-02\""
                + ",\"lunar\":false,\"repeatYearly\":true}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_METHOD_ARGUMENT_INVALID"));
    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"반복 없음\",\"date\":\"2026-05-02\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_METHOD_ARGUMENT_INVALID"));
    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"날짜 없음\"}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(get("/anniversaries").param("from", "2027-01-01").param("to", "2028-03-01")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("ANNIVERSARY_RANGE_INVALID"));
    mockMvc.perform(get("/anniversaries").param("from", "2027-01-01").param("to", "2027-02-01"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("음력 기념일 - 양력 날짜와 음력 월·일, lunar 누락·범위 밖은 400")
  void lunarAnniversary() throws Exception {
    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"대보름\",\"date\":\"2026-03-03\",\"lunar\":true,"
                + "\"repeatYearly\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.lunar").value(true));
    mockMvc.perform(get("/anniversaries").param("from", "2027-01-01").param("to", "2027-12-31")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].date").value("2027-02-21"))
        .andExpect(jsonPath("$.data[0].lunarDate.month").value(1))
        .andExpect(jsonPath("$.data[0].lunarDate.day").value(15));

    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"누락\",\"date\":\"2026-03-03\",\"repeatYearly\":true}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_METHOD_ARGUMENT_INVALID"));
    mockMvc.perform(post("/anniversaries")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"옛날\",\"date\":\"1899-03-03\",\"lunar\":true,"
                + "\"repeatYearly\":true}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_INVALID_REQUEST"));
  }

  @Test
  @DisplayName("GET /lunar/years/{year} - 윤달 포함 달 목록, 범위 밖 400, 인증 없음 401")
  void lunarYear() throws Exception {
    mockMvc.perform(get("/lunar/years/2025")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(13))
        .andExpect(jsonPath("$.data[6].month").value(6))
        .andExpect(jsonPath("$.data[6].leap").value(true))
        .andExpect(jsonPath("$.data[6].startDate").value("2025-07-25"));
    mockMvc.perform(get("/lunar/years/1899")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_INVALID_REQUEST"));
    mockMvc.perform(get("/lunar/years/2025")).andExpect(status().isUnauthorized());
  }
}
