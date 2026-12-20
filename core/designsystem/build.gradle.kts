import com.android.build.api.dsl.LibraryExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

// Instrument design-system module. Reuses the already-pinned AGP 8.7.3 and Kotlin 2.1.0
// plugin implementations from the root buildscript classpath without introducing any new
// plugin marker coordinate or verification-metadata change.
pluginManager.apply("com.android.library")
pluginManager.apply("org.jetbrains.kotlin.android")
pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

extensions.configure<LibraryExtension> {
    namespace = "com.superpowercalculator.designsystem"
    compileSdk = 35
    buildToolsVersion = "34.0.0"

    defaultConfig {
        minSdk = 24
    }

    buildFeatures {
        compose = true
        buildConfig = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

extensions.configure<KotlinAndroidProjectExtension> {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    add("implementation", platform(libs.androidx.compose.bom))
    add("implementation", libs.androidx.compose.ui)
    add("implementation", libs.androidx.compose.foundation.layout)
    add("implementation", libs.androidx.compose.material3)

    constraints {
        // Align transitive AndroidX versions to the exact already-pinned, already-locked
        // closure verified in :app so offline strict verification never probes unpinned older
        // transitive metadata versions (activity 1.8.2, core-ktx 1.9.0, concurrent-futures 1.0.0).
        add("implementation", libs.androidx.activity.compose)
        add("implementation", "androidx.activity:activity:1.9.3")
        add("implementation", "androidx.activity:activity-ktx:1.9.3")
        add("implementation", "androidx.core:core-ktx:1.13.1")
        add("implementation", "androidx.concurrent:concurrent-futures:1.1.0")
        add("implementation", libs.androidx.lifecycle.runtime.ktx)
    }

    add("testImplementation", libs.junit)
}

dependencyLocking {
    lockAllConfigurations()
}
