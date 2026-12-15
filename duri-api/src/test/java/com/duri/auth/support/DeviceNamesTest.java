package com.duri.auth.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class DeviceNamesTest {

  @ParameterizedTest(name = "{1}")
  @CsvSource(delimiter = '|', value = {
      "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "Chrome/131.0.0.0 Safari/537.36|Chrome · macOS|false",
      "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 "
          + "(KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1|Safari · iOS|true",
      "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 "
          + "(KHTML, like Gecko) CriOS/131.0.6778.73 Mobile/15E148 Safari/604.1|Chrome · iOS|true",
      "Mozilla/5.0 (Linux; Android 14; SM-S921N) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "SamsungBrowser/26.0 Chrome/122.0.0.0 Mobile Safari/537.36|Samsung Internet · Android|true",
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
          + "Chrome/131.0.0.0 Safari/537.36 Edg/131.0.0.0|Edge · Windows|false",
      "Mozilla/5.0 (X11; Linux x86_64; rv:133.0) Gecko/20100101 "
          + "Firefox/133.0|Firefox · Linux|false",
      "curl/8.7.1|알 수 없는 기기|false"})
  void of(String userAgent, String name, boolean mobile) {
    assertThat(DeviceNames.of(userAgent)).isEqualTo(name);
    assertThat(DeviceNames.isMobile(userAgent)).isEqualTo(mobile);
  }

  @ParameterizedTest
  @NullAndEmptySource
  void of_blank(String userAgent) {
    assertThat(DeviceNames.of(userAgent)).isEqualTo(DeviceNames.UNKNOWN);
    assertThat(DeviceNames.isMobile(userAgent)).isFalse();
  }
}
