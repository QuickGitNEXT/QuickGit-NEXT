package com.quickgit.desktop.data

import java.io.File
import java.util.Properties

/**
 * Desktop UI preferences (chrome mode: Chromebook shell / NEXT / classic).
 * Stored under ~/.config/quickgitnext/ui.properties
 */
object DesktopUiPrefs {
    private val file = File(
        System.getProperty("user.home"),
        ".config/quickgitnext/ui.properties"
    )
    private val props = Properties().apply {
        if (file.isFile) runCatching { file.inputStream().use { load(it) } }
    }

    private fun save() {
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it, "QuickGitNEXT UI prefs") }
    }

    /**
     * Desktop chrome:
     * - [CHROME]   — Chromebook shell: browser tabs, Home + ☰ menu, watermark (default)
     * - [MATERIAL] — Material mode: M3 Expressive floating bottom nav shared with Android
     * - [CLASSIC]  — classic desktop chrome, menu bar only
     */
    enum class Mode { CHROME, MATERIAL, CLASSIC }

    private fun parseMode(raw: String?): Mode? = when (raw?.trim()?.lowercase()) {
        "material", "next" -> Mode.MATERIAL // "next" kept for older installs
        "chrome", "chromebook" -> Mode.CHROME
        "classic" -> Mode.CLASSIC
        else -> null // "auto", blank, unknown
    }

    /**
     * What the user explicitly chose, or null for Auto.
     * Reads `ui_mode`; falls back to the legacy `chromebook_mode` flag so existing
     * installs keep their choice (true → Chrome, false → Classic).
     */
    fun modeSetting(): Mode? {
        parseMode(props.getProperty("ui_mode"))?.let { return it }
        return when (props.getProperty("chromebook_mode")?.trim()?.lowercase()) {
            "1", "true", "yes", "on", "always" -> Mode.CHROME
            "0", "false", "no", "off", "never" -> Mode.CLASSIC
            else -> null
        }
    }

    /** Effective mode. Auto resolves to Chrome — the long-standing desktop default. */
    fun mode(): Mode = modeSetting() ?: Mode.CHROME

    /** Chromebook shell active (window decorations and the tab shell key off this). */
    fun isChromebookMode(): Boolean = mode() == Mode.CHROME

    fun isNextMode(): Boolean = mode() == Mode.MATERIAL // legacy name
    fun isMaterialMode(): Boolean = mode() == Mode.MATERIAL

    /** null = Auto. Clears the legacy `chromebook_mode` key so the two can't disagree. */
    fun setMode(mode: Mode?) {
        props.remove("chromebook_mode")
        if (mode == null) props.remove("ui_mode")
        else props.setProperty("ui_mode", mode.name.lowercase())
        save()
    }

    fun detectChromeOsHost(): Boolean {
        val forced = System.getProperty("quickgitnext.chromebook")?.trim()?.lowercase()
        if (forced in listOf("1", "true", "yes")) return true
        if (forced in listOf("0", "false", "no")) return false
        val osRelease = runCatching {
            File("/etc/os-release").takeIf { it.isFile }?.readText()?.lowercase().orEmpty()
        }.getOrDefault("")
        if ("chromeos" in osRelease || "chromebrew" in osRelease) return true
        // Crostini / ARC often expose these
        val env = (System.getenv("SOMMELIER_VERSION") ?: "") +
            (System.getenv("XDG_CURRENT_DESKTOP") ?: "") +
            (System.getenv("HOST_OS") ?: "")
        if ("chrome" in env.lowercase() && "os" in env.lowercase()) return true
        // Running under Linux on ChromeOS: /opt/google/cros-containers or similar
        if (File("/dev/.cros_milestone").exists()) return true
        if (File("/opt/google/cros-containers").isDirectory) return true
        return false
    }
}
