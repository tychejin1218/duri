package com.duri.common.advice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 전역 예외 처리 테스트
 */
@DisplayName("전역 예외 처리 테스트")
class ExceptionAdviceTest {

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
        .setControllerAdvice(new ExceptionAdvice())
        .build();
  }

  @Test
  @DisplayName("ApiException - ApiStatus 의 HTTP 상태와 ErrorResponse 형식")
  void handleApiException() throws Exception {
    mockMvc.perform(get("/test/api-exception"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("RESOURCE_NOT_FOUND"))
        .andExpect(jsonPath("$.message").value(ApiStatus.RESOURCE_NOT_FOUND.getMessage()))
        .andExpect(jsonPath("$.method").value("GET"))
        .andExpect(jsonPath("$.path").value("/test/api-exception"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }

  @Test
  @DisplayName("@Valid 실패 - 400 VALIDATION_METHOD_ARGUMENT_INVALID")
  void handleMethodArgumentNotValidException() throws Exception {
    mockMvc.perform(post("/test/valid")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_METHOD_ARGUMENT_INVALID"));
  }

  @Test
  @DisplayName("필수 파라미터 누락 - 400 VALIDATION_PARAMETER_MISSING")
  void handleMissingServletRequestParameterException() throws Exception {
    mockMvc.perform(get("/test/param"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_PARAMETER_MISSING"));
  }

  @Test
  @DisplayName("낙관적 락 충돌 - 409 RESOURCE_CONFLICT")
  void handleObjectOptimisticLockingFailureException() throws Exception {
    mockMvc.perform(get("/test/conflict"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.statusCode").value("RESOURCE_CONFLICT"));
  }

  @Test
  @DisplayName("처리하지 못한 예외 - 500 SYSTEM_INTERNAL_ERROR, 내부 메시지 숨김")
  void handleException() throws Exception {
    mockMvc.perform(get("/test/unhandled"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.statusCode").value("SYSTEM_INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value(ApiStatus.SYSTEM_INTERNAL_ERROR.getMessage()));
  }

  record TestRequest(@NotBlank String title) {
  }

  @RestController
  static class TestController {

    @GetMapping("/test/api-exception")
    void apiException() {
      throw new ApiException(ApiStatus.RESOURCE_NOT_FOUND);
    }

    @PostMapping("/test/valid")
    void valid(@Valid @RequestBody TestRequest request) {
      // 검증만 확인한다
    }

    @GetMapping("/test/param")
    void param(@RequestParam String from) {
      // 파라미터 누락만 확인한다
    }

    @GetMapping("/test/conflict")
    void conflict() {
      throw new ObjectOptimisticLockingFailureException(Object.class, 1L);
    }

    @GetMapping("/test/unhandled")
    void unhandled() {
      throw new IllegalStateException("secret internal detail");
    }
  }
}
