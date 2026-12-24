package com.gathin.phonehome.data.model

/**
 * Rules for choosing one launcher entry per Android package.
 *
 * Some system packages expose several launcher activity aliases (for example a
 * combined Phone/Contacts package). Launcher settings store package names, so
 * the launcher keeps a single entry per package; when a package has a preferred
 * alias (such as the default dialer), that alias wins over alphabetical order.
 */
object AppAliasPolicy {
    fun <T> pickOnePerPackage(
        items: List<T>,
        packageName: (T) -> String,
        activityName: (T) -> String,
        preferredActivity: Map<String, Set<String>>
    ): List<T> {
        val chosen = LinkedHashMap<String, T>()
        for (item in items) {
            val pkg = packageName(item)
            val current = chosen[pkg]
            if (current == null) {
                chosen[pkg] = item
            } else {
                val preferred = preferredActivity[pkg].orEmpty()
                if (activityName(item) in preferred && activityName(current) !in preferred) {
                    chosen[pkg] = item
                }
            }
        }
        return chosen.values.toList()
    }
}
