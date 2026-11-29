package net.cculture.union

import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class PaymentResult(
    val ok: Boolean,
    val processor: String,
    val mode: String,
    val reference: String,
    val detail: String,
)

/**
 * Test-mode-only payment processors. No credentials are bundled; live keys are
 * deliberately rejected. Every call is an explicit user action and is recorded
 * in the local provenance ledger by the caller.
 */
object PaymentClient {
    private const val STRIPE_TEST_ENDPOINT = "https://api.stripe.com/v1/payment_intents"
    private const val FLUTTERWAVE_TEST_ENDPOINT = "https://api.flutterwave.com/v3/charges?type=card"

    fun createStripeTestIntent(
        secretKey: String,
        amountCents: Int,
        currency: String,
        description: String,
    ): PaymentResult {
        val key = secretKey.trim()
        if (!key.startsWith("sk_test_")) {
            return PaymentResult(false, "stripe", "test", "", "Only Stripe test keys (sk_test_...) are accepted in this build.")
        }
        if (amountCents <= 0 || amountCents > 99_999_999) {
            return PaymentResult(false, "stripe", "test", "", "Amount must be between 1 and 99,999,999 cents.")
        }
        val body = listOf(
            "amount" to amountCents.toString(),
            "currency" to currency.trim().lowercase(),
            "description" to description.trim(),
            "payment_method_types[]" to "card",
        ).joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }
        return post(STRIPE_TEST_ENDPOINT, key, body, "application/x-www-form-urlencoded", "stripe") { json ->
            val id = json.optString("id")
            val status = json.optString("status", "unknown")
            PaymentResult(id.isNotBlank(), "stripe", "test", id, "PaymentIntent status: $status")
        }
    }

    fun createFlutterwaveTestCharge(
        secretKey: String,
        amount: Int,
        currency: String,
        email: String,
        txRef: String,
    ): PaymentResult {
        val key = secretKey.trim()
        if (!key.startsWith("FLWSECK_TEST-")) {
            return PaymentResult(false, "flutterwave", "test", "", "Only Flutterwave test keys (FLWSECK_TEST-...) are accepted in this build.")
        }
        if (amount <= 0 || amount > 10_000_000) {
            return PaymentResult(false, "flutterwave", "test", "", "Amount must be between 1 and 10,000,000.")
        }
        if (!email.contains("@")) {
            return PaymentResult(false, "flutterwave", "test", "", "A valid customer email is required.")
        }
        val body = JSONObject()
            .put("tx_ref", txRef.trim())
            .put("amount", amount)
            .put("currency", currency.trim().uppercase())
            .put("email", email.trim())
            .put("payment_options", "card")
            .put("customer", JSONObject().put("email", email.trim()))
            .put("customizations", JSONObject().put("title", "Union test charge").put("description", "Explicit test-mode charge"))
            .toString()
        return post(FLUTTERWAVE_TEST_ENDPOINT, key, body, "application/json", "flutterwave") { json ->
            val status = json.optString("status")
            val id = json.optJSONObject("data")?.optString("id").orEmpty()
            val ok = status.equals("success", ignoreCase = true)
            PaymentResult(ok, "flutterwave", "test", id.ifBlank { txRef }, "Flutterwave status: $status")
        }
    }

    private fun post(
        endpoint: String,
        key: String,
        body: String,
        contentType: String,
        processor: String,
        parse: (JSONObject) -> PaymentResult,
    ): PaymentResult = runCatching {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("Accept", "application/json")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
        if (code !in 200..299) {
            return PaymentResult(false, processor, "test", "", "HTTP $code: ${raw.take(240)}")
        }
        parse(JSONObject(raw))
    }.getOrElse { e -> PaymentResult(false, processor, "test", "", "Request failed: ${e.message}") }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
