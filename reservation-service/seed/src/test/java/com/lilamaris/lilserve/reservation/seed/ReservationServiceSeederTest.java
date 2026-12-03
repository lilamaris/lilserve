package com.lilamaris.lilserve.reservation.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.lilamaris.lilserve.reservation.application.config.ApplicationConfiguration;
import com.lilamaris.lilserve.reservation.persistence.testfixture.PostgresTestConfiguration;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Verifies startup seeding and repeat runs against the reservation schema in PostgreSQL. */
@DisplayName("예약 서비스 시작 시 데이터 시딩")
@ActiveProfiles("seed")
@SpringBootTest(
        classes = ReservationServiceSeederTest.TestConfiguration.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
            "lilserve.seed.enabled=true",
            "lilserve.seed.room-num=2",
            "lilserve.seed.seat-num=2",
            "spring.datasource.hikari.data-source-properties.reWriteBatchedInserts=true"
        })
class ReservationServiceSeederTest {
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private ApplicationRunner reservationSeedRunner;

    @Test
    @DisplayName("앱이 시작되면 각 방에 고유한 좌석이 생성된다")
    void createsSeatsForEachRoomOnStartup() {
        assertThat(jdbcTemplate.queryForList("SELECT code FROM room", String.class))
                .containsExactlyInAnyOrder("R0", "R1");
        assertThat(
                        jdbcTemplate.queryForList(
                                """
                        SELECT room.code AS room_code, seat.code AS seat_code
                        FROM seat JOIN room ON seat.room_id = room.id
                        ORDER BY room.code, seat.code
                        """))
                .extracting(row -> row.get("room_code") + ":" + row.get("seat_code"))
                .containsExactly("R0:S0-0", "R0:S0-1", "R1:S1-0", "R1:S1-1");
    }

    @Test
    @DisplayName("각 방에 매일 오전 8시부터 오후 6시까지 한 시간 단위 스케줄이 생성된다")
    void createsDefaultWeeklySchedulesForEachRoom() {
        var roomIds = jdbcTemplate.queryForList("SELECT id FROM room", UUID.class);
        for (var roomId : roomIds) {
            for (var day : DayOfWeek.values()) {
                var slots =
                        jdbcTemplate.query(
                                """
                        SELECT start_at, end_at FROM schedule
                        WHERE room_id = ? AND day_of_week = ?
                        ORDER BY start_at
                        """,
                                (row, index) ->
                                        new Slot(
                                                row.getObject("start_at", LocalTime.class),
                                                row.getObject("end_at", LocalTime.class)),
                                roomId,
                                (short) day.getValue());

                assertThat(slots).hasSize(10);
                for (int index = 0; index < slots.size(); index++) {
                    assertThat(slots.get(index))
                            .isEqualTo(
                                    new Slot(
                                            LocalTime.of(8 + index, 0),
                                            LocalTime.of(9 + index, 0)));
                }
            }
        }
    }

    @Test
    @DisplayName("시딩을 다시 실행해도 기존 방과 좌석 및 스케줄이 유지된다")
    void leavesExistingSeedDataIntactOnRerun() throws Exception {
        var roomIds = jdbcTemplate.queryForList("SELECT id FROM room", UUID.class);
        var seatIds = jdbcTemplate.queryForList("SELECT id FROM seat", UUID.class);
        var scheduleIds = jdbcTemplate.queryForList("SELECT id FROM schedule", UUID.class);

        reservationSeedRunner.run(new DefaultApplicationArguments());

        assertThat(jdbcTemplate.queryForList("SELECT id FROM room", UUID.class))
                .containsExactlyInAnyOrderElementsOf(roomIds);
        assertThat(jdbcTemplate.queryForList("SELECT id FROM seat", UUID.class))
                .containsExactlyInAnyOrderElementsOf(seatIds);
        assertThat(jdbcTemplate.queryForList("SELECT id FROM schedule", UUID.class))
                .containsExactlyInAnyOrderElementsOf(scheduleIds);
    }

    private record Slot(LocalTime start, LocalTime end) {}

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import({
        SeederConfiguration.class,
        ApplicationConfiguration.class,
        PostgresTestConfiguration.class
    })
    static class TestConfiguration {}
}
