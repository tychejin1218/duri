package com.duri.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.auth.support.RefreshTokenCookie;
import com.duri.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("인증·사용자 API 테스트")
class AuthControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  private MockMvc mockMvc;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
  }

  private MvcResult devLogin(String account) throws Exception {
    return mockMvc.perform(post("/auth/dev-login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"account\":\"" + account + "\"}"))
        .andExpect(status().isOk())
        .andReturn();
  }

  private static String accessTokenOf(MvcResult result) throws Exception {
    return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
  }

  @Test
  @DisplayName("POST /auth/dev-login - 액세스 토큰은 본문, 리프레시 토큰은 httpOnly 쿠키")
  void devLogin_success() throws Exception {
    MvcResult result = devLogin("A");

    assertThat(accessTokenOf(result)).isNotBlank();
    Cookie cookie = result.getResponse().getCookie(RefreshTokenCookie.NAME);
    assertThat(cookie).isNotNull();
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.getPath()).isEqualTo(RefreshTokenCookie.PATH);
    assertThat(result.getResponse().getContentAsString()).doesNotContain(cookie.getValue());
  }

  @Test
  @DisplayName("POST /auth/dev-login - 잘못된 계정 400")
  void devLogin_invalidAccount() throws Exception {
    mockMvc.perform(post("/auth/dev-login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"account\":\"Z\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("POST /auth/refresh - 쿠키로 새 액세스 토큰과 새 쿠키")
  void refresh_success() throws Exception {
    Cookie cookie = devLogin("A").getResponse().getCookie(RefreshTokenCookie.NAME);

    MvcResult result = mockMvc.perform(post("/auth/refresh").cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"))
        .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
        .andReturn();

    Cookie rotated = result.getResponse().getCookie(RefreshTokenCookie.NAME);
    assertThat(rotated).isNotNull();
    assertThat(rotated.getValue()).isNotEqualTo(cookie.getValue());
  }

  @Test
  @DisplayName("POST /auth/refresh - 쿠키 없으면 401 AUTH_REFRESH_TOKEN_INVALID")
  void refresh_withoutCookie() throws Exception {
    mockMvc.perform(post("/auth/refresh"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.statusCode").value("AUTH_REFRESH_TOKEN_INVALID"));
  }

  @Test
  @DisplayName("GET /users/me - 토큰이 있으면 내 정보")
  void getMe_success() throws Exception {
    String accessToken = accessTokenOf(devLogin("A"));

    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nickname").value("개발 계정 A"))
        .andExpect(jsonPath("$.data.provider").value("DEV"))
        .andExpect(jsonPath("$.data.timezone").value("Asia/Seoul"));
  }

  @Test
  @DisplayName("GET /users/me - 토큰 없으면 401")
  void getMe_unauthorized() throws Exception {
    mockMvc.perform(get("/users/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.statusCode").value("AUTH_UNAUTHORIZED"));
  }

  @Test
  @DisplayName("POST /auth/logout - 쿠키를 지우고, 그 액세스 토큰과 리프레시 토큰은 더 못 쓴다")
  void logout_success() throws Exception {
    MvcResult login = devLogin("B");
    String accessToken = accessTokenOf(login);
    Cookie cookie = login.getResponse().getCookie(RefreshTokenCookie.NAME);

    MvcResult result = mockMvc.perform(post("/auth/logout")
            .cookie(cookie)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andReturn();

    assertThat(result.getResponse().getCookie(RefreshTokenCookie.NAME).getMaxAge()).isZero();
    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(post("/auth/refresh").cookie(cookie))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("GET /oauth2/authorization/kakao - 카카오 인가 주소로 리다이렉트 (state 는 Redis)")
  void oauthAuthorization_redirect() throws Exception {
    MvcResult result = mockMvc.perform(get("/oauth2/authorization/kakao"))
        .andExpect(status().is3xxRedirection())
        .andExpect(header().string(HttpHeaders.LOCATION,
            org.hamcrest.Matchers.startsWith("https://kauth.kakao.com/oauth/authorize")))
        .andReturn();

    assertThat(result.getRequest().getSession(false)).isNull();
  }
}
