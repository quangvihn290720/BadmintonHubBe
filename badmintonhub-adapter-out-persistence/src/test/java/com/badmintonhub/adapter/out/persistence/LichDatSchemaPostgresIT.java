package com.badmintonhub.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = true)
class LichDatSchemaPostgresIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void migrationsEnforceNoOverlappingActiveLichDatsPerLoaiSan() throws SQLException {
        final DataSource dataSource = dataSource();
        new ResourceDatabasePopulator(
                new ClassPathResource("db/migration/V1__init_schema.sql"),
                new ClassPathResource("db/migration/V2__booking_core_schema.sql"),
                new ClassPathResource("db/migration/V3__align_schema_with_persistence_model.sql")
        ).execute(dataSource);

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    insert into nhanviens(id, full_name, username, password_hash, role, status)
                    values ('11111111-1111-1111-1111-111111111111', 'Admin', 'admin', 'hash', 'ADMIN', 'ACTIVE')
                    """);
            statement.execute("""
                    insert into loaisans(id, code, base_price_per_hour, status)
                    values ('22222222-2222-2222-2222-222222222222', 'A01', 100000, 'SAN_SONG')
                    """);
            statement.execute("""
                    insert into lichdats(id, lichdat_code, nhanvien_id, loaisan_id, start_time, end_time, status)
                    values ('33333333-3333-3333-3333-333333333333', 'BK-1',
                            '11111111-1111-1111-1111-111111111111',
                            '22222222-2222-2222-2222-222222222222',
                            timestamp '2026-06-05 18:00:00', timestamp '2026-06-05 20:00:00', 'DA_COC')
                    """);

            assertThatThrownBy(() -> statement.execute("""
                    insert into lichdats(id, lichdat_code, nhanvien_id, loaisan_id, start_time, end_time, status)
                    values ('44444444-4444-4444-4444-444444444444', 'BK-2',
                            '11111111-1111-1111-1111-111111111111',
                            '22222222-2222-2222-2222-222222222222',
                            timestamp '2026-06-05 19:00:00', timestamp '2026-06-05 21:00:00', 'DA_COC')
                    """)).isInstanceOf(SQLException.class);
        }
    }

    private DataSource dataSource() {
        final DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName(POSTGRES.getDriverClassName());
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUsername(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        return dataSource;
    }
}


