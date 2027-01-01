/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
import com.android.build.api.instrumentation.InstrumentationScope
import org.convention.dynamicVersion
import org.convention.resolveSecretPath
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.android.application.convention)
    alias(libs.plugins.android.application.compose.convention)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.ksp)
}

val appId: String = libs.versions.appId.get()
val appDisplayName: String = libs.versions.appDisplayName.get()

// Release signing — resolved from vault-materialized secrets, NEVER a committed literal
// (RULE-NO-SOURCE-SECRET-LITERAL-001, 2026-08-31). `/secrets pull` writes the keystore +
// passwords into the gitignored secrets/live/android/keystores/; CI may override via KEYSTORE_* env.
// A hardcoded fallback here is FORBIDDEN even as a "sample": forks swap the sample for the real
// credential (observed in 4+ apps), and a literal turns every ordinary grep/sed of this file into
// a secret spill that the output guards cannot catch.
val ksPropsFile = project.resolveSecretPath("upload_keystore_properties")
val signingProps = Properties().apply {
    if (ksPropsFile.exists()) ksPropsFile.inputStream().use { load(it) }
}
val ksFile = System.getenv("KEYSTORE_PATH")?.let { file(it) }
    ?: project.resolveSecretPath("upload_keystore")
// The two transports use DIFFERENT names, by design: env vars are KEYSTORE_* (CI), while the
// properties file uses the `name:` fields secrets/LAYOUT.yaml declares (storePassword / keyAlias /
// keyPassword). In LAYOUT, `source_env:` is only where the VALUE comes from — NOT the key it is
// written under. (An earlier revision changed these reads to KEYSTORE_* after observing a fork whose
// properties file had those keys; that fork was simply missing secrets/LAYOUT.yaml, so its file had
// been written by the manifest/env path instead of the LAYOUT pass. Reverted 2026-09-03.)
val ksStorePass = System.getenv("KEYSTORE_PASSWORD") ?: signingProps.getProperty("storePassword")
val ksKeyAlias = System.getenv("KEYSTORE_ALIAS") ?: signingProps.getProperty("keyAlias")
val ksKeyPass = System.getenv("KEYSTORE_ALIAS_PASSWORD") ?: signingProps.getProperty("keyPassword")
val releaseSigningReady = ksFile.exists() && !ksStorePass.isNullOrBlank() &&
    !ksKeyAlias.isNullOrBlank() && !ksKeyPass.isNullOrBlank()

android {
    // Namespace is the STABLE code-gen package (BuildConfig / R live here) — deliberately fixed to the
    // module's own source package, NOT the white-label applicationId. Decoupling the two is what lets a
    // fork rebrand `applicationId` (market identity) with zero source edits while `BuildConfig` stays at a
    // stable import path (`cmp.android.app.BuildConfig`, same package as this module's Kotlin).
    namespace = "cmp.android.app"

    defaultConfig {
        applicationId = appId
        // app_name is injected from libs.versions.toml — no hardcoded strings.xml entry needed
        resValue("string", "app_name", appDisplayName)
        versionName = System.getenv("VERSION") ?: project.dynamicVersion
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        vectorDrawables.useSupportLibrary = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (releaseSigningReady) {
                storeFile = ksFile
                storePassword = ksStorePass
                keyAlias = ksKeyAlias
                keyPassword = ksKeyPass
                enableV1Signing = true
                enableV2Signing = true
            } else {
                logger.warn(
                    "⚠ release signing not configured — run `/secrets pull` to materialize " +
                        "secrets/live/android/keystores/ (or set KEYSTORE_* env). Build will be UNSIGNED.",
                )
            }
        }
    }

    buildTypes {
        // debug/staging/release are registered by org.convention.kmp.flavors via
        // KMPFlavorsConventionPlugin (isDebuggable, applicationIdSuffix, isMinifyEnabled).
        // Only Android-app-specific settings that the plugin doesn't own live here.
        getByName("staging") {
            isJniDebuggable = false
            signingConfig = if (releaseSigningReady) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro", "fork-proguard-rules.pro")
        }
        release {
            isShrinkResources = true
            isJniDebuggable = false
            signingConfig = if (releaseSigningReady) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro", "fork-proguard-rules.pro")
        }
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    packaging {
        resources {
            excludes.add("/META-INF/{AL2.0,LGPL2.1}")
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    // TODO:: Workaround for Ktor(3.2.0) R8/ProGuard Issue
    androidComponents {
        onVariants { variant ->
            variant.instrumentation.transformClassesWith(
                FieldSkippingClassVisitor.Factory::class.java,
                scope = InstrumentationScope.ALL,
            ) { params ->
                params.classes.add("io.ktor.client.plugins.Messages")
            }
        }
    }
}

// Keep the SECOND Ktor engine out of the Android app. cmp-firebase (kmp-toolkit) declares
// ktor-client-cio but never references it on Android (0 references in its classes.jar, measured
// 2026-12-25); every HttpClient in core-base/network is OkHttp. Left in, CIO cost ~150 KB of dex,
// dragged an older ktor-client-core onto the graph, and made Ktor's ServiceLoader engine choice
// depend on classpath order. App-level because a KMP source-set `api(provider) { exclude }` has no
// such overload; remove once kmp-toolkit drops the dependency at source.
configurations.configureEach {
    exclude(group = "io.ktor", module = "ktor-client-cio")
    exclude(group = "io.ktor", module = "ktor-client-cio-jvm")
}

dependencies {
    implementation(platform(libs.firebase.bom))

    implementation(projects.cmpShared)
    implementation(projects.core.ui)
    implementation(projects.core.firebase)
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(projects.core.datastore)
    implementation(projects.core.platform)
    implementation(projects.core.sync)

    // Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.tracing.ktx)

    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)

    implementation(libs.kermit.koin)

    implementation(libs.coil.kt)

    implementation(libs.filekit.core)
    implementation(libs.filekit.compose)
    implementation(libs.filekit.dialog.compose)
    implementation(libs.filekit.coil)

    runtimeOnly(libs.androidx.compose.runtime)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.compose.ui.test)

    androidTestImplementation(libs.androidx.compose.ui.test)
    androidTestImplementation(libs.androidx.test.ext.junit)

    testImplementation(libs.koin.test.junit4)
}

// INTERIM — AGP 9.4.0 rejects app-bundle entries containing ':' ("Entry name contains invalid
// characters: root/META-INF/<group>:<artifact>.kotlin_module" at buildPreBundle). Kotlin 2.4 records a
// library's module name as "group:artifact", and R8 writes a .kotlin_module under that name for every
// library whose Kotlin metadata it KEEPS — so a fork that keeps a library wholesale in
// proguard-rules.pro (`-keep class pkg.** { *; }`) breaks its Play bundle; the template, which keeps
// none, does not. Rename ':' → '_' in R8's output, the exact name Kotlin itself publishes.
// Remove when R8 sanitizes the name (https://issuetracker.google.com/issues/543685256) or every
// wholesale-kept library publishes a colon-free module name.
tasks.matching { it.name.startsWith("minify") && it.name.endsWith("WithR8") }.configureEach {
    doLast {
        outputs.files.asFileTree.matching { include("**/*.jar") }.forEach { jar ->
            val needsFix = ZipFile(jar).use { zip ->
                zip.entries().asSequence().any { it.name.endsWith(".kotlin_module") && ':' in it.name }
            }
            if (!needsFix) return@forEach
            val tmp = File(jar.parentFile, "${jar.name}.tmp")
            ZipFile(jar).use { zip ->
                ZipOutputStream(tmp.outputStream()).use { out ->
                    val seen = mutableSetOf<String>()
                    zip.entries().asSequence().forEach { entry ->
                        val name = if (entry.name.endsWith(".kotlin_module")) entry.name.replace(':', '_') else entry.name
                        if (!seen.add(name)) return@forEach
                        out.putNextEntry(ZipEntry(name))
                        zip.getInputStream(entry).use { it.copyTo(out) }
                        out.closeEntry()
                    }
                }
            }
            check(jar.delete() && tmp.renameTo(jar)) { "kotlin_module rename failed for $jar" }
        }
    }
}

dependencyGuard {
    configuration("prodReleaseRuntimeClasspath") {
        modules = true
        tree = true
    }
}

// ── Fork-owned seam (white-label, mirrors core/<mod>/module-deps.gradle.kts) ────────────────────
// A fork's own Android-app dependencies, manifest placeholders and BuildConfig fields go in
// `cmp-android/module-deps.gradle.kts` — a file a template sync never touches. String configuration
// names (`"implementation"(...)`) there: type-safe `libs.` accessors are not generated for script plugins.
project.file("module-deps.gradle.kts").takeIf { it.exists() }?.let { apply(from = it) }

baselineProfile {
    // Don't build on every iteration of a full assemble.
    // Instead enable generation directly for the release build variant.
    automaticGenerationDuringBuild = false

    // Make use of Dex Layout Optimizations via Startup Profiles
    dexLayoutOptimization = true
}
