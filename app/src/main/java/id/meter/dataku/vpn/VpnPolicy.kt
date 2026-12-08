package id.meter.dataku.vpn

object VpnPolicy {
    fun shouldStartAtBoot(protection: Boolean, blocked: Boolean) = protection || blocked
    fun targets(all: Set<String>, manual: Set<String>, mode: String?, cellular: Boolean): Set<String> =
        if (cellular && mode == "PROTECT") all + manual else manual
}
