package com.duri.user.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("내 정보 수정 API 테스트")
class UserControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  private MockMvc mockMvc;

  private User user;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    user = testUsers.create("두리");
  }

  private ResultActions patchMe(String json) throws Exception {
    return mockMvc.perform(patch("/users/me")
        .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(user))
        .contentType(MediaType.APPLICATION_JSON)
        .content(json));
  }

  @Test
  @DisplayName("PATCH /users/me - 보낸 값만 바뀐다")
  void updateMe_partial() throws Exception {
    patchMe("{\"nickname\":\"  지은 \",\"birthday\":\"1996-05-01\",\"color\":\"#2f5bd3\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nickname").value("지은"))
        .andExpect(jsonPath("$.data.birthday").value("1996-05-01"))
        .andExpect(jsonPath("$.data.color").value("#2F5BD3"))
        .andExpect(jsonPath("$.data.timezone").value("Asia/Seoul"));

    patchMe("{\"timezone\":\"America/New_York\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nickname").value("지은"))
        .andExpect(jsonPath("$.data.timezone").value("America/New_York"));
  }

  @Test
  @DisplayName("PATCH /users/me - 잘못된 값은 400")
  void updateMe_invalid() throws Exception {
    patchMe("{\"nickname\":\"   \"}").andExpect(status().isBadRequest());
    patchMe("{\"nickname\":\"" + "가".repeat(21) + "\"}").andExpect(status().isBadRequest());
    patchMe("{\"color\":\"blue\"}").andExpect(status().isBadRequest());
    patchMe("{\"timezone\":\"Mars/Base\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_TIMEZONE_INVALID"));
    patchMe("{\"birthday\":\"" + LocalDate.now().plusDays(2) + "\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_INVALID_REQUEST"));
  }
}
