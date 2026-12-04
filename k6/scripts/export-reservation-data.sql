WITH active_seats AS (
    SELECT room_id, json_agg(id ORDER BY code) AS seat_ids
    FROM seat
    WHERE deleted_at IS NULL
    GROUP BY room_id
),
active_schedules AS (
    SELECT room_id,
           json_agg(
               json_build_object(
                   'scheduleId', id,
                   'dayOfWeek', day_of_week,
                   'startAt', start_at,
                   'endAt', end_at
               ) ORDER BY day_of_week, start_at, id
           ) AS schedules
    FROM schedule
    WHERE deleted_at IS NULL
    GROUP BY room_id
)
SELECT COALESCE(
    json_agg(
        json_build_object(
            'roomId', room.id,
            'roomCode', room.code,
            'seatIds', active_seats.seat_ids,
            'schedules', active_schedules.schedules
        ) ORDER BY room.code
    ),
    '[]'::json
)
FROM room
JOIN active_seats ON active_seats.room_id = room.id
JOIN active_schedules ON active_schedules.room_id = room.id
WHERE room.deleted_at IS NULL;
