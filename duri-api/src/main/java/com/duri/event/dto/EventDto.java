package com.duri.event.dto;

import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.RepeatFrequency;
import com.duri.domain.entity.RepeatRule;
import com.duri.event.service.EventRecurrence;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 일정 DTO
 */
public class EventDto {

  /**
   * 반복 규칙
   *
   * @param frequency 빈도
   * @param until     종료 날짜 (이 날 시작하는 회차까지 포함, 없으면 끝없이)
   */
  @Schema(description = "반복 규칙")
  public record Repeat(
      @Schema(description = "빈도", example = "WEEKLY") @NotNull RepeatFrequency frequency,
      @Schema(description = "종료 날짜 (포함, 없으면 끝없이)", example = "2027-03-01") LocalDate until) {

    /**
     * 도메인 규칙으로
     *
     * @return 규칙
     */
    public RepeatRule toRule() {
      return new RepeatRule(frequency, until);
    }

    /**
     * 도메인 규칙을 응답으로
     *
     * @param rule 규칙 (null 가능)
     * @return 응답 (반복 아니면 null)
     */
    public static Repeat from(RepeatRule rule) {
      return rule == null ? null : new Repeat(rule.frequency(), rule.until());
    }
  }

  /**
   * 일정 생성 요청
   *
   * <p>시간 일정은 {@code startAt}·{@code endAt}, 종일 일정은 {@code startDate}·{@code endDate}(끝 포함)를 보낸다.
   *
   * @param visibility  공개 범위
   * @param title       제목
   * @param description 메모
   * @param location    장소
   * @param allDay      종일 여부
   * @param startAt     시작 (시간 일정)
   * @param endAt       끝 (시간 일정)
   * @param startDate   시작일 (종일 일정)
   * @param endDate     끝 날짜, 포함 (종일 일정)
   * @param timezone    작성 타임존
   * @param repeat      반복 규칙 (없으면 반복 안 함)
   */
  @Schema(description = "일정 생성 요청")
  public record CreateRequest(
      @Schema(description = "공개 범위", example = "SHARED") @NotNull EventVisibility visibility,
      @Schema(description = "제목", example = "저녁 데이트") @NotBlank @Size(max = 100) String title,
      @Schema(description = "메모") @Size(max = 2000) String description,
      @Schema(description = "장소", example = "성수동") @Size(max = 100) String location,
      @Schema(description = "종일 여부") boolean allDay,
      @Schema(description = "시작 (시간 일정, UTC)") Instant startAt,
      @Schema(description = "끝 (시간 일정, UTC)") Instant endAt,
      @Schema(description = "시작일 (종일 일정)", example = "2026-12-24") LocalDate startDate,
      @Schema(description = "끝 날짜, 포함 (종일 일정)", example = "2026-12-25") LocalDate endDate,
      @Schema(description = "작성 타임존", example = "Asia/Seoul") @NotBlank @Size(max = 50)
      String timezone,
      @Schema(description = "반복 규칙 (없으면 반복 안 함)") @Valid Repeat repeat) {
  }

  /**
   * 일정 수정 요청 (전체 값을 보낸다)
   *
   * @param version     읽어 온 버전 (다르면 409)
   * @param visibility  공개 범위 (작성자만 바꿀 수 있다)
   * @param title       제목
   * @param description 메모
   * @param location    장소
   * @param allDay      종일 여부
   * @param startAt     시작 (시간 일정)
   * @param endAt       끝 (시간 일정)
   * @param startDate   시작일 (종일 일정)
   * @param endDate     끝 날짜, 포함 (종일 일정)
   * @param timezone    작성 타임존
   * @param repeat      반복 규칙 (없으면 반복 안 함)
   */
  @Schema(description = "일정 수정 요청")
  public record UpdateRequest(
      @Schema(description = "읽어 온 버전") @NotNull Long version,
      @Schema(description = "공개 범위") @NotNull EventVisibility visibility,
      @Schema(description = "제목") @NotBlank @Size(max = 100) String title,
      @Schema(description = "메모") @Size(max = 2000) String description,
      @Schema(description = "장소") @Size(max = 100) String location,
      @Schema(description = "종일 여부") boolean allDay,
      @Schema(description = "시작 (시간 일정, UTC)") Instant startAt,
      @Schema(description = "끝 (시간 일정, UTC)") Instant endAt,
      @Schema(description = "시작일 (종일 일정)") LocalDate startDate,
      @Schema(description = "끝 날짜, 포함 (종일 일정)") LocalDate endDate,
      @Schema(description = "작성 타임존") @NotBlank @Size(max = 50) String timezone,
      @Schema(description = "반복 규칙 (없으면 반복 안 함)") @Valid Repeat repeat) {

    /**
     * 생성 요청과 같은 모양으로
     *
     * @return 내용·시간 요청
     */
    public CreateRequest toCreateRequest() {
      return new CreateRequest(visibility, title, description, location, allDay, startAt, endAt,
          startDate, endDate, timezone, repeat);
    }
  }

  /**
   * 일정 응답
   *
   * @param id          일정 번호
   * @param ownerId     만든 사람
   * @param visibility  공개 범위
   * @param title       제목 (상대의 BUSY 일정이면 null)
   * @param description 메모 (상대의 BUSY 일정이면 null)
   * @param location    장소 (상대의 BUSY 일정이면 null)
   * @param allDay      종일 여부
   * @param startAt     시작 (UTC)
   * @param endAt       끝 (UTC, 종일은 끝 다음날 0시)
   * @param startDate   종일 시작일
   * @param endDate     종일 끝 날짜 (포함)
   * @param timezone    작성 타임존
   * @param version     버전 (수정할 때 돌려보낸다)
   * @param mine        내가 만든 일정인지
   * @param editable    내가 고치거나 지울 수 있는지
   * @param busy        제목 등이 가려진 바쁨 일정인지
   * @param occurrence  반복 일정 회차의 원래 시작 (반복 아니면 null)
   * @param repeat      반복 규칙 (반복 아니면 null)
   * @param exception   "이 일정만" 바뀐 회차인지
   */
  @Schema(description = "일정 응답")
  public record EventResponse(
      @Schema(description = "일정 번호") Long id,
      @Schema(description = "만든 사람") Long ownerId,
      @Schema(description = "공개 범위") EventVisibility visibility,
      @Schema(description = "제목 (상대의 BUSY 일정이면 null)") String title,
      @Schema(description = "메모 (상대의 BUSY 일정이면 null)") String description,
      @Schema(description = "장소 (상대의 BUSY 일정이면 null)") String location,
      @Schema(description = "종일 여부") boolean allDay,
      @Schema(description = "시작 (UTC)") Instant startAt,
      @Schema(description = "끝 (UTC, 종일은 끝 다음날 0시)") Instant endAt,
      @Schema(description = "종일 시작일") LocalDate startDate,
      @Schema(description = "종일 끝 날짜 (포함)") LocalDate endDate,
      @Schema(description = "작성 타임존") String timezone,
      @Schema(description = "버전") Long version,
      @Schema(description = "내가 만든 일정인지") boolean mine,
      @Schema(description = "내가 고치거나 지울 수 있는지") boolean editable,
      @Schema(description = "제목 등이 가려진 바쁨 일정인지") boolean busy,
      @Schema(description = "반복 일정 회차의 원래 시작 (반복 아니면 null)") Instant occurrence,
      @Schema(description = "반복 규칙 (반복 아니면 null)") Repeat repeat,
      @Schema(description = "\"이 일정만\" 바뀐 회차인지") boolean exception) {

    /**
     * 보는 사람 기준 응답 (상대의 BUSY 일정은 제목·장소·메모를 가린다)
     *
     * @param event    일정
     * @param viewerId 보는 사용자 번호
     * @return 일정 응답
     */
    public static EventResponse from(Event event, Long viewerId) {
      return of(event, EventRecurrence.Occurrence.single(event), viewerId);
    }

    /**
     * 회차 하나의 응답 (공개 범위·권한은 시리즈 기준)
     *
     * @param event      시리즈 일정
     * @param occurrence 회차
     * @param viewerId   보는 사용자 번호
     * @return 일정 응답
     */
    public static EventResponse of(Event event, EventRecurrence.Occurrence occurrence,
        Long viewerId) {
      boolean busy = event.isBusyFor(viewerId);
      Event.Times times = occurrence.times();
      return new EventResponse(
          event.getId(),
          event.getOwnerId(),
          event.getVisibility(),
          busy ? null : occurrence.title(),
          busy ? null : occurrence.description(),
          busy ? null : occurrence.location(),
          times.allDay(),
          times.startAt(),
          times.endAt(),
          times.startDate(),
          times.endDate(),
          event.getTimezone(),
          event.getVersion(),
          event.isOwnedBy(viewerId),
          event.isEditableBy(viewerId),
          busy,
          occurrence.original(),
          Repeat.from(event.getRepeat()),
          occurrence.exception());
    }
  }
}
