package com.lilamaris.lilserve.reservation.seed;

import com.lilamaris.lilserve.reservation.application.model.id.IdGenerator;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Binds {@link SeederProperties} and registers the seeders and startup runner when the {@code seed}
 * profile is active and {@code lilserve.seed.enabled} is set to {@code true}.
 */
@Configuration(proxyBeanMethods = false)
@Profile("seed")
@EnableConfigurationProperties(SeederProperties.class)
@ConditionalOnProperty(prefix = "lilserve.seed", value = "enabled", havingValue = "true")
public class SeederConfiguration {
    /**
     * Creates the seeder for batches of rooms.
     *
     * @param jdbcTemplate the template used to insert rooms
     * @param uuidGenerator the generator for room identifiers
     * @return the room seeder
     */
    @Bean
    RoomSeeder roomSeeder(JdbcTemplate jdbcTemplate, IdGenerator<UUID> uuidGenerator) {
        return new RoomSeeder(jdbcTemplate, uuidGenerator);
    }

    /**
     * Creates the seeder for seats in the newly inserted rooms.
     *
     * @param jdbcTemplate the template used to read room codes and insert seats
     * @param properties the settings defining the number of seats per room
     * @param uuidGenerator the generator for seat identifiers
     * @return the seat seeder
     */
    @Bean
    SeatSeeder seatSeeder(
            JdbcTemplate jdbcTemplate,
            SeederProperties properties,
            IdGenerator<UUID> uuidGenerator) {
        return new SeatSeeder(jdbcTemplate, properties, uuidGenerator);
    }

    /**
     * Creates the seeder for weekly schedules in the newly inserted rooms.
     *
     * @param jdbcTemplate the template used to insert schedules
     * @param properties the settings defining the daily window and slot duration
     * @param uuidGenerator the generator for schedule identifiers
     * @return the schedule seeder
     */
    @Bean
    ScheduleSeeder scheduleSeeder(
            JdbcTemplate jdbcTemplate,
            SeederProperties properties,
            IdGenerator<UUID> uuidGenerator) {
        return new ScheduleSeeder(jdbcTemplate, properties, uuidGenerator);
    }

    /**
     * Creates the seeder that runs room, seat, and schedule seeding in one transaction.
     *
     * @param roomSeeder the seeder that provides the newly inserted room IDs
     * @param seatSeeder the seeder for seats in those rooms
     * @param scheduleSeeder the seeder for weekly schedules in those rooms
     * @param properties the settings defining the number of rooms to seed
     * @param clock the clock used for creation timestamps
     * @return the reservation service seeder
     */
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

    /**
     * Creates the runner that invokes seeding at application startup.
     *
     * @param seeder the seeder to invoke
     * @return the startup runner
     */
    @Bean
    ApplicationRunner reservationSeedRunner(Seeder seeder) {
        return args -> seeder.seed();
    }
}
