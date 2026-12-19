package com.badmintonhub.adapter.out.persistence;

import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.shared.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Nhiều thao tác cùng lúc trên một đơn không được ghi đè nhau (PostgreSQL thật).
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(classes = PersistenceSchemaValidationIT.TestApplication.class)
class LichDatRowLockIT {

    private static final int THREADS = 6;
    private static final String STAFF_ID = "11111111-1111-1111-1111-111111111111";
    private static final String COURT_ID = "22222222-2222-2222-2222-222222222222";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private LichDatRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private LichDatId bookingId;

    @DynamicPropertySource
    static void configureProperties(final DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
    }

    @BeforeEach
    void insertPlayingBooking() {
        jdbc.update("delete from lichdats");
        jdbc.update("insert into loaisans(id, code, base_price_per_hour, status) values (?::uuid, 'A01', 100000, "
                + "'SAN_SONG') on conflict do nothing", COURT_ID);
        bookingId = new LichDatId(UUID.randomUUID());
        jdbc.update("insert into lichdats(id, lichdat_code, nhanvien_id, loaisan_id, start_time, end_time, status) "
                        + "values (?, ?, ?::uuid, ?::uuid, timestamp '2026-06-05 18:00', timestamp '2026-06-05 20:00', "
                        + "'DANG_CHOI')",
                bookingId.value(), "BK-LOCK", STAFF_ID, COURT_ID);
    }

    @Test
    void concurrentServiceItemsAreAllCounted() throws Exception {
        runConcurrently(false);
        assertEquals(new BigDecimal("60000.00"), serviceAmount());
    }

    @Test
    void lockedReadSeesChangesMadeAfterAnEarlierPlainRead() throws Exception {
        runConcurrently(true);
        assertEquals(new BigDecimal("60000.00"), serviceAmount());
    }

    private void runConcurrently(final boolean plainReadFirst) throws Exception {
        final CyclicBarrier barrier = new CyclicBarrier(THREADS);
        final TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        try (ExecutorService executor = Executors.newFixedThreadPool(THREADS)) {
            final List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                futures.add(executor.submit(() -> transaction.executeWithoutResult(status -> {
                    if (plainReadFirst) {
                        repository.findById(bookingId).orElseThrow();
                    }
                    await(barrier);
                    final LichDat lichdat = repository.findByIdForUpdate(bookingId).orElseThrow();
                    lichdat.addServiceAmount(Money.of(BigDecimal.valueOf(10000)));
                    repository.save(lichdat);
                })));
            }
            for (final Future<?> future : futures) {
                future.get();
            }
        }
    }

    private BigDecimal serviceAmount() {
        return jdbc.queryForObject("select service_amount from lichdats where id = ?", BigDecimal.class,
                bookingId.value());
    }

    private static void await(final CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
