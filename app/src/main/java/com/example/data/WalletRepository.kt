package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class WalletRepository(
    private val cardDao: CardDao,
    private val stackDao: StackDao? = null
) {

    val allCards: Flow<List<CardEntity>> = cardDao.getAllCards()
    val allStacks: Flow<List<StackEntity>> = stackDao?.getAllStacks() ?: flowOf(
        listOf(StackEntity(id = 1L, name = "Personal", iconKey = StackPurpose.WALLET.key, sortOrder = 0))
    )

    suspend fun ensureDefaultStack(): Long = withContext(Dispatchers.IO) {
        val dao = stackDao ?: return@withContext 1L
        val existing = dao.getAllStacksSync()
        if (existing.isEmpty()) {
            dao.insertStack(
                StackEntity(
                    id = 1L,
                    name = "Personal",
                    iconKey = StackPurpose.WALLET.key,
                    sortOrder = 0
                )
            )
            1L
        } else {
            existing.first().id
        }
    }

    suspend fun createStack(name: String, iconKey: String = StackPurpose.WALLET.key): Long = withContext(Dispatchers.IO) {
        val dao = stackDao ?: return@withContext 1L
        ensureDefaultStack()
        val maxOrder = dao.getMaxSortOrder() ?: 0
        val cleanName = name.trim().ifBlank { "Stack ${maxOrder + 2}" }
        dao.insertStack(
            StackEntity(
                name = cleanName,
                iconKey = iconKey,
                sortOrder = maxOrder + 1
            )
        )
    }

    suspend fun renameStack(stack: StackEntity, newName: String, iconKey: String = stack.iconKey) = withContext(Dispatchers.IO) {
        val dao = stackDao ?: return@withContext
        val cleanName = newName.trim().ifBlank { stack.name }
        dao.updateStack(stack.copy(name = cleanName, iconKey = iconKey))
    }

    suspend fun deleteStackAndMoveCards(stack: StackEntity): Long = withContext(Dispatchers.IO) {
        val dao = stackDao ?: return@withContext 1L
        val all = dao.getAllStacksSync()
        if (all.size <= 1) {
            return@withContext stack.id
        }
        val fallbackStack = all.firstOrNull { it.id != stack.id } ?: return@withContext stack.id
        cardDao.reassignCardsBetweenStacks(fromStackId = stack.id, toStackId = fallbackStack.id)
        dao.deleteStack(stack)
        fallbackStack.id
    }

    suspend fun moveCardToStack(card: CardEntity, targetStackId: Long) = withContext(Dispatchers.IO) {
        if (card.stackId == targetStackId) return@withContext
        val nextSlot = cardDao.getMaxSlotIndexInStack(targetStackId) + 1
        cardDao.moveCardToStack(
            cardId = card.id,
            targetStackId = targetStackId,
            newSlotIndex = nextSlot
        )
    }

    suspend fun setCardHidden(cardId: Long, hidden: Boolean) = withContext(Dispatchers.IO) {
        cardDao.setCardHidden(cardId = cardId, isHidden = hidden)
    }

    suspend fun getCardById(id: Long): Flow<CardEntity?> = cardDao.getCardById(id)

    suspend fun saveCard(card: CardEntity): Long = withContext(Dispatchers.IO) {
        if (card.id == 0L) {
            val resolvedSlot = if (card.slotIndex == 0) {
                cardDao.getMaxSlotIndexInStack(card.stackId) + 1
            } else {
                card.slotIndex
            }
            cardDao.insertCard(card.copy(slotIndex = resolvedSlot))
        } else {
            cardDao.updateCard(card)
            card.id
        }
    }

    suspend fun deleteCard(card: CardEntity) = withContext(Dispatchers.IO) {
        cardDao.deleteCard(card)
    }

    suspend fun deleteCardById(id: Long) = withContext(Dispatchers.IO) {
        cardDao.deleteCardById(id)
    }

    suspend fun updateSlotIndices(cards: List<CardEntity>) = withContext(Dispatchers.IO) {
        val updated = cards.mapIndexed { index, card ->
            card.copy(slotIndex = index)
        }
        cardDao.updateCards(updated)
    }

    /**
     * Builds raw cards JSON including stacks metadata.
     */
    fun buildRawCardsJson(
        cards: List<CardEntity>,
        backupName: String = "One Wallet Backup",
        stacks: List<StackEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("version", 4)
        root.put("app", "One Wallet")
        root.put("backupName", backupName)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        root.put("cardCount", cards.size)

        if (stacks.isNotEmpty()) {
            val stacksArray = JSONArray()
            for (s in stacks) {
                val sObj = JSONObject()
                sObj.put("id", s.id)
                sObj.put("name", s.name)
                sObj.put("iconKey", s.iconKey)
                sObj.put("sortOrder", s.sortOrder)
                stacksArray.put(sObj)
            }
            root.put("stacks", stacksArray)
        }

        val cardsArray = JSONArray()
        for (c in cards) {
            val obj = JSONObject()
            obj.put("title", c.title)
            obj.put("cardholderName", c.cardholderName)
            obj.put("cardNumber", c.cardNumber)
            obj.put("expiryDate", c.expiryDate)
            obj.put("cvv", c.cvv)
            obj.put("cardType", c.cardType)
            obj.put("category", c.category)
            obj.put("bankOrIssuer", c.bankOrIssuer)
            obj.put("themeColorHex", c.themeColorHex)
            obj.put("gradientEndHex", c.gradientEndHex)
            obj.put("notes", c.notes)
            obj.put("nfcTagUid", c.nfcTagUid)
            obj.put("scannedVia", c.scannedVia)
            obj.put("cardArtUrl", c.cardArtUrl)
            obj.put("isFavorite", c.isFavorite)
            obj.put("slotIndex", c.slotIndex)
            obj.put("stackId", c.stackId)
            obj.put("isHidden", c.isHidden)
            cardsArray.put(obj)
        }
        root.put("cards", cardsArray)
        return root.toString(2)
    }

    /**
     * Exports cards encrypted with a user-provided passphrase using AES-256-GCM + PBKDF2.
     */
    suspend fun exportEncryptedBackupJson(
        cards: List<CardEntity>,
        passphrase: String,
        backupName: String = "One Wallet Backup",
        stacks: List<StackEntity> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val rawJson = buildRawCardsJson(cards, backupName, stacks)
        if (passphrase.isBlank()) {
            return@withContext rawJson
        }

        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)

        val iv = ByteArray(12)
        random.nextBytes(iv)

        val keySpec = PBEKeySpec(passphrase.toCharArray(), salt, 10000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val secretKeyBytes = factory.generateSecret(keySpec).encoded
        val secretKey = SecretKeySpec(secretKeyBytes, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(rawJson.toByteArray(StandardCharsets.UTF_8))

        val encryptedRoot = JSONObject()
        encryptedRoot.put("version", 4)
        encryptedRoot.put("app", "One Wallet")
        encryptedRoot.put("encrypted", true)
        encryptedRoot.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
        encryptedRoot.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
        encryptedRoot.put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        encryptedRoot.put("cardCount", cards.size)
        encryptedRoot.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))

        encryptedRoot.toString(2)
    }

    /**
     * Restores cards from an encrypted or plain backup payload.
     */
    suspend fun restoreEncryptedBackupJson(
        payload: String,
        passphrase: String,
        replaceExisting: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val trimmed = payload.trim()
            val jsonRoot = JSONObject(trimmed)

            val decryptedJsonString: String = if (jsonRoot.optBoolean("encrypted", false)) {
                if (passphrase.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("This backup is encrypted. Please enter the passphrase."))
                }

                val saltBase64 = jsonRoot.getString("salt")
                val ivBase64 = jsonRoot.getString("iv")
                val ciphertextBase64 = jsonRoot.getString("ciphertext")

                val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
                val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
                val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)

                val keySpec = PBEKeySpec(passphrase.toCharArray(), salt, 10000, 256)
                val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                val secretKeyBytes = factory.generateSecret(keySpec).encoded
                val secretKey = SecretKeySpec(secretKeyBytes, "AES")

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                val decryptedBytes = cipher.doFinal(ciphertext)
                String(decryptedBytes, StandardCharsets.UTF_8)
            } else {
                trimmed
            }

            restoreRawCardsJson(decryptedJsonString, replaceExisting)
        } catch (e: javax.crypto.AEADBadTagException) {
            Result.failure(IllegalArgumentException("Incorrect passphrase or corrupted backup data."))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to restore backup"))
        }
    }

    private suspend fun restoreRawCardsJson(jsonString: String, replaceExisting: Boolean): Result<Int> {
        val root = JSONObject(jsonString)
        if (!root.has("cards")) {
            return Result.failure(IllegalArgumentException("Invalid One Wallet backup format"))
        }

        if (replaceExisting) {
            cardDao.deleteAll()
        }

        val stackIdMap = mutableMapOf<Long, Long>()
        if (root.has("stacks") && stackDao != null) {
            val stacksArray = root.getJSONArray("stacks")
            val existingStacks = stackDao.getAllStacksSync()
            for (i in 0 until stacksArray.length()) {
                val sObj = stacksArray.getJSONObject(i)
                val oldId = sObj.optLong("id", 1L)
                val name = sObj.optString("name", "Personal")
                val iconKey = sObj.optString("iconKey", StackPurpose.WALLET.key)
                val sortOrder = sObj.optInt("sortOrder", i)
                val existingMatch = existingStacks.firstOrNull { it.id == oldId || it.name.equals(name, ignoreCase = true) }
                val mappedId = if (existingMatch != null) {
                    existingMatch.id
                } else {
                    stackDao.insertStack(StackEntity(name = name, iconKey = iconKey, sortOrder = sortOrder))
                }
                stackIdMap[oldId] = mappedId
            }
        }
        val defaultStackId = ensureDefaultStack()

        val cardsArray = root.getJSONArray("cards")
        val restoredCards = mutableListOf<CardEntity>()
        for (i in 0 until cardsArray.length()) {
            val obj = cardsArray.getJSONObject(i)
            val originalStackId = obj.optLong("stackId", 1L)
            val mappedStackId = stackIdMap[originalStackId] ?: defaultStackId
            val card = CardEntity(
                title = obj.optString("title", "Imported Card"),
                cardholderName = obj.optString("cardholderName", ""),
                cardNumber = obj.optString("cardNumber", ""),
                expiryDate = obj.optString("expiryDate", ""),
                cvv = obj.optString("cvv", ""),
                cardType = obj.optString("cardType", "VISA"),
                category = obj.optString("category", "PAYMENT"),
                bankOrIssuer = obj.optString("bankOrIssuer", ""),
                themeColorHex = obj.optString("themeColorHex", "#1E293B"),
                gradientEndHex = obj.optString("gradientEndHex", "#0F172A"),
                notes = obj.optString("notes", ""),
                nfcTagUid = obj.optString("nfcTagUid", ""),
                scannedVia = obj.optString("scannedVia", "BACKUP_RESTORE"),
                cardArtUrl = obj.optString("cardArtUrl", ""),
                isFavorite = obj.optBoolean("isFavorite", false),
                slotIndex = obj.optInt("slotIndex", i),
                stackId = mappedStackId,
                isHidden = obj.optBoolean("isHidden", false)
            )
            restoredCards.add(card)
        }

        cardDao.insertCards(restoredCards)
        return Result.success(restoredCards.size)
    }

    suspend fun exportBackupJson(cards: List<CardEntity>, backupName: String = "One Wallet Backup"): String = withContext(Dispatchers.IO) {
        buildRawCardsJson(cards, backupName)
    }

    suspend fun restoreBackupJson(jsonString: String, replaceExisting: Boolean = false): Result<Int> = withContext(Dispatchers.IO) {
        restoreEncryptedBackupJson(jsonString, "", replaceExisting)
    }
}
