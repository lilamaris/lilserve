package com.lilamaris.lilserve.reservation.seed;

import jakarta.validation.constraints.Positive;
import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;

/**
 * Reservation seed settings bound from the {@code lilserve.seed} prefix.
 *
 * @param enabled whether to register the seeding beans, defaults to false
 * @param roomNum the number of rooms to seed, defaults to 1,000
 * @param seatNum the number of seats per new room, defaults to 100
 * @param scheduleStart the start of the first daily slot, defaults to 08:00
 * @param scheduleEnd the end of the last daily slot, defaults to 18:00
 * @param scheduleIntervalMinutes the length of each slot in minutes, defaults to 60
 */
@ConfigurationProperties("lilserve.seed")
@Validated
public record SeederProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("1000") @Positive int roomNum,
        @DefaultValue("100") @Positive int seatNum,
        @DefaultValue("08:00") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
                LocalTime scheduleStart,
        @DefaultValue("18:00") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime scheduleEnd,
        @DefaultValue("60") @Positive int scheduleIntervalMinutes) {}
