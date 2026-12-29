package si.mentis.eprevzemmobile.tsp

internal fun coordinateProblem(vararg coordinates: String): String = buildString {
    appendLine("NAME : test")
    appendLine("TYPE : TSP")
    appendLine("DIMENSION: ${coordinates.size}")
    appendLine("EDGE_WEIGHT_TYPE : EUC_2D")
    appendLine("NODE_COORD_SECTION")
    coordinates.forEachIndexed { index, coordinate -> appendLine("${index + 1} $coordinate") }
    appendLine("EOF")
}

internal fun matrixProblem(vararg rows: String): String = buildString {
    appendLine("NAME: test")
    appendLine("TYPE: ATSP")
    appendLine("DIMENSION: ${rows.size}")
    appendLine("EDGE_WEIGHT_TYPE: EXPLICIT")
    appendLine("EDGE_WEIGHT_FORMAT: FULL_MATRIX")
    appendLine("EDGE_WEIGHT_SECTION")
    rows.forEach { appendLine(it) }
    appendLine("EOF")
}
