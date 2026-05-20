package com.openclaw.android

import com.openclaw.android.installer.group1.BaseInstallScript
import com.openclaw.android.installer.group1.FrameworkInstallScript
import com.openclaw.android.proot.AlpineDownloader
import com.openclaw.android.proot.InstallScript
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test
import java.io.File

class InstallScriptTest {

    companion object {
        private val BASE_TEMPLATE: String by lazy {
            File("src/main/assets/install/base-install.sh").readText()
        }
        private val FULL_TEMPLATE: String by lazy {
            File("src/main/assets/install/full-install.sh").readText()
        }
        private val FRAMEWORK_TEMPLATE: String by lazy {
            File("src/main/assets/install/framework-install.sh").readText()
        }
    }

    @Test
    fun `alpine downloader uses current stable minirootfs for arm64`() {
        AlpineDownloader.ALPINE_VERSION shouldBe "3.23.4"
        AlpineDownloader.ALPINE_URL shouldBe
            "https://dl-cdn.alpinelinux.org/alpine/v3.23/releases/aarch64/" +
            "alpine-minirootfs-3.23.4-aarch64.tar.gz"
        AlpineDownloader.ALPINE_HTTP_URL shouldBe AlpineDownloader.ALPINE_URL.replace("https://", "http://")
    }

    @Test
    fun `installer activates pnpm via corepack and uses pnpm to install openclaw`() {
        val script = InstallScript.generate(template = FULL_TEMPLATE)

        // pnpm is activated through Node.js corepack — not npm install -g, not apk, not self-install.
        script.shouldContain("corepack enable")
        script.shouldContain("corepack prepare pnpm@latest --activate")
        script.shouldNotContain("npm install -g pnpm")
        script.shouldNotContain("apk add --no-progress pnpm")
        script.shouldNotContain("pnpm add -g")

        // OpenClaw is installed via pnpm (the channel package).
        script.shouldContain("pnpm install -g \"\$ocPackage\"") // quoted to handle special chars
    }

    @Test
    fun `installer uses alpine apk node instead of unofficial musl builds`() {
        val script = InstallScript.generate(template = FULL_TEMPLATE)

        script.shouldContain("apk add --no-progress --no-cache nodejs npm")
        script.shouldContain("Instalando Node.js y npm desde Alpine apk")

        script.shouldNotContain("unofficial-builds.nodejs.org")
        script.shouldNotContain("linux-arm64-musl")
        script.shouldNotContain("nodejs.org/dist")

        // Always needed for proot compatibility
        script.shouldContain("proot-cwd-fix.cjs")
    }

    @Test
    fun `installer prepares alpine directories dns repositories and apk cache`() {
        val script = InstallScript.generate(template = FULL_TEMPLATE)

        script.shouldContain("mkdir -p /root/tmp /root/.openclaw /usr/local")
        script.shouldContain("options timeout:2 attempts:3 rotate")
        script.shouldContain("/etc/apk/repositories")
        script.shouldContain("/var/cache/apk")
        script.shouldContain("apk update")
    }

    @Test
    fun `installer scripts write supplied system dns servers`() {
        val dnsServers = listOf("10.10.0.53", "192.168.100.1")
        val scripts = listOf(
            InstallScript.generate(template = FULL_TEMPLATE, dnsServers = dnsServers),
            BaseInstallScript.generate(template = BASE_TEMPLATE, dnsServers = dnsServers)
        )

        scripts.forEach { script ->
            script.shouldContain("cat > /etc/resolv.conf << 'DNSEOF'\nnameserver 10.10.0.53")
            script.shouldContain("nameserver 10.10.0.53")
            script.shouldContain("nameserver 192.168.100.1")
            script.shouldNotContain("nameserver 9.9.9.9")
        }
    }

    @Test
    fun `node installers disable apk progress output`() {
        val scripts = listOf(
            InstallScript.generate(template = FULL_TEMPLATE),
            FrameworkInstallScript.generate(template = FRAMEWORK_TEMPLATE)
        )

        scripts.forEach { script ->
            script.shouldContain("apk add --no-progress --no-cache nodejs npm")
            script.shouldNotContain("apk add --no-cache nodejs npm")
        }
    }

    @Test
    fun `apk package install succeeds when apk database shows package installed after add`() {
        val template = File("src/main/assets/install/base-install.sh").readText()
        val scripts = listOf(
            InstallScript.generate(template = FULL_TEMPLATE),
            BaseInstallScript.generate(template = template)
        )

        scripts.forEach { script ->
            script.shouldContain("if apk info -e \"\$pkg\" >/dev/null 2>&1; then")
            script.shouldContain("ok \$label (instalado)")
            script.shouldContain("return 0")
        }
    }

    @Test
    fun `installer leaves onboarding for the interactive terminal`() {
        val script = InstallScript.generate(template = FULL_TEMPLATE)

        script.shouldContain("openclaw onboard se abrira en el terminal")
        script.shouldNotContain("echo '' | openclaw onboard")
    }
}
