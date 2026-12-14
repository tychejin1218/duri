package com.duri.comment.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.User;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("일정 댓글 API 테스트")
class CommentControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private CoupleService coupleService;

  @Autowired
  private EventService eventService;

  private MockMvc mockMvc;
  private User minsu;
  private User jieun;
  private Long eventId;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
    Instant start = Instant.parse("2026-12-24T09:00:00Z");
    eventId = eventService.insertEvent(minsu.getId(), new EventDto.CreateRequest(
        EventVisibility.SHARED, "저녁 데이트", null, null, false, start, start.plusSeconds(7200),
        null, null, "Asia/Seoul", null)).id();
  }

  @Test
  @DisplayName("작성 → 목록 → 수정 → 삭제, 빈 내용 400, 남의 댓글 수정 403")
  void commentFlow() throws Exception {
    String created = mockMvc.perform(post("/events/{id}/comments", eventId)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"content\":\"7시 반 어때?\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content").value("7시 반 어때?"))
        .andExpect(jsonPath("$.data.mine").value(true))
        .andReturn().getResponse().getContentAsString();
    Integer id = JsonPath.read(created, "$.data.id");

    mockMvc.perform(get("/events/{id}/comments", eventId)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].authorId").value(jieun.getId()))
        .andExpect(jsonPath("$.data[0].mine").value(false));

    mockMvc.perform(post("/events/{id}/comments", eventId)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"content\":\"   \"}"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(patch("/comments/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"content\":\"싫어\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.statusCode").value("COMMENT_FORBIDDEN"));

    mockMvc.perform(patch("/comments/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"content\":\"8시 어때?\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content").value("8시 어때?"));

    mockMvc.perform(delete("/comments/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk());

    mockMvc.perform(get("/events/{id}/comments", eventId)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(jsonPath("$.data.length()").value(0));
  }
}
