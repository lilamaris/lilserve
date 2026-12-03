package com.lilamaris.lilserve.reservation.seed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Verifies that disabled seeding keeps the seed beans out of the application context. */
@DisplayName("예약 서비스 시딩 설정")
class SeederConfigurationTest {
    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(SeederConfiguration.class);
    private final ApplicationContextRunner seedProfileRunner =
            contextRunner.withInitializer(
                    context -> context.getEnvironment().setActiveProfiles("seed"));

    @Test
    @DisplayName("시딩 프로파일이 없으면 활성화 설정이 참이어도 시딩 빈을 등록하지 않는다")
    void requiresSeedProfileEvenWhenEnabled() {
        contextRunner
                .withPropertyValues("lilserve.seed.enabled=true")
                .run(
                        context -> {
                            assertThat(context).hasNotFailed();
                            assertThat(context).doesNotHaveBean(SeederConfiguration.class);
                            assertThat(context).doesNotHaveBean(ApplicationRunner.class);
                        });
    }

    @Test
    @DisplayName("활성화 설정이 없으면 시딩 빈을 등록하지 않는다")
    void doesNotRegisterSeedBeansByDefault() {
        seedProfileRunner.run(
                context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(SeederProperties.class);
                    assertThat(context).doesNotHaveBean(Seeder.class);
                    assertThat(context).doesNotHaveBean(RoomSeeder.class);
                    assertThat(context).doesNotHaveBean(SeatSeeder.class);
                    assertThat(context).doesNotHaveBean(ScheduleSeeder.class);
                    assertThat(context).doesNotHaveBean(ApplicationRunner.class);
                });
    }

    @Test
    @DisplayName("활성화 설정이 거짓이면 시딩 빈을 등록하지 않는다")
    void doesNotRegisterSeedBeansWhenDisabled() {
        seedProfileRunner
                .withPropertyValues("lilserve.seed.enabled=false")
                .run(
                        context -> {
                            assertThat(context).hasNotFailed();
                            assertThat(context).doesNotHaveBean(SeederProperties.class);
                            assertThat(context).doesNotHaveBean(Seeder.class);
                            assertThat(context).doesNotHaveBean(RoomSeeder.class);
                            assertThat(context).doesNotHaveBean(SeatSeeder.class);
                            assertThat(context).doesNotHaveBean(ScheduleSeeder.class);
                            assertThat(context).doesNotHaveBean(ApplicationRunner.class);
                        });
    }
}
