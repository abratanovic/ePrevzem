package si.mentis.eprevzemmobile.core.designsystem.components.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineSimplifierTest {

    private fun point(latitude: Double, longitude: Double) = EMapPoint(latitude, longitude)

    @Test
    fun points_on_a_straight_line_are_removed_and_corners_stay() {
        val corner = point(46.0, 15.1)
        val line = listOf(point(46.0, 15.0), point(46.0, 15.05), corner, point(46.05, 15.1), point(46.1, 15.1))

        assertEquals(listOf(line.first(), corner, line.last()), line.simplified(10.0))
    }

    @Test
    fun a_road_there_and_back_keeps_its_far_end() {
        val start = point(46.0, 15.0)
        val farEnd = point(46.0, 15.2)

        assertEquals(
            listOf(start, farEnd, start),
            listOf(start, point(46.0, 15.1), farEnd, point(46.0, 15.1), start).simplified(10.0),
        )
    }

    @Test
    fun a_long_round_trip_keeps_its_shape_with_far_fewer_points() {
        val circle = List(100_001) {
            val angle = it % 100_000 * 2 * PI / 100_000
            point(46.0 + 0.5 * sin(angle), 15.0 + 0.5 * cos(angle))
        }

        val simplified = circle.simplified(100.0)

        assertEquals(circle.first(), simplified.first())
        assertEquals(circle.last(), simplified.last())
        assertTrue(simplified.size in 20..200, "was ${simplified.size}")
        assertTrue(simplified.maxOf { it.latitude } > 46.49 && simplified.minOf { it.latitude } < 45.51)
    }

    @Test
    fun short_lines_stay_as_they_are() {
        val two = listOf(point(46.0, 15.0), point(46.0, 15.0))
        assertEquals(emptyList(), emptyList<EMapPoint>().simplified(10.0))
        assertEquals(two, two.simplified(10.0))
    }
}
