package com.lilamaris.lilserve.reservation.persistence.jdbc.row;

import java.util.UUID;

public record ReservationContextRaw(UUID roomId, UUID seatId, UUID seatRoomId, UUID scheduleId) {}
