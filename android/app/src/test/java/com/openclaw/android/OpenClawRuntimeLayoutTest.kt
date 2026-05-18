package com.openclaw.android

import com.openclaw.android.proot.OpenClawProot
import io.kotest.matchers.shouldBe
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class OpenClawRuntimeLayoutTest {

    @Test
    fun `proot path properties expose the expected layout`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context)

        val homeDir = proot.homeDir
        val openclawHome = proot.openclawHome
        val openclawTmp = proot.openclawTmp
        val prootTmp = proot.prootTmpDir

        // homeDir y prootTmpDir sí se materializan en disco (los necesita proot).
        homeDir.isDirectory shouldBe true
        prootTmp.isDirectory shouldBe true

        // openclawHome / openclawTmp solo exponen rutas: openclaw las crea por sí mismo.
        openclawHome.parentFile shouldBe homeDir
        openclawTmp.parentFile shouldBe openclawHome
    }

    @Test
    fun `proot rootfs path is correct and alpine is not installed`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context)

        // rootfs se crea automáticamente (como todas las propiedades del layout)
        val rootfs = proot.rootfs
        rootfs.absolutePath shouldBe File(context.filesDir, "alpine-rootfs").absolutePath
        rootfs.isDirectory shouldBe true

        // Alpine no está instalado (falta bin/sh y bin/busybox)
        proot.isAlpineInstalled() shouldBe false
    }

    @Test
    fun `ensureDirectories creates only critical dirs and skips openclaw home`() {
        val context = RuntimeEnvironment.getApplication()
        val proot = OpenClawProot(context)

        val openclawHomePath = File(proot.homeDir, ".openclaw")
        openclawHomePath.deleteRecursively()

        proot.ensureDirectories()

        proot.prootTmpDir.isDirectory shouldBe true
        proot.homeDir.isDirectory shouldBe true
        proot.rootfs.isDirectory shouldBe true
        File(proot.rootfs, "root").isDirectory shouldBe true

        // OPENCLAW_HOME no se pre-crea — openclaw lo materializa al ejecutarse.
        openclawHomePath.exists() shouldBe false
    }
}
