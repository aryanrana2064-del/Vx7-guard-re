package com.vx7.callguard.core.security

import com.vx7.callguard.domain.model.*
import java.io.*
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passphrase-encrypted backup (PBKDF2-HMAC-SHA256 + AES-256-GCM), portable between devices.
 * Layout: magic | salt(16) | iv(12) | ciphertext.
 */
object BackupCodec {
    private val MAGIC = "VX7CG1".toByteArray()
    private const val ITERATIONS = 210_000
    private const val MAX_ITEMS = 1_000_000

    fun encrypt(data: List<BackupSession>, passphrase: CharArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(passphrase, salt), GCMParameterSpec(128, iv))
        cipher.updateAAD(MAGIC)
        return MAGIC + salt + iv + cipher.doFinal(serialize(data))
    }

    /** Throws on a wrong passphrase, a modified file or an unrecognised format. */
    fun decrypt(bytes: ByteArray, passphrase: CharArray): List<BackupSession> {
        require(bytes.size > 34 && bytes.copyOfRange(0, 6).contentEquals(MAGIC)) { "Not a VX7 Call Guard backup" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(passphrase, bytes.copyOfRange(6, 22)), GCMParameterSpec(128, bytes.copyOfRange(22, 34)))
        cipher.updateAAD(MAGIC)
        return deserialize(cipher.doFinal(bytes, 34, bytes.size - 34))
    }

    private fun key(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(PBEKeySpec(passphrase, salt, ITERATIONS, 256)).encoded, "AES")
    }

    private fun DataOutputStream.text(value: String?) {
        writeBoolean(value != null)
        if (value != null) writeUTF(value)
    }

    private fun DataInputStream.text(): String? = if (readBoolean()) readUTF() else null

    private fun DataInputStream.size(): Int = readInt().also { require(it in 0..MAX_ITEMS) { "Corrupt backup" } }

    private fun serialize(data: List<BackupSession>): ByteArray {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            out.writeInt(data.size)
            for (item in data) {
                val s = item.session
                out.writeLong(s.startTime)
                out.writeLong(s.endTime ?: -1)
                out.writeLong(s.duration)
                out.writeUTF(s.callState)
                out.writeInt(s.simSlot ?: -1)
                out.writeUTF(s.detectionStatus.name)
                out.writeInt(item.events.size)
                for (e in item.events) {
                    out.writeUTF(e.type.name)
                    out.writeUTF(e.evidence.name)
                    out.writeUTF(e.confidence.name)
                    out.writeLong(e.timestamp)
                    out.writeUTF(e.description)
                }
                out.writeInt(item.participants.size)
                for (p in item.participants) {
                    out.writeUTF(p.callId)
                    out.text(p.displayName)
                    out.text(p.phoneNumber)
                    out.writeUTF(p.numberAvailability.name)
                    out.writeUTF(p.contactMatch.name)
                    out.writeUTF(p.verification.name)
                    out.writeUTF(p.infoSource)
                    out.text(p.countryCode)
                }
            }
        }
        return buffer.toByteArray()
    }

    private fun deserialize(bytes: ByteArray): List<BackupSession> {
        val input = DataInputStream(ByteArrayInputStream(bytes))
        return List(input.size()) {
            val start = input.readLong()
            val end = input.readLong().takeIf { it >= 0 }
            val duration = input.readLong()
            val state = input.readUTF()
            val sim = input.readInt().takeIf { it >= 0 }
            val status = DetectionStatus.valueOf(input.readUTF())
            val events = List(input.size()) {
                CallEvent(
                    EventType.valueOf(input.readUTF()), EvidenceType.valueOf(input.readUTF()),
                    Confidence.valueOf(input.readUTF()), input.readLong(), input.readUTF()
                )
            }
            val participants = List(input.size()) {
                Participant(
                    callId = input.readUTF(), displayName = input.text(), phoneNumber = input.text(),
                    numberAvailability = NumberAvailability.valueOf(input.readUTF()),
                    contactMatch = ContactMatch.valueOf(input.readUTF()),
                    verification = VerificationStatus.valueOf(input.readUTF()),
                    infoSource = input.readUTF(), countryCode = input.text()
                )
            }
            BackupSession(CallSession(0, start, end, duration, state, sim, status), events, participants)
        }
    }
}
