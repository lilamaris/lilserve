package com.lilamaris.lilserve.reservation.seed;

import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates reservation data seeding in one transaction. Each batch passes the IDs returned by
 * {@link RoomSeeder} to the seat and schedule seeders.
 */
@RequiredArgsConstructor
public class ReservationServiceSeeder implements Seeder {
    private static final int ROOM_BATCH_SIZE = 100;

    private final RoomSeeder roomSeeder;
    private final SeatSeeder seatSeeder;
    private final ScheduleSeeder scheduleSeeder;
    private final SeederProperties properties;
    private final Clock clock;

    /**
     * {@inheritDoc}
     *
     * <p>All rows created by this run share a timestamp from the application clock.
     */
    @Override
    @Transactional
    public void seed() {
        var createdAt = OffsetDateTime.now(clock);
        int roomIndex = 0;
        while (roomIndex < properties.roomNum()) {
            int batchSize = Math.min(ROOM_BATCH_SIZE, properties.roomNum() - roomIndex);
            var roomIds = roomSeeder.seed(roomIndex, batchSize, createdAt);
            if (!roomIds.isEmpty()) {
                seatSeeder.seed(roomIds, createdAt);
                scheduleSeeder.seed(roomIds, createdAt);
            }
            roomIndex += batchSize;
        }
    }
}
