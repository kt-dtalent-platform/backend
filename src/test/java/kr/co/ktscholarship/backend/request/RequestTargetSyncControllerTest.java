package kr.co.ktscholarship.backend.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * 공개한 요청의 대상 다시 맞추기 (QA KTQA-7).
 * 프로그램 881: 기수 886, 887 / 프로그램 882: 기수 888
 * 요청 881(기수 886)은 이미 공개, 공개 때 대상은 981 한 명
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RequestTargetSyncControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcClient jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.sql("INSERT INTO programs (id, name) VALUES (881, '프로그램'), (882, '다른 프로그램')").update();
        jdbc.sql("INSERT INTO cohorts (id, program_id, name) VALUES (886, 881, '6기'), (887, 881, '7기'), (888, 882, '다른 6기')").update();
        jdbc.sql("""
            INSERT INTO users (id, name, email, password_hash, role, status, deleted_at) VALUES
                (980, '담당자', 'sync-manager@example.test', 'test-only', 'MANAGER', 'ACTIVE', NULL),
                (981, '처음부터 대상', 'sync-1@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', NULL),
                (982, '공개 뒤 등록', 'sync-2@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', NULL),
                (983, '휴학에서 복학', 'sync-3@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', NULL),
                (984, '아직 휴학', 'sync-4@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', NULL),
                (985, '다른 기수', 'sync-5@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', NULL),
                (986, '사용 중지', 'sync-6@example.test', 'test-only', 'SCHOLAR', 'INACTIVE', NULL),
                (987, '탈퇴', 'sync-7@example.test', 'test-only', 'SCHOLAR', 'ACTIVE', '2026-11-01 00:00:00')
            """).update();
        jdbc.sql("""
            INSERT INTO scholar_profiles (user_id, cohort_id, school_name, status) VALUES
                (981, 886, '학교', 'ENROLLED'), (982, 886, '학교', 'ENROLLED'), (983, 886, '학교', 'ENROLLED'),
                (984, 886, '학교', 'LEAVE'), (985, 887, '학교', 'ENROLLED'), (986, 886, '학교', 'ENROLLED'),
                (987, 886, '학교', 'ENROLLED')
            """).update();
        jdbc.sql("INSERT INTO request_templates (id, code, name, default_fields) VALUES (890, 'TEST_SYNC', '검증', '[]' FORMAT JSON)").update();
        jdbc.sql("""
            INSERT INTO requests (id, program_id, cohort_id, template_id, title, academic_year, semester,
                closes_at, status, created_by, published_at) VALUES
                (881, 881, 886, 890, '6기 성적', 2026, '2', '2099-12-31 14:59:59', 'IN_PROGRESS', 980, '2026-11-10 00:00:00'),
                (882, 881, 886, 890, '작성 중', 2026, '2', '2099-12-31 14:59:59', 'DRAFT', 980, NULL),
                (883, 881, 886, 890, '마감됨', 2026, '2', '2026-11-01 00:00:00', 'CLOSED', 980, '2026-10-01 00:00:00')
            """).update();
        // 공개 때는 981만 재학이었다 (982는 아직 미등록, 983은 휴학이었다고 가정해 대상에 없음)
        jdbc.sql("INSERT INTO request_targets (request_id, scholar_id, assigned_at) VALUES (881, 981, '2026-11-10 00:00:00')").update();
    }

    @Test
    void addsOnlyNewlyEligibleScholarsAndKeepsExistingTargets() throws Exception {
        mockMvc.perform(asManager(post("/v1/requests/881/targets/sync")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success.data.id").value(881))
            .andExpect(jsonPath("$.success.data.addedCount").value(2))
            .andExpect(jsonPath("$.success.data.targetCount").value(3));

        // 휴학 · 다른 기수 · 사용 중지 · 탈퇴는 빠지고, 처음 대상은 공개 시각 그대로
        assertThat(targets(881)).containsExactly(981L, 982L, 983L);
        assertThat(jdbc.sql("SELECT assigned_at FROM request_targets WHERE request_id = 881 AND scholar_id = 981")
            .query(String.class).single()).startsWith("2026-11-10");

        // 다시 눌러도 더할 사람이 없으면 0, 같은 사람이 두 번 들어가지 않음
        mockMvc.perform(asManager(post("/v1/requests/881/targets/sync")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success.data.addedCount").value(0))
            .andExpect(jsonPath("$.success.data.targetCount").value(3));
    }

    @Test
    void addsScholarWhoReturnedFromLeaveAfterPublishing() throws Exception {
        jdbc.sql("UPDATE scholar_profiles SET status = 'ENROLLED' WHERE user_id = 984").update();

        mockMvc.perform(asManager(post("/v1/requests/881/targets/sync")))
            .andExpect(jsonPath("$.success.data.addedCount").value(3));
        assertThat(targets(881)).contains(984L);
    }

    @ParameterizedTest
    @ValueSource(longs = {882, 883})
    void rejectsDraftAndClosedRequests(long requestId) throws Exception {
        mockMvc.perform(asManager(post("/v1/requests/" + requestId + "/targets/sync")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("REQUEST_NOT_IN_PROGRESS"));
        assertThat(targets(requestId)).isEmpty();
    }

    @Test
    void returnsNotFoundAndRejectsScholar() throws Exception {
        mockMvc.perform(asManager(post("/v1/requests/99999/targets/sync")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("REQUEST_NOT_FOUND"));
        mockMvc.perform(post("/v1/requests/881/targets/sync")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SCHOLAR"))))
            .andExpect(status().isForbidden());
        assertThat(targets(881)).containsExactly(981L);
    }

    private List<Long> targets(long requestId) {
        return jdbc.sql("SELECT scholar_id FROM request_targets WHERE request_id = :id ORDER BY scholar_id")
            .param("id", requestId).query(Long.class).list();
    }

    private MockHttpServletRequestBuilder asManager(MockHttpServletRequestBuilder builder) {
        return builder.with(jwt().jwt(j -> j.subject("980")).authorities(new SimpleGrantedAuthority("ROLE_MANAGER")));
    }
}
