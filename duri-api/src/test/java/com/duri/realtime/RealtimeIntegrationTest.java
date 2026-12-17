package com.duri.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.anniversary.service.AnniversaryService;
import com.duri.comment.dto.CommentDto;
import com.duri.comment.service.CommentService;
import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.duri.user.dto.UserDto;
import com.duri.user.service.UserService;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@DisplayName("실시간 반영 테스트")
class RealtimeIntegrationTest extends IntegrationTestSupport {

  private static final Instant START = Instant.parse("2026-12-03T10:00:00Z");
  private static final String CHANGES = "/user/queue/changes";

  @LocalServerPort
  private int port;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private EventService eventService;

  @Autowired
  private CommentService commentService;

  @Autowired
  private AnniversaryService anniversaryService;

  @Autowired
  private UserService userService;

  @Autowired
  private SimpUserRegistry simpUserRegistry;

  private WebSocketStompClient stompClient;
  private final List<StompSession> sessions = new ArrayList<>();

  private User minsu;
  private User jieun;

  @BeforeEach
  void setUp() {
    stompClient = new WebSocketStompClient(new StandardWebSocketClient());
    stompClient.setMessageConverter(new JacksonJsonMessageConverter());
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
  }

  @AfterEach
  void tearDown() {
    sessions.stream().filter(StompSession::isConnected).forEach(StompSession::disconnect);
    stompClient.stop();
  }

  private void connectCouple() {
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
  }

  private String url() {
    return "ws://localhost:" + port + "/api/ws";
  }

  private StompSession connect(String authorization) throws Exception {
    StompHeaders headers = new StompHeaders();
    if (authorization != null) {
      headers.add("Authorization", authorization);
    }
    StompSession session = stompClient.connectAsync(url(), new WebSocketHttpHeaders(), headers,
        new StompSessionHandlerAdapter() { }).get(5, TimeUnit.SECONDS);
    sessions.add(session);
    return session;
  }

  /** 개인 큐를 구독하고, 서버가 구독을 등록할 때까지 기다린다 */
  private BlockingQueue<Map<String, Object>> subscribe(User user) throws Exception {
    BlockingQueue<Map<String, Object>> inbox = new LinkedBlockingQueue<>();
    connect(testUsers.bearer(user)).subscribe(CHANGES, new StompFrameHandler() {
      @Override
      public Type getPayloadType(StompHeaders headers) {
        return Map.class;
      }

      @Override
      @SuppressWarnings("unchecked")
      public void handleFrame(StompHeaders headers, Object payload) {
        inbox.add((Map<String, Object>) payload);
      }
    });
    String name = String.valueOf(user.getId());
    await().atMost(Duration.ofSeconds(5)).until(() -> {
      SimpUser simpUser = simpUserRegistry.getUser(name);
      return simpUser != null && simpUser.getSessions().stream()
          .anyMatch(session -> !session.getSubscriptions().isEmpty());
    });
    return inbox;
  }

  private static Map<String, Object> next(BlockingQueue<Map<String, Object>> inbox)
      throws InterruptedException {
    Map<String, Object> message = inbox.poll(5, TimeUnit.SECONDS);
    assertThat(message).as("5초 안에 실시간 메시지가 와야 한다").isNotNull();
    return message;
  }

  private EventDto.EventResponse event(User owner, EventVisibility visibility) {
    return eventService.insertEvent(owner.getId(), new EventDto.CreateRequest(visibility, "요가",
        null, null, false, START, START.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul",
        null));
  }

  private static long id(Object value) {
    return ((Number) value).longValue();
  }

  @Test
  @DisplayName("토큰 없이 연결하면 거부된다")
  void connectWithoutToken() {
    assertThatThrownBy(() -> connect(null)).isInstanceOf(ExecutionException.class);
    assertThatThrownBy(() -> connect("Bearer wrong")).isInstanceOf(ExecutionException.class);
  }

  @Test
  @DisplayName("개인 큐가 아닌 목적지를 구독하면 연결이 끊긴다")
  void subscribeOtherDestination() throws Exception {
    StompSession session = connect(testUsers.bearer(minsu));
    session.subscribe("/topic/couples/1", new StompSessionHandlerAdapter() { });

    await().atMost(Duration.ofSeconds(5)).until(() -> !session.isConnected());
  }

  @Test
  @DisplayName("우리 일정을 만들면 두 사람 모두 받는다")
  void sharedEventToBoth() throws Exception {
    connectCouple();
    BlockingQueue<Map<String, Object>> minsuInbox = subscribe(minsu);
    BlockingQueue<Map<String, Object>> jieunInbox = subscribe(jieun);

    EventDto.EventResponse created = event(minsu, EventVisibility.SHARED);

    for (BlockingQueue<Map<String, Object>> inbox : List.of(minsuInbox, jieunInbox)) {
      Map<String, Object> message = next(inbox);
      assertThat(message.get("type")).isEqualTo("EVENT_CREATED");
      assertThat(id(message.get("eventId"))).isEqualTo(created.id());
      assertThat(id(message.get("actorId"))).isEqualTo(minsu.getId());
      assertThat(message).doesNotContainKey("commentId");
    }
  }

  @Test
  @DisplayName("비공개 일정 변경은 상대에게 보내지 않고, 공개로 바꾸면 보낸다")
  void privateEventOnlyToOwner() throws Exception {
    connectCouple();
    BlockingQueue<Map<String, Object>> minsuInbox = subscribe(minsu);
    BlockingQueue<Map<String, Object>> jieunInbox = subscribe(jieun);

    EventDto.EventResponse secret = event(minsu, EventVisibility.PRIVATE);
    assertThat(next(minsuInbox).get("type")).isEqualTo("EVENT_CREATED");

    eventService.updateEvent(minsu.getId(), secret.id(), null, null,
        new EventDto.UpdateRequest(secret.version(), EventVisibility.SHARED, "요가", null, null,
            false, START, START.plus(1, ChronoUnit.HOURS), null, null, "Asia/Seoul", null));

    // 같은 Redis 채널을 순서대로 거치므로 지은이 처음 받는 메시지가 공개 전환이어야 한다
    Map<String, Object> first = next(jieunInbox);
    assertThat(first.get("type")).isEqualTo("EVENT_UPDATED");
    assertThat(id(first.get("eventId"))).isEqualTo(secret.id());
  }

  @Test
  @DisplayName("바쁨 일정 댓글은 만든 사람만, 우리 일정 댓글은 두 사람 모두 받는다")
  void commentAudience() throws Exception {
    connectCouple();
    EventDto.EventResponse busy = event(minsu, EventVisibility.BUSY);
    EventDto.EventResponse shared = event(minsu, EventVisibility.SHARED);
    BlockingQueue<Map<String, Object>> minsuInbox = subscribe(minsu);
    BlockingQueue<Map<String, Object>> jieunInbox = subscribe(jieun);

    commentService.insertComment(minsu.getId(), busy.id(), null,
        CommentDto.CommentRequest.of("나만 보는 메모"));
    CommentDto.CommentResponse comment = commentService.insertComment(jieun.getId(), shared.id(),
        null, CommentDto.CommentRequest.of("같이 가자"));

    assertThat(id(next(minsuInbox).get("eventId"))).isEqualTo(busy.id());
    Map<String, Object> first = next(jieunInbox);
    assertThat(first.get("type")).isEqualTo("COMMENT_CREATED");
    assertThat(id(first.get("eventId"))).isEqualTo(shared.id());
    assertThat(id(first.get("commentId"))).isEqualTo(comment.id());
  }

  @Test
  @DisplayName("초대 수락·기념일·프로필·해제를 상대가 받는다")
  void coupleLifecycle() throws Exception {
    BlockingQueue<Map<String, Object>> minsuInbox = subscribe(minsu);
    BlockingQueue<Map<String, Object>> jieunInbox = subscribe(jieun);

    connectCouple();
    assertThat(next(minsuInbox).get("type")).isEqualTo("COUPLE_CONNECTED");
    assertThat(next(jieunInbox).get("type")).isEqualTo("COUPLE_CONNECTED");

    anniversaryService.insertAnniversary(jieun.getId(),
        new AnniversaryDto.UpsertRequest("첫 여행", LocalDate.of(2026, 5, 1), false, true));
    assertThat(next(minsuInbox).get("type")).isEqualTo("ANNIVERSARY_CHANGED");

    userService.updateMe(jieun.getId(), new UserDto.UpdateRequest("지은이", null, null, null, null));
    assertThat(next(minsuInbox).get("type")).isEqualTo("PARTNER_UPDATED");

    coupleService.disconnect(jieun.getId());
    assertThat(next(minsuInbox).get("type")).isEqualTo("COUPLE_DISCONNECTED");
  }
}
