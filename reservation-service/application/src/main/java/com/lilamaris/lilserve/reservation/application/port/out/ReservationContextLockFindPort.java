package com.lilamaris.lilserve.reservation.application.port.out;

import com.lilamaris.lilserve.reservation.domain.id.RoomId;
import com.lilamaris.lilserve.reservation.domain.id.ScheduleId;
import com.lilamaris.lilserve.reservation.domain.id.SeatId;
import java.util.Optional;
import java.util.Set;

public interface ReservationContextLockFindPort {
    Optional<ReservationContext> findContext(
            RoomId roomId, SeatId seatId, Set<ScheduleId> scheduleIds);
}
