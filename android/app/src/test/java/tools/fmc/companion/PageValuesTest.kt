package tools.fmc.companion

import tools.fmc.companion.wire.KeyValueStore
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageValuesTest {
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
