package com.duri.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.duri.user.dto.UserDto;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("사용자 서비스 - 일정 색")
class UserServiceTest extends IntegrationTestSupport {

  private static final String BLUE = "#2F5BD3";
  private static final String GREEN = "#1F8A5B";

  @Autowired
  private UserService userService;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private TestUsers testUsers;

  private static UserDto.UpdateRequest color(String color) {
    return new UserDto.UpdateRequest(null, null, null, color, null);
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private void connect(User inviter, User accepter) {
    String code = coupleService.issueInvite(inviter.getId()).code();
    coupleService.acceptInvite(accepter.getId(), code);
  }

  @Test
  @DisplayName("팔레트 밖의 색은 USER_COLOR_INVALID")
  void color_outsidePalette() {
    User user = testUsers.create("민수");

    assertThatThrownBy(() -> userService.updateMe(user.getId(), color("#123456")))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.USER_COLOR_INVALID));
  }

  @Test
  @DisplayName("커플이 없으면 팔레트 안의 아무 색이나 고른다 (소문자도 대문자로 저장)")
  void color_noCouple() {
    User user = testUsers.create("민수");

    assertThat(userService.updateMe(user.getId(), color("#1f8a5b")).color()).isEqualTo(GREEN);
  }

  @Test
  @DisplayName("상대가 쓰는 색은 USER_COLOR_TAKEN, 다른 색은 된다")
  void color_takenByPartner() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    connect(minsu, jieun);
    userService.updateMe(jieun.getId(), color(GREEN));

    assertThatThrownBy(() -> userService.updateMe(minsu.getId(), color("#1f8a5b")))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.USER_COLOR_TAKEN));
    assertThat(userService.updateMe(minsu.getId(), color(BLUE)).color()).isEqualTo(BLUE);
  }

  @Test
  @DisplayName("연결을 끊으면 상대가 쓰던 색도 고를 수 있다")
  void color_afterDisconnect() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    connect(minsu, jieun);
    userService.updateMe(jieun.getId(), color(GREEN));
    coupleService.disconnect(minsu.getId());

    assertThat(userService.updateMe(minsu.getId(), color(GREEN)).color()).isEqualTo(GREEN);
  }

  @Test
  @DisplayName("색 없이 다른 값만 바꾸면 색 검사는 하지 않는다")
  void noColor_skipsCheck() {
    User minsu = testUsers.create("민수");
    User jieun = testUsers.create("지은");
    connect(minsu, jieun);

    UserDto.UserResponse updated = userService.updateMe(minsu.getId(),
        new UserDto.UpdateRequest("민수2", null, null, null, "Asia/Tokyo"));

    assertThat(updated.nickname()).isEqualTo("민수2");
    assertThat(updated.timezone()).isEqualTo("Asia/Tokyo");
    assertThat(updated.color()).isNull();
  }

  @Test
  @DisplayName("생일 음력 여부 - 보낸 때만 바뀌고, 음력 지원 범위 밖이면 오류")
  void birthdayLunar() {
    Long userId = testUsers.create("민수").getId();
    LocalDate birthday = LocalDate.of(1995, 9, 9);

    assertThat(userService.updateMe(userId,
        new UserDto.UpdateRequest(null, birthday, true, null, null)).birthdayLunar()).isTrue();
    UserDto.UserResponse renamed = userService.updateMe(userId,
        new UserDto.UpdateRequest("민수2", null, null, null, null));
    assertThat(renamed.birthdayLunar()).isTrue();
    assertThat(renamed.birthday()).isEqualTo(birthday);

    UserDto.UpdateRequest tooOld =
        new UserDto.UpdateRequest(null, LocalDate.of(1899, 5, 1), null, null, null);
    assertThatThrownBy(() -> userService.updateMe(userId, tooOld))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.VALIDATION_INVALID_REQUEST));
  }
}
