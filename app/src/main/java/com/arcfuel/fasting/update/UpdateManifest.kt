package com.arcfuel.fasting.update

import org.json.JSONObject

/** The `version.json` file published next to each APK release. */
data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
) {
    fun isNewerThan(installedVersionCode: Long): Boolean = versionCode > installedVersionCode
}

object UpdateManifest {
    const val LATEST_URL =
        "https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest/download/version.json"

    /** Throws [org.json.JSONException] or [IllegalArgumentException] when the file is malformed. */
    fun parse(text: String): UpdateInfo {
        val json = JSONObject(text)
        val apkUrl = json.getString("apkUrl")
        require(apkUrl.startsWith("https://")) { "Update link must use https." }
        return UpdateInfo(
            versionCode = json.getLong("versionCode"),
            versionName = json.getString("versionName"),
            apkUrl = apkUrl,
        )
    }
}
