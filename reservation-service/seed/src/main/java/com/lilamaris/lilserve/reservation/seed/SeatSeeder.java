package com.lilamaris.lilserve.reservation.seed;

import com.lilamaris.lilserve.reservation.application.model.id.IdGenerator;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;

/** Inserts seats in JDBC batches, deriving unique seat codes from the room and seat indices. */
@RequiredArgsConstructor
class SeatSeeder {
    private static final String FIND_ROOMS = "SELECT id, code FROM room WHERE id = ANY (?)";
    private static final String INSERT_SEATS =
            """
            INSERT INTO seat (id, room_id, code, created_at)
            VALUES (?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final SeederProperties properties;
    private final IdGenerator<UUID> uuidGenerator;

    /**
     * Inserts the configured number of seats for each supplied room.
     *
     * @param roomIds the IDs returned by {@link RoomSeeder}
     * @param createdAt the creation timestamp shared by the batch
     */
    void seed(Collection<UUID> roomIds, OffsetDateTime createdAt) {
        // Read the original room index so a skipped room cannot shift existing seat codes.
        var rooms =
                jdbcTemplate.query(
                        FIND_ROOMS,
                        (row, index) ->
                                new SeedRoom(
                                        row.getObject("id", UUID.class),
                                        Integer.parseInt(row.getString("code").substring(1))),
                        new SqlArrayValue("uuid", roomIds.toArray()));

        var rows = new ArrayList<Object[]>();
        for (var room : rooms) {
            // Base 36 keeps the globally unique code within 20 characters for any int index.
            String codePrefix = "S" + Integer.toString(room.index(), Character.MAX_RADIX) + "-";
            for (int seatIndex = 0; seatIndex < properties.seatNum(); seatIndex++) {
                String code = codePrefix + Integer.toString(seatIndex, Character.MAX_RADIX);
                rows.add(new Object[] {uuidGenerator.generate(), room.id(), code, createdAt});
            }
        }
        jdbcTemplate.batchUpdate(INSERT_SEATS, rows);
    }

    private record SeedRoom(UUID id, int index) {}
}
