package com.openclaw.android.proot

import com.openclaw.android.proot.AlpineDownloader

/**
 * InstallScript — Procesa la plantilla del Grupo 2/3 (OpenClaw completo).
 *
 * El script shell se mantiene como archivo .sh independiente en
 * assets/install/full-install.sh. Esta clase solo aplica las
 * sustituciones {{PLACEHOLDER}}.
 */
object InstallScript {

    private val dnsServerPattern = Regex("^[0-9A-Fa-f:.%]+$")

    private fun normalizeDnsServers(dnsServers: List<String>): List<String> =
        dnsServers
            .map { it.trim() }
            .filter { it.isNotEmpty() && dnsServerPattern.matches(it) }
            .distinct()

    private fun dnsConfigBlock(dnsServers: List<String>): String {
        val normalizedDns = normalizeDnsServers(dnsServers)
        if (normalizedDns.isEmpty()) {
            return buildString {
                append("if [ ! -s /etc/resolv.conf ] || ! grep -q '^nameserver ' /etc/resolv.conf; then\n")
                append("  echo 'nameserver 8.8.8.8' > /etc/resolv.conf\n")
                append("  echo 'nameserver 1.1.1.1' >> /etc/resolv.conf\n")
                append("  echo 'nameserver 208.67.222.222' >> /etc/resolv.conf\n")
                append("  echo 'options timeout:2 attempts:3 rotate' >> /etc/resolv.conf\n")
                append("fi")
            }
        }
        return buildString {
            append("cat > /etc/resolv.conf << 'DNSEOF'\n")
            normalizedDns.forEach { append("nameserver ").append(it).append('\n') }
            append("options timeout:2 attempts:3 rotate\n")
            append("DNSEOF")
        }
    }

    /**
     * Procesa la plantilla [template] reemplazando los placeholders.
     * @param template Contenido del archivo .sh con placeholders {{...}}
     */
    fun generate(
        template: String,
        alpineVersion: String = AlpineDownloader.ALPINE_VERSION,
        openclawChannel: String = "estable",
        dnsServers: List<String> = emptyList()
    ): String {
        val ocPackage = if (openclawChannel == "beta") "openclaw@beta" else "openclaw"
        val channelLabel = if (openclawChannel == "beta") "beta" else "estable"
        val apkBranch = "v" + alpineVersion.substringBeforeLast('.')

        return template
            .replace("{{APK_BRANCH}}", apkBranch)
            .replace("{{ALPINE_VERSION}}", alpineVersion)
            .replace("{{DNS_CONFIG}}", dnsConfigBlock(dnsServers))
            .replace("{{OC_PACKAGE}}", ocPackage)
            .replace("{{CHANNEL_LABEL}}", channelLabel)
    }
}
