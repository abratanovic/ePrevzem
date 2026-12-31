package si.mentis.eprevzemmobile.data.route

import eprevzemmobile.composeapp.generated.resources.Res

internal suspend fun readRouteFile(name: String): String =
    Res.readBytes("files/route/$name").decodeToString()
