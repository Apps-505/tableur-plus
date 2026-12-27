import groovy.json.JsonOutput
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.security.MessageDigest
import java.util.Base64

// Version web (navigateur, WebAssembly) : point d'entrée, pilote SQLite du navigateur, page HTML.
// L'interface et la logique viennent du module shared.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

/** Génère WebVersion.kt : la version (`tableurplus.version` de gradle.properties), affichée dans « À propos ». */
val generateWebVersion = tasks.register("generateWebVersion") {
    val version = providers.gradleProperty("tableurplus.version")
    val output = layout.buildDirectory.dir("generated/version/wasmJsMain/kotlin")
    inputs.property("version", version)
    outputs.dir(output)
    doLast {
        val file = output.get().file("com/leclaude/tableurplus/web/WebVersion.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.leclaude.tableurplus.web
            |
            |/** Fichier généré par la tâche Gradle generateWebVersion : ne pas modifier. */
            |internal const val WEB_VERSION = "${version.get()}"
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        // Nom des fichiers produits : tableur-plus.js (chargé par index.html).
        outputModuleName.set("tableur-plus")
        browser {
            commonWebpackConfig {
                outputFileName = "tableur-plus.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        wasmJsMain {
            kotlin.srcDir(generateWebVersion)
        }
        wasmJsMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.androidx.room3.runtime)
            implementation(libs.androidx.sqlite.web)
            implementation(libs.kotlinx.browser)
            implementation(libs.compose.mp.runtime)
            implementation(libs.compose.mp.ui)
            implementation(libs.compose.mp.resources)
            implementation(libs.jetbrains.navigation.compose)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            // Web Worker SQLite (module npm local) et sa dépendance SQLite WASM.
            implementation(npm("sqlite-wasm-worker", layout.projectDirectory.dir("worker").asFile))
        }
    }
}

// Ressources dans src/commonMain/composeResources. La classe Res n'est générée d'office que si la bibliothèque
// de ressources est une dépendance de commonMain ; ici elle est dans wasmJsMain, d'où « always ».
compose.resources {
    packageOfResClass = "com.leclaude.tableurplus.web.resources"
    generateResClass = always
}

// Version hors ligne : liste des fichiers du site à mettre en cache (offline-files.json) et empreinte de ces fichiers
// dans sw.js et dans la page. Une nouvelle empreinte fait installer la nouvelle version par le navigateur (voir sw.js).
val siteDirectory = layout.buildDirectory.dir("dist/wasmJs/productionExecutable")
tasks.named("wasmJsBrowserDistribution") {
    doLast {
        val site = siteDirectory.get().asFile
        val excluded = setOf("sw.js", "offline-files.json", "offline-icons.json", "_headers")
        val files = site.walkTopDown()
            .filter { it.isFile && it.name !in excluded }
            .map { it.relativeTo(site).invariantSeparatorsPath }
            .sorted()
            .toList()
        val digest = MessageDigest.getInstance("SHA-256")
        files.forEach { path ->
            digest.update(path.toByteArray())
            digest.update(site.resolve(path).readBytes())
        }
        val version = digest.digest().joinToString("") { "%02x".format(it) }.take(16)
        listOf("sw.js", "index.html", "tableur-plus-web.js").map(site::resolve).forEach {
            it.writeText(it.readText().replace("__TABLEUR_PLUS_VERSION__", version))
        }

        // Chaque fichier avec son empreinte, vérifiée à l'installation. Sauf la page, que l'hébergeur peut compléter.
        fun integrity(path: String): String {
            val hash = MessageDigest.getInstance("SHA-256").digest(site.resolve(path).readBytes())
            return if (path == "index.html") "" else "sha256-" + Base64.getEncoder().encodeToString(hash)
        }
        site.resolve("offline-files.json").writeText(
            JsonOutput.prettyPrint(
                JsonOutput.toJson(mapOf("version" to version, "files" to files.associateWith(::integrity))),
            ),
        )
        // Les centaines de petites images tiennent dans un seul fichier : une requête au lieu d'une par image.
        val icons = files.filter { "/drawable/" in it && it.endsWith(".xml") }
        site.resolve("offline-icons.json").writeText(
            JsonOutput.toJson(
                mapOf("version" to version, "files" to icons.associateWith { site.resolve(it).readText() }),
            ),
        )
        logger.lifecycle("Version hors ligne : ${files.size} fichiers, empreinte $version")
    }
}
