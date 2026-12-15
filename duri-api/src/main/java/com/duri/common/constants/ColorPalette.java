package com.duri.common.constants;

import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 일정 색 팔레트. 사용자는 이 목록에서만 고른다 (docs/spec.md "색·시간대")
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ColorPalette {

  /** 파랑, 주황, 초록, 보라, 분홍, 청록 (#RRGGBB 대문자) */
  public static final List<String> COLORS = List.of(
      "#2F5BD3", "#D9661F", "#1F8A5B", "#7A4FD3", "#D23F7A", "#0E8A9A");

  /**
   * 팔레트에 있는 색인지
   *
   * @param color #RRGGBB (대소문자 무관)
   * @return 팔레트에 있으면 true
   */
  public static boolean contains(String color) {
    return COLORS.contains(color.toUpperCase(Locale.ROOT));
  }
}
