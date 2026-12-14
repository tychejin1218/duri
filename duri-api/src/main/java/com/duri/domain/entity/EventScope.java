package com.duri.domain.entity;

/**
 * 반복 일정 수정·삭제 범위
 */
public enum EventScope {
  /** 이 일정만 */
  THIS,
  /** 이 일정과 이후 일정 모두 */
  FOLLOWING,
  /** 전체 일정 */
  ALL
}
