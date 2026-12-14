package com.duri.event.controller;

import com.duri.common.response.BaseResponse;
import com.duri.domain.entity.EventScope;
import com.duri.event.dto.EventDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;

/**
 * 일정 API 문서
 */
@Tag(name = "일정", description = "일정 CRUD, 공개 범위(SHARED/PUBLIC/BUSY/PRIVATE)")
public interface EventControllerDocs {

  /**
   * 기간 내 일정
   *
   * @param userId 로그인 사용자 번호
   * @param from   기간 시작
   * @param to     기간 끝
   * @return 일정 목록
   */
  @Operation(summary = "기간 내 일정", description = "기간과 겹치는 일정. 최대 62일. 상대의 PRIVATE 는 빠지고 BUSY 는 제목·장소·메모가 null.")
  BaseResponse<List<EventDto.EventResponse>> getEventList(
      @Parameter(hidden = true) Long userId,
      @Parameter(description = "기간 시작 (UTC, 포함)", example = "2026-11-29T15:00:00Z") Instant from,
      @Parameter(description = "기간 끝 (UTC, 미포함)", example = "2027-01-10T15:00:00Z") Instant to);

  /**
   * 일정 상세
   *
   * @param userId 로그인 사용자 번호
   * @param id         일정 번호
   * @param occurrence 반복 일정 회차의 원래 시작
   * @return 일정
   */
  @Operation(summary = "일정 상세", description = "상대의 PRIVATE 일정은 404. 반복 일정은 occurrence 회차(없으면 첫 회차).")
  BaseResponse<EventDto.EventResponse> getEvent(@Parameter(hidden = true) Long userId,
      @Parameter(description = "일정 번호") Long id,
      @Parameter(description = "반복 일정 회차의 원래 시작 (UTC)") Instant occurrence);

  /**
   * 일정 생성
   *
   * @param userId  로그인 사용자 번호
   * @param request 내용·시간
   * @return 만든 일정
   */
  @Operation(summary = "일정 생성", description = "시간 일정은 startAt·endAt, 종일 일정은 startDate·endDate(끝 포함).")
  BaseResponse<EventDto.EventResponse> insertEvent(@Parameter(hidden = true) Long userId,
      EventDto.CreateRequest request);

  /**
   * 일정 수정
   *
   * @param userId  로그인 사용자 번호
   * @param id         일정 번호
   * @param scope      반복 일정 수정 범위
   * @param occurrence 편집한 회차의 원래 시작
   * @param request    전체 값과 버전
   * @return 수정된 일정
   */
  @Operation(summary = "일정 수정", description = "버전이 다르면 409. 상대는 SHARED 일정만 고칠 수 있고 공개 범위는 못 바꾼다. "
      + "반복 일정은 scope(THIS/FOLLOWING/ALL, 없으면 ALL)와 occurrence 로 범위를 정한다.")
  BaseResponse<EventDto.EventResponse> updateEvent(@Parameter(hidden = true) Long userId,
      @Parameter(description = "일정 번호") Long id,
      @Parameter(description = "반복 일정 수정 범위") EventScope scope,
      @Parameter(description = "편집한 회차의 원래 시작 (UTC)") Instant occurrence,
      EventDto.UpdateRequest request);

  /**
   * 일정 삭제
   *
   * @param userId 로그인 사용자 번호
   * @param id         일정 번호
   * @param scope      반복 일정 삭제 범위
   * @param occurrence 지울 회차의 원래 시작
   * @return 성공
   */
  @Operation(summary = "일정 삭제", description = "상대는 SHARED 일정만 지울 수 있다. 반복 일정은 scope·occurrence 로 범위를 정한다.")
  BaseResponse<Void> deleteEvent(@Parameter(hidden = true) Long userId,
      @Parameter(description = "일정 번호") Long id,
      @Parameter(description = "반복 일정 삭제 범위") EventScope scope,
      @Parameter(description = "지울 회차의 원래 시작 (UTC)") Instant occurrence);
}
