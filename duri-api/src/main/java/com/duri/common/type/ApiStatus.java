package com.duri.common.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * API 응답 상태 코드 및 메시지 정의
 *
 * <p>응답 본문의 {@code statusCode} 에는 enum 이름이 그대로 들어간다 ({@link #getCode()}).
 * <b>enum 이름은 FE 와 맺은 API 규약이다.</b> 이름을 바꾸면 FE({@code duri-web/src/shared/constants/apiStatus.ts})도
 * 함께 바꾼다.
 *
 * <p>명명 규칙:
 * <ul>
 *   <li>성공은 {@code OK} 하나뿐이다.
 *   <li>도메인 접두 — {@code AUTH_*}, {@code USER_*}, {@code COUPLE_*}, {@code EVENT_*},
 *       {@code COMMENT_*}, {@code ANNIVERSARY_*}, {@code WISH_*}.
 *   <li>공통 접두 — 도메인과 무관한 사유는 {@code VALIDATION_*}, {@code PERMISSION_*},
 *       {@code RESOURCE_*}, {@code SYSTEM_*}.
 *   <li>접미 — {@code *_NOT_FOUND}, {@code *_INVALID}, {@code *_DUPLICATED}, {@code *_FORBIDDEN},
 *       {@code *_EXPIRED}, {@code *_CONFLICT}, {@code *_FAILED}.
 *   <li>코드 하나는 항상 같은 HTTP 상태로 나간다. 예외를 던지는 곳에서는 HTTP 상태를 지정하지 않는다.
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum ApiStatus {

  // 성공
  OK(HttpStatus.OK, "성공"),

  // 공통 (도메인 무관)
  SYSTEM_CUSTOM_EXCEPTION(HttpStatus.BAD_REQUEST, "오류가 발생했습니다. 확인 후 다시 시도해주세요."),
  VALIDATION_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "유효하지 않은 요청입니다."),
  PERMISSION_FORBIDDEN(HttpStatus.FORBIDDEN, "허용되지 않은 요청입니다."),
  RESOURCE_DUPLICATED(HttpStatus.CONFLICT, "중복된 요청입니다."),
  RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 정보입니다."),
  RESOURCE_CONFLICT(HttpStatus.CONFLICT, "다른 사람이 먼저 수정했습니다. 새로고침 후 다시 시도해주세요."),

  // 인증
  AUTH_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증 정보가 유효하지 않습니다. 다시 로그인해주세요."),
  AUTH_REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "로그인이 만료되었습니다. 다시 로그인해주세요."),
  AUTH_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "로그인된 기기를 찾을 수 없습니다."),

  // 사용자
  USER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 사용자입니다."),
  USER_COLOR_INVALID(HttpStatus.BAD_REQUEST, "고를 수 없는 색입니다."),
  USER_COLOR_TAKEN(HttpStatus.CONFLICT, "상대가 쓰는 색은 고를 수 없습니다."),

  // 커플
  COUPLE_NOT_FOUND(HttpStatus.NOT_FOUND, "연결된 커플이 없습니다."),
  COUPLE_ALREADY_CONNECTED(HttpStatus.CONFLICT, "이미 커플로 연결되어 있습니다."),
  COUPLE_INVITE_NOT_FOUND(HttpStatus.NOT_FOUND, "초대 코드를 찾을 수 없습니다. 코드를 다시 확인해주세요."),
  COUPLE_INVITE_EXPIRED(HttpStatus.BAD_REQUEST, "만료되었거나 이미 사용된 초대 코드입니다."),
  COUPLE_INVITE_SELF(HttpStatus.BAD_REQUEST, "내 초대 코드는 입력할 수 없습니다."),
  COUPLE_INVITE_ATTEMPT_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS,
      "초대 코드 입력 횟수를 초과했습니다. 잠시 후 다시 시도해주세요."),

  // 일정
  EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "일정을 찾을 수 없습니다."),
  EVENT_FORBIDDEN(HttpStatus.FORBIDDEN, "이 일정을 수정할 수 없습니다."),
  EVENT_TIME_INVALID(HttpStatus.BAD_REQUEST, "끝 시각이 시작 시각보다 앞설 수 없습니다."),
  EVENT_RANGE_INVALID(HttpStatus.BAD_REQUEST, "조회 기간이 올바르지 않습니다. 최대 62일까지 조회할 수 있습니다."),
  EVENT_OCCURRENCE_NOT_FOUND(HttpStatus.NOT_FOUND, "반복 일정에 그 회차가 없습니다."),
  EVENT_SCOPE_INVALID(HttpStatus.BAD_REQUEST, "이 일정만 바꿀 때는 반복 규칙과 공개 범위를 바꿀 수 없습니다."),
  EVENT_REPEAT_INVALID(HttpStatus.BAD_REQUEST, "반복 종료 날짜는 시작 날짜보다 앞설 수 없습니다."),

  // 댓글
  COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),
  COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "이 댓글을 보거나 고칠 수 없습니다."),

  // 기념일
  ANNIVERSARY_NOT_FOUND(HttpStatus.NOT_FOUND, "기념일을 찾을 수 없습니다."),
  ANNIVERSARY_RANGE_INVALID(HttpStatus.BAD_REQUEST, "조회 기간이 올바르지 않습니다. 최대 400일까지 조회할 수 있습니다."),

  // 위시리스트
  WISH_NOT_FOUND(HttpStatus.NOT_FOUND, "위시 항목을 찾을 수 없습니다."),

  // 시스템 (ExceptionAdvice 가 프레임워크 예외를 자동 매핑)
  SYSTEM_INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "내부 오류가 발생했습니다."),
  VALIDATION_METHOD_ARGUMENT_INVALID(HttpStatus.BAD_REQUEST, "파라미터가 유효하지 않습니다."),
  VALIDATION_PARAMETER_MISSING(HttpStatus.BAD_REQUEST, "필수 파라미터가 누락되었습니다."),
  VALIDATION_CONSTRAINT_VIOLATED(HttpStatus.BAD_REQUEST, "파라미터 유효성 검사에 실패했습니다."),
  VALIDATION_PARAMETER_TYPE_MISMATCH(HttpStatus.BAD_REQUEST, "파라미터 타입이 올바르지 않습니다."),
  VALIDATION_TIMEZONE_INVALID(HttpStatus.BAD_REQUEST, "지원하지 않는 타임존입니다."),
  VALIDATION_MESSAGE_NOT_READABLE(HttpStatus.BAD_REQUEST, "읽을 수 있는 요청 정보가 없습니다."),
  SYSTEM_NO_HANDLER_FOUND(HttpStatus.NOT_FOUND, "요청한 URL을 찾을 수 없습니다."),
  SYSTEM_METHOD_NOT_SUPPORTED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 메서드입니다."),
  SYSTEM_MEDIA_TYPE_NOT_SUPPORTED(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원되지 않는 미디어 타입입니다.");

  private final HttpStatus httpStatus;
  private final String message;

  /**
   * 응답 코드 반환 (enum 이름)
   *
   * @return enum 이름
   */
  public String getCode() {
    return name();
  }
}
