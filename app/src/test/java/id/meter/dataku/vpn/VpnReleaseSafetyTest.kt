package id.meter.dataku.vpn
import org.junit.Assert.*
import org.junit.Test

class VpnReleaseSafetyTest {
    @Test fun emptyAllowlistNeverEstablishes() = assertFalse(VpnPolicy.canEstablish(0))
    @Test fun registeredTargetAllowsTunnel() = assertTrue(VpnPolicy.canEstablish(1))
    @Test fun multipleTargetsAllowTunnel() = assertTrue(VpnPolicy.canEstablish(3))
}
