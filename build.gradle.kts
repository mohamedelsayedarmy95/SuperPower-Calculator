buildscript {
    configurations.classpath {
        // AGP 8.7.3 declares JavaPoet 1.10.0, which is present in the shared
        // cache but absent from Gradle 8.9's offline artifact index. JavaPoet
        // 1.13.0 is the indexed, ABI-compatible patch-level line cached locally.
        resolutionStrategy.force("com.squareup:javapoet:1.13.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
