plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "ru.neoncatrc.ofd.playground"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "ru.neoncatrc.ofd.playground"
        minSdk = 26
        // the same as Flyme Playground, so the two stands compare 1:1
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":ofd"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
