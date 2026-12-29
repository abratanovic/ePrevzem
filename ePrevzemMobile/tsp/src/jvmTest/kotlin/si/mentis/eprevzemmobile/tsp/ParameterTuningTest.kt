package si.mentis.eprevzemmobile.tsp

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParameterTuningTest {

    @Test
    fun result_holds_average_best_and_sample_standard_deviation() {
        val result = TuningResult(Settings(50, 0.8, 0.1), lengths = listOf(10.0, 14.0, 12.0))

        assertEquals(12.0, result.average)
        assertEquals(10.0, result.best)
        assertEquals(2.0, result.standardDeviation)
        assertEquals(0.0, TuningResult(Settings(50, 0.8, 0.1), lengths = listOf(10.0)).standardDeviation)
    }

    @Test
    fun every_setting_is_run_with_all_repetitions_and_sorted_by_average() {
        val grid = listOf(Settings(3, 0.0, 0.05), Settings(50, 0.8, 0.5), Settings(10, 1.0, 0.1))

        val results = compareSettings(loadProblemText("bays29"), grid, repetitions = 3)

        assertEquals(grid.toSet(), results.map { it.settings }.toSet())
        assertTrue(results.all { it.lengths.size == 3 && it.best >= 2020.0 })
        assertEquals(results.sortedBy { it.average }, results)
        assertEquals(results.map { it.lengths }, compareSettings(loadProblemText("bays29"), grid, 3).map { it.lengths })
    }

    @Test
    fun csv_has_a_header_and_one_line_per_setting() {
        val results = listOf(TuningResult(Settings(50, 0.95, 0.1), lengths = listOf(10.0, 14.0, 12.0)))

        assertEquals(
            "problem,population,crossover,mutation,runs,average,best,standard_deviation\n" +
                "lockers,50,0.95,0.1,3,12.00,10.00,2.00\n",
            toCsv("lockers", results),
        )
    }

    @Test
    fun problem_can_be_loaded_from_a_file_outside_the_module() {
        val file = File.createTempFile("lockers", ".tsp")
        try {
            file.writeText(loadProblemText("bays29"))
            assertEquals(29, loadProblem(file.path).numberOfCities)
        } finally {
            file.delete()
        }
    }
}
