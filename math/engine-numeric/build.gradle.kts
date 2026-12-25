// Pure-JVM scientific kernel. Existing root Kotlin plugin and pinned JUnit only.
pluginManager.apply("org.jetbrains.kotlin.jvm")

extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        // Keep generated lambdas/SAM and concatenation on API24-compatible JVM forms.
        freeCompilerArgs.addAll("-Xlambdas=class", "-Xsam-conversions=class", "-Xstring-concat=inline")
    }
}

extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    add("implementation", project(":math:contracts"))
    add("testImplementation", project(":math:engine-exact"))
    add("testImplementation", libs.junit)
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    useJUnit()
}

dependencyLocking {
    lockAllConfigurations()
}
