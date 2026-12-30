package com.github.tvbox.osc.mobile.plugins.market

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketUpdateAllTest {
    private fun version(
        version: String,
        abi: String = "arm64-v8a",
        versionCode: Long? = null,
        minHostVersion: String? = null,
    ) = MarketVersion(
        version = version,
        abi = abi,
        url = "https://example.com/$version.pkg",
        size = 1024,
        sha256 = "a".repeat(64),
        versionCode = versionCode,
        minHostVersion = minHostVersion,
    )

    private fun state(entries: List<MarketEntry>) = PluginMarketState(
        catalog = MarketCatalog(name = "test", entries = entries),
        installedVersions = mapOf("media3" to "1.0.10", "ui" to "1.0.0"),
        hostVersion = "1.0.23",
        hostVersionCode = 1023,
        supportedAbis = listOf("arm64-v8a"),
        deviceAbis = listOf("arm64-v8a"),
        sdkInt = 35,
    )

    @Test
    fun updateTargetsPutHostLastAndPickNewestCompatibleVersion() {
        val targets = state(
            listOf(
                MarketEntry(
                    id = "host", name = "Koreplay 本体", kind = "host",
                    versions = listOf(version("1.0.25", abi = "universal", versionCode = 1025)),
                ),
                MarketEntry(
                    id = "media3", name = "Media3 / Exo 播放器", kind = "plugin",
                    versions = listOf(
                        version("1.0.12", abi = "x86_64"),
                        version("1.0.11"),
                        version("1.0.10"),
                    ),
                ),
            ),
        ).updateTargets

        assertEquals(listOf("media3", "host"), targets.map { it.entry.id })
        assertEquals("1.0.11", targets[0].version.version)
        assertEquals("1.0.10", targets[0].installedVersion)
        assertEquals("1.0.25", targets[1].version.version)
    }

    @Test
    fun updateTargetsSkipIncompatibleAndUpToDateEntries() {
        val targets = state(
            listOf(
                // Needs a newer host than the running 1.0.23, so it is not queued.
                MarketEntry(
                    id = "ui", name = "Koreplay 界面", kind = "plugin",
                    versions = listOf(version("1.1.0", minHostVersion = "2.0.0")),
                ),
                // Already on the newest compatible version.
                MarketEntry(
                    id = "media3", name = "Media3 / Exo 播放器", kind = "plugin",
                    versions = listOf(version("1.0.10")),
                ),
                // Not installed at all: batch update never installs new components.
                MarketEntry(
                    id = "ijk", name = "IJK 播放器", kind = "plugin",
                    versions = listOf(version("1.0.0")),
                ),
            ),
        ).updateTargets

        assertTrue(targets.isEmpty())
    }

    @Test
    fun batchSummaryReportsSuccessFailureAndHostInstaller() {
        assertEquals(
            "已更新 1 个：Media3 / Exo 播放器。本体已打开 Android 系统安装界面，请按系统提示完成安装。",
            marketBatchSummaryText(
                succeeded = listOf("Media3 / Exo 播放器"),
                failed = emptyList(),
                hostInstallerLaunched = true,
                hostInstallPermissionNeeded = false,
            ),
        )
        assertEquals(
            "已更新 1 个：Koreplay 界面。失败 1 个：Media3 / Exo 播放器（网络连接失败）。重新打开应用后生效。",
            marketBatchSummaryText(
                succeeded = listOf("Koreplay 界面"),
                failed = listOf("Media3 / Exo 播放器" to "网络连接失败"),
                hostInstallerLaunched = false,
                hostInstallPermissionNeeded = false,
            ),
        )
    }
}
