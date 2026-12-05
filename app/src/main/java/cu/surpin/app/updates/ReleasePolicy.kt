package cu.surpin.app.updates

import com.google.gson.JsonParser
import java.math.BigInteger

/** Only stable, fully published releases carrying the expected APK are offered. */
object ReleasePolicy {
    private val versionPattern = Regex("^(?:v)?(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)$")
    private fun version(value: String): List<BigInteger>? {
        val match = versionPattern.matchEntire(value) ?: return null
        if (value.length > 40) return null
        return match.groupValues.drop(1).map(::BigInteger)
    }
    fun isNewer(candidate: String, installed: String): Boolean {
        val remote = version(candidate) ?: return false
        val local = version(installed) ?: return false
        for (index in 0..2) {
            val comparison = remote[index].compareTo(local[index])
            if (comparison != 0) return comparison > 0
        }
        return false
    }
    fun availableVersion(json: String, installed: String): String? {
        val root = JsonParser.parseString(json).asJsonObject
        if (root.get("draft")?.asBoolean != false || root.get("prerelease")?.asBoolean != false) return null
        val tag = root.get("tag_name")?.asString ?: return null
        if (!tag.startsWith("v") || !isNewer(tag, installed)) return null
        val assets = root.getAsJsonArray("assets") ?: return null
        val apkPresent = assets.any { element ->
            val asset = element.asJsonObject
            asset.get("name")?.asString == "Surpin.apk" && asset.get("state")?.asString == "uploaded"
        }
        return tag.takeIf { apkPresent }
    }
}
