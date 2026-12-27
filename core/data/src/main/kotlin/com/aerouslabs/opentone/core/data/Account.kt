package com.aerouslabs.opentone.core.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.accountDataStore: DataStore<Preferences> by preferencesDataStore(name = "opentone_account")

/**
 * The listener's signed-in YouTube Music session: the cookies Google's own sign-in page left (OpenTone
 * never sees a password). Sealed at rest with a key that lives in the phone's Keystore and never
 * leaves it, so the session can't be read off the phone's storage. Signing out forgets it.
 */
class Account(context: Context) {
    private val dataStore = context.applicationContext.accountDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> })
    private val _cookies = MutableStateFlow<String?>(null)

    /** The session's `Cookie` header, or null when signed out. */
    val cookies: StateFlow<String?> = _cookies.asStateFlow()

    init {
        scope.launch {
            val prefs = runCatching { dataStore.data.first() }.getOrNull() ?: return@launch
            val decrypted = open(prefs[KEY_SEALED])
            if (decrypted != null) {
                _cookies.compareAndSet(null, decrypted)
            }
        }
    }

    fun signIn(cookieHeader: String) {
        val encrypted = seal(cookieHeader)
        _cookies.value = cookieHeader
        scope.launch { dataStore.edit { it[KEY_SEALED] = encrypted } }
    }

    fun signOut() {
        _cookies.value = null
        scope.launch { dataStore.edit { it.remove(KEY_SEALED) } }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun seal(text: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val sealed = cipher.iv + cipher.doFinal(text.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    /** The stored session, or null if there's none or it can't be opened (a new phone, a reset Keystore). */
    private fun open(encoded: String?): String? = runCatching {
        val sealed = Base64.decode(encoded ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, IV)) }
        String(cipher.doFinal(sealed, IV, sealed.size - IV), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "opentone.session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV = 12
        val KEY_SEALED = stringPreferencesKey("sealed")
    }
}
