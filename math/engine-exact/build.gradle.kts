// Pure-JVM exact arithmetic engine. The Kotlin JVM plugin ships inside the Kotlin Gradle
// plugin artifact the root build already loads, so it is applied by id without a new pin.
pluginManager.apply("org.jetbrains.kotlin.jvm")

extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    add("implementation", project(":math:contracts"))
    add("implementation", project(":math:parser"))
    add("testImplementation", libs.junit)
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    useJUnit()
}

dependencyLocking {
    lockAllConfigurations()
}
