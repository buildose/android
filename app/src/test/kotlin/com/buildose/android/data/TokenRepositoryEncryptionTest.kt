package com.buildose.android.data

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TokenRepositoryEncryptionTest {

  @Test
  fun tokenPayloadCodec_encryptsAndDecryptsAuthState() {
    AeadConfig.register()
    val handle = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
    val aead = handle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    val original = EncryptedAuthState(
      accessToken = "acc_123",
      refreshToken = "ref_456",
      expiresAtMillis = 1_800_000_000_000L,
    )

    val ciphertext = TokenPayloadCodec.encrypt(original, aead)
    val decoded = TokenPayloadCodec.decrypt(ciphertext, aead)

    assertEquals(original, decoded)
  }

  @Test
  fun tokenPayloadCodec_rejectsTamperedCiphertext() {
    AeadConfig.register()
    val aead = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
      .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    val ciphertext = TokenPayloadCodec.encrypt(
      EncryptedAuthState(accessToken = "acc_123", refreshToken = "ref_456", expiresAtMillis = 1L),
      aead,
    )
    ciphertext[0] = (ciphertext[0].toInt() xor 0xFF).toByte()

    assertThrows(Exception::class.java) {
      TokenPayloadCodec.decrypt(ciphertext, aead)
    }
  }
}
