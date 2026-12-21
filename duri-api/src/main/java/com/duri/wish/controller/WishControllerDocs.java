package com.duri.wish.controller;

import com.duri.common.response.BaseResponse;
import com.duri.event.dto.EventDto;
import com.duri.wish.dto.WishDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * 위시리스트 API 문서
 */
@Tag(name = "위시리스트", description = "가고 싶은 곳을 모아두고 일정으로 전환")
public interface WishControllerDocs {

  /**
   * 위시 목록
   *
   * @param userId 로그인 사용자 번호
   * @return 항목 목록
   */
  @Operation(summary = "위시 목록",
      description = "가고 싶은 곳(최근에 추가한 순) 다음에 다녀온 곳(최근에 다녀온 순). "
          + "연결된 일정이 지워졌거나 상대의 바쁨·비공개 일정이면 event 는 null.")
  BaseResponse<List<WishDto.WishResponse>> getWishList(@Parameter(hidden = true) Long userId);

  /**
   * 위시 항목 조회
   *
   * @param userId 로그인 사용자 번호
   * @param id     항목 번호
   * @return 항목
   */
  @Operation(summary = "위시 항목 조회")
  BaseResponse<WishDto.WishResponse> getWish(@Parameter(hidden = true) Long userId,
      @Parameter(description = "항목 번호") Long id);

  /**
   * 위시 항목 추가
   *
   * @param userId  로그인 사용자 번호
   * @param request 제목·장소·링크·메모
   * @return 추가한 항목
   */
  @Operation(summary = "위시 항목 추가", description = "링크는 http:// 또는 https:// 로 시작해야 한다.")
  BaseResponse<WishDto.WishResponse> insertWish(@Parameter(hidden = true) Long userId,
      WishDto.UpsertRequest request);

  /**
   * 위시 항목 수정
   *
   * @param userId  로그인 사용자 번호
   * @param id      항목 번호
   * @param request 제목·장소·링크·메모
   * @return 수정한 항목
   */
  @Operation(summary = "위시 항목 수정", description = "두 사람 모두 수정할 수 있다.")
  BaseResponse<WishDto.WishResponse> updateWish(@Parameter(hidden = true) Long userId,
      @Parameter(description = "항목 번호") Long id, WishDto.UpsertRequest request);

  /**
   * 다녀옴 체크·해제
   *
   * @param userId  로그인 사용자 번호
   * @param id      항목 번호
   * @param request 다녀왔는지
   * @return 바뀐 항목
   */
  @Operation(summary = "다녀옴 체크·해제")
  BaseResponse<WishDto.WishResponse> updateWishDone(@Parameter(hidden = true) Long userId,
      @Parameter(description = "항목 번호") Long id, WishDto.DoneRequest request);

  /**
   * 위시 항목 삭제
   *
   * @param userId 로그인 사용자 번호
   * @param id     항목 번호
   * @return 성공
   */
  @Operation(summary = "위시 항목 삭제", description = "연결된 일정은 지우지 않는다.")
  BaseResponse<Void> deleteWish(@Parameter(hidden = true) Long userId,
      @Parameter(description = "항목 번호") Long id);

  /**
   * 일정을 만들고 항목에 연결
   *
   * @param userId  로그인 사용자 번호
   * @param id      항목 번호
   * @param request 일정 내용·시간·반복
   * @return 만든 일정
   */
  @Operation(summary = "위시 항목으로 일정 만들기",
      description = "요청·응답은 일정 생성과 같다. 일정을 만들고 항목에 연결한다. 이미 연결된 일정이 있으면 새 일정으로 바뀐다.")
  BaseResponse<EventDto.EventResponse> insertWishEvent(@Parameter(hidden = true) Long userId,
      @Parameter(description = "항목 번호") Long id, EventDto.CreateRequest request);
}
