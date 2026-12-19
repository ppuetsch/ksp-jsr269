plugins {
    id("com.android.library")
    id("com.android.legacy-kapt")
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
    kapt(libs.lynx.processor)
    kapt(libs.eventbus.annotation.processor)
    kapt(libs.arouter.compiler)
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

kapt {
    arguments {
        arg("eventBusIndex", "org.example.android.events.AndroidEventIndex")
        arg("AROUTER_MODULE_NAME", "shop")
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
