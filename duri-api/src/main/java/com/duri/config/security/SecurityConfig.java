package com.duri.config.security;

import com.duri.config.web.TraceIdFilter;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Spring Security 설정
 *
 * <p>JWT 기반 무상태 인증을 전제로 한다. JWT 필터와 소셜 로그인(OAuth2)은 인증 기능을 만들 때 이 체인에 붙인다.
 * 경로는 context-path({@code /api}) 뒤의 경로다.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

  private static final List<String> PERMIT_ALL_PATTERN_LIST = List.of(
      "/",
      "/health",
      "/api-docs/**",
      "/swagger-ui/**",
      "/swagger-ui.html",
      "/auth/**",
      "/oauth2/**",
      "/login/oauth2/**",
      "/ws/**",
      "/actuator/**"
  );

  /** 허용 오리진 패턴. 쉼표로 여러 개 지정 (예: http://localhost:5173,http://192.168.*.*:5173) */
  @Value("${cors.allowed-origins}")
  private String corsAllowedOrigins;

  private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
  private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

  /**
   * Security 필터 체인 구성
   *
   * @param http HttpSecurity
   * @return SecurityFilterChain
   * @throws Exception 설정 오류
   */
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(exception -> exception
            .authenticationEntryPoint(jwtAuthenticationEntryPoint)
            .accessDeniedHandler(jwtAccessDeniedHandler))
        .authorizeHttpRequests(auth -> {
          PERMIT_ALL_PATTERN_LIST.forEach(pattern -> auth.requestMatchers(pattern).permitAll());
          auth.anyRequest().authenticated();
        });

    return http.build();
  }

  /**
   * CORS 설정
   *
   * <p>개발 중에는 Vite 프록시를 거쳐 같은 오리진이므로 CORS 가 필요 없다. 배포 환경 오리진과
   * 휴대폰에서 API 를 직접 부를 때의 사설 IP 오리진만 등록한다.
   *
   * @return CorsConfigurationSource
   */
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    List<String> origins = Arrays.stream(corsAllowedOrigins.split(","))
        .map(String::trim)
        .filter(origin -> !origin.isEmpty())
        .toList();
    config.setAllowedOriginPatterns(origins);
    config.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("*"));
    // 브라우저 JS 가 응답의 추적 ID 를 읽을 수 있도록 노출한다
    config.setExposedHeaders(List.of(TraceIdFilter.HEADER));
    config.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }
}
