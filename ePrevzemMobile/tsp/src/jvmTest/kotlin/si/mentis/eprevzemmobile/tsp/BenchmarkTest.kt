package si.mentis.eprevzemmobile.tsp

import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BenchmarkTest {

    @Test
    fun every_repetition_gives_its_own_result() {
        RandomUtils.setSeed(123)

        val distances = runBenchmark("bays29", repetitions = 5)

        assertEquals(5, distances.size)
        assertTrue(distances.all { it >= 2020.0 })
        assertTrue(distances.distinct().size > 1)
    }

    @Test
    fun results_are_saved_one_per_line() {
        val folder = createTempDirectory().toFile()
        try {
            val file = saveResults(folder, "bays29", listOf(2100.0, 2050.0))

            assertEquals("mentis_bays29.txt", file.name)
            assertEquals("2100.00000000000000000000\n2050.00000000000000000000", file.readText())
        } finally {
            folder.deleteRecursively()
        }
    }
}
