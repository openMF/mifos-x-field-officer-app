/*
 * Copyright 2024 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.ui.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Android implementation of `ShareUtils`. */
actual object ShareUtils {

    private var activityProvider: () -> Activity = {
        throw IllegalArgumentException(
            "You need to implement the 'activityProvider' to provide the required Activity. " +
                "Just make sure to set a valid activity using " +
                "the 'setActivityProvider()' method.",
        )
    }

    /** `setActivityProvider` on Android. */
    fun setActivityProvider(provider: () -> Activity) {
        activityProvider = provider
    }

    /** `shareText` on Android. */
    actual suspend fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val intentChooser = Intent.createChooser(intent, null)
        activityProvider.invoke().startActivity(intentChooser)
    }

    /** `shareImage` on Android. */
    actual suspend fun shareImage(title: String, image: ImageBitmap) {
        val context = activityProvider.invoke().application.baseContext

        val uri = saveImage(image.asAndroidBitmap(), context)

        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, uri)
            setDataAndType(uri, "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val shareIntent = Intent.createChooser(sendIntent, title)
        activityProvider.invoke().startActivity(shareIntent)
    }

    /** `shareImage` on Android. */
    @OptIn(ExperimentalResourceApi::class)
    actual suspend fun shareImage(title: String, byte: ByteArray) {
        val context = activityProvider.invoke().application.baseContext
        val imageBitmap = byte.decodeToImageBitmap()

        val uri = saveImage(imageBitmap.asAndroidBitmap(), context)

        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, uri)
            setDataAndType(uri, "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val shareIntent = Intent.createChooser(sendIntent, title)
        activityProvider.invoke().startActivity(shareIntent)
    }

    private suspend fun saveImage(image: Bitmap, context: Context): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                val imagesFolder = File(context.cacheDir, "images")
                imagesFolder.mkdirs()
                val file = File(imagesFolder, "shared_image.png")

                val stream = FileOutputStream(file)
                image.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
                stream.close()

                FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            } catch (e: IOException) {
                Log.d("saving bitmap", "saving bitmap error ${e.message}")
                null
            }
        }
    }

    /** `openUrl` on Android. */
    actual fun openUrl(url: String) {
        val context = ShareUtils.activityProvider.invoke().application.baseContext
        val uri = url.let { url.toUri() }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = uri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** `openAppInfo` on Android. */
    actual fun openAppInfo() {
        val context = activityProvider.invoke().application.baseContext
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** `callPhone` on Android. */
    actual fun callPhone(number: String) {
        val context = activityProvider.invoke().application.baseContext
        val uri = Uri.parse("tel:$number")
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = uri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** `sendEmail` on Android. */
    actual fun sendEmail(to: String, subject: String?, body: String?) {
        val context = activityProvider.invoke().application.baseContext
        val uriBuilder = StringBuilder("mailto:").append(to)
        val query = mutableListOf<String>()
        subject?.let { query.add("subject=" + Uri.encode(it)) }
        body?.let { query.add("body=" + Uri.encode(it)) }
        if (query.isNotEmpty()) {
            uriBuilder.append("?").append(query.joinToString("&"))
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(uriBuilder.toString())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** `sendViaSMS` on Android. */
    actual fun sendViaSMS(number: String, message: String) {
        val context = activityProvider.invoke().application.baseContext
        val uri = if (number.isNotEmpty()) {
            Uri.parse("sms:$number")
        } else {
            Uri.parse("sms:")
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = uri
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** `copyText` on Android. */
    actual fun copyText(text: String) {
        val context = activityProvider.invoke().application.baseContext
        val isDebuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        copyToClipboard(context, text, sensitive = false, clearAfterMillis = if (isDebuggable) null else 60_000L)
    }

    /** `copySensitiveText` on Android: marked sensitive, cleared after [clearAfterSeconds] in every build. */
    actual fun copySensitiveText(text: String, clearAfterSeconds: Int) {
        val context = activityProvider.invoke().application.baseContext
        copyToClipboard(context, text, sensitive = true, clearAfterMillis = clearAfterSeconds * 1_000L)
    }

    /**
     * Puts [text] on the clipboard under a label unique to this copy, and clears it after
     * [clearAfterMillis] only if that copy is still there — a later copy by the user is never erased.
     * Android 10+ hides the clipboard from a backgrounded app; then a [sensitive] copy is cleared anyway
     * (a secret left on the clipboard is the worse outcome) and a plain one is left alone.
     */
    private fun copyToClipboard(context: Context, text: String, sensitive: Boolean, clearAfterMillis: Long?) {
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val label = "kpt-copy-${System.nanoTime()}"
        val clip = ClipData.newPlainText(label, text)
        if (sensitive) {
            // ClipDescription.EXTRA_IS_SENSITIVE (API 33) by value: honoured there, ignored below it.
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        clipboardManager.setPrimaryClip(clip)
        if (clearAfterMillis == null) return
        Handler(Looper.getMainLooper()).postDelayed({
            val current = runCatching { clipboardManager.primaryClipDescription }.getOrNull()
            val replaced = current != null && current.label != label
            val unknown = current == null && clipboardManager.hasPrimaryClip()
            if (replaced || (unknown && !sensitive)) return@postDelayed
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager.clearPrimaryClip()
            } else {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }, clearAfterMillis)
    }

    /** `shareApp` on Android. */
    actual suspend fun shareApp(storeLink: String, message: String) {
        val shareContent = if (message.isNotEmpty()) {
            "$message\n$storeLink"
        } else {
            storeLink
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareContent)
        }
        val intentChooser = Intent.createChooser(intent, null)
        activityProvider.invoke().startActivity(intentChooser)
    }
}
