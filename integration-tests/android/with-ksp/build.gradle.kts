plugins {
    id("com.android.library")
    alias(libs.plugins.ksp)
}

val fixtures = rootDir.resolve("integration-tests/android/fixtures/src")

android {
    namespace = "org.example.android"
    compileSdk = 36
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets {
        getByName("main").kotlin.directories.add(fixtures.resolve("main/kotlin").path)
        getByName("test").kotlin.directories.add(fixtures.resolve("test/kotlin").path)
    }
}

dependencies {
    ksp(project(":"))
    ksp(libs.lynx.processor)
    ksp(libs.eventbus.annotation.processor)
    ksp(libs.arouter.compiler)
    compileOnly(libs.lynx)
    // for @Keep in the code Lynx generates
    compileOnly(libs.androidx.annotation)
    implementation(libs.eventbus.android)
    // ARouter's processor looks up the support library's Fragment, which its runtime brings along
    compileOnly(libs.arouter.api)
    testImplementation(libs.arouter.api) { exclude(group = "com.android.support") }
    testImplementation(libs.lynx)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

ksp {
    arg("eventBusIndex", "org.example.android.events.AndroidEventIndex")
    arg("AROUTER_MODULE_NAME", "shop")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

extra["compareWithKapt.variant"] = "debug"
// EventBus writes the subscriber classes in the order of a HashMap keyed by their elements
extra["compareWithKapt.filesInUndefinedLineOrder"] = setOf("org/example/android/events/AndroidEventIndex.java")

apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
