package com.openclaw.android

import com.openclaw.android.installer.group1.BaseInstallScript
import com.openclaw.android.proot.InstallScript
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test

class InstallScriptTest {

    @Test
    fun `installer installs pnpm via npm and uses pnpm to install openclaw`() {
        val script = InstallScript.generate()

        // pnpm is installed through the bundled npm — not apk, corepack, or self-install.
        script.shouldContain("npm install -g pnpm")
        script.shouldNotContain("apk add --no-progress pnpm")
        script.shouldNotContain("corepack prepare pnpm")
        script.shouldNotContain("pnpm add -g")

        // OpenClaw is installed via pnpm (the channel package).
        script.shouldContain("pnpm install -g ${'$'}ocPackage")
    }

    @Test
    fun `installer uses musl manual node from unofficial builds`() {
        val script = InstallScript.generate()

        // NEVER use apk for Node.js (incompatible triggers in proot)
        script.shouldNotContain("apk add --no-progress nodejs npm")

        // Only source: unofficial-builds (official nodejs.org lacks MUSL ARM64)
        script.shouldContain("unofficial-builds.nodejs.org")
        script.shouldContain("linux-arm64-musl")

        // Official nodejs.org does not publish MUSL ARM64 builds
        script.shouldNotContain("nodejs.org/dist")

        // Always needed for proot compatibility
        script.shouldContain("proot-cwd-fix.cjs")
        script.shouldContain("write_node_wrapper_script")
        script.shouldContain("REAL_NODE_PLACEHOLDER")
    }

    @Test
    fun `installer prepares alpine directories dns repositories and apk cache`() {
        val script = InstallScript.generate()

        script.shouldContain("mkdir -p /root/tmp /root/.openclaw /usr/local")
        script.shouldContain("nameserver 1.1.1.1")
        script.shouldContain("/etc/apk/repositories")
        script.shouldContain("rm -rf /var/cache/apk")
        script.shouldContain("apk update")
    }

    @Test
    fun `apk package install succeeds when apk database shows package installed after add`() {
        val scripts = listOf(
            InstallScript.generate(),
            BaseInstallScript.generate()
        )

        scripts.forEach { script ->
            script.shouldContain("if apk info -e \"${'$'}pkg\" >/dev/null 2>&1; then")
            script.shouldContain("ok ${'$'}label (instalado)")
            script.shouldContain("return 0")
        }
    }

    @Test
    fun `installer leaves onboarding for the interactive terminal`() {
        val script = InstallScript.generate()

        script.shouldContain("openclaw onboard se abrira en el terminal")
        script.shouldNotContain("echo \"\" | openclaw onboard")
        script.shouldNotContain("echo '' | openclaw onboard")
    }
}
