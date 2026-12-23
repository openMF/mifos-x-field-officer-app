/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.kotlin.dsl.register

/**
 * `THIRD_PARTY_LICENSES.md` (repo root) — the committed, reviewable record of every library the app
 * ships and the licence it is under, generated from the applying module's AboutLibraries export
 * (`exportLibraryDefinitions`, the same file Settings → Licenses renders).
 *
 *   ./gradlew thirdPartyLicenses        regenerate
 *   ./gradlew checkThirdPartyLicenses   fail when the committed file is behind (CI)
 *
 * Apply it in the module that applies the AboutLibraries plugin and configures the export.
 * Guide: docs/architecture/cross-cutting/third-party-licences.md.
 */
class ThirdPartyLicensesPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        listOf("thirdPartyLicenses" to false, "checkThirdPartyLicenses" to true).forEach { (name, verify) ->
            target.tasks.register<ThirdPartyLicensesTask>(name) {
                group = "verification"
                description = if (verify) {
                    "Fails when THIRD_PARTY_LICENSES.md is behind the dependency graph."
                } else {
                    "Regenerates THIRD_PARTY_LICENSES.md."
                }
                dependsOn("exportLibraryDefinitions")
                librariesJson.set(
                    target.layout.projectDirectory.file("src/commonMain/composeResources/files/aboutlibraries.json"),
                )
                report.set(target.rootProject.layout.projectDirectory.file("THIRD_PARTY_LICENSES.md"))
                verifyOnly.set(verify)
            }
        }
    }
}

/** Writes the licence inventory from an AboutLibraries export, or checks the committed copy against it. */
@UntrackedTask(because = "Rewrites or compares a committed file; it has to run every time it is asked")
abstract class ThirdPartyLicensesTask : DefaultTask() {
    /** The AboutLibraries export (`exportLibraryDefinitions`) the inventory is rendered from. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val librariesJson: RegularFileProperty

    /** The committed inventory: written by `thirdPartyLicenses`, compared by `checkThirdPartyLicenses`. */
    @get:Internal
    abstract val report: RegularFileProperty

    /** `true` compares [report] with the current export and fails on a difference; `false` rewrites it. */
    @get:Input
    abstract val verifyOnly: Property<Boolean>

    /** Renders the inventory, then writes it or fails naming the lines that differ. */
    @TaskAction
    fun run() {
        val text = renderThirdPartyLicenses(librariesJson.get().asFile.readText())
        val file = report.get().asFile
        if (!verifyOnly.get()) {
            file.writeText(text)
        } else if (!file.exists() || file.readText() != text) {
            throw GradleException(
                "${file.name} is behind the dependency graph — a library was added or removed, or a licence " +
                    "changed. Run ./gradlew thirdPartyLicenses, review the diff and commit it.\n" +
                    inventoryDifference(if (file.exists()) file.readText() else "", text),
            )
        }
    }
}

/** The lines only one side has (`-` committed, `+` current), so a CI failure says what moved. */
internal fun inventoryDifference(committed: String, current: String, limit: Int = 40): String {
    val old = committed.lines().toSet()
    val new = current.lines().toSet()
    val moved = (old - new).map { "- $it" } + (new - old).map { "+ $it" }
    return moved.take(limit).joinToString("\n") + if (moved.size > limit) "\n… ${moved.size - limit} more" else ""
}

// Compose Desktop depends on a runtime for the machine running the build (`compose.desktop.currentOs`).
private val HOST_ARTIFACT = Regex("-(macos|linux|windows)-(arm64|x64)$")
private val HOST_NAME = Regex(" for (MacOS|Linux|Windows) (Arm64|X64)$", RegexOption.IGNORE_CASE)

/**
 * The inventory for one AboutLibraries export. Versions are left out on purpose: the text changes only
 * when a library is added or removed or its licence changes — the diff a reviewer needs to see, and
 * nothing a routine version bump would touch. A runtime resolved for the build machine is listed once
 * as `…-<host>`, so the file reads the same wherever it is generated.
 */
@Suppress("UNCHECKED_CAST")
internal fun renderThirdPartyLicenses(exportJson: String): String {
    val root = JsonSlurper().parseText(exportJson) as Map<String, Any?>
    val licences = root["licenses"] as Map<String, Map<String, Any?>>
    val libraries = (root["libraries"] as List<Map<String, Any?>>)
        .map {
            it + mapOf(
                "uniqueId" to (it["uniqueId"] as String).replace(HOST_ARTIFACT, "-<host>"),
                "name" to it["name"].toString().replace(HOST_NAME, ""),
            )
        }
        .distinctBy { it["uniqueId"] }
        .sortedBy { it["uniqueId"] as String }
    fun licenceLink(id: String): String {
        val licence = licences[id]
        val name = licence?.get("name") as? String ?: id
        return (licence?.get("url") as? String)?.let { "[$name]($it)" } ?: name
    }
    fun cell(text: Any?) = text.toString().replace("|", "\\|").replace("\n", " ")
    val byLicence = libraries.flatMap { lib -> (lib["licenses"] as List<String>).map { it to lib } }
        .groupBy({ it.first }, { it.second })
    return buildString {
        appendLine("# Third-party licences")
        appendLine()
        appendLine("<!-- GENERATED by `./gradlew thirdPartyLicenses` from the resolved dependency graph. Do not edit. -->")
        appendLine()
        appendLine("Every library this app ships and the licence it is under. The app shows the same list, with")
        appendLine("copyright holders and licence text, under Settings → Licenses.")
        appendLine()
        appendLine("How this file is produced and kept current: `docs/architecture/cross-cutting/third-party-licences.md`.")
        appendLine()
        appendLine("## By licence")
        appendLine()
        appendLine("| Licence | Libraries |")
        appendLine("|---|---|")
        byLicence.entries.sortedBy { licenceLink(it.key).lowercase() }.forEach { (id, libs) ->
            appendLine("| ${licenceLink(id)} | ${libs.size} |")
        }
        appendLine()
        appendLine("A library listed under two licences is offered under either.")
        appendLine()
        appendLine("## Libraries (${libraries.size})")
        appendLine()
        appendLine("| Library | Artifact | Licence |")
        appendLine("|---|---|---|")
        libraries.forEach { lib ->
            val ids = lib["licenses"] as List<String>
            appendLine("| ${cell(lib["name"])} | `${lib["uniqueId"]}` | ${ids.joinToString(" or ") { licenceLink(it) }} |")
        }
    }
}
