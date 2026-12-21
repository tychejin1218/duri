package com.duri.domain.repository;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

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

  /**
   * 사용자 행을 번호 순서로 잠근다 ({@code SELECT ... FOR UPDATE})
   *
   * <p>두 사람을 커플로 묶을 때 같은 사용자에 대한 동시 연결을 막는다. 항상 번호 순서로 잠가 교착을 피한다.
   *
   * @param ids 사용자 번호들
   * @return 잠근 사용자들 (번호 순)
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  List<User> findAllByIdInOrderByIdAsc(Collection<Long> ids);

  /**
   * 번호로 사용자 조회
   *
   * @param userId 사용자 번호
   * @return 사용자
   * @throws ApiException 없으면 {@link ApiStatus#USER_NOT_FOUND}
   */
  default User getUser(Long userId) {
    return findById(userId).orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }
}
