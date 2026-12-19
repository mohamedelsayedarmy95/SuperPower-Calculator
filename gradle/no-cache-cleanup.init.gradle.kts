import org.gradle.api.cache.Cleanup

// Explicit per-invocation protection for the shared Gradle user home.
// Use with -I; do not install into global init.d.
beforeSettings {
    caches {
        cleanup.set(Cleanup.DISABLED)
    }
}
settingsEvaluated {
    check(caches.cleanup.get() == Cleanup.DISABLED) {
        "SuperPower: shared-cache cleanup protection is not active"
    }
    println("SuperPower: shared-cache cleanup disabled for this invocation")
}
