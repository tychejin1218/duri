package com.duri.domain.entity;

/**
 * 기념일 종류. 같은 날이면 이 순서로 보여준다
 */
public enum AnniversaryType {
  /** 사귄 날 기준 100일 단위·주년 (계산) */
  AUTO,
  /** 두 사람의 생일 (계산) */
  BIRTHDAY,
  /** 직접 추가 (저장) */
  CUSTOM
}
