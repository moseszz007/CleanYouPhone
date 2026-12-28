package com.gathin.phonehome.data.model

/**
 * Pure badge rules: decides which active status-bar notifications count towards an app badge.
 * Flag values mirror [android.app.Notification] constants so the rules are JVM-testable.
 */
object NotificationBadgeRules {
    const val FLAG_ONGOING_EVENT = 0x00000002
    const val FLAG_FOREGROUND_SERVICE = 0x00000040
    const val FLAG_GROUP_SUMMARY = 0x00000200

    fun counts(packageName: String, flags: Int, ownerPackage: String): Boolean {
        if (packageName == ownerPackage) return false
        if (flags and FLAG_GROUP_SUMMARY != 0) return false
        if (flags and FLAG_ONGOING_EVENT != 0) return false
        if (flags and FLAG_FOREGROUND_SERVICE != 0) return false
        return true
    }

    /** Counts visible notifications per package, skipping the listener's own package and non-badgeable flags. */
    fun badges(notifications: List<Pair<String, Int>>, ownerPackage: String): Map<String, Int> {
        val map = HashMap<String, Int>()
        for ((pkg, flags) in notifications) {
            if (!counts(pkg, flags, ownerPackage)) continue
            map[pkg] = (map[pkg] ?: 0) + 1
        }
        return map
    }
}
