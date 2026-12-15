package com.duri.auth.support;

import java.util.List;
import org.apache.commons.lang3.StringUtils;

/**
 * User-Agent 에서 사람이 알아볼 기기 이름을 만든다 (예: "Chrome · macOS")
 *
 * <p>로그인된 기기 목록에 보여줄 용도라 정확한 판별보다 짧고 알아보기 쉬운 이름을 목표로 한다.
 * 브라우저 판별 순서가 중요하다: Edge·Samsung Internet 은 UA 에 Chrome 도, Chrome 은 Safari 도 들어 있다.
 */
public final class DeviceNames {

  /** 알 수 없는 기기 이름 */
  public static final String UNKNOWN = "알 수 없는 기기";

  private static final String SEPARATOR = " · ";

  private static final List<Rule> BROWSERS = List.of(
      new Rule("SamsungBrowser", "Samsung Internet"),
      new Rule("Edg", "Edge"),
      new Rule("Firefox/", "Firefox"),
      new Rule("FxiOS", "Firefox"),
      new Rule("CriOS", "Chrome"),
      new Rule("Chrome/", "Chrome"),
      new Rule("Safari/", "Safari"));

  private static final List<Rule> SYSTEMS = List.of(
      new Rule("iPhone", "iOS"),
      new Rule("iPad", "iOS"),
      new Rule("iPod", "iOS"),
      new Rule("Android", "Android"),
      new Rule("Mac OS X", "macOS"),
      new Rule("Macintosh", "macOS"),
      new Rule("Windows", "Windows"),
      new Rule("Linux", "Linux"));

  private DeviceNames() {
  }

  /**
   * 기기 이름
   *
   * @param userAgent User-Agent 헤더 (없을 수 있다)
   * @return "브라우저 · OS", 하나만 알면 그것만, 둘 다 모르면 {@link #UNKNOWN}
   */
  public static String of(String userAgent) {
    String browser = match(BROWSERS, userAgent);
    String system = match(SYSTEMS, userAgent);
    if (browser != null && system != null) {
      return browser + SEPARATOR + system;
    }
    if (browser != null) {
      return browser;
    }
    return system != null ? system : UNKNOWN;
  }

  /**
   * 휴대폰·태블릿인지 (목록 아이콘용)
   *
   * @param userAgent User-Agent 헤더
   * @return iOS·Android 면 true
   */
  public static boolean isMobile(String userAgent) {
    String system = match(SYSTEMS, userAgent);
    return "iOS".equals(system) || "Android".equals(system);
  }

  private static String match(List<Rule> rules, String userAgent) {
    if (StringUtils.isBlank(userAgent)) {
      return null;
    }
    return rules.stream()
        .filter(rule -> userAgent.contains(rule.token()))
        .map(Rule::name)
        .findFirst()
        .orElse(null);
  }

  private record Rule(String token, String name) {
  }
}
