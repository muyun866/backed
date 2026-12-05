package com.example.meeting;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 阶段三验收：验证应用上下文、真实数据库连接、四张表及初始化数据。
 * 测试只读，不写入或清空数据库。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestDatabaseConfig.class)
class MeetingApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldStartWebServer() {
        // 本阶段没有业务接口，根路径应返回 404，证明端口已实际响应。
        assertThat(restTemplate.getForEntity("/", String.class).getStatusCode().value())
                .isEqualTo(404);
    }

    @Test
    void shouldConnectToInitializedDatabase() {
        assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT DATABASE()", String.class)).isNotBlank();
        assertThat(jdbcTemplate.queryForObject("SELECT @@session.time_zone", String.class))
                .isEqualTo("+08:00");

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM employee WHERE emp_no IN ('E1001', 'E1002')",
                Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM manager WHERE mgr_no = 'M1001'",
                Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM meeting_room WHERE room_no IN ('A-301', 'A-302', 'B-201')",
                Integer.class)).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM booking", Long.class)).isNotNegative();
    }
}
