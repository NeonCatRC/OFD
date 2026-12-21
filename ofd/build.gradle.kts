plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

group = "ru.neoncatrc"
version = "0.1.0-beta.2-dev"

android {
    namespace = "ru.neoncatrc.ofd"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    resourcePrefix = "ofd_"

    defaultConfig {
        // Flyme 7 phones run Android 8 and 9
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    api(platform(libs.kotlin.bom))
    api(libs.androidx.appcompat)
    implementation(libs.androidx.dynamicanimation)
    // OfdRecyclerView extends it: apps get it with OFD
    api(libs.androidx.recyclerview)
    // settings screens (OfdPreferenceFragment) are built on it
    api(libs.androidx.preference)
    testImplementation(libs.junit)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = "ofd"
            version = project.version.toString()
            pom {
                name.set("OFD")
                description.set("Android UI components inspired by Flyme, implemented independently.")
            }
            afterEvaluate {
                from(components["release"])
            }
        }
    }
    repositories {
        maven {
            name = "beta"
            url = uri(rootProject.layout.buildDirectory.dir("repository"))
        }
    }
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.register<Zip>("bundleReleaseRepository") {
    group = "publishing"
    description = "Publishes the release AAR and packages its versioned Maven repository."
    dependsOn("publishReleasePublicationToBetaRepository")
    from(rootProject.layout.buildDirectory.dir("repository")) {
        include("ru/neoncatrc/ofd/${project.version}/**")
        into("ofd-maven")
    }
    archiveFileName.set("ofd-${project.version}-maven.zip")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("distributions"))
}
