package si.mentis.eprevzemmobile.core.designsystem.components.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

private const val METERS_PER_DEGREE = 111_320.0

/**
 * The same line with fewer points (Douglas-Peucker): no removed point is farther
 * than [toleranceMeters] from the result. A tour of all lockers has about 100,000
 * points, which is too many to draw in every frame.
 */
internal fun List<EMapPoint>.simplified(toleranceMeters: Double): List<EMapPoint> {
    if (size < 3) return this
    // Flat coordinates in meters are exact enough for a country-sized line.
    val metersPerLongitude = METERS_PER_DEGREE * cos(first().latitude * PI / 180)
    val x = DoubleArray(size) { this[it].longitude * metersPerLongitude }
    val y = DoubleArray(size) { this[it].latitude * METERS_PER_DEGREE }

    /** Distance to the segment and not to the endless line, because a round trip ends where it starts. */
    fun distanceToSegment(point: Int, from: Int, to: Int): Double {
        val dx = x[to] - x[from]
        val dy = y[to] - y[from]
        val lengthSquared = dx * dx + dy * dy
        val along = if (lengthSquared == 0.0) {
            0.0
        } else {
            (((x[point] - x[from]) * dx + (y[point] - y[from]) * dy) / lengthSquared).coerceIn(0.0, 1.0)
        }
        return hypot(x[point] - x[from] - along * dx, y[point] - y[from] - along * dy)
    }

    val keep = BooleanArray(size)
    keep[0] = true
    keep[lastIndex] = true
    // An own stack instead of recursion, which could overflow on long lines.
    val sections = ArrayDeque(listOf(0 to lastIndex))
    while (sections.isNotEmpty()) {
        val (from, to) = sections.removeLast()
        val farthest = (from + 1 until to).maxByOrNull { distanceToSegment(it, from, to) } ?: continue
        if (distanceToSegment(farthest, from, to) > toleranceMeters) {
            keep[farthest] = true
            sections.addLast(from to farthest)
            sections.addLast(farthest to to)
        }
    }
    return filterIndexed { index, _ -> keep[index] }
}
