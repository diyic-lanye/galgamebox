package com.tyranor.next.core.game.launch

import android.content.Context
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.external.EmulatorLaunchStyle
import com.tyranor.next.core.engine.external.ExternalEmulatorRegistry
import com.tyranor.next.core.engine.external.ExternalEngineModuleRegistry
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.settings.EngineSettingsStore
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Portable "translation-patch compatibility launcher" for Winlator games.
 *
 * Some Windows fan-translation patches (for example the Chinese BGI patch) hook ntdll file and
 * resource reads from inside the patched executable. Under Box64 the ntdll syscall stubs are
 * already translated when the patch installs its E9 hooks, so the hooks are bypassed and the
 * game keeps its original Japanese text. The launcher starts the game suspended, loads
 * [SHIM_FILE] first, and the shim redirects kernelbase's ntdll imports to the patch trampolines.
 *
 * The original game files are never modified: the launcher only adds [LAUNCHER_FILE],
 * [SHIM_FILE] and [CONFIG_FILE] next to the game and points the per-game launch file at the
 * launcher.
 */
object WinlatorTextPatch {
    const val LAUNCHER_FILE = "gb_launcher.exe"
    const val SHIM_FILE = "shim.dll"
    const val CONFIG_FILE = "wlcfg.txt"
    const val SHIM_LOG = "shim_out.txt"
    const val LAUNCHER_LOG = "launcher_out.txt"

    private const val ASSET_DIR = "textfix"
    private const val ASSET_LAUNCHER = "$ASSET_DIR/$LAUNCHER_FILE"
    private const val ASSET_SHIM = "$ASSET_DIR/$SHIM_FILE"

    sealed interface Status {
        data object NotWinlator : Status
        data object DirUnresolved : Status
        data class NotInstalled(val targetExe: String?) : Status
        data class Installed(val targetExe: String, val originalLaunchFile: String?) : Status
    }

    sealed interface Result {
        data class Installed(val targetExe: String) : Result
        data class Uninstalled(val restoreLaunchFile: String?) : Result
        data class Failed(val reason: Reason) : Result
    }

    enum class Reason { NotWinlator, DirUnresolved, AssetMissing, WriteFailed, NoTargetExe }

    /** Contents of `wlcfg.txt`: first three lines are consumed by the launcher; line 4 restores the picker. */
    data class LauncherConfig(
        val targetExe: String = "",
        val cwd: String = "",
        val dll: String = "",
        val originalLaunchFile: String = "",
    )

    /** Paths the launcher resolves relative to its own directory (at `U:\game\gb_launcher.exe`). */
    data class LaunchPlan(
        val executable: String,
        val workingDir: String,
        val dllPath: String,
    )

    /**
     * True when starting this game goes through Winlator, so the compatibility launcher is relevant.
     * Mirrors [EngineLauncher.launchWindowsViaWinlator] route selection without firing a launch.
     */
    fun isWinlatorRoute(context: Context, game: ScanGame): Boolean {
        if (ExternalEngineModuleRegistry.isExternalEngine(game.engine)) return false
        val external = ExternalEmulatorRegistry.forEngine(game.engine)
        if (external?.launchStyle == EmulatorLaunchStyle.WINLATOR_EXTERNAL) {
            return WinlatorFallbackPolicy.isWinlatorInstalled(context)
        }
        val fallback = EngineSettingsStore.loadWinlator(context).fallbackEngines
        return WinlatorFallbackPolicy.shouldUseForGame(context, game, fallback)
    }

    fun status(context: Context, game: ScanGame): Status {
        if (!isWinlatorRoute(context, game)) return Status.NotWinlator
        val dir = gameDirectory(context, game) ?: return Status.DirUnresolved
        val config = readConfig(dir)
        val manual = game.launchFile?.trim().orEmpty()
        val launcherPresent = File(dir, LAUNCHER_FILE).isFile &&
            File(dir, SHIM_FILE).isFile &&
            File(dir, CONFIG_FILE).isFile
        if (manual.equals(LAUNCHER_FILE, ignoreCase = true) && launcherPresent) {
            return Status.Installed(
                targetExe = config?.targetExe?.trim()?.takeUnless { isAuxiliary(it) }
                    ?: resolveTargetExe(context, game, dir).orEmpty(),
                originalLaunchFile = config?.originalLaunchFile?.takeIf { it.isNotBlank() },
            )
        }
        return Status.NotInstalled(resolveTargetExe(context, game, dir))
    }

    fun install(context: Context, game: ScanGame): Result {
        if (!isWinlatorRoute(context, game)) return Result.Failed(Reason.NotWinlator)
        val dir = gameDirectory(context, game) ?: return Result.Failed(Reason.DirUnresolved)
        val existing = readConfig(dir)
        val manual = game.launchFile?.trim().orEmpty()
        val target = resolveTargetExe(context, game, dir) ?: return Result.Failed(Reason.NoTargetExe)
        if (isAuxiliary(target)) return Result.Failed(Reason.NoTargetExe)
        if (!File(dir, target).isFile) return Result.Failed(Reason.NoTargetExe)
        val original = if (manual.isNotEmpty() && !isAuxiliary(manual)) {
            manual
        } else {
            existing?.originalLaunchFile?.takeIf { it.isNotBlank() && !isAuxiliary(it) }.orEmpty()
        }
        return try {
            copyAsset(context, ASSET_LAUNCHER, File(dir, LAUNCHER_FILE))
            copyAsset(context, ASSET_SHIM, File(dir, SHIM_FILE))
            writeConfig(
                File(dir, CONFIG_FILE),
                LauncherConfig(
                    targetExe = target,
                    cwd = "",
                    dll = "",
                    originalLaunchFile = original,
                ),
            )
            File(dir, SHIM_LOG).delete()
            File(dir, LAUNCHER_LOG).delete()
            Result.Installed(target)
        } catch (_: FileNotFoundException) {
            Result.Failed(Reason.AssetMissing)
        } catch (_: IOException) {
            Result.Failed(Reason.WriteFailed)
        } catch (_: RuntimeException) {
            Result.Failed(Reason.WriteFailed)
        }
    }

    fun uninstall(context: Context, game: ScanGame): Result {
        val dir = gameDirectory(context, game) ?: return Result.Failed(Reason.DirUnresolved)
        val original = readConfig(dir)?.originalLaunchFile?.takeIf { it.isNotBlank() && !isAuxiliary(it) }
        return try {
            for (name in listOf(LAUNCHER_FILE, SHIM_FILE, CONFIG_FILE, SHIM_LOG, LAUNCHER_LOG)) {
                val file = File(dir, name)
                if (file.exists() && !file.delete()) return Result.Failed(Reason.WriteFailed)
            }
            Result.Uninstalled(original)
        } catch (_: RuntimeException) {
            Result.Failed(Reason.WriteFailed)
        }
    }

    /**
     * Resolves the real executable the launcher should start. A manual launch file wins unless it is
     * the launcher itself, in which case the configured target (or engine auto-detection) is used.
     */
    fun resolveTargetExe(context: Context, game: ScanGame, dir: File): String? {
        val manual = game.launchFile?.trim().orEmpty()
        if (manual.isNotEmpty() && !isAuxiliary(manual)) return manual
        val configured = readConfig(dir)?.targetExe?.trim().orEmpty()
        if (manual.equals(LAUNCHER_FILE, ignoreCase = true) && configured.isNotEmpty() && !isAuxiliary(configured)) {
            return configured
        }
        val auto = game.copy(launchFile = null)
        val resolved = if (game.engine in WinlatorFallbackPolicy.engines) {
            WinlatorFallbackPolicy.resolveExeName(auto, dir.path)
        } else {
            YurisLaunchFiles.resolveExeName(auto, dir.path)
        }
        return resolved?.takeUnless { isAuxiliary(it) }
    }

    private fun isAuxiliary(name: String): Boolean =
        name.equals(LAUNCHER_FILE, ignoreCase = true) || name.equals(SHIM_FILE, ignoreCase = true)

    /**
     * Same directory mapping as [EngineLauncher]'s Winlator branch: the Winlator protocol needs a
     * real directory path, so SAF providers without a local path are rejected here.
     */
    fun gameDirectory(context: Context, game: ScanGame): File? = try {
        EngineLauncher.resolveGameDirectory(context, game)?.let(::File)?.takeIf { it.isDirectory }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    internal fun parseLauncherConfig(text: String): LauncherConfig {
        val lines = text.split("\r\n", "\n").map { it.trimEnd('\r') }
        fun at(index: Int): String = lines.getOrNull(index)?.trim().orEmpty()
        return LauncherConfig(
            targetExe = at(0),
            cwd = at(1),
            dll = at(2),
            originalLaunchFile = at(3),
        )
    }

    internal fun formatLauncherConfig(config: LauncherConfig): String {
        fun clean(value: String): String = value.replace('\r', ' ').replace('\n', ' ').trim()
        return listOf(
            clean(config.targetExe),
            clean(config.cwd),
            clean(config.dll),
            clean(config.originalLaunchFile),
        ).joinToString("\n") + "\n"
    }

    /** Mirrors the path handling in `gb_launcher.c`; unit-tested on the JVM. */
    internal fun resolveLaunchPlan(selfPath: String, config: LauncherConfig): LaunchPlan {
        val separator = selfPath.lastIndexOf('\\')
        val selfDir = if (separator >= 0) selfPath.substring(0, separator + 1) else ""
        fun join(value: String, fallbackRelative: String): String {
            val effective = value.trim().ifEmpty { fallbackRelative }
            val absolute = (effective.length >= 2 && effective[1] == ':') || effective.startsWith("\\")
            return if (absolute) effective else selfDir + effective
        }
        val cwdValue = config.cwd.trim()
        val workingDir = when {
            cwdValue.isEmpty() || cwdValue == "." -> selfDir
            (cwdValue.length >= 2 && cwdValue[1] == ':') || cwdValue.startsWith("\\") -> cwdValue
            else -> selfDir + cwdValue
        }
        return LaunchPlan(
            executable = join(config.targetExe, "BGI.chs.exe"),
            workingDir = workingDir,
            dllPath = join(config.dll, SHIM_FILE),
        )
    }

    private fun readConfig(dir: File): LauncherConfig? {
        val file = File(dir, CONFIG_FILE)
        if (!file.isFile) return null
        return try {
            parseLauncherConfig(file.readText(Charsets.UTF_8))
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun writeConfig(file: File, config: LauncherConfig) {
        val text = formatLauncherConfig(config)
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(text, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.writeText(text, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun copyAsset(context: Context, assetPath: String, target: File) {
        context.assets.open(assetPath).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
}
