package com.duri.domain.repository;

import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 사용자 JPA Repository
 */
public interface UserRepository extends JpaRepository<User, Long> {

  /**
   * 제공자와 제공자 쪽 식별자로 사용자 조회
   *
   * @param provider   제공자
   * @param providerId 제공자 쪽 식별자
   * @return 사용자
   */
  Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);
}
