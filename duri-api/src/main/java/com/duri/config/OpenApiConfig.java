package com.duri.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 설정
 *
 * <p>노출 여부는 {@code springdoc.api-docs.enabled}, {@code springdoc.swagger-ui.enabled}로 제어한다.
 * application.yml 기본값은 꺼짐이고 local/dev/stg 의 {@code environment-{profile}.yml} 에서만 켠다.
 *
 * <p>기능 패키지를 추가하면 {@code GroupedOpenApi} 빈을 이 클래스에 추가해 Swagger UI 그룹으로 나눈다.
 */
@Configuration
public class OpenApiConfig {

  private static final String BEARER_AUTH = "bearerAuth";

  /** 일정 아래 댓글 경로. 일정 그룹에서 빼고 댓글 그룹에 넣는다 */
  private static final String COMMENTS_UNDER_EVENT = "/events/*/comments";

  /**
   * OpenAPI 기본 정보 및 JWT Bearer 인증 스키마 설정
   *
   * @return OpenAPI 인스턴스
   */
  @Bean
  public OpenAPI openApi() {
    return new OpenAPI()
        .info(new Info()
            .title("Duri API")
            .version("v1.0.0")
            .description("커플 캘린더 Duri 백엔드 API"))
        .components(new Components()
            .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
  }

  /**
   * 인증 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi authApi() {
    return GroupedOpenApi.builder()
        .group("인증 API")
        .pathsToMatch("/auth/**")
        .build();
  }

  /**
   * 사용자 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi userApi() {
    return GroupedOpenApi.builder()
        .group("사용자 API")
        .pathsToMatch("/users/**")
        .build();
  }

  /**
   * 커플 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi coupleApi() {
    return GroupedOpenApi.builder()
        .group("커플 API")
        .pathsToMatch("/couples/**")
        .build();
  }

  /**
   * 일정 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi eventApi() {
    return GroupedOpenApi.builder()
        .group("일정 API")
        .pathsToMatch("/events/**")
        .pathsToExclude(COMMENTS_UNDER_EVENT)
        .build();
  }

  /**
   * 기념일 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi anniversaryApi() {
    return GroupedOpenApi.builder()
        .group("기념일 API")
        .pathsToMatch("/anniversaries/**", "/lunar/**")
        .build();
  }

  /**
   * 공휴일 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi holidayApi() {
    return GroupedOpenApi.builder()
        .group("공휴일 API")
        .pathsToMatch("/holidays/**")
        .build();
  }

  /**
   * 위시리스트 API 그룹
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi wishApi() {
    return GroupedOpenApi.builder()
        .group("위시리스트 API")
        .pathsToMatch("/wishes/**")
        .build();
  }

  /**
   * 댓글 API 그룹 (일정 아래 목록·작성과 댓글 수정·삭제)
   *
   * @return GroupedOpenApi
   */
  @Bean
  public GroupedOpenApi commentApi() {
    return GroupedOpenApi.builder()
        .group("댓글 API")
        .pathsToMatch(COMMENTS_UNDER_EVENT, "/comments/**")
        .build();
  }
}
