/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.database

import androidx.room3.Room
import io.github.pasichdev.sealite.SealiteDriver
import io.github.pasichdev.sealite.SealiteKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * KMPPT-107 F1 — PROOF that Room opens through an SQLCipher-encrypted driver (Sealite) keyed by a
 * 32-byte raw key (the shape the vault data key takes). This validates the whole approach + the
 * single-author dependency against the REAL [AppDatabase] on desktop; it does NOT yet wire the
 * production driver (that keys from the vault post-unlock and is device-verified).
 */
class SealiteEncryptedDatabaseTest {

    private val dbFile: File = File.createTempFile("kpt-enc-db-", ".db").also { it.delete() }
    private val key = ByteArray(32) { (it * 7 + 3).toByte() }

    @AfterTest
    fun cleanUp() {
        dbFile.delete()
    }

    private fun openEncrypted(): AppDatabase =
        Room.databaseBuilder<AppDatabase>(name = dbFile.absolutePath)
            .setDriver(SealiteKey.raw(key).use { SealiteDriver(it) })
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

    @Test
    fun the_database_file_is_ciphertext_not_plaintext_sqlite() = runTest {
        val db = openEncrypted()
        db.loanDao.upsert(sampleLoan())
        db.close()

        val header = dbFile.readBytes().copyOfRange(0, 16).decodeToString()
        assertFalse(
            header.startsWith("SQLite format 3"),
            "an SQLCipher-encrypted database file must NOT begin with the plaintext SQLite magic",
        )
    }

    @Test
    fun data_round_trips_through_the_encrypted_database() = runTest {
        openEncrypted().apply { loanDao.upsert(sampleLoan()) }.close()
        val reopened = openEncrypted()
        val got = reopened.loanDao.getById("loan-1")
        reopened.close()
        assertEquals("Home Mortgage", got?.name)
    }

    private fun sampleLoan() = LoanEntity(
        id = "loan-1",
        name = "Home Mortgage",
        kind = LoanKind.AUTO,
        principal = 250_000.0,
        principalRemaining = 200_000.0,
        annualRatePercent = 6.5,
        tenureMonths = 240,
        monthsRemaining = 200,
        monthlyPayment = 1_800.0,
        nextDueDate = LocalDate(2026, 2, 1),
        totalPaid = 50_000.0,
        createdAtMs = 0L,
        updatedAtMs = 0L,
    )
}
