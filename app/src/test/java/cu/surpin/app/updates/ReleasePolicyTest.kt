package cu.surpin.app.updates

import org.junit.Assert.*
import org.junit.Test

class ReleasePolicyTest {
    private fun release(tag: String, draft: Boolean = false, prerelease: Boolean = false, apk: Boolean = true): String =
        """{"tag_name":"$tag","draft":$draft,"prerelease":$prerelease,"assets":[{"name":"${if (apk) "Surpin.apk" else "other.apk"}","state":"uploaded"}]}"""

    @Test fun comparesNumericComponentsRatherThanStrings() {
        assertTrue(ReleasePolicy.isNewer("v0.8.10", "0.8.9"))
        assertFalse(ReleasePolicy.isNewer("v0.7.99", "0.8.0"))
        assertFalse(ReleasePolicy.isNewer("v0.8.0", "0.8.0"))
    }
    @Test fun rejectsInvalidVersionsWithoutGuessing() {
        assertFalse(ReleasePolicy.isNewer("v0.8.1-beta", "0.8.0"))
        assertFalse(ReleasePolicy.isNewer("v01.2.3", "0.8.0"))
        assertFalse(ReleasePolicy.isNewer("v1.0.0", "unknown"))
    }
    @Test fun onlyOffersPublishedStableReleasesWithExpectedApk() {
        assertEquals("v0.8.1", ReleasePolicy.availableVersion(release("v0.8.1"), "0.8.0"))
        assertNull(ReleasePolicy.availableVersion(release("v0.8.1", draft = true), "0.8.0"))
        assertNull(ReleasePolicy.availableVersion(release("v0.8.1", prerelease = true), "0.8.0"))
        assertNull(ReleasePolicy.availableVersion(release("v0.8.1", apk = false), "0.8.0"))
        assertNull(ReleasePolicy.availableVersion(release("v0.7.9"), "0.8.0"))
    }
}
