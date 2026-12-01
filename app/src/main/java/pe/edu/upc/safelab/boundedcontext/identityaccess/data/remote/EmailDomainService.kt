package pe.edu.upc.safelab.boundedcontext.identityaccess.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.IDN
import java.util.concurrent.TimeUnit

/** A DNS check is advisory; it never proves mailbox ownership or activates an account. */
object EmailDomainService {
    enum class Result { MAIL_EXCHANGE_FOUND, NO_MX_FOUND, DOMAIN_NOT_FOUND, NULL_MX, UNAVAILABLE, INVALID }

    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS).build()

    fun domainOf(email: String): String? {
        val parts = email.trim().split('@')
        if (parts.size != 2 || parts[0].isBlank() || parts[0].any { it.isWhitespace() }) return null
        val domain = try { IDN.toASCII(parts[1], IDN.USE_STD3_ASCII_RULES).lowercase() }
            catch (_: IllegalArgumentException) { return null }
        if (domain.length > 253 || !domain.contains('.') || domain.split('.').any {
                it.isBlank() || it.length > 63 || it.startsWith('-') || it.endsWith('-')
            }) return null
        return domain
    }

    suspend fun check(email: String): Result = withContext(Dispatchers.IO) {
        val domain = domainOf(email) ?: return@withContext Result.INVALID
        val url = "https://dns.google/resolve".toHttpUrl().newBuilder()
            .addQueryParameter("name", domain).addQueryParameter("type", "MX").build()
        val request = Request.Builder().url(url).header("Accept", "application/dns-json").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext Result.UNAVAILABLE
            val json = JSONObject(response.body?.string().orEmpty())
            when (json.optInt("Status", -1)) {
                3 -> Result.DOMAIN_NOT_FOUND
                0 -> {
                    val answers = json.optJSONArray("Answer")
                    val mx = (0 until (answers?.length() ?: 0)).mapNotNull { index ->
                        answers?.optJSONObject(index)?.takeIf { it.optInt("type") == 15 }
                            ?.optString("data")
                    }
                    classifyMx(mx)
                }
                else -> Result.UNAVAILABLE
            }
        }
    }

    internal fun classifyMx(records: List<String>): Result {
        val targets = records.mapNotNull { record ->
            val fields = record.trim().split(Regex("\\s+"))
            if (fields.size == 2 && fields[0].toIntOrNull() != null) fields[1] else null
        }
        return when {
            targets.any { it != "." && it.isNotBlank() } -> Result.MAIL_EXCHANGE_FOUND
            targets.contains(".") -> Result.NULL_MX
            else -> Result.NO_MX_FOUND
        }
    }
}
