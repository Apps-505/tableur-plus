import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Module domaine : Kotlin multiplateforme, sans dépendance à une plateforme.
// Contient les règles de calcul des scores, partagées par l'appli Android et la version web.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kover)
}

kotlin {
    jvmToolchain(17)

    // JVM : consommé par l'appli Android, tests et couverture.
    jvm()

    // Navigateur (WebAssembly) : tests lancés avec Node.js.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
    }

    sourceSets {
        commonMain.dependencies {
            // Les interfaces des dépôts exposent des Flow.
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

kover {
    reports {
        verify {
            rule {
                // Les règles du jeu doivent rester presque entièrement couvertes : lignes, et branches de chaque condition.
                minBound(90)
                minBound(90, CoverageUnit.BRANCH)
            }
        }
    }
}

// Erreurs volontaires automatiques (Pitest), à la demande seulement : voir docs/ARCHITECTURE.md, « Tests ».
val pitest: Configuration by configurations.creating {
    isCanBeConsumed = false
}

dependencies {
    pitest(libs.pitest.command.line)
}

tasks.register<JavaExec>("pitest") {
    group = "verification"
    description =
        "Introduit des erreurs dans les règles et liste celles qu'aucun test ne voit (-Pclasses=skyjo.rules.*)."
    val tests = kotlin.jvm().compilations["test"]
    val main = kotlin.jvm().compilations["main"]
    val tested = tests.output.allOutputs + main.output.allOutputs + tests.runtimeDependencyFiles
    val base = "com.leclaude.tableurplus.domain"
    val targets = providers.gradleProperty("classes").orElse("*").map { "$base.$it" }
    val report = layout.buildDirectory.dir("reports/pitest")
    val sources = layout.projectDirectory.dir("src/commonMain/kotlin")
    dependsOn(tests.compileTaskProvider)
    classpath(pitest, tested)
    mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
    argumentProviders.add {
        listOf(
            "--targetClasses", targets.get(),
            "--excludedClasses", "*Test,*Test\$*,*.fixtures.*,*.testing.*",
            "--targetTests", "$base.*Test",
            "--sourceDirs", sources.asFile.path,
            "--classPath", tested.files.filter { it.exists() }.joinToString(","),
            "--reportDir", report.get().asFile.path,
            "--outputFormats", "HTML,CSV",
            "--timestampedReports=false",
            "--threads", Runtime.getRuntime().availableProcessors().toString(),
            "--verbosity", "NO_SPINNER",
        )
    }
    // Résumé : une ligne de code par erreur non vue. Au-delà de la fin du fichier, c'est du code de Kotlin recopié.
    doLast {
        val code = sources.asFile.walk().filter { it.extension == "kt" }.associate { it.name to it.readLines() }
        val unseen = report.get().file("mutations.csv").asFile.readLines().map { it.split(",") }
            .filter { it[5] == "SURVIVED" || it[5] == "NO_COVERAGE" }
            .mapNotNull { row ->
                val line = code[row[0]]?.getOrNull(row[4].toInt() - 1)?.trim()
                line?.let { "${row[0]}:${row[4]} ${row[2].substringAfterLast('.')} | $it" }
            }
            .distinct().sorted()
        println("Erreurs non vues, à examiner (${unseen.size}) :")
        unseen.forEach(::println)
    }
}
