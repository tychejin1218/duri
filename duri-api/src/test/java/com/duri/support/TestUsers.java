package com.duri.support;

import com.duri.config.jwt.JwtTokenProvider;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import com.duri.domain.repository.UserRepository;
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

  /**
   * 생성자
   *
   * @param userRepository   사용자 저장소
   * @param jwtTokenProvider JWT 제공자
   */
  public TestUsers(UserRepository userRepository, JwtTokenProvider jwtTokenProvider) {
    this.userRepository = userRepository;
    this.jwtTokenProvider = jwtTokenProvider;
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
    return "Bearer " + jwtTokenProvider.createAccessToken(user.getId());
  }
}
