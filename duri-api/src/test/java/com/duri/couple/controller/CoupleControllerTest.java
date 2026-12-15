package com.duri.couple.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("커플 API 테스트")
class CoupleControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  private MockMvc mockMvc;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
  }

  private String issueCode(User user) throws Exception {
    String body = mockMvc.perform(post("/couples/invites")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.code").isString())
        .andExpect(jsonPath("$.data.expiresAt").isString())
        .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.data.code");
  }

  @Test
  @DisplayName("초대 → 수락 → 사귄 날 → 해제 전체 흐름")
  void coupleFlow() throws Exception {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");

    mockMvc.perform(get("/couples/me").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").doesNotExist());

    mockMvc.perform(patch("/users/me")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"color\":\"#D23F7A\"}"))
        .andExpect(status().isOk());

    String code = issueCode(minsu);
    mockMvc.perform(post("/couples/invites/{code}/accept", code)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.partner.nickname").value("민수"))
        .andExpect(jsonPath("$.data.partner.color").value("#D23F7A"))
        .andExpect(jsonPath("$.data.dday").doesNotExist());

    String startedOn = LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(9).toString();
    mockMvc.perform(patch("/couples/me")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"startedOn\":\"" + startedOn + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.startedOn").value(startedOn))
        .andExpect(jsonPath("$.data.dday").value(10))
        .andExpect(jsonPath("$.data.partner.nickname").value("지은"))
        .andExpect(jsonPath("$.data.partner.color").doesNotExist());

    mockMvc.perform(delete("/couples/me").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk());
    mockMvc.perform(get("/couples/me").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(jsonPath("$.data").doesNotExist());
  }

  @Test
  @DisplayName("POST /couples/invites/{code}/accept - 없는 코드 404 COUPLE_INVITE_NOT_FOUND")
  void acceptInvite_notFound() throws Exception {
    User jieun = testUsers.create("지은");

    mockMvc.perform(post("/couples/invites/{code}/accept", "ZZZZZZ")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("COUPLE_INVITE_NOT_FOUND"));
  }

  @Test
  @DisplayName("PATCH /couples/me - 사귄 날 없으면 400, 커플 없으면 404")
  void updateMyCouple_invalid() throws Exception {
    User alone = testUsers.create("혼자");

    mockMvc.perform(patch("/couples/me")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(alone))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(patch("/couples/me")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(alone))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"startedOn\":\"2025-01-01\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("COUPLE_NOT_FOUND"));
  }

  @Test
  @DisplayName("커플 API - 토큰 없으면 401")
  void unauthorized() throws Exception {
    mockMvc.perform(get("/couples/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(post("/couples/invites")).andExpect(status().isUnauthorized());
  }
}
