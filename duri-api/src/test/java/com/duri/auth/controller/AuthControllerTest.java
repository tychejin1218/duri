package com.duri.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.auth.support.RefreshTokenCookie;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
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

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private JwtTokenProvider jwtTokenProvider;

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

  @Test
  @DisplayName("GET /auth/sessions - 같은 사용자의 두 기기, 이 기기 먼저")
  void getSessionList() throws Exception {
    User user = testUsers.create("두리");
    String laptop = testUsers.bearer(user);
    String phone = testUsers.bearer(user);

    mockMvc.perform(get("/auth/sessions").header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].id").value(sessionIdOf(laptop)))
        .andExpect(jsonPath("$.data[0].current").value(true))
        .andExpect(jsonPath("$.data[1].id").value(sessionIdOf(phone)))
        .andExpect(jsonPath("$.data[1].current").value(false));
  }

  @Test
  @DisplayName("DELETE /auth/sessions/{id} - 그 기기의 액세스 토큰은 바로 401, 이 기기는 그대로")
  void deleteSession() throws Exception {
    User user = testUsers.create("두리");
    String laptop = testUsers.bearer(user);
    String phone = testUsers.bearer(user);

    mockMvc.perform(delete("/auth/sessions/" + sessionIdOf(phone))
            .header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isOk());

    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, phone))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("DELETE /auth/sessions/{id} - 없는 세션 404 AUTH_SESSION_NOT_FOUND")
  void deleteSession_notFound() throws Exception {
    String laptop = testUsers.bearer(testUsers.create("두리"));

    mockMvc.perform(delete("/auth/sessions/no-such-session")
            .header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("AUTH_SESSION_NOT_FOUND"));
  }

  @Test
  @DisplayName("DELETE /auth/sessions - 다른 기기 모두 401, 이 기기만 남는다")
  void deleteOtherSessions() throws Exception {
    User user = testUsers.create("두리");
    String laptop = testUsers.bearer(user);
    String phone = testUsers.bearer(user);
    String tablet = testUsers.bearer(user);

    mockMvc.perform(delete("/auth/sessions").header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isOk());

    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, phone))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, tablet))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/auth/sessions").header(HttpHeaders.AUTHORIZATION, laptop))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1));
  }

  @Test
  @DisplayName("GET /auth/sessions - 토큰 없으면 401")
  void getSessionList_unauthorized() throws Exception {
    mockMvc.perform(get("/auth/sessions")).andExpect(status().isUnauthorized());
  }

  private String sessionIdOf(String bearer) {
    return JwtTokenProvider.sessionIdOf(
        jwtTokenProvider.getValidClaims(bearer.substring("Bearer ".length())));
  }
}
