package com.arisu.gallery.core.common

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/**
 * Centralized locale and boot-preference normalization helpers shared by
 * MainActivity and AppPreferencesDataStore.
 */
object AppLocaleHelper {

    const val BOOT_PREFS_NAME = "gallery_boot_prefs"
    const val KEY_BOOT_LANGUAGE = "app_language"
    const val KEY_BOOT_LANDING_TAB = "default_landing_tab"

    val SUPPORTED_LANGUAGES: Set<String> = setOf("system", "en", "hi")
    val SUPPORTED_LANDING_TABS: Set<String> = setOf("photos", "albums", "timeline", "settings")

    fun normalizeLanguage(raw: String?): String {
        val candidate = raw?.trim()?.lowercase(Locale.ROOT) ?: return "system"
        return if (candidate in SUPPORTED_LANGUAGES) candidate else "system"
    }

    fun normalizeLandingTab(raw: String?): String {
        val candidate = raw?.trim()?.lowercase(Locale.ROOT) ?: return "photos"
        return if (candidate in SUPPORTED_LANDING_TABS) candidate else "photos"
    }

    /**
     * Resolves the effective pair `(appLanguage, defaultLandingTab)` to persist in both
     * DataStore and `gallery_boot_prefs` during settings import.
     *
     * Preserves existing DataStore values when a legacy backup omits a field (backward
     * compatibility) and normalizes any unsupported or null values.
     */
    fun resolveBootSyncValues(
        importedLanguage: String?,
        importedLandingTab: String?,
        existingLanguage: String?,
        existingLandingTab: String?
    ): Pair<String, String> {
        val effectiveLanguage = normalizeLanguage(importedLanguage ?: existingLanguage)
        val effectiveTab = normalizeLandingTab(importedLandingTab ?: existingLandingTab)
        return effectiveLanguage to effectiveTab
    }

    /**
     * Resolves the primary Locale for a given preference key without relying on a
     * potentially stale JVM default locale.
     */
    fun resolveLocale(languageKey: String?, systemLocale: Locale): Locale =
        when (normalizeLanguage(languageKey)) {
            "en" -> Locale.forLanguageTag("en")
            "hi" -> Locale.forLanguageTag("hi")
            else -> systemLocale
        }

    /**
     * Resolves the full LocaleList for Android configuration wrapping, preserving
     * multi-language device preferences when set to `"system"`.
     */
    fun resolveLocaleList(languageKey: String?, systemLocales: LocaleList): LocaleList =
        when (normalizeLanguage(languageKey)) {
            "en" -> LocaleList(Locale.forLanguageTag("en"))
            "hi" -> LocaleList(Locale.forLanguageTag("hi"))
            else -> if (!systemLocales.isEmpty) systemLocales else LocaleList(Locale.ROOT)
        }

    /**
     * Returns the current device/system LocaleList from Android's system Resources so
     * prior calls to `Locale.setDefault(...)` cannot pollute `"system"` resolution.
     */
    fun currentSystemLocaleList(): LocaleList =
        runCatching { Resources.getSystem().configuration.locales }
            .getOrElse { LocaleList.getDefault() }

    /**
     * Wraps [base] with a configuration matching [languageKey] and synchronizes
     * `Locale.setDefault(...)` to the resolved primary locale (restoring the real
     * system locale when switching back to `"system"`).
     */
    fun wrapContext(
        base: Context,
        languageKey: String?,
        systemLocales: LocaleList = currentSystemLocaleList()
    ): Context {
        val targetList = resolveLocaleList(languageKey, systemLocales)
        val primaryLocale = if (!targetList.isEmpty) targetList[0] else Locale.ROOT
        Locale.setDefault(primaryLocale)

        val config = Configuration(base.resources.configuration)
        config.setLocales(targetList)
        config.setLayoutDirection(primaryLocale)
        return base.createConfigurationContext(config)
    }
}
