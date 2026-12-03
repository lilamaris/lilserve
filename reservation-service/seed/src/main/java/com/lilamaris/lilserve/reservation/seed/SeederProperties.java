package com.lilamaris.lilserve.reservation.seed;

import jakarta.validation.constraints.Positive;
import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;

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
