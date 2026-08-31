plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Deliberately a pure Kotlin/JVM module, not an Android library: domain
// models and repository interfaces must not depend on Retrofit DTOs or Room
// entities. `data/` maps between them; `domain/` stays framework-agnostic
// and trivially unit-testable.

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(kotlin("stdlib"))
    // Flow is used by repository interfaces (e.g. AuthRepository.authState)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
}
