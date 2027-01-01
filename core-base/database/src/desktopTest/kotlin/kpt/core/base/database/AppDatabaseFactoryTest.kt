/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.database

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Unit-tests the desktop [AppDatabaseFactory] path resolver — the OS-branch logic in
 * `getDatabasePath`, which decides WHERE each platform's Room file lands. A regression here puts a
 * fork's data in the wrong directory (or collides two template-derived apps), with no build error to
 * catch it, so each OS branch and the fork-override `databaseDirName` are pinned explicitly.
 *
 * `os.name` / `user.home` are overridden per-test so all three branches are exercised deterministically
 * on one runner, then restored in [restore] so no other test sees mutated globals.
 */
class AppDatabaseFactoryTest {

    private val originalOsName: String? = System.getProperty("os.name")
    private val originalUserHome: String? = System.getProperty("user.home")

    @AfterTest
    fun restore() {
        originalOsName?.let { System.setProperty("os.name", it) }
        originalUserHome?.let { System.setProperty("user.home", it) }
    }

    private fun withEnv(osName: String, userHome: String) {
        System.setProperty("os.name", osName)
        System.setProperty("user.home", userHome)
    }

    @Test
    fun defaultDirNameIsTemplateNeutral() {
        assertEquals("KptDatabase", AppDatabaseFactory.DEFAULT_DATABASE_DIR_NAME)
        assertEquals("KptDatabase", AppDatabaseFactory().databaseDirName)
    }

    @Test
    fun macOsResolvesUnderApplicationSupport() {
        withEnv("Mac OS X", "/home/tester")
        val expected = File(File("/home/tester", "Library/Application Support/KptDatabase"), "app.db")
        assertEquals(expected, AppDatabaseFactory().getDatabasePath("app.db"))
    }

    @Test
    fun linuxResolvesUnderLocalShare() {
        withEnv("Linux", "/home/tester")
        val expected = File(File("/home/tester", ".local/share/KptDatabase"), "app.db")
        assertEquals(expected, AppDatabaseFactory().getDatabasePath("app.db"))
    }

    @Test
    fun windowsResolvesUnderDirNameRegardlessOfAppData() {
        withEnv("Windows 11", "/home/tester")
        // APPDATA is not settable from the JVM, so assert the structure the Windows branch guarantees:
        // the file sits directly inside the <databaseDirName> directory.
        val path = AppDatabaseFactory().getDatabasePath("app.db")
        assertEquals("app.db", path.name)
        assertEquals("KptDatabase", path.parentFile?.name)
    }

    @Test
    fun forkDirNameOverrideIsHonoured() {
        withEnv("Mac OS X", "/home/tester")
        val expected = File(File("/home/tester", "Library/Application Support/MifosDatabase"), "finance.db")
        assertEquals(expected, AppDatabaseFactory("MifosDatabase").getDatabasePath("finance.db"))
    }

    @Test
    fun databaseFileNameIsAppendedVerbatim() {
        withEnv("Linux", "/home/tester")
        assertEquals("my-fork.db", AppDatabaseFactory().getDatabasePath("my-fork.db").name)
    }

    @Test
    fun differentDirNamesIsolateForkData() {
        withEnv("Linux", "/home/tester")
        val a = AppDatabaseFactory("AppOne").getDatabasePath("app.db")
        val b = AppDatabaseFactory("AppTwo").getDatabasePath("app.db")
        assertTrue(a != b, "two forks with distinct databaseDirName must resolve to distinct paths")
    }
}
