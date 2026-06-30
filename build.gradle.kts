plugins {
  kotlin("jvm") version "2.4.0"
}

group = "coroutine"
version = "0.0.2"

repositories {
  mavenCentral()
}

dependencies {
  implementation ("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
  implementation("org.apache.kafka:kafka-clients:4.3.1")
  implementation("io.github.oshai:kotlin-logging-jvm:7.0.7")
  runtimeOnly("ch.qos.logback:logback-classic:1.5.18")

  testImplementation(platform("org.junit:junit-bom:6.0.3"))
  testImplementation("org.junit.jupiter:junit-jupiter")
  testImplementation("org.assertj:assertj-core:3.27.7")
  testImplementation("org.mockito.kotlin:mockito-kotlin:6.2.3")
  testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
  useJUnitPlatform()
}

kotlin {
  jvmToolchain(25)
}
