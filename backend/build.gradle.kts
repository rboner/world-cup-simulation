plugins {
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
    java
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-websocket")

    implementation("com.h2database:h2")
    implementation("org.flywaydb:flyway-core")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.assertj:assertj-core")
}

// Bundle the Vite-built frontend into the Spring Boot jar's static/ resources.
val frontendDir = rootProject.file("frontend")
val frontendDist = frontendDir.resolve("dist")
val staticTarget = layout.projectDirectory.dir("src/main/resources/static")

val bundleFrontend by tasks.registering(Exec::class) {
    group = "build"
    description = "Run `npm run build` inside frontend/ to populate dist."
    workingDir = frontendDir
    commandLine("npm", "run", "build")
    inputs.files(frontendDir.resolve("src"))
        .ignoreEmptyDirectories()
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    inputs.files(frontendDir.resolve("package.json"),
                 frontendDir.resolve("package-lock.json"),
                 frontendDir.resolve("vite.config.ts"),
                 frontendDir.resolve("tailwind.config.cjs"),
                 frontendDir.resolve("postcss.config.cjs"),
                 frontendDir.resolve("index.html"))
    outputs.dir(frontendDist)
}

val copyFrontendToStatic by tasks.registering(Copy::class) {
    group = "build"
    description = "Copy frontend/dist into backend's static/ resources."
    dependsOn(bundleFrontend)
    from(frontendDist)
    into(staticTarget)
    doFirst { staticTarget.asFile.deleteRecursively() }
}

tasks.named("processResources") {
    dependsOn(copyFrontendToStatic)
}

tasks.named("clean") {
    doLast {
        staticTarget.asFile.deleteRecursively()
    }
}

