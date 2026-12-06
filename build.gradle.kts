// Gradle build for the Casio MS-80VER II style calculator (JavaFX desktop app).
// Java 11 source level on the JDK 21 toolchain, JavaFX 21 via the openjfx plugin,
// classpath (no module-info.java), JUnit 5 for headless domain tests.

plugins {
    java
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "calculator"
version = "0.1.0"

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

javafx {
    version = "21"
    modules = listOf("javafx.controls", "javafx.fxml")
}

application {
    mainClass.set("calculator.Main")
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}
