package id.meter.dataku.vpn

import org.junit.Assert.*
import org.junit.Test

class VpnPolicyTest {
    private val manual = setOf("manual")
    private val all = setOf("manual", "auto")
    @Test fun normalKeepsManual() = assertEquals(manual, VpnPolicy.targets(all, manual, "NORMAL", true))
    @Test fun protectCellularBlocksAll() = assertEquals(all, VpnPolicy.targets(all, manual, "PROTECT", true))
    @Test fun wifiKeepsManual() = assertEquals(manual, VpnPolicy.targets(all, manual, "PROTECT", false))
    @Test fun saverKeepsManual() = assertEquals(manual, VpnPolicy.targets(all, manual, "SAVER", true))
    @Test fun idleBootDoesNotStart() = assertFalse(VpnPolicy.shouldStartAtBoot(false, false))
    @Test fun activeBootStarts() {
        assertTrue(VpnPolicy.shouldStartAtBoot(true, false))
        assertTrue(VpnPolicy.shouldStartAtBoot(false, true))
    }
}
