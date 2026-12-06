package com.chordin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Menjaga aturan "HTTP cleartext hanya di build debug". Di API 26-27 cleartext aktif secara default bila
 * manifest tidak menunjuk `networkSecurityConfig`, jadi main source set wajib menolaknya secara eksplisit;
 * source set debug menimpa resource yang sama dengan daftar host lokal.
 */
class NetworkSecurityConfigTest {

    private val androidNs = "http://schemas.android.com/apk/res/android"

    private fun moduleFile(path: String): File =
        listOf(File(path), File("app", path)).firstOrNull { it.isFile }
            ?: error("Tidak menemukan $path dari ${File("").absolutePath}")

    private fun parse(path: String): Document =
        DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(moduleFile(path))

    private fun Document.elements(tag: String): List<Element> =
        getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

    @Test
    fun `main manifest points to the network security config`() {
        val application = parse("src/main/AndroidManifest.xml").elements("application").single()

        assertEquals("@xml/network_security_config", application.getAttributeNS(androidNs, "networkSecurityConfig"))
    }

    @Test
    fun `release config denies cleartext everywhere`() {
        val config = parse("src/main/res/xml/network_security_config.xml")

        assertEquals("false", config.elements("base-config").single().getAttribute("cleartextTrafficPermitted"))
        val permitted = (config.elements("base-config") + config.elements("domain-config"))
            .filter { it.getAttribute("cleartextTrafficPermitted") == "true" }
        assertTrue("Config release tidak boleh mengizinkan cleartext", permitted.isEmpty())
    }

    @Test
    fun `debug config allows cleartext only for local hosts`() {
        val config = parse("src/debug/res/xml/network_security_config.xml")

        assertTrue(
            "Debug tidak boleh membuka cleartext lewat base-config",
            config.elements("base-config").none { it.getAttribute("cleartextTrafficPermitted") == "true" },
        )
        val domains = config.elements("domain-config")
            .filter { it.getAttribute("cleartextTrafficPermitted") == "true" }
            .flatMap { domainConfig ->
                domainConfig.getElementsByTagName("domain").let { nodes -> (0 until nodes.length).map { nodes.item(it).textContent.trim() } }
            }
        assertEquals(setOf("10.0.2.2", "localhost", "127.0.0.1"), domains.toSet())
    }
}
