package com.duri;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.config.web.TraceIdFilter;
import com.duri.support.IntegrationTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 애플리케이션 통합 테스트 (컨텍스트 로드, 보안 설정, 헬스 체크)
 */
@DisplayName("애플리케이션 통합 테스트")
class DuriApplicationTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  private MockMvc mockMvc;

  @BeforeEach
  void setup() {
    // MockMvc 는 서블릿 필터를 자동 등록하지 않으므로 추적 ID 필터를 직접 붙인다
    mockMvc = MockMvcBuilders.webAppContextSetup(wac)
        .addFilters(wac.getBean(TraceIdFilter.class))
        .apply(springSecurity())
        .build();
  }

  @Test
  @DisplayName("GET /health - 성공, 추적 ID 헤더 포함")
  void health_success() throws Exception {
    mockMvc.perform(get("/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"))
        .andExpect(header().exists("X-Trace-Id"));
  }

  @Test
  @DisplayName("GET /actuator/health - MySQL, Redis 연결 포함 UP")
  void actuatorHealth_up() throws Exception {
    mockMvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"))
        .andExpect(jsonPath("$.components.db.status").value("UP"))
        .andExpect(jsonPath("$.components.redis.status").value("UP"));
  }

  @Test
  @DisplayName("GET /users/me - 토큰 없으면 401 AUTH_UNAUTHORIZED")
  void protectedApi_unauthorized() throws Exception {
    mockMvc.perform(get("/users/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.statusCode").value("AUTH_UNAUTHORIZED"))
        .andExpect(jsonPath("$.path").value("/users/me"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }
}
