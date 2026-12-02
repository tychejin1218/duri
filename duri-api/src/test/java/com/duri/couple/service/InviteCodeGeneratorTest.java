package com.duri.couple.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("초대 코드 생성기 테스트")
class InviteCodeGeneratorTest {

  private final InviteCodeGenerator generator = new InviteCodeGenerator();

  @Test
  @DisplayName("6자리, 허용 문자만 (0 O 1 I L 없음)")
  void generate_format() {
    for (int i = 0; i < 1000; i++) {
      assertThat(generator.generate()).matches("^[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{6}$");
    }
  }

  @Test
  @DisplayName("1000개를 만들어도 거의 겹치지 않는다")
  void generate_random() {
    Set<String> codes = new HashSet<>();
    for (int i = 0; i < 1000; i++) {
      codes.add(generator.generate());
    }
    assertThat(codes).hasSizeGreaterThan(995);
  }
}
