package com.duri.wish.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.duri.wish.dto.WishDto;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("위시리스트 서비스 테스트")
class WishServiceTest extends IntegrationTestSupport {

  private static final Instant START = Instant.parse("2027-03-06T03:00:00Z");

  @Autowired
  private WishService wishService;

  @Autowired
  private EventService eventService;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private TestUsers testUsers;

  private User minsu;
  private User jieun;

  @BeforeEach
  void connectCouple() {
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
  }

  private static ApiStatus statusOf(Throwable throwable) {
    return ((ApiException) throwable).getApiStatus();
  }

  private static WishDto.UpsertRequest request(String title) {
    return new WishDto.UpsertRequest(title, null, null, null);
  }

  private static EventDto.CreateRequest eventRequest(EventVisibility visibility) {
    return new EventDto.CreateRequest(visibility, "오름 걷기", "메모", "제주", false, START,
        START.plus(2, ChronoUnit.HOURS), null, null, "Asia/Seoul", null);
  }

  private WishDto.WishResponse add(String title) {
    return wishService.insertWish(minsu.getId(), request(title));
  }

  @Test
  @DisplayName("추가 - 앞뒤 공백을 지우고 빈 값은 null 로 저장한다")
  void insertWish_normalizes() {
    WishDto.WishResponse created = wishService.insertWish(minsu.getId(),
        new WishDto.UpsertRequest("  제주 오름 ", " 구좌읍 ", " https://example.com/a ", "  "));

    assertThat(created.title()).isEqualTo("제주 오름");
    assertThat(created.place()).isEqualTo("구좌읍");
    assertThat(created.url()).isEqualTo("https://example.com/a");
    assertThat(created.memo()).isNull();
    assertThat(created.done()).isFalse();
    assertThat(created.event()).isNull();
    assertThat(created.createdBy()).isEqualTo(minsu.getId());
  }

  @Test
  @DisplayName("상대도 조회·수정·삭제할 수 있다")
  void partnerCanEdit() {
    WishDto.WishResponse created = add("전시 보기");

    WishDto.WishResponse updated = wishService.updateWish(jieun.getId(), created.id(),
        new WishDto.UpsertRequest("사진전 보기", "서촌", null, "주말에"));
    assertThat(wishService.getWish(minsu.getId(), created.id())).isEqualTo(updated);
    assertThat(updated.place()).isEqualTo("서촌");

    wishService.deleteWish(jieun.getId(), created.id());
    assertThat(wishService.getWishList(minsu.getId())).isEmpty();
    assertThatThrownBy(() -> wishService.getWish(minsu.getId(), created.id()))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
  }

  @Test
  @DisplayName("목록 - 가고 싶은 곳은 최근에 추가한 순, 다녀온 곳은 그 뒤에 최근에 다녀온 순")
  void getWishList_order() {
    WishDto.WishResponse first = add("첫째");
    WishDto.WishResponse second = add("둘째");
    WishDto.WishResponse third = add("셋째");
    add("넷째");

    wishService.updateWishDone(jieun.getId(), third.id(), true);
    wishService.updateWishDone(minsu.getId(), first.id(), true);

    List<WishDto.WishResponse> list = wishService.getWishList(jieun.getId());
    assertThat(list).extracting(WishDto.WishResponse::title)
        .containsExactly("넷째", "둘째", "첫째", "셋째");
    assertThat(list).extracting(WishDto.WishResponse::done)
        .containsExactly(false, false, true, true);
    assertThat(list.get(2).doneAt()).isNotNull();

    WishDto.WishResponse undone = wishService.updateWishDone(jieun.getId(), first.id(), false);
    assertThat(undone.done()).isFalse();
    assertThat(undone.doneAt()).isNull();
    assertThat(wishService.getWishList(minsu.getId())).extracting(WishDto.WishResponse::id)
        .containsExactly(second.id() + 2, second.id(), first.id(), third.id());
  }

  @Test
  @DisplayName("다른 커플의 항목은 404")
  void otherCouple_notFound() {
    WishDto.WishResponse created = add("우리만 아는 곳");
    User other = testUsers.create("남");
    User otherPartner = testUsers.create("남의 짝");
    coupleService.acceptInvite(otherPartner.getId(),
        coupleService.issueInvite(other.getId()).code());
    Long otherId = other.getId();
    Long wishId = created.id();

    assertThat(wishService.getWishList(otherId)).isEmpty();
    assertThatThrownBy(() -> wishService.getWish(otherId, wishId))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
    assertThatThrownBy(() -> wishService.updateWish(otherId, wishId, request("바꿈")))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
    assertThatThrownBy(() -> wishService.updateWishDone(otherId, wishId, true))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
    assertThatThrownBy(() -> wishService.deleteWish(otherId, wishId))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
    assertThatThrownBy(() -> wishService.insertWishEvent(otherId, wishId,
        eventRequest(EventVisibility.SHARED)))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.WISH_NOT_FOUND));
    assertThat(eventService.getEventList(otherId, START.minusSeconds(60),
        START.plus(1, ChronoUnit.DAYS))).isEmpty();
  }

  @Test
  @DisplayName("커플이 없으면 COUPLE_NOT_FOUND")
  void noCouple() {
    Long soloId = testUsers.create("혼자").getId();

    assertThatThrownBy(() -> wishService.getWishList(soloId))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.COUPLE_NOT_FOUND));
  }

  @Test
  @DisplayName("일정 잡기 - 일정을 만들고 항목에 연결한다. 다녀옴은 그대로다")
  void insertWishEvent_links() {
    WishDto.WishResponse wish = add("오름 걷기");

    EventDto.EventResponse event = wishService.insertWishEvent(jieun.getId(), wish.id(),
        eventRequest(EventVisibility.SHARED));

    assertThat(eventService.getEvent(minsu.getId(), event.id(), null).title())
        .isEqualTo("오름 걷기");
    WishDto.WishResponse linked = wishService.getWishList(minsu.getId()).get(0);
    assertThat(linked.event().id()).isEqualTo(event.id());
    assertThat(linked.event().startAt()).isEqualTo(START);
    assertThat(linked.event().allDay()).isFalse();
    assertThat(linked.done()).isFalse();
  }

  @Test
  @DisplayName("일정 잡기 - 종일 일정이면 시작일을 준다")
  void insertWishEvent_allDay() {
    WishDto.WishResponse wish = add("여행");

    wishService.insertWishEvent(minsu.getId(), wish.id(), new EventDto.CreateRequest(
        EventVisibility.PUBLIC, "여행", null, null, true, null, null, LocalDate.of(2027, 3, 6),
        LocalDate.of(2027, 3, 7), "Asia/Seoul", null));

    WishDto.LinkedEventResponse linked = wishService.getWish(jieun.getId(), wish.id()).event();
    assertThat(linked.allDay()).isTrue();
    assertThat(linked.startDate()).isEqualTo(LocalDate.of(2027, 3, 6));
  }

  @Test
  @DisplayName("연결 일정 - 상대의 바쁨·비공개 일정은 연결이 없는 것처럼 보인다")
  void linkedEvent_hiddenFromPartner() {
    WishDto.WishResponse busy = add("바쁨으로 잡은 곳");
    WishDto.WishResponse secret = add("비공개로 잡은 곳");
    wishService.insertWishEvent(minsu.getId(), busy.id(), eventRequest(EventVisibility.BUSY));
    wishService.insertWishEvent(minsu.getId(), secret.id(),
        eventRequest(EventVisibility.PRIVATE));

    assertThat(wishService.getWishList(minsu.getId()))
        .allSatisfy(item -> assertThat(item.event()).isNotNull());
    assertThat(wishService.getWishList(jieun.getId()))
        .allSatisfy(item -> assertThat(item.event()).isNull());
    assertThat(wishService.getWish(jieun.getId(), busy.id()).event()).isNull();
  }

  @Test
  @DisplayName("연결 일정 - 일정을 지우면 연결이 없어지고, 다시 잡으면 새 일정으로 바뀐다")
  void linkedEvent_deletedThenRelinked() {
    WishDto.WishResponse wish = add("오름 걷기");
    EventDto.EventResponse first = wishService.insertWishEvent(minsu.getId(), wish.id(),
        eventRequest(EventVisibility.SHARED));

    eventService.deleteEvent(jieun.getId(), first.id(), null, null);
    assertThat(wishService.getWish(minsu.getId(), wish.id()).event()).isNull();
    assertThat(wishService.getWishList(minsu.getId()).get(0).event()).isNull();

    EventDto.EventResponse second = wishService.insertWishEvent(jieun.getId(), wish.id(),
        eventRequest(EventVisibility.SHARED));
    assertThat(wishService.getWish(minsu.getId(), wish.id()).event().id())
        .isEqualTo(second.id());
  }

  @Test
  @DisplayName("일정 잡기 - 일정이 잘못되면 연결도 하지 않는다")
  void insertWishEvent_invalidEvent() {
    WishDto.WishResponse wish = add("오름 걷기");
    Long userId = minsu.getId();
    EventDto.CreateRequest reversed = new EventDto.CreateRequest(EventVisibility.SHARED, "a",
        null, null, false, START, START.minusSeconds(1), null, null, "Asia/Seoul", null);

    assertThatThrownBy(() -> wishService.insertWishEvent(userId, wish.id(), reversed))
        .satisfies(e -> assertThat(statusOf(e)).isEqualTo(ApiStatus.EVENT_TIME_INVALID));
    assertThat(wishService.getWish(userId, wish.id()).event()).isNull();
  }
}
