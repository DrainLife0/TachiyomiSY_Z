plugins {
    alias(mihonx.plugins.android.application)
}

android {
    namespace = "eu.kanade.tachiyomi.extension.all.test"

    defaultConfig {
        applicationId = "eu.kanade.tachiyomi.extension.all.test"
        versionCode = 1
        versionName = "1.6.1"
    }

    // The content warning belongs to the whole extension, so adult sources need their own APK.
    flavorDimensions += "content"
    productFlavors {
        create("safe") {
            manifestPlaceholders += mapOf("name" to "Test", "factory" to "SafeTestSources", "contentWarning" to 0)
        }
        create("adult") {
            applicationIdSuffix = ".adult"
            manifestPlaceholders += mapOf("name" to "Test Adult", "factory" to "AdultTestSources", "contentWarning" to 2)
        }
    }
}

// The app provides these. A second copy of Kotlin would make the sources incompatible with it.
configurations.configureEach {
    if (name.endsWith("RuntimeClasspath")) exclude(group = "org.jetbrains.kotlin")
}

dependencies {
    compileOnly(project(":source-api"))
    compileOnly(project(":core:common"))
    compileOnly(libs.injekt)
    compileOnly(libs.rxJava)
    compileOnly(libs.kotlinx.serialization.json)
}
