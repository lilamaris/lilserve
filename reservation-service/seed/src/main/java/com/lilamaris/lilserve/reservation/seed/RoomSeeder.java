package com.lilamaris.lilserve.reservation.seed;

import com.lilamaris.lilserve.reservation.application.model.id.IdGenerator;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;

@RequiredArgsConstructor
class RoomSeeder {
    private static final String INSERT_ROOMS =
            """
            INSERT INTO room (id, code, name, description, created_at)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (code) DO NOTHING
            """;
    private static final String FIND_INSERTED_ROOM_IDS = "SELECT id FROM room WHERE id = ANY (?)";

    private final JdbcTemplate jdbcTemplate;
    private final IdGenerator<UUID> uuidGenerator;

    /** Inserts a batch of rooms and returns the IDs of the rooms created in this batch. */
    List<UUID> seed(int firstIndex, int batchSize, OffsetDateTime createdAt) {
        var roomIds = new ArrayList<UUID>(batchSize);
        var rows = new ArrayList<Object[]>(batchSize);
        for (int index = firstIndex; index < firstIndex + batchSize; index++) {
            var roomId = uuidGenerator.generate();
            roomIds.add(roomId);
            rows.add(
                    new Object[] {
                        roomId,
                        "R" + index,
                        "Room " + index,
                        "Description of Room " + index,
                        createdAt
                    });
        }
        jdbcTemplate.batchUpdate(INSERT_ROOMS, rows);

        // Batch counts can be unavailable when the driver rewrites inserts.
        return jdbcTemplate.queryForList(
                FIND_INSERTED_ROOM_IDS, UUID.class, new SqlArrayValue("uuid", roomIds.toArray()));
    }
}
