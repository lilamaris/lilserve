package com.lilamaris.lilserve.reservation.seed;

import com.lilamaris.lilserve.reservation.application.model.id.IdGenerator;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SeederProperties.class)
@ConditionalOnProperty(prefix = "lilserve.seed", value = "enabled", havingValue = "true")
public class SeederConfiguration {
    @Bean
    RoomSeeder roomSeeder(JdbcTemplate jdbcTemplate, IdGenerator<UUID> uuidGenerator) {
        return new RoomSeeder(jdbcTemplate, uuidGenerator);
    }

    @Bean
    SeatSeeder seatSeeder(
            JdbcTemplate jdbcTemplate,
            SeederProperties properties,
            IdGenerator<UUID> uuidGenerator) {
        return new SeatSeeder(jdbcTemplate, properties, uuidGenerator);
    }

    @Bean
    ScheduleSeeder scheduleSeeder(
            JdbcTemplate jdbcTemplate,
            SeederProperties properties,
            IdGenerator<UUID> uuidGenerator) {
        return new ScheduleSeeder(jdbcTemplate, properties, uuidGenerator);
    }

    @Bean
    ReservationServiceSeeder reservationServiceSeeder(
            RoomSeeder roomSeeder,
            SeatSeeder seatSeeder,
            ScheduleSeeder scheduleSeeder,
            SeederProperties properties,
            Clock clock) {
        return new ReservationServiceSeeder(
                roomSeeder, seatSeeder, scheduleSeeder, properties, clock);
    }

    @Bean
    ApplicationRunner reservationSeedRunner(Seeder seeder) {
        return args -> seeder.seed();
    }
}
