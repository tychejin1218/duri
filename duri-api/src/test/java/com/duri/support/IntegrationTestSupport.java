package com.duri.support;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * DB 통합 테스트 공통 설정
 *
 * <p>MySQL, Redis 컨테이너를 JVM 당 한 번 띄워 모든 통합 테스트가 같이 쓴다 (싱글턴 컨테이너).
 * {@code MainDataSourceConfig} 는 {@code main.datasource.*} 를 읽으므로 접속 정보를 그 키로 넣는다.
 * Writer/Reader 모두 같은 컨테이너를 가리킨다. Docker 가 실행 중이어야 한다.
 */
@SpringBootTest
@ActiveProfiles("local")
@Import(TestUsers.class)
public abstract class IntegrationTestSupport {

  static final MySQLContainer MYSQL = new MySQLContainer(DockerImageName.parse("mysql:8.0"))
      .withDatabaseName("duri")
      .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_unicode_ci");

  static final GenericContainer<?> REDIS =
      new GenericContainer<>(DockerImageName.parse("redis:7.0")).withExposedPorts(6379);

  static {
    MYSQL.start();
    REDIS.start();
  }

  @Autowired
  private WebApplicationContext webApplicationContext;

  /**
   * 예외에 담긴 오류 코드
   *
   * @param throwable {@link ApiException}
   * @return 오류 코드
   */
  protected static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  /**
   * 보안 필터를 붙인 MockMvc
   *
   * @return MockMvc
   */
  protected MockMvc newMockMvc() {
    return MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity())
        .build();
  }

  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    String jdbcUrl = MYSQL.getJdbcUrl() + "?serverTimezone=UTC&characterEncoding=UTF-8";
    registry.add("main.datasource.writer-jdbc-url", () -> jdbcUrl);
    registry.add("main.datasource.reader-jdbc-url", () -> jdbcUrl);
    registry.add("main.datasource.username", MYSQL::getUsername);
    registry.add("main.datasource.password", MYSQL::getPassword);
    registry.add("spring.data.redis.host", REDIS::getHost);
    registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
  }
}
