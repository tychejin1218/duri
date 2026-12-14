package com.duri.anniversary.controller;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.anniversary.service.AnniversaryService;
import com.duri.common.response.BaseResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
 * 기념일 컨트롤러
 */
@RestController
@RequestMapping("/anniversaries")
@RequiredArgsConstructor
public class AnniversaryController implements AnniversaryControllerDocs {

  private final AnniversaryService anniversaryService;

  @Override
  @GetMapping
  public BaseResponse<List<AnniversaryDto.OccurrenceResponse>> getAnniversaryList(
      @AuthenticationPrincipal Long userId, @RequestParam LocalDate from,
      @RequestParam LocalDate to) {
    return BaseResponse.ok(anniversaryService.getAnniversaryList(userId, from, to));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<AnniversaryDto.AnniversaryResponse> getAnniversary(
      @AuthenticationPrincipal Long userId, @PathVariable Long id) {
    return BaseResponse.ok(anniversaryService.getAnniversary(userId, id));
  }

  @Override
  @PostMapping
  public BaseResponse<AnniversaryDto.AnniversaryResponse> insertAnniversary(
      @AuthenticationPrincipal Long userId,
      @RequestBody @Valid AnniversaryDto.UpsertRequest request) {
    return BaseResponse.ok(anniversaryService.insertAnniversary(userId, request));
  }

  @Override
  @PatchMapping("/{id}")
  public BaseResponse<AnniversaryDto.AnniversaryResponse> updateAnniversary(
      @AuthenticationPrincipal Long userId, @PathVariable Long id,
      @RequestBody @Valid AnniversaryDto.UpsertRequest request) {
    return BaseResponse.ok(anniversaryService.updateAnniversary(userId, id, request));
  }

  @Override
  @DeleteMapping("/{id}")
  public BaseResponse<Void> deleteAnniversary(@AuthenticationPrincipal Long userId,
      @PathVariable Long id) {
    anniversaryService.deleteAnniversary(userId, id);
    return BaseResponse.ok();
  }
}
