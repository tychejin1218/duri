package com.duri.domain.entity;

/**
 * 커플 상태
 */
public enum CoupleStatus {
  /** 연결됨. 한 사람은 ACTIVE 커플 1개만 가진다 */
  ACTIVE,
  /** 연결 해제. 30일 안에 같은 두 사람이 다시 연결하면 ACTIVE 로 되살린다 */
  DISCONNECTED
}
