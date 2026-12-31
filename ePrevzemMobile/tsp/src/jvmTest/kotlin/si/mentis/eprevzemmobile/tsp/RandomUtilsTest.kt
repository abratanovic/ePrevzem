package si.mentis.eprevzemmobile.tsp

import java.util.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class RandomUtilsTest {

    @Test
    fun numbers_match_java_util_random_for_the_same_seed() {
        for (seed in listOf(0L, 1L, 123L, -5L, 1_798_520_000_000L, Long.MIN_VALUE)) {
            val java = Random(seed)
            RandomUtils.setSeed(seed)
            repeat(1_000) {
                assertEquals(java.nextDouble(), RandomUtils.nextDouble())
                assertEquals(java.nextInt(29), RandomUtils.nextInt(29))
                assertEquals(java.nextInt(64), RandomUtils.nextInt(64))
                // A huge bound makes java.util.Random discard and redraw numbers.
                assertEquals(java.nextInt(1_500_000_000), RandomUtils.nextInt(1_500_000_000))
                assertEquals(5 + java.nextInt(7), RandomUtils.nextInt(5, 12))
            }
            assertEquals(seed, RandomUtils.getSeed())
        }
    }
}
