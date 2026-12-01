package com.duri.domain.entity;

/**
 * 로그인 제공자
 *
 * <p>{@code DEV} 는 local 프로파일의 개발 로그인으로만 만들어진다.
 */
public enum AuthProvider {
  KAKAO,
  GOOGLE,
  APPLE,
  DEV
}
