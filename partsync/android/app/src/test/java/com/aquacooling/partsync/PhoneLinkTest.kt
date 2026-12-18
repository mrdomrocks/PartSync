package com.aquacooling.partsync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneLinkTest {
    private val id = "11111111-1111-4111-8111-111111111111"

    @Test
    fun normalizesABareAddressToThePiPort() {
        assertEquals("http://192.168.1.20:4747", Origins.normalize("192.168.1.20"))
        assertEquals("http://192.168.1.20:4747", Origins.normalize("http://192.168.1.20"))
        assertEquals("http://192.168.1.20:4747", Origins.normalize("http://192.168.1.20:4747/catalogue"))
        assertEquals("http://192.168.1.20:8080", Origins.normalize("192.168.1.20:8080"))
        assertEquals("https://example.com", Origins.normalize("https://example.com"))
        assertEquals("https://example.com:444", Origins.normalize("https://example.com:444"))
        assertEquals("http://partsync.local:4747", Origins.normalize("partsync.local"))
    }

    @Test
    fun rejectsAddressesThatAreNotAHost() {
        assertNull(Origins.normalize(""))
        assertNull(Origins.normalize("   "))
        assertNull(Origins.normalize("ftp://192.168.1.20"))
        assertNull(Origins.normalize("http://user:secret@192.168.1.20"))
        assertNull(Origins.normalize("not a host"))
    }

    @Test
    fun shortLabelHidesTheDefaultPort() {
        assertEquals("192.168.1.20", Origins.shortLabel("http://192.168.1.20:4747"))
        assertEquals("192.168.1.20:8080", Origins.shortLabel("http://192.168.1.20:8080"))
    }

    @Test
    fun readsAnItemIdFromAShelfLabel() {
        assertEquals(id, ShelfCodes.parseScannedItem("http://192.168.1.20:4747/items/$id/take"))
        assertEquals(id, ShelfCodes.parseScannedItem("http://10.0.0.8:4747/items/$id"))
        assertEquals(id, ShelfCodes.parseScannedItem("http://10.0.0.8:4747/items/$id/?x=1"))
        assertEquals(id, ShelfCodes.parseScannedItem("/items/${id.uppercase()}/take"))
    }

    @Test
    fun rejectsCodesThatAreNotAnItem() {
        assertNull(ShelfCodes.parseScannedItem("https://example.com"))
        assertNull(ShelfCodes.parseScannedItem("http://192.168.1.20:4747/items/$id/label"))
        assertNull(ShelfCodes.parseScannedItem("http://192.168.1.20:4747/boms/$id"))
        assertNull(ShelfCodes.parseScannedItem("not a code"))
        assertNull(ShelfCodes.parseScannedItem(""))
    }

    @Test
    fun readsTheDiscoveryPayload() {
        val named = Identity.read("""{"app":"partsync","name":"Workshop"}""", null)
        assertEquals("Workshop", named?.name)
        val swapped = Identity.read("""{"name":"Cupboard","app":"partsync"}""", null)
        assertEquals("Cupboard", swapped?.name)
        assertNull(Identity.read("""{"app":"other"}""", null))
        assertEquals("PartSync", Identity.read("", "1")?.name)
        assertNull(Identity.read("""{"app":"other"}""", "1"))
        assertEquals("A \"quote\"", Identity.read("""{"app":"partsync","name":"A \"quote\""}""", null)?.name)
        assertEquals("PartSync", Identity.pageName("<title>PartSync</title>")?.name)
        assertNull(Identity.pageName("<title>Other</title>"))
    }

    @Test
    fun listsTheOtherAddressesOnAHomeNetwork() {
        val hosts = LanMath.hosts("192.168.1.20", 24)
        assertEquals(253, hosts.size)
        assertEquals(true, hosts.contains("192.168.1.1"))
        assertEquals(true, hosts.contains("192.168.1.254"))
        assertEquals(false, hosts.contains("192.168.1.20"))
        assertEquals(false, hosts.contains("192.168.1.0"))
        assertEquals(false, hosts.contains("192.168.1.255"))
        assertEquals(emptyList<String>(), LanMath.hosts("10.1.2.3", 16))
        assertEquals(24, LanMath.scanPrefix(16))
        val office = LanMath.hosts("10.175.19.50", LanMath.scanPrefix(16))
        assertEquals(true, office.contains("10.175.19.87"))
        assertEquals(false, office.contains("10.175.20.87"))
        assertEquals(listOf("10.0.0.6"), LanMath.hosts("10.0.0.5", 30))
    }
}
