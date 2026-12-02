package com.duri.couple.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * 커플 초대 코드 생성기
 *
 * <p>영문 대문자와 숫자 6자리. 읽고 옮겨 적을 때 헷갈리는 0 O 1 I L 은 뺀 31자 중에서 고른다 (약 8.9억 가지).
 */
@Component
public class InviteCodeGenerator {

  /** 코드에 쓰는 문자 (0 O 1 I L 제외) */
  public static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

  /** 코드 길이 */
  public static final int LENGTH = 6;

  private final SecureRandom random = new SecureRandom();

  /**
   * 새 코드 생성
   *
   * @return 6자리 코드
   */
  public String generate() {
    StringBuilder code = new StringBuilder(LENGTH);
    for (int i = 0; i < LENGTH; i++) {
      code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return code.toString();
  }
}
