package com.openclaw.android

import com.openclaw.android.proot.OpenClawProot
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class OpenClawTerminalManagerTest {

    @Test
    fun `terminal environment uses proot internal paths`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = OpenClawTerminalManager(context)
        val proot = OpenClawProot(context)

        // Verificar que buildShellEnv contiene las variables esperadas
        val env = proot.buildShellEnv().toList()

        env.shouldContain("HOME=/root")
        env.shouldContain("PWD=/root")
        env.shouldContain("OPENCLAW_HOME=/data/home/.openclaw")
        env.shouldContain("TMPDIR=/root/tmp")
        env.shouldContain("PROOT_NO_SECCOMP=1")
        env.shouldContain("PROOT_TMP_DIR=${proot.prootTmpDir.absolutePath}")
        env.shouldContain("PATH=/usr/local/bin:/usr/local/node/bin:/usr/local/sbin:/usr/sbin:/usr/bin:/sbin:/bin")
        env.shouldContain("NPM_CONFIG_PREFIX=/usr/local")
        env.shouldContain("TERM=xterm-256color")
        env.shouldContain("SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt")
    }

    @Test
    fun `terminal shell command includes proot binds and sh interactive`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context)

        val cmd = proot.buildShellCommand().toList()

        // Verificar binds canónicos
        cmd.shouldContain("--bind=/proc")
        cmd.shouldContain("--bind=/dev")
        cmd.shouldContain("--bind=/sys")
        cmd.shouldContain("--bind=${proot.filesDir.absolutePath}:/data")
        cmd.shouldContain("--bind=${proot.prootTmpDir.absolutePath}:/tmp")
        cmd.shouldContain("--change-id=0:0")
        cmd.shouldContain("/bin/sh")
        cmd.shouldContain("-i")
    }

    @Test
    fun `proot writes resolv conf with supplied dns servers`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context)

        proot.updateResolvConf(listOf("10.10.0.53", "192.168.100.1"))

        val resolvConf = File(proot.rootfs, "etc/resolv.conf").readText()
        resolvConf.shouldContain("nameserver 10.10.0.53")
        resolvConf.shouldContain("nameserver 192.168.100.1")
        resolvConf.shouldNotContain("nameserver 1.1.1.1")
    }

    @Test
    fun `building a terminal shell command refreshes resolv conf`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context, dnsProvider = { listOf("172.16.0.53") })
        val resolv = File(proot.rootfs, "etc/resolv.conf")
        resolv.parentFile?.mkdirs()
        resolv.writeText("nameserver 203.0.113.99\n")

        proot.buildShellCommand()

        val resolvConf = resolv.readText()
        resolvConf.shouldContain("nameserver 172.16.0.53")
        resolvConf.shouldContain("options timeout:2 attempts:3 rotate")
        resolvConf.shouldNotContain("nameserver 203.0.113.99")
    }

    @Test
    fun `manager returns alpine not ready when proot has no rootfs`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = OpenClawTerminalManager(context)

        manager.isAlpineReady() shouldBe false
        manager.isOpenClawReady() shouldBe false
    }
}
