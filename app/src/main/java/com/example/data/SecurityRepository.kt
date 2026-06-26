package com.example.data

import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.crypto.CryptoManager
import com.example.crypto.HashUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SecurityRepository(private val dao: SecurityDao) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val scanResultAdapter = moshi.adapter(ScanResultJson::class.java)

    // Passwords flow
    val allPasswords: Flow<List<PasswordEntry>> = dao.getAllPasswords()

    // Scanned messages flow
    val allScannedMessages: Flow<List<ScannedMessage>> = dao.getAllScannedMessages()

    suspend fun insertPassword(
        title: String,
        username: String,
        password: String,
        notes: String,
        category: String
    ) = withContext(Dispatchers.IO) {
        val encryptedTitle = CryptoManager.encryptString(title)
        val encryptedUsername = CryptoManager.encryptString(username)
        val encryptedPassword = CryptoManager.encryptString(password)
        val encryptedNotes = CryptoManager.encryptString(notes)

        val entry = PasswordEntry(
            title = encryptedTitle,
            username = encryptedUsername,
            password = encryptedPassword,
            notes = encryptedNotes,
            category = category
        )
        dao.insertPassword(entry)
    }

    suspend fun updatePassword(entry: PasswordEntry) = withContext(Dispatchers.IO) {
        dao.insertPassword(entry)
    }

    suspend fun deletePassword(entry: PasswordEntry) = withContext(Dispatchers.IO) {
        dao.deletePassword(entry)
    }

    suspend fun deleteScannedMessageById(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteScannedMessageById(id)
    }

    // Master PIN Management
    suspend fun isPinSetup(): Boolean = withContext(Dispatchers.IO) {
        dao.getMasterConfig() != null
    }

    suspend fun setupPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val salt = HashUtils.generateSalt()
        val hash = HashUtils.hashPin(pin, salt)
        val config = MasterConfig(pinHash = hash, pinSalt = salt)
        dao.insertMasterConfig(config)
        true
    }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val config = dao.getMasterConfig() ?: return@withContext false
        val computedHash = HashUtils.hashPin(pin, config.pinSalt)
        computedHash == config.pinHash
    }

    // AI Spam & Fraud Scanning with heuristic fallback
    suspend fun scanMessageOrUrl(text: String, apiKey: String): ScannedMessage = withContext(Dispatchers.IO) {
        if (text.isBlank()) {
            return@withContext ScannedMessage(
                originalText = text,
                riskLevel = "SAFE",
                category = "Safe",
                summary = "Empty content provided.",
                actionAdvice = "Please enter some text or a URL to scan."
            )
        }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            // Local fallback scanner if API key is missing/placeholder
            val localResult = runLocalHeuristicScan(text)
            dao.insertScannedMessage(localResult)
            return@withContext localResult
        }

        val prompt = """
            Analyze the following text or URL for spam, scams, phishing, or general fraud:
            "$text"
            
            Return a JSON object with this exact structure:
            {
              "riskLevel": "HIGH" | "MEDIUM" | "LOW" | "SAFE",
              "category": "Phishing" | "Spam" | "Scam" | "Safe",
              "summary": "Short explanation of the fraud/spam indicators found.",
              "actionAdvice": "Actionable security advice for the user."
            }
        """.trimIndent()

        val systemInstruction = """
            You are an advanced real-time security scanning assistant specialized in detecting phishing, scams, SMS spam, social engineering, and fraudulent URLs.
            You must analyze the input objectively and return only a valid JSON response adhering strictly to the requested schema.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            
            if (responseText != null) {
                val cleanJson = cleanJsonResponse(responseText)
                val scanJson = scanResultAdapter.fromJson(cleanJson)
                if (scanJson != null) {
                    val scannedMessage = ScannedMessage(
                        originalText = text,
                        riskLevel = scanJson.riskLevel.uppercase(),
                        category = scanJson.category,
                        summary = scanJson.summary,
                        actionAdvice = scanJson.actionAdvice
                    )
                    dao.insertScannedMessage(scannedMessage)
                    return@withContext scannedMessage
                }
            }
            throw Exception("Failed to parse response")
        } catch (e: Exception) {
            // Heuristic Fallback in case of networking issues, timeouts, or API errors
            val localResult = runLocalHeuristicScan(text)
            dao.insertScannedMessage(localResult)
            return@withContext localResult
        }
    }

    private fun cleanJsonResponse(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.removePrefix("```json")
        }
        if (clean.endsWith("```")) {
            clean = clean.removeSuffix("```")
        }
        return clean.trim()
    }

    private fun runLocalHeuristicScan(text: String): ScannedMessage {
        val lower = text.lowercase()
        
        // Match common high-risk fraud keywords
        val phishingKeywords = listOf("verify", "login", "password", "bank", "update credentials", "account suspended", "netflix-update", "paypal", "ssn", "irs", "refund")
        val scamKeywords = listOf("win", "won", "lottery", "cash", "prize", "unclaimed", "selected as winner", "congratulations", "gift card", "crypto", "investment", "bitcoin")
        val spamKeywords = listOf("buy now", "discount", "promo", "limited offer", "insurance quote", "cheap", "click here", "subscribe")

        val matchedPhishing = phishingKeywords.filter { lower.contains(it) }
        val matchedScam = scamKeywords.filter { lower.contains(it) }
        val matchedSpam = spamKeywords.filter { lower.contains(it) }

        return when {
            matchedPhishing.isNotEmpty() -> {
                ScannedMessage(
                    originalText = text,
                    riskLevel = "HIGH",
                    category = "Phishing",
                    summary = "Local heuristic engine detected credential harvesting or bank impersonation. Match terms: ${matchedPhishing.joinToString()}.",
                    actionAdvice = "DO NOT click any links, enter credentials, or reply to this message. Report and delete immediately."
                )
            }
            matchedScam.isNotEmpty() -> {
                ScannedMessage(
                    originalText = text,
                    riskLevel = "HIGH",
                    category = "Scam",
                    summary = "Local engine identified unsolicited lottery, prize, or suspicious crypto investment promises. Match terms: ${matchedScam.joinToString()}.",
                    actionAdvice = "Do not share personal financial details. Legitimate entities never ask for fees to release winnings."
                )
            }
            matchedSpam.isNotEmpty() -> {
                ScannedMessage(
                    originalText = text,
                    riskLevel = "MEDIUM",
                    category = "Spam",
                    summary = "Local filters identified marketing spam, pushy deals, or mass promotional keywords. Match terms: ${matchedSpam.joinToString()}.",
                    actionAdvice = "Block the sender and unsubscribe. Avoid replying as it confirms your number/email is active."
                )
            }
            lower.contains("http://") || lower.contains("https://") -> {
                ScannedMessage(
                    originalText = text,
                    riskLevel = "MEDIUM",
                    category = "Safe",
                    summary = "URL detected. Off-line heuristic check completed. No immediate local spam triggers matched, but online scanning is recommended.",
                    actionAdvice = "Examine the domain name carefully for typosquatting (e.g., paypa1.com instead of paypal.com)."
                )
            }
            else -> {
                ScannedMessage(
                    originalText = text,
                    riskLevel = "LOW",
                    category = "Safe",
                    summary = "No suspicious scam, spam, or phishing triggers matched by the local security engine.",
                    actionAdvice = "This message appears safe. However, always exercise caution if the source is unknown."
                )
            }
        }
    }
}

// JSON Structure for Moshi
data class ScanResultJson(
    val riskLevel: String,
    val category: String,
    val summary: String,
    val actionAdvice: String
)
