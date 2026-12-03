package com.lilamaris.lilserve.reservation.seed;

import com.lilamaris.lilserve.reservation.application.model.id.IdGenerator;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Inserts weekly schedules in JDBC batches using the daily slots defined by {@link
 * SeederProperties}.
 */
class ScheduleSeeder {
    private static final String INSERT_SCHEDULES =
            """
            INSERT INTO schedule (id, room_id, day_of_week, start_at, end_at, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final IdGenerator<UUID> uuidGenerator;
    private final List<TimeSlot> slots;

    /**
     * Creates a seeder with the slots derived from the configured daily window.
     *
     * @param jdbcTemplate the template used to insert schedules
     * @param properties the settings defining the daily window and slot duration
     * @param uuidGenerator the generator for schedule identifiers
     * @throws IllegalArgumentException if the window cannot be split into full slots
     */
    ScheduleSeeder(
            JdbcTemplate jdbcTemplate,
            SeederProperties properties,
            IdGenerator<UUID> uuidGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.uuidGenerator = uuidGenerator;
        this.slots = scheduleSlots(properties);
    }

    /**
     * Inserts the configured daily slots for every day of the week in each supplied room.
     *
     * @param roomIds the IDs of the rooms to schedule
     * @param createdAt the creation timestamp shared by the batch
     */
    void seed(Collection<UUID> roomIds, OffsetDateTime createdAt) {
        var rows = new ArrayList<Object[]>();
        for (var roomId : roomIds) {
            for (var day : DayOfWeek.values()) {
                for (var slot : slots) {
                    rows.add(
                            new Object[] {
                                uuidGenerator.generate(),
                                roomId,
                                (short) day.getValue(),
                                slot.start(),
                                slot.end(),
                                createdAt
                            });
                }
            }
        }
        jdbcTemplate.batchUpdate(INSERT_SCHEDULES, rows);
    }

    private static List<TimeSlot> scheduleSlots(SeederProperties properties) {
        var start = properties.scheduleStart();
        var end = properties.scheduleEnd();
        var window = Duration.between(start, end);
        int intervalMinutes = properties.scheduleIntervalMinutes();
        if (!start.isBefore(end)
                || intervalMinutes <= 0
                || window.toNanosPart() != 0
                || window.toSeconds() % (60L * intervalMinutes) != 0) {
            throw new IllegalArgumentException(
                    "The seed schedule must have a positive window divisible by its interval");
        }

        var slots = new ArrayList<TimeSlot>();
        while (start.isBefore(end)) {
            var slotEnd = start.plusMinutes(intervalMinutes);
            slots.add(new TimeSlot(start, slotEnd));
            start = slotEnd;
        }
        return slots;
    }

    private record TimeSlot(LocalTime start, LocalTime end) {}
}
