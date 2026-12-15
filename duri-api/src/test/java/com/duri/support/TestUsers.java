package com.duri.support;

import com.duri.auth.support.AuthSessionStore;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import com.duri.domain.repository.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

/**
 * 테스트용 사용자 생성 도우미
 *
 * <p>통합 테스트는 컨테이너 DB 를 같이 쓰므로, 테스트마다 새 사용자를 만들어 다른 테스트의 커플·초대와 섞이지 않게 한다.
 */
@TestComponent
public class TestUsers {

  private final UserRepository userRepository;
  private final JwtTokenProvider jwtTokenProvider;
  private final AuthSessionStore authSessionStore;

  /**
   * 생성자
   *
   * @param userRepository   사용자 저장소
   * @param jwtTokenProvider JWT 제공자
   * @param authSessionStore 로그인 세션 저장소
   */
  public TestUsers(UserRepository userRepository, JwtTokenProvider jwtTokenProvider,
      AuthSessionStore authSessionStore) {
    this.userRepository = userRepository;
    this.jwtTokenProvider = jwtTokenProvider;
    this.authSessionStore = authSessionStore;
  }

  /**
   * 새 사용자 저장
   *
   * @param nickname 닉네임
   * @return 저장된 사용자
   */
  public User create(String nickname) {
    return userRepository.save(User.create(
        AuthProvider.KAKAO, UUID.randomUUID().toString(), null, nickname, null));
  }

  /**
   * Authorization 헤더 값
   *
   * @param user 사용자
   * @return Bearer 토큰
   */
  public String bearer(User user) {
    // 요청마다 세션이 남아 있는지 확인하므로, 로그인할 때처럼 세션을 만든 뒤 토큰을 준다
    String sessionId = AuthSessionStore.newSessionId();
    authSessionStore.save(user.getId(), sessionId, "test",
        jwtTokenProvider.createRefreshToken(user.getId(), sessionId, Instant.now()));
    return "Bearer " + jwtTokenProvider.createAccessToken(user.getId(), sessionId);
  }
}
