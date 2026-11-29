package net.cculture.union

import org.json.JSONArray
import uniffi.union_core.agentLoopContractJson
import uniffi.union_core.canActivateModel
import uniffi.union_core.coreStatus
import uniffi.union_core.inferenceGateJson
import uniffi.union_core.inspectBackupPayload as rustInspectBackupPayload
import uniffi.union_core.modelCatalogJson
import uniffi.union_core.modelLifecycleContractJson
import uniffi.union_core.p2pReceiveJson as rustP2pReceiveJson
import uniffi.union_core.p2pSendJson as rustP2pSendJson
import uniffi.union_core.p2pStartJson as rustP2pStartJson
import uniffi.union_core.p2pTicketJson as rustP2pTicketJson
import uniffi.union_core.validateIdentityKeyringJson

data class CoreBackupInspection(
    val ok: Boolean,
    val recordsCount: Int,
    val identityPresent: Boolean,
    val keyringPresent: Boolean,
    val message: String,
)

object UnionCoreBridge {
    private val nativeReady: Boolean = runCatching {
        System.loadLibrary("union_core")
        coreStatus() // verify UniFFI/JNA path
        true
    }.getOrDefault(false)

    fun isNativeReady(): Boolean = nativeReady

    fun coreStatusJson(): String = runCatching {
        val s = coreStatus()
        """{"version":"${s.version}","rust_core":${s.rustCore},"model_catalog_count":${s.modelCatalogCount}}"""
    }.getOrElse {
        """{"version":"0.2.0-dev","rust_core":false,"model_catalog_count":4,"error":"fallback"}"""
    }

    fun modelCatalogJson(): String = runCatching { modelCatalogJson() }.getOrElse { FALLBACK_CATALOG }

    fun canActivateModel(id: String): Boolean = runCatching { canActivateModel(id) }.getOrElse {
        id != "local.llama-cpp"
    }

    fun inferenceGateJson(budgetJson: String): String = runCatching { inferenceGateJson(budgetJson) }
        .getOrElse { """{"allowed":false,"reason":"Rust core unavailable; gate not verified"}""" }

    fun agentLoopContractJson(): String = runCatching { agentLoopContractJson() }
        .getOrElse { """{"valid":false,"steps":0,"message":"Rust core unavailable; agent loop not verified"}""" }

    fun modelLifecycleContractJson(): String = runCatching { modelLifecycleContractJson() }
        .getOrElse { """{"allowed":false,"reason":"Rust core unavailable; lifecycle not verified"}""" }

    fun validateIdentityKeyring(identityJson: String, keyringJson: String): Boolean =
        runCatching { validateIdentityKeyringJson(identityJson, keyringJson) }.getOrDefault(false)

    fun p2pStart(): String = runCatching { rustP2pStartJson() }
        .getOrElse { """{"ok":false,"error":"Rust P2P unavailable"}""" }

    fun p2pTicket(): String = runCatching { rustP2pTicketJson() }
        .getOrElse { """{"ok":false,"error":"Rust P2P unavailable"}""" }

    fun p2pSend(ticketJson: String, payloadB64: String): String = runCatching {
        rustP2pSendJson(ticketJson, payloadB64)
    }.getOrElse { """{"ok":false,"error":"Rust P2P unavailable"}""" }

    fun p2pReceive(timeoutMs: ULong): String = runCatching {
        rustP2pReceiveJson(timeoutMs)
    }.getOrElse { """{"ok":false,"error":"Rust P2P unavailable"}""" }

    fun inspectBackupPayload(payloadJson: String): CoreBackupInspection? = runCatching {
        val r = rustInspectBackupPayload(payloadJson)
        CoreBackupInspection(r.ok, r.recordsCount.toInt(), r.identityPresent, r.keyringPresent, r.message)
    }.getOrNull()

    private val FALLBACK_CATALOG = """
        [
          {"id":"union.on-device-guide","name":"Union Guide","provider_name":"Union (on device)","provider_kind":"local","runtime":"on-device-guide","lifecycle":"activated","evidence":"implemented","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":true,"offline":true},"privacy":{"sends_user_text":false,"destination":"device","disclosure":"No network request. Deterministic on-device guide."}},
          {"id":"remote.openai-compatible","name":"OpenAI-compatible endpoint","provider_name":"User-configured provider","provider_kind":"remote","runtime":"openai-compatible-http","lifecycle":"catalog","evidence":"experimental","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":false,"offline":false},"privacy":{"sends_user_text":true,"destination":"user-configured URL","disclosure":"Sends prompt/context to configured endpoint only when you use it. Provider behavior may be unknown."}},
          {"id":"local.llama-cpp","name":"Local GGUF model (llama.cpp)","provider_name":"Local runtime","provider_kind":"local","runtime":"llama-cpp","lifecycle":"catalog","evidence":"experimental","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":true,"offline":true},"privacy":{"sends_user_text":false,"destination":"device","disclosure":"Runs entirely on device. Requires a user-supplied GGUF file on arm64-v8a. Device inference is not yet verified in CI."}},
          {"id":"local.bitnet-cpp","name":"Local ternary model (BitNet.cpp)","provider_name":"Local runtime","provider_kind":"local","runtime":"bitnet-cpp","lifecycle":"unavailable","evidence":"unavailable","capabilities":{"chat":false,"streaming":false,"tools":false,"vision":false,"local":true,"offline":true},"privacy":{"sends_user_text":false,"destination":"device","disclosure":"BitNet.cpp runtime is not integrated in this build. No fake compatibility claim."}}
        ]
    """.trimIndent()
}
