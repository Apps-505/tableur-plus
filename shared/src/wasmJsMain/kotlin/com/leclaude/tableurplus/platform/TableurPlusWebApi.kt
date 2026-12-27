@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.tableurplus.platform

import kotlin.js.Promise

/** Pont vers le navigateur, défini dans `tableur-plus-web.js` (module `web`), chargé avant l'appli. */
@Suppress("TooManyFunctions") // Reflet exact de l'objet JavaScript.
external interface TableurPlusWebApi : JsAny {
    val siteVersion: String

    fun canAutoSave(): Boolean

    fun pickExport(name: String): Promise<JsString?>

    fun pickAuto(name: String): Promise<JsString?>

    fun pickImport(): Promise<JsString?>

    fun requestAutoPermission(): Promise<JsBoolean>

    fun write(id: String, text: String): Promise<JsString>

    fun read(id: String): Promise<JsString?>

    fun fileName(id: String): Promise<JsString?>

    fun shareable(text: String, name: String): String

    fun share(id: String, title: String): Promise<JsAny?>

    fun installOption(): String

    fun nextInstallOption(): Promise<JsString>

    fun install(): Promise<JsAny?>

    fun waitForUpdate(): Promise<JsBoolean>

    fun applyUpdate(): Promise<JsAny?>

    fun persist(): Promise<JsString>

    fun answered(notice: String): Boolean

    fun answer(notice: String)
}

external val tableurPlusWeb: TableurPlusWebApi
