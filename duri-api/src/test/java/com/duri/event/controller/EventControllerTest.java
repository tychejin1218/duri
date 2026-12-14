package com.duri.event.controller;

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

@DisplayName("일정 API 테스트")
class EventControllerTest extends IntegrationTestSupport {

  private static final String RANGE_FROM = "2026-12-01T00:00:00Z";
  private static final String RANGE_TO = "2027-01-01T00:00:00Z";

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

  private static String body(String visibility, String title) {
    return """
        {"visibility":"%s","title":"%s","location":"성수동","allDay":false,
         "startAt":"2026-12-24T09:00:00Z","endAt":"2026-12-24T11:00:00Z","timezone":"Asia/Seoul"}
        """.formatted(visibility, title);
  }

  @Test
  @DisplayName("생성 → 목록 → 상세 → 수정 → 삭제 전체 흐름")
  void eventFlow() throws Exception {
    String created = mockMvc.perform(post("/events")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body("SHARED", "저녁 데이트")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("저녁 데이트"))
        .andExpect(jsonPath("$.data.version").value(0))
        .andReturn().getResponse().getContentAsString();
    Integer id = JsonPath.read(created, "$.data.id");

    mockMvc.perform(get("/events").param("from", RANGE_FROM).param("to", RANGE_TO)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].mine").value(false))
        .andExpect(jsonPath("$.data[0].editable").value(true));

    mockMvc.perform(patch("/events/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"version":0,"visibility":"SHARED","title":"점심 데이트","allDay":true,
                 "startDate":"2026-12-24","endDate":"2026-12-24","timezone":"Asia/Seoul"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("점심 데이트"))
        .andExpect(jsonPath("$.data.allDay").value(true))
        .andExpect(jsonPath("$.data.startAt").value("2026-12-23T15:00:00Z"))
        .andExpect(jsonPath("$.data.version").value(1));

    mockMvc.perform(delete("/events/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk());

    mockMvc.perform(get("/events/{id}", id)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("EVENT_NOT_FOUND"));
  }

  @Test
  @DisplayName("상대의 BUSY 일정은 제목이 가려지고 PUBLIC 일정 수정은 403")
  void partnerView() throws Exception {
    mockMvc.perform(post("/events").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON).content(body("BUSY", "병원")))
        .andExpect(status().isOk());
    String publicEvent = mockMvc.perform(post("/events")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON).content(body("PUBLIC", "회식")))
        .andReturn().getResponse().getContentAsString();
    Integer publicId = JsonPath.read(publicEvent, "$.data.id");

    mockMvc.perform(get("/events").param("from", RANGE_FROM).param("to", RANGE_TO)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(jsonPath("$.data[?(@.busy == true)].title").value(org.hamcrest.Matchers
            .contains((Object) null)));

    mockMvc.perform(patch("/events/{id}", publicId)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"version\":0," + body("PUBLIC", "바꿈").substring(1)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.statusCode").value("EVENT_FORBIDDEN"));
  }

  @Test
  @DisplayName("검증 오류와 인증 없음")
  void validationAndAuth() throws Exception {
    mockMvc.perform(post("/events").header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON).content(body("SHARED", " ")))
        .andExpect(status().isBadRequest());

    mockMvc.perform(get("/events").param("from", RANGE_FROM)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.statusCode").value("VALIDATION_PARAMETER_MISSING"));

    mockMvc.perform(get("/events").param("from", RANGE_FROM).param("to", RANGE_TO))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("반복 일정 - 회차로 펼친 목록, 회차 상세, 이 일정만 수정·삭제")
  void recurringFlow() throws Exception {
    String created = mockMvc.perform(post("/events")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"visibility":"SHARED","title":"요가","allDay":false,
                 "startAt":"2026-12-03T10:00:00Z","endAt":"2026-12-03T11:00:00Z",
                 "timezone":"Asia/Seoul","repeat":{"frequency":"WEEKLY","until":"2026-12-24"}}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.repeat.frequency").value("WEEKLY"))
        .andExpect(jsonPath("$.data.occurrence").value("2026-12-03T10:00:00Z"))
        .andReturn().getResponse().getContentAsString();
    Integer id = JsonPath.read(created, "$.data.id");

    mockMvc.perform(get("/events").param("from", RANGE_FROM).param("to", RANGE_TO)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(4))
        .andExpect(jsonPath("$.data[3].occurrence").value("2026-12-24T10:00:00Z"));

    mockMvc.perform(patch("/events/{id}", id)
            .param("scope", "THIS").param("occurrence", "2026-12-10T10:00:00Z")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(jieun))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"version":0,"visibility":"SHARED","title":"요가 쉬는 날","allDay":true,
                 "startDate":"2026-12-10","endDate":"2026-12-10","timezone":"Asia/Seoul",
                 "repeat":{"frequency":"WEEKLY","until":"2026-12-24"}}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.exception").value(true))
        .andExpect(jsonPath("$.data.version").value(1));

    mockMvc.perform(get("/events/{id}", id).param("occurrence", "2026-12-10T10:00:00Z")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("요가 쉬는 날"))
        .andExpect(jsonPath("$.data.allDay").value(true));

    mockMvc.perform(delete("/events/{id}", id)
            .param("scope", "THIS").param("occurrence", "2026-12-17T10:00:00Z")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isOk());
    mockMvc.perform(get("/events/{id}", id).param("occurrence", "2026-12-17T10:00:00Z")
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.statusCode").value("EVENT_OCCURRENCE_NOT_FOUND"));
    mockMvc.perform(get("/events").param("from", RANGE_FROM).param("to", RANGE_TO)
            .header(HttpHeaders.AUTHORIZATION, testUsers.bearer(minsu)))
        .andExpect(jsonPath("$.data.length()").value(3))
        .andExpect(jsonPath("$.data[0].allDay").value(true));
  }
}
