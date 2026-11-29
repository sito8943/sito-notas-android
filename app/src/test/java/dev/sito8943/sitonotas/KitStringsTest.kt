package dev.sito8943.sitonotas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * SitoKit trae el ingles por defecto y esta app el español: si a un `kit_*`
 * le falta su override, un telefono en otro idioma mezcla los dos. Corre con
 * el directorio del modulo `app` como directorio de trabajo.
 */
class KitStringsTest {

    private val res = File("src/main/res")
    private val kitDefaults = File("../../SitoKit/ui/src/main/res/values/kit_strings.xml")

    private fun names(file: File): Set<String> =
        Regex("""<(?:string|plurals) name="([^"]+)"""").findAll(file.readText()).map { it.groupValues[1] }.toSet()

    @Test
    fun `every kit string is overridden in Spanish and English`() {
        val kit = names(kitDefaults)
        assertTrue("kit strings not found at ${kitDefaults.absolutePath}", kit.isNotEmpty())
        for (folder in listOf("values", "values-es", "values-en")) {
            val missing = kit - names(File(res, "$folder/strings_kit.xml"))
            assertTrue("$folder/strings_kit.xml lacks $missing", missing.isEmpty())
        }
    }

    @Test
    fun `values-es is an exact copy of the Spanish default`() {
        assertEquals(
            File(res, "values/strings_kit.xml").readText(),
            File(res, "values-es/strings_kit.xml").readText(),
        )
    }
}
