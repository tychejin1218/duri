package com.duri.wish.dto;

import com.duri.domain.entity.Event;
import com.duri.domain.entity.WishItem;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 위시리스트 DTO
 */
public class WishDto {

  /**
   * 위시 항목 생성·수정 요청
   *
   * @param title 제목
   * @param place 장소
   * @param url   링크 (http, https)
   * @param memo  메모
   */
  @Schema(description = "위시 항목 생성·수정 요청")
  public record UpsertRequest(
      @Schema(description = "제목", example = "제주 오름 걷기") @NotBlank @Size(max = 100) String title,
      @Schema(description = "장소", example = "제주 구좌읍") @Size(max = 100) String place,
      @Schema(description = "링크 (http, https)", example = "https://example.com/place")
      @Size(max = 500) @Pattern(regexp = "^\\s*(https?://\\S+)?\\s*$",
          message = "링크는 http:// 또는 https:// 로 시작해야 합니다.") String url,
      @Schema(description = "메모") @Size(max = 500) String memo) {

    /**
     * 요청을 엔티티 내용으로. 앞뒤 공백을 지우고 빈 값은 null 로 바꾼다
     *
     * @return 항목 내용
     */
    public WishItem.Content toContent() {
      return new WishItem.Content(title.strip(), blankToNull(place), blankToNull(url),
          blankToNull(memo));
    }

    private static String blankToNull(String value) {
      return value == null || value.isBlank() ? null : value.strip();
    }
  }

  /**
   * 다녀옴 체크·해제 요청
   *
   * @param done 다녀왔는지
   */
  @Schema(description = "다녀옴 체크·해제 요청")
  public record DoneRequest(@Schema(description = "다녀왔는지") @NotNull Boolean done) {
  }

  /**
   * 항목에 연결된 일정
   *
   * @param id        일정 번호
   * @param allDay    종일 여부
   * @param startAt   시작 (UTC, 반복이면 첫 회차)
   * @param startDate 종일 시작일
   */
  @Schema(description = "항목에 연결된 일정")
  public record LinkedEventResponse(
      @Schema(description = "일정 번호") Long id,
      @Schema(description = "종일 여부") boolean allDay,
      @Schema(description = "시작 (UTC, 반복이면 첫 회차)") Instant startAt,
      @Schema(description = "종일 시작일") LocalDate startDate) {

    /**
     * 엔티티를 응답으로
     *
     * @param event 일정 (없으면 null)
     * @return 응답 (일정이 없으면 null)
     */
    public static LinkedEventResponse from(Event event) {
      return event == null ? null
          : new LinkedEventResponse(event.getId(), event.isAllDay(), event.getStartAt(),
              event.getStartDate());
    }
  }

  /**
   * 위시 항목
   *
   * @param id        항목 번호
   * @param title     제목
   * @param place     장소
   * @param url       링크
   * @param memo      메모
   * @param done      다녀왔는지
   * @param doneAt    다녀온 시각
   * @param createdBy 만든 사람
   * @param event     연결된 일정 (없거나 볼 수 없으면 null)
   */
  @Schema(description = "위시 항목")
  public record WishResponse(
      @Schema(description = "항목 번호") Long id,
      @Schema(description = "제목") String title,
      @Schema(description = "장소") String place,
      @Schema(description = "링크") String url,
      @Schema(description = "메모") String memo,
      @Schema(description = "다녀왔는지") boolean done,
      @Schema(description = "다녀온 시각 (UTC)") Instant doneAt,
      @Schema(description = "만든 사람") Long createdBy,
      @Schema(description = "연결된 일정. 없거나, 지워졌거나, 상대의 바쁨·비공개 일정이면 null")
      LinkedEventResponse event) {

    /**
     * 엔티티를 응답으로
     *
     * @param item  항목
     * @param event 요청자가 볼 수 있는 연결 일정 (없으면 null)
     * @return 응답
     */
    public static WishResponse of(WishItem item, Event event) {
      return new WishResponse(item.getId(), item.getTitle(), item.getPlace(), item.getUrl(),
          item.getMemo(), item.isDone(), item.getDoneAt(), item.getCreatedBy(),
          LinkedEventResponse.from(event));
    }
  }
}
