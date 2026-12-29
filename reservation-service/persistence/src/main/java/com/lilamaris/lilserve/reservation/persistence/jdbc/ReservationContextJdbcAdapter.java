package com.lilamaris.lilserve.reservation.persistence.jdbc;

import com.lilamaris.lilserve.reservation.application.port.out.ReservationContext;
import com.lilamaris.lilserve.reservation.application.port.out.ReservationContextLockFindPort;
import com.lilamaris.lilserve.reservation.domain.id.RoomId;
import com.lilamaris.lilserve.reservation.domain.id.ScheduleId;
import com.lilamaris.lilserve.reservation.domain.id.SeatId;
import com.lilamaris.lilserve.reservation.persistence.jdbc.query.ReservationContextQuery;
import com.lilamaris.lilserve.reservation.persistence.jdbc.row.ReservationContextRaw;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReservationContextJdbcAdapter implements ReservationContextLockFindPort {
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public Optional<ReservationContext> findContext(
            RoomId roomId, SeatId seatId, Set<ScheduleId> scheduleIds) {
        var sql = ReservationContextQuery.FIND_SHARED_LOCK;
        var params = new MapSqlParameterSource();
        params.addValue("roomId", roomId.getValue());
        params.addValue("seatId", seatId.getValue());
        params.addValue(
                "scheduleIds",
                scheduleIds.stream()
                        .map(ScheduleId::getValue)
                        .collect(Collectors.toUnmodifiableSet()));

        var rows =
                jdbcTemplate.query(
                        sql,
                        params,
                        (rs, rowNum) ->
                                new ReservationContextRaw(
                                        rs.getObject("room_id", UUID.class),
                                        rs.getObject("seat_id", UUID.class),
                                        rs.getObject("seat_room_id", UUID.class),
                                        rs.getObject("schedule_id", UUID.class)));

        if (rows.isEmpty()) return Optional.empty();

        var first = rows.getFirst();
        if (!first.roomId().equals(first.seatRoomId())) {
            throw new IllegalArgumentException("seat must belong to room.");
        }

        if (rows.size() != scheduleIds.size()) return Optional.empty();

        var scIds =
                rows.stream()
                        .map(row -> ScheduleId.of(row.scheduleId()))
                        .collect(Collectors.toUnmodifiableSet());

        return Optional.of(
                ReservationContext.of(RoomId.of(first.roomId()), SeatId.of(first.seatId()), scIds));
    }
}
