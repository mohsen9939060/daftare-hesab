package ir.daftarehesab.app.core.diag

/**
 * Turns a crash into a short text the person can send to support. Pure Kotlin so it can be tested.
 *
 * Exception messages are left out on purpose: they can quote database values such as customer
 * names, phone numbers or amounts. Class names and code locations are enough to find the fault.
 */
object CrashReport {

    private const val MAX_CAUSES = 5
    private const val MAX_FRAMES = 30

    /** Facts about the build and the phone. Nothing here identifies the person or their customers. */
    data class Environment(
        val appVersion: String,
        val androidRelease: String,
        val sdk: Int,
        val device: String,
        val time: String,
    )

    fun build(environment: Environment, error: Throwable): String = buildString {
        appendLine("Daftare Hesab ${environment.appVersion}")
        appendLine("Android ${environment.androidRelease} (SDK ${environment.sdk}), ${environment.device}")
        appendLine("Time: ${environment.time}")

        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < MAX_CAUSES) {
            appendLine()
            appendLine((if (depth == 0) "" else "Caused by: ") + current.javaClass.name)
            val frames = current.stackTrace
            frames.take(MAX_FRAMES).forEach { appendLine("    at $it") }
            if (frames.size > MAX_FRAMES) appendLine("    ... ${frames.size - MAX_FRAMES} more")
            current = current.cause
            depth++
        }
    }
}
