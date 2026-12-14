package com.duri.domain.entity;

/**
 * 일정 공개 범위 (상대에게 어디까지 보이는지)
 */
public enum EventVisibility {
  /** 우리 일정. 둘 다 조회·수정·삭제 */
  SHARED,
  /** 내 일정, 상대는 조회만 */
  PUBLIC,
  /** 내 일정, 상대에게는 시간만 "바쁨" */
  BUSY,
  /** 내 일정, 상대에게 안 보임 */
  PRIVATE
}
