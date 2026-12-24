package dev.lescheck.app.domain.model

sealed class Reading<out T> {
    data class Available<T>(val value: T) : Reading<T>()
    data object Unavailable : Reading<Nothing>()
    data object RequiresRoot : Reading<Nothing>()
    data object Restricted : Reading<Nothing>()

    fun valueOrNull(): T? = (this as? Available)?.value

    fun label(fallback: String = "Unavailable"): String = when (this) {
        is Available -> value.toString()
        Unavailable -> "Unavailable"
        RequiresRoot -> "Requires root"
        Restricted -> "Restricted by Android"
    }
}
