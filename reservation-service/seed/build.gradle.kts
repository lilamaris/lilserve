plugins { id("spring.base") }

group = "com.lilamaris.lilserve"

version = "0.0.1-SNAPSHOT"

dependencies {
    implementation(libs.spring.boot.starter.validation)
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation(project(":reservation-service:application"))
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(testFixtures(project(":reservation-service:persistence")))
    testRuntimeOnly(libs.postgresql)
    testRuntimeOnly(libs.spring.boot.starter.flyway)
    testRuntimeOnly(libs.flyway.database.postgresql)
    testRuntimeOnly(project(":reservation-service:domain"))
}
