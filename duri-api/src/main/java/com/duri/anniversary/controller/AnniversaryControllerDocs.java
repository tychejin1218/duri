package com.duri.anniversary.controller;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;

/**
 * 기념일 API 문서
 */
@Tag(name = "기념일", description = "자동 기념일(100일 단위·주년), 생일, 직접 추가")
public interface AnniversaryControllerDocs {

  /**
   * 기간 안의 기념일 회차
   *
   * @param userId 로그인 사용자 번호
   * @param from   기간 시작
   * @param to     기간 끝
   * @return 회차 목록
   */
  @Operation(summary = "기간 안의 기념일",
      description = "자동 + 생일 + 직접 추가를 날짜순으로. 날짜 둘 다 포함, 최대 400일. "
          + "음력으로 챙기면 lunarDate 가 있다.")
  BaseResponse<List<AnniversaryDto.OccurrenceResponse>> getAnniversaryList(
      @Parameter(hidden = true) Long userId,
      @Parameter(description = "기간 시작 (포함)", example = "2026-12-01") LocalDate from,
      @Parameter(description = "기간 끝 (포함)", example = "2027-11-30") LocalDate to);

  /**
   * 직접 추가한 기념일 조회
   *
   * @param userId 로그인 사용자 번호
   * @param id     기념일 번호
   * @return 기념일
   */
  @Operation(summary = "직접 추가한 기념일 조회")
  BaseResponse<AnniversaryDto.AnniversaryResponse> getAnniversary(
      @Parameter(hidden = true) Long userId, @Parameter(description = "기념일 번호") Long id);

  /**
   * 기념일 추가
   *
   * @param userId  로그인 사용자 번호
   * @param request 제목·날짜·음력 여부·반복
   * @return 추가한 기념일
   */
  @Operation(summary = "기념일 추가",
      description = "음력이면 lunar=true 와 처음 날의 양력 날짜를 보낸다. 다음 해부터 같은 음력 월·일(윤달은 평달)에 돌아온다.")
  BaseResponse<AnniversaryDto.AnniversaryResponse> insertAnniversary(
      @Parameter(hidden = true) Long userId, AnniversaryDto.UpsertRequest request);

  /**
   * 기념일 수정
   *
   * @param userId  로그인 사용자 번호
   * @param id      기념일 번호
   * @param request 제목·날짜·음력 여부·반복
   * @return 수정한 기념일
   */
  @Operation(summary = "기념일 수정", description = "두 사람 모두 수정할 수 있다.")
  BaseResponse<AnniversaryDto.AnniversaryResponse> updateAnniversary(
      @Parameter(hidden = true) Long userId, @Parameter(description = "기념일 번호") Long id,
      AnniversaryDto.UpsertRequest request);

  /**
   * 기념일 삭제
   *
   * @param userId 로그인 사용자 번호
   * @param id     기념일 번호
   * @return 성공
   */
  @Operation(summary = "기념일 삭제")
  BaseResponse<Void> deleteAnniversary(@Parameter(hidden = true) Long userId,
      @Parameter(description = "기념일 번호") Long id);
}
