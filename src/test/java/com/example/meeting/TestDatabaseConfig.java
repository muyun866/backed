package com.example.meeting;

import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/** 复用正式建表脚本，避免维护第二份容易过期的测试表结构。 */
@TestConfiguration
public class TestDatabaseConfig {
    @Bean
    ApplicationRunner initializeTestDatabase(DataSource dataSource) {
        return args -> {
            try (var connection = dataSource.getConnection()) {
                if (!"meeting_project_test".equals(connection.getCatalog())) {
                    throw new IllegalStateException("集成测试只能使用 meeting_project_test 数据库");
                }
            }
            String sql = new ClassPathResource("db/init.sql").getContentAsString(StandardCharsets.UTF_8);
            // 测试连接已选库，移除脚本的建库／切库语句，绝不访问业务库。
            sql = sql.replaceAll("(?is)CREATE DATABASE IF NOT EXISTS meeting_project\\s+CHARACTER SET[^;]+;", "")
                    .replaceAll("(?im)^USE meeting_project;", "");
            new ResourceDatabasePopulator(new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)))
                    .execute(dataSource);
        };
    }
}
