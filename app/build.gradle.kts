import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.superpowercalculator.app"
    compileSdk = 35
    buildToolsVersion = "34.0.0"

    defaultConfig {
        applicationId = "com.superpowercalculator.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":math:contracts"))
    implementation(project(":math:engine-exact"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)

    constraints {
        // activity-compose 1.9.3 pulls the Lifecycle 2.8.3 atomic group, whose
        // offline artifact closure is incomplete. Align that same atomic group
        // to the fully cached patch release 2.8.7 without using it directly.
        implementation(libs.androidx.lifecycle.runtime.ktx)
    }

    testImplementation(libs.junit)
}

dependencyLocking {
    lockAllConfigurations()
}

val mergedDebugManifestFile = layout.buildDirectory.file(
    "intermediates/packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml",
)
val mergedReleaseManifestFile = layout.buildDirectory.file(
    "intermediates/packaged_manifests/release/processReleaseManifestForPackage/AndroidManifest.xml",
)

tasks.withType<Test>().configureEach {
    dependsOn("processDebugManifestForPackage", "processReleaseManifestForPackage")
    inputs.file(mergedDebugManifestFile)
        .withPropertyName("mergedDebugManifest")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(mergedReleaseManifestFile)
        .withPropertyName("mergedReleaseManifest")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("superpower.mergedDebugManifest", mergedDebugManifestFile.get().asFile.absolutePath)
    systemProperty("superpower.mergedReleaseManifest", mergedReleaseManifestFile.get().asFile.absolutePath)
    // Each variant's unit tests are told which BuildConfig they must be running against.
    if (name == "testDebugUnitTest") systemProperty("superpower.expectedBuildType", "debug")
    if (name == "testReleaseUnitTest") systemProperty("superpower.expectedBuildType", "release")
}
