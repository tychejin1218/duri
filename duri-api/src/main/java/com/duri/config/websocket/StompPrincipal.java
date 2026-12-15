package com.duri.config.websocket;

import java.security.Principal;

/**
 * STOMP 세션 사용자. 이름이 사용자 번호라 {@code convertAndSendToUser(userId, ...)} 로 찾는다
 *
 * @param name 사용자 번호 문자열
 */
public record StompPrincipal(String name) implements Principal {

  @Override
  public String getName() {
    return name;
  }
}
