package net.cculture.union

import org.json.JSONArray

object UnionCoreBridge {
    init {
        // Will be loaded when Rust JNI lib is bundled. Fallback keeps UI truthful.
        runCatching { System.loadLibrary("union_core") }
    }

    private external fun nativeCoreStatusJson(): String
    private external fun nativeModelCatalogJson(): String
    private external fun nativeCanActivateModel(id: String): Boolean

    fun coreStatusJson(): String = runCatching { nativeCoreStatusJson() }.getOrElse {
        """{"version":"0.2.0-dev","rust_core":false,"model_catalog_count":3}"""
    }

    fun modelCatalogJson(): String = runCatching { nativeModelCatalogJson() }.getOrElse { FALLBACK_CATALOG }

    fun canActivateModel(id: String): Boolean = runCatching { nativeCanActivateModel(id) }.getOrElse {
        id != "local.llama-cpp"
    }

    private val FALLBACK_CATALOG = """
        [
          {"id":"union.on-device-guide","name":"Union Guide","provider_name":"Union (on device)","provider_kind":"local","runtime":"on-device-guide","lifecycle":"activated","evidence":"implemented","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":true,"offline":true},"privacy":{"sends_user_text":false,"destination":"device","disclosure":"No network request. Deterministic on-device guide."}},
          {"id":"remote.openai-compatible","name":"OpenAI-compatible endpoint","provider_name":"User-configured provider","provider_kind":"remote","runtime":"openai-compatible-http","lifecycle":"catalog","evidence":"experimental","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":false,"offline":false},"privacy":{"sends_user_text":true,"destination":"user-configured URL","disclosure":"Sends prompt/context to configured endpoint only when you use it. Provider behavior may be unknown."}},
          {"id":"local.llama-cpp","name":"Local GGUF model (llama.cpp)","provider_name":"Local runtime","provider_kind":"local","runtime":"llama-cpp","lifecycle":"unavailable","evidence":"unavailable","capabilities":{"chat":true,"streaming":false,"tools":false,"vision":false,"local":true,"offline":true},"privacy":{"sends_user_text":false,"destination":"device","disclosure":"Local runtime not integrated in this build. No fake download/install."}}
        ]
    """.trimIndent()
}
