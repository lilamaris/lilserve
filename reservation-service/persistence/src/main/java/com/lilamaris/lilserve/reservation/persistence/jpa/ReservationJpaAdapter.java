package com.lilamaris.lilserve.reservation.persistence.jpa;

import com.lilamaris.lilserve.reservation.application.port.out.ReservationFindPort;
import com.lilamaris.lilserve.reservation.application.port.out.ReservationSavePort;
import com.lilamaris.lilserve.reservation.domain.Reservation;
import com.lilamaris.lilserve.reservation.domain.id.ReservationId;
import com.lilamaris.lilserve.reservation.persistence.jpa.repository.ReservationRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Implements reservation persistence ports using Spring Data JPA within the caller's transaction.
 */
@Component
@RequiredArgsConstructor
public class ReservationJpaAdapter implements ReservationSavePort, ReservationFindPort {
    private final ReservationRepository repository;
    private final EntityManager em;

    /** {@inheritDoc} */
    @Override
    public void save(Reservation reservation) {
        // repository.save(reservation);
        em.persist(reservation);
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Reservation> findNotStartedById(ReservationId reservationId, Instant now) {
        return repository.findNotStartedById(reservationId, now);
    }
}
