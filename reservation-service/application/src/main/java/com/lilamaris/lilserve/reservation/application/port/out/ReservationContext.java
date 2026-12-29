package com.lilamaris.lilserve.reservation.application.port.out;

import com.lilamaris.lilserve.reservation.domain.id.RoomId;
import com.lilamaris.lilserve.reservation.domain.id.ScheduleId;
import com.lilamaris.lilserve.reservation.domain.id.SeatId;
import java.util.Set;

public record ReservationContext(RoomId roomId, SeatId seatId, Set<ScheduleId> scheduleIds) {
    public ReservationContext {
        scheduleIds = Set.copyOf(scheduleIds);
    }

    public static ReservationContext of(RoomId roomId, SeatId seatId, Set<ScheduleId> scheduleIds) {
        return new ReservationContext(roomId, seatId, scheduleIds);
    }
}
