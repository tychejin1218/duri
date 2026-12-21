package com.duri.wish.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duri.couple.service.CoupleService;
import com.duri.domain.entity.User;
import com.duri.support.IntegrationTestSupport;
import com.duri.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("위시리스트 API 테스트")
class WishControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private TestUsers testUsers;

  @Autowired
  private CoupleService coupleService;

  private MockMvc mockMvc;
  private User minsu;
  private User jieun;

  @BeforeEach
  void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    minsu = testUsers.create("민수");
    jieun = testUsers.create("지은");
    coupleService.acceptInvite(jieun.getId(), coupleService.issueInvite(minsu.getId()).code());
  }

  private Integer createWish() throws Exception {
    String created = mockMvc.perform(post("/wishes")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"제주 오름\",\"place\":\"구좌읍\""
                + ",\"url\":\"https://example.com/oreum\",\"memo\":\"봄에\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("제주 오름"))
        .andExpect(jsonPath("$.data.done").value(false))
        .andReturn().getResponse().getContentAsString();
    return JsonPath.read(created, "$.data.id");
  }

  @Test
  @DisplayName("추가 → 목록 → 수정 → 다녀옴 → 삭제")
  void wishFlow() throws Exception {
    Integer id = createWish();

    mockMvc.perform(get("/wishes").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].url").value("https://example.com/oreum"))
        .andExpect(jsonPath("$.data[0].event").doesNotExist());

    mockMvc.perform(patch("/wishes/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"다랑쉬오름\",\"place\":\"\",\"url\":\"\",\"memo\":null}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("다랑쉬오름"))
        .andExpect(jsonPath("$.data.place").doesNotExist())
        .andExpect(jsonPath("$.data.url").doesNotExist());

    mockMvc.perform(patch("/wishes/{id}/done", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"done\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.done").value(true))
        .andExpect(jsonPath("$.data.doneAt").isNotEmpty());

    mockMvc.perform(delete("/wishes/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk());
    mockMvc.perform(get("/wishes/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("WISH_NOT_FOUND"));
  }

  @Test
  @DisplayName("일정 잡기 - 일정을 만들고 목록에 연결 일정이 나온다")
  void wishEvent() throws Exception {
    Integer id = createWish();

    String event = mockMvc.perform(post("/wishes/{id}/event", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"visibility\":\"SHARED\",\"title\":\"제주 오름\",\"allDay\":true"
                + ",\"startDate\":\"2027-03-06\",\"endDate\":\"2027-03-06\""
                + ",\"timezone\":\"Asia/Seoul\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("제주 오름"))
        .andReturn().getResponse().getContentAsString();
    Integer eventId = JsonPath.read(event, "$.data.id");

    mockMvc.perform(get("/wishes").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].event.id").value(eventId))
        .andExpect(jsonPath("$.data[0].event.allDay").value(true))
        .andExpect(jsonPath("$.data[0].event.startDate").value("2027-03-06"));
  }

  @Test
  @DisplayName("입력 오류 - 제목이 없거나 링크가 http(s) 가 아니면 400")
  void invalidRequest() throws Exception {
    mockMvc.perform(post("/wishes")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\" \"}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(post("/wishes")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"링크\",\"url\":\"javascript:alert(1)\"}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(post("/wishes")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"링크\",\"url\":\"https://a.example b\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("로그인하지 않으면 401")
  void unauthorized() throws Exception {
    mockMvc.perform(get("/wishes")).andExpect(status().isUnauthorized());
  }
}
