package com.openclaw.android.installer.group1

import com.openclaw.android.proot.AlpineDownloader

/**
 * BaseInstallScript — Procesa la plantilla del Grupo 1 (entorno base Alpine).
 *
 * El script shell se mantiene como archivo .sh independiente en
 * assets/install/base-install.sh. Esta clase solo aplica las
 * sustituciones {{PLACEHOLDER}}.
 */
object BaseInstallScript {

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
        dnsServers: List<String> = emptyList()
    ): String {
        val apkBranch = "v" + alpineVersion.substringBeforeLast('.')
        return template
            .replace("{{APK_BRANCH}}", apkBranch)
            .replace("{{ALPINE_VERSION}}", alpineVersion)
            .replace("{{DNS_CONFIG}}", dnsConfigBlock(dnsServers))
    }
}
