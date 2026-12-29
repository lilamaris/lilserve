package com.lilamaris.lilserve.reservation.persistence.jdbc.query;

public class ReservationContextQuery {
    public static final String FIND_SHARED_LOCK =
            """
            SELECT
                r.id AS room_id,
                s.id AS seat_id,
                s.room_id AS seat_room_id,
                sc.id AS schedule_id
            FROM room r
            JOIN seat s
                ON s.id = :seatId
            JOIN schedule sc
                ON sc.room_id = r.id
            WHERE r.id = :roomId
                AND s.id = :seatId
                AND sc.id IN (:scheduleIds)
                AND r.deleted_at IS NULL
                AND s.deleted_at IS NULL
                AND sc.deleted_at IS NULL
            FOR SHARE OF r, s, sc""";
}
