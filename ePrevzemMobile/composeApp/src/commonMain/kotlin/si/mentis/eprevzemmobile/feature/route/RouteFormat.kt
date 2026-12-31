package si.mentis.eprevzemmobile.feature.route

import kotlin.math.roundToLong

/** For example "850 m", "12,4 km" or "1.543 km". */
internal fun formatDistance(meters: Double): String {
    val wholeMeters = meters.roundToLong()
    val tenths = (meters / 100).roundToLong()
    return when {
        wholeMeters < 1000 -> "$wholeMeters m"
        tenths < 1000 -> "${tenths / 10},${tenths % 10} km"
        else -> "${withThousands((meters / 1000).roundToLong())} km"
    }
}

/** For example "45 min" or "27 h 14 min". */
internal fun formatDuration(seconds: Double): String {
    val minutes = (seconds / 60).roundToLong()
    return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
}

private fun withThousands(number: Long): String =
    number.toString().reversed().chunked(3).joinToString(".").reversed()
