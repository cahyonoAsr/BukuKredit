package com.bukukredit.bukukredit.data.local

import android.content.Context
import android.util.Base64
import java.io.File
import java.security.MessageDigest

/**
 * Stores customer/KYC photo payloads locally on the device and returns a compact reference string
 * (`local_media://<sha256_prefix>.jpg`) so Firestore documents do not carry large Base64 blobs.
 *
 * Compatible with existing Base64 values: callers can check [isLocalRef] before resolving.
 */
object LocalMediaOffloadStore {
    const val LOCAL_REF_PREFIX = "local_media://"

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "media_offload").apply { mkdirs() }
    }

    fun isLocalRef(value: String?): Boolean {
        return !value.isNullOrBlank() && value.startsWith(LOCAL_REF_PREFIX)
    }

    fun saveBase64Locally(context: Context, base64Payload: String): String {
        val clean = base64Payload.trim()
        if (clean.isEmpty() || isLocalRef(clean)) return clean
        val raw = runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull() ?: return clean
        val digest = MessageDigest.getInstance("SHA-256").digest(raw)
        val key = digest.take(12).joinToString("") { "%02x".format(it) } + ".jpg"
        val file = File(mediaDir(context), key)
        if (!file.exists()) {
            file.writeBytes(raw)
        }
        return "$LOCAL_REF_PREFIX$key"
    }

    fun resolveToFile(context: Context, refOrBase64: String?): File? {
        if (!isLocalRef(refOrBase64)) return null
        val key = refOrBase64!!.removePrefix(LOCAL_REF_PREFIX).replace(Regex("[^a-zA-Z0-9._-]"), "")
        if (key.isBlank()) return null
        val file = File(mediaDir(context), key)
        return if (file.exists()) file else null
    }

    fun loadBase64FromRef(context: Context, ref: String?): String? {
        val file = resolveToFile(context, ref) ?: return null
        return runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }
}
