package com.duri.event.controller;

import com.duri.common.response.BaseResponse;
import com.duri.domain.entity.EventScope;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 일정 컨트롤러
 */
@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController implements EventControllerDocs {

  private final EventService eventService;

  @Override
  @GetMapping
  public BaseResponse<List<EventDto.EventResponse>> getEventList(
      @AuthenticationPrincipal Long userId, @RequestParam Instant from,
      @RequestParam Instant to) {
    return BaseResponse.ok(eventService.getEventList(userId, from, to));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<EventDto.EventResponse> getEvent(@AuthenticationPrincipal Long userId,
      @PathVariable Long id, @RequestParam(required = false) Instant occurrence) {
    return BaseResponse.ok(eventService.getEvent(userId, id, occurrence));
  }

  @Override
  @PostMapping
  public BaseResponse<EventDto.EventResponse> insertEvent(@AuthenticationPrincipal Long userId,
      @RequestBody @Valid EventDto.CreateRequest request) {
    return BaseResponse.ok(eventService.insertEvent(userId, request));
  }

  @Override
  @PatchMapping("/{id}")
  public BaseResponse<EventDto.EventResponse> updateEvent(@AuthenticationPrincipal Long userId,
      @PathVariable Long id, @RequestParam(required = false) EventScope scope,
      @RequestParam(required = false) Instant occurrence,
      @RequestBody @Valid EventDto.UpdateRequest request) {
    return BaseResponse.ok(eventService.updateEvent(userId, id, scope, occurrence, request));
  }

  @Override
  @DeleteMapping("/{id}")
  public BaseResponse<Void> deleteEvent(@AuthenticationPrincipal Long userId,
      @PathVariable Long id, @RequestParam(required = false) EventScope scope,
      @RequestParam(required = false) Instant occurrence) {
    eventService.deleteEvent(userId, id, scope, occurrence);
    return BaseResponse.ok();
  }
}
