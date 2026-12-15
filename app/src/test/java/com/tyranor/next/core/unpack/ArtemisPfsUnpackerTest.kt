package com.tyranor.next.core.unpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.security.MessageDigest

/**
 * PFS 基础补丁的自动触发、启动资源筛选、重命名后处理和已有松散资源保护。
 */
class ArtemisPfsUnpackerTest {

    private val patchMarker = File(".tyranor-artemis-patch")

    @Test
    fun basePatchExtractsBootstrapAssetsAndTriggersOnce() {
        val dir = Files.createTempDirectory("artemis-pfs-unpacker").toFile()
        try {
            val entries = listOf(
                Entry("system.ini", "[ANDROID]\nBOOT = system/first.iet\n"),
                Entry("system/first.iet", "boot"),
                Entry("system/init.lua", "init"),
                Entry("system/extra.ast", "system-ast"),
                Entry("system/table/list_windows.tbl", "table"),
                Entry("script/brandlogo.ast", "brand"),
                Entry("script/other.txt", "plain"),
                Entry("pc/ja/artemis.png", "logo"),
                Entry("pc/ja/title/bg.png", "title-bg"),
                Entry("pc/cn/lang/brandlogo.png", "lang-logo"),
                Entry("pc/ui/list_windows.png", "collision-list"),
                Entry("pc/ui/system.ini.png", "collision-ini"),
                Entry("pc/info.txt", "info"),
                Entry("other/ui.png", "other-image"),
                Entry("other/start.ast", "other-ast"),
                Entry("movie/op.dat", "movie"),
            )
            writePfs(File(dir, "game.pfs"), entries)

            assertTrue(ArtemisPfsUnpacker.needsBasePatch(dir.absolutePath))
            assertTrue(ArtemisPfsUnpacker.applyBasePatch(dir.absolutePath, force = false))

            assertEquals("brand", File(dir, "script/brandlogo.ast").readText())
            assertEquals("system-ast", File(dir, "system/extra.ast").readText())
            assertEquals("logo", File(dir, "pc/ja/artemis.png").readText())
            assertEquals("title-bg", File(dir, "pc/ja/title/bg.png").readText())
            assertEquals("lang-logo", File(dir, "pc/cn/lang/brandlogo.png").readText())
            assertEquals("movie", File(dir, "movie/op.dat").readText())
            // 图片路径不应被 system.ini/list_windows 的 postProcess 误处理。
            assertEquals("collision-list", File(dir, "pc/ui/list_windows.png").readText())
            assertFalse(File(dir, "pc/ui/list_android.png").exists())
            assertEquals("collision-ini", File(dir, "pc/ui/system.ini.png").readText())
            // 既有 system/table/list_windows 仍按原逻辑重命名为 Android 表。
            assertTrue(File(dir, "system/table/list_android.tbl").isFile())
            assertFalse(File(dir, "system/table/list_windows.tbl").exists())
            // 非启动范围的脚本/图片不落盘。
            assertFalse(File(dir, "script/other.txt").exists())
            assertFalse(File(dir, "pc/info.txt").exists())
            assertFalse(File(dir, "other/ui.png").exists())
            assertFalse(File(dir, "other/start.ast").exists())

            val marker = File(dir, patchMarker.path)
            assertTrue(marker.isFile)
            assertEquals("2", marker.readText().trim())
            assertFalse(ArtemisPfsUnpacker.needsBasePatch(dir.absolutePath))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun basePatchPreservesExistingLooseAssetsAndUpgradesOldPatchedDirectory() {
        val dir = Files.createTempDirectory("artemis-pfs-existing").toFile()
        try {
            val oldFiles = mapOf(
                "system.ini" to "[ANDROID]\nBOOT = system/first.iet\n",
                "system/first.iet" to "boot",
                "system/init.lua" to "init",
                "system/table/list_android.tbl" to "table",
                "script/brandlogo.ast" to "user-script",
                "pc/ja/artemis.png" to "user-image",
            )
            oldFiles.forEach { (path, content) ->
                File(dir, path).apply { parentFile?.mkdirs(); writeText(content) }
            }
            writePfs(
                File(dir, "game.pfs"),
                listOf(
                    Entry("system.ini", "[ANDROID]\nBOOT = system/first.iet\n"),
                    Entry("system/first.iet", "boot"),
                    Entry("system/init.lua", "init"),
                    Entry("system/table/list_android.tbl", "table"),
                    Entry("script/brandlogo.ast", "packed-script"),
                    Entry("pc/ja/artemis.png", "packed-image"),
                ),
            )

            // 旧版补丁目录没有补丁版本标记，升级后需要再跑一次。
            assertTrue(ArtemisPfsUnpacker.needsBasePatch(dir.absolutePath))
            assertTrue(ArtemisPfsUnpacker.applyBasePatch(dir.absolutePath, force = false))

            assertEquals("user-script", File(dir, "script/brandlogo.ast").readText())
            assertEquals("user-image", File(dir, "pc/ja/artemis.png").readText())
            assertTrue(File(dir, patchMarker.path).isFile)
            assertFalse(ArtemisPfsUnpacker.needsBasePatch(dir.absolutePath))
        } finally {
            dir.deleteRecursively()
        }
    }

    private data class Entry(val name: String, val content: String)

    private fun writePfs(file: File, entries: List<Entry>) {
        fun intBytes(value: Int): ByteArray = byteArrayOf(
            value.toByte(),
            (value ushr 8).toByte(),
            (value ushr 16).toByte(),
            (value ushr 24).toByte(),
        )

        fun tableBytes(offsets: IntArray): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(intBytes(entries.size))
            entries.forEachIndexed { index, entry ->
                val name = entry.name.toByteArray(StandardCharsets.UTF_8)
                out.write(intBytes(name.size))
                out.write(name)
                out.write(intBytes(0))
                out.write(intBytes(offsets[index]))
                out.write(intBytes(entry.content.toByteArray(StandardCharsets.UTF_8).size))
            }
            return out.toByteArray()
        }

        val placeholderTable = tableBytes(IntArray(entries.size))
        var dataOffset = 3 + 4 + placeholderTable.size
        val offsets = entries.map { entry ->
            val offset = dataOffset
            dataOffset += entry.content.toByteArray(StandardCharsets.UTF_8).size
            offset
        }.toIntArray()
        val table = tableBytes(offsets)
        val key = MessageDigest.getInstance("SHA-1").digest(table)

        val out = ByteArrayOutputStream()
        out.write("pf8".toByteArray(StandardCharsets.US_ASCII))
        out.write(intBytes(table.size))
        out.write(table)
        entries.forEach { entry ->
            val data = entry.content.toByteArray(StandardCharsets.UTF_8).copyOf()
            data.forEachIndexed { index, _ -> data[index] = (data[index].toInt() xor key[index % key.size].toInt()).toByte() }
            out.write(data)
        }
        file.writeBytes(out.toByteArray())
    }
}
