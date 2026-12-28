package tools.fmc.companion

import tools.fmc.companion.wire.KeyValueStore
import tools.fmc.companion.wire.PackageHeader
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageValuesTest {
    @Test fun pageBelongsToTheInstalledBuild() {
        val header = PackageHeader(0, "timer", 1, 10)
        val saved = mutableMapOf<String, String?>()
        fun reopen() = LocalPages(saved) { name, page -> saved[name] = page }
        val names = listOf("timer")
        val first = reopen()
        first.replace("timer", "a|b", header)
        assertTrue(first.storePageNames(names).isEmpty())
        val offline = reopen()
        assertEquals("a|b", offline.html("timer"))
        offline.reconcile(listOf(header))
        assertEquals("a|b", offline.html("timer"))
        offline.replace("timer", null)
        assertEquals(names, offline.storePageNames(names))
        for (apps in listOf(emptyList(), listOf(header.copy(crc = 11)), listOf(header.copy(version = 2)))) {
            offline.replace("timer", "page", header)
            offline.reconcile(apps)
            assertNull(reopen().html("timer"))
        }
    }

    @Test fun previewDoesNotReadOrChangeTheInstalledApp() {
        val dir = createTempDirectory().toFile()
        try {
            val store = KeyValueStore(dir)
            val installed = PageValues("weather", store, bundled = true, preview = false)
            val preview = PageValues("weather", store, bundled = false, preview = true)
            for (page in listOf(installed, preview)) {
                for (call in listOf("get", "set", "haptic")) assertTrue(page.allows(call))
                for (call in listOf("request", "headers", "setHeader", "login", "logout")) assertFalse(page.allows(call))
                assertFailsWith<Refused> { page.set("key", "Bearer abc") }
            }
            store.put("weather", "key", "Bearer abc".toByteArray())
            assertNull(installed.get("key"))
            installed.set("city", "London")
            assertNull(preview.get("city"))
            preview.set("city", "Madrid")
            assertEquals("Madrid", preview.get("city"))
            preview.set("city", "")
            assertNull(preview.get("city"))
            assertEquals("London", installed.get("city"))
        } finally { dir.deleteRecursively() }
    }
}
