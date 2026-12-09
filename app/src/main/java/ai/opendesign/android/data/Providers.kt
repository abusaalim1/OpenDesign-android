package ai.opendesign.android.data

/**
 * BYOK provider catalogue ported from upstream apps/web/src/state/config.ts
 * (KNOWN_PROVIDERS, 33 entries) + state/apiProtocols.ts
 * (nexu-io/open-design v0.27.3, Apache-2.0).
 */

data class KnownProvider(
    val label: String,
    val protocol: String,
    val baseUrl: String,
    val preferredModels: List<String>,
    val requiresApiKey: Boolean = true,
)

private val MINIMAX_MODELS = listOf(
    "MiniMax-M2.7-highspeed", "MiniMax-M2.7", "MiniMax-M2.5-highspeed",
    "MiniMax-M2.5", "MiniMax-M2.1-highspeed", "MiniMax-M2.1", "MiniMax-M2",
)
private val SILICONFLOW_MODELS = listOf(
    "deepseek-ai/DeepSeek-V3.1", "deepseek-ai/DeepSeek-R1",
    "Qwen/Qwen3-Coder-480B-A35B-Instruct",
)
private val OLLAMA_CLOUD_MODELS = listOf(
    "gpt-oss:120b", "cogito-2.1:671b", "deepseek-v3.1:671b", "deepseek-v3.2",
    "deepseek-v4-flash", "deepseek-v4-pro", "devstral-2:123b", "devstral-small-2:24b",
    "gemini-3-flash-preview", "gemma3:4b", "gemma3:12b", "gemma3:27b", "gemma4:31b",
    "glm-4.6", "glm-4.7", "glm-5", "glm-5.1", "glm-5.2", "gpt-oss:20b", "kimi-k2:1t",
    "kimi-k2-thinking", "kimi-k2.5", "kimi-k2.6", "kimi-k2.7-code", "minimax-m2",
    "minimax-m2.1", "minimax-m2.5", "minimax-m2.7", "minimax-m3", "ministral-3:3b",
    "ministral-3:8b", "ministral-3:14b", "mistral-large-3:675b", "nemotron-3-nano:30b",
    "nemotron-3-super", "nemotron-3-ultra", "qwen3-coder:480b", "qwen3-coder-next",
    "qwen3-next:80b", "qwen3-vl:235b", "qwen3-vl:235b-instruct", "qwen3.5:397b",
    "rnj-1:8b",
)

val KNOWN_PROVIDERS: List<KnownProvider> = listOf(
    KnownProvider("Anthropic (Claude)", "anthropic", "https://api.anthropic.com",
        listOf("claude-sonnet-4-5", "claude-opus-4-5", "claude-haiku-4-5")),
    KnownProvider("DeepSeek — Anthropic", "anthropic", "https://api.deepseek.com/anthropic",
        listOf("deepseek-v4-flash", "deepseek-v4-pro")),
    KnownProvider("MiniMax — Anthropic", "anthropic", "https://api.minimax.io/anthropic", MINIMAX_MODELS),
    KnownProvider("MiniMax — Anthropic (CN)", "anthropic", "https://api.minimaxi.com/anthropic", MINIMAX_MODELS),
    KnownProvider("OpenAI", "openai", "https://api.openai.com/v1",
        listOf("gpt-4o", "gpt-4o-mini", "o3", "o4-mini")),
    KnownProvider("Atlas Cloud", "openai", "https://api.atlascloud.ai/v1",
        listOf("qwen/qwen3.5-flash", "qwen/qwen3.5-plus", "qwen/qwen3.7-plus",
            "deepseek-ai/deepseek-v4-flash", "deepseek-ai/deepseek-v4-pro", "google/gemini-3.5-flash")),
    KnownProvider("OpenRouter", "openai", "https://openrouter.ai/api/v1",
        listOf("anthropic/claude-sonnet-4.6", "anthropic/claude-sonnet-4.5",
            "google/gemini-2.5-flash", "google/gemini-2.5-pro", "openai/gpt-4o",
            "openai/o3-mini", "deepseek/deepseek-chat", "deepseek/deepseek-r1")),
    KnownProvider("Azure OpenAI", "azure", "", emptyList()),
    KnownProvider("Google Gemini", "google", "https://generativelanguage.googleapis.com",
        listOf("gemini-3.5-flash", "gemini-3.1-pro-preview", "gemini-3-flash-preview",
            "gemini-3.1-flash-lite", "gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.5-flash-lite")),
    KnownProvider("SiliconFlow (CN)", "openai", "https://api.siliconflow.cn/v1", SILICONFLOW_MODELS),
    KnownProvider("SiliconFlow (Global)", "openai", "https://api.siliconflow.com/v1", SILICONFLOW_MODELS),
    KnownProvider("PPIO", "openai", "https://api.ppinfra.com/v3/openai",
        listOf("deepseek/deepseek-v3.1", "deepseek/deepseek-r1")),
    KnownProvider("Novita AI", "openai", "https://api.novita.ai/openai",
        listOf("deepseek/deepseek-v4-pro", "minimax/minimax-m3", "qwen/qwen3.8-max",
            "zai-org/glm-5.2", "moonshotai/kimi-k3", "openai/gpt-oss-120b")),
    KnownProvider("NVIDIA", "openai", "https://integrate.api.nvidia.com/v1",
        listOf("openai/gpt-oss-120b", "meta/llama-3.1-405b-instruct",
            "nvidia/llama-3.1-nemotron-70b-instruct")),
    KnownProvider("StepFun", "openai", "https://api.stepfun.ai/v1",
        listOf("step-2-mini", "step-1-8k", "step-1-32k")),
    KnownProvider("DeepSeek — OpenAI", "openai", "https://api.deepseek.com",
        listOf("deepseek-v4-flash", "deepseek-v4-pro")),
    KnownProvider("Mistral AI", "openai", "https://api.mistral.ai/v1",
        listOf("mistral-large-latest", "ministral-8b-latest", "ministral-3b-latest")),
    KnownProvider("xAI", "openai", "https://api.x.ai/v1",
        listOf("grok-4", "grok-3", "grok-3-mini")),
    KnownProvider("Together AI", "openai", "https://api.together.xyz/v1",
        listOf("meta-llama/Meta-Llama-3.1-8B-Instruct-Turbo",
            "meta-llama/Meta-Llama-3.1-70B-Instruct-Turbo",
            "Qwen/Qwen2.5-Coder-32B-Instruct")),
    KnownProvider("Hugging Face", "openai", "https://router.huggingface.co/v1",
        listOf("openai/gpt-oss-120b", "Qwen/Qwen3-Coder-480B-A35B-Instruct",
            "meta-llama/Llama-3.1-8B-Instruct")),
    KnownProvider("Qwen", "openai", "https://dashscope.aliyuncs.com/compatible-mode/v1",
        listOf("qwen-plus", "qwen-turbo", "qwen-max", "qwen3-coder-plus")),
    KnownProvider("Volcengine Ark", "openai", "https://ark.cn-beijing.volces.com/api/v3",
        listOf("doubao-seed-1-6", "doubao-seed-1-6-thinking", "deepseek-v3")),
    KnownProvider("Baidu Qianfan", "openai", "https://qianfan.baidubce.com/v2",
        listOf("ernie-4.5-turbo-128k", "ernie-4.5-8k-preview")),
    KnownProvider("vLLM", "openai", "http://127.0.0.1:8000/v1",
        listOf("model", "llama3", "qwen3"), requiresApiKey = false),
    KnownProvider("MiniMax — OpenAI", "openai", "https://api.minimax.io/v1", MINIMAX_MODELS),
    KnownProvider("MiMo (Xiaomi) — OpenAI", "openai", "https://token-plan-cn.xiaomimimo.com/v1",
        listOf("mimo-v2.5-pro")),
    KnownProvider("Moonshot", "openai", "https://api.moonshot.cn/v1",
        listOf("kimi-k2.6", "kimi-k2.7-code", "kimi-k2.7-code-highspeed", "kimi-k2.5",
            "moonshot-v1-8k", "moonshot-v1-32k", "moonshot-v1-128k")),
    KnownProvider("Zhipu", "openai", "https://open.bigmodel.cn/api/paas/v4",
        listOf("glm-4.6", "glm-4-plus", "glm-4-air")),
    KnownProvider("Ollama Cloud (managed)", "ollama", "https://ollama.com", OLLAMA_CLOUD_MODELS),
    KnownProvider("Ollama Self-hosted (local)", "ollama", "http://localhost:11434",
        listOf("gemma3:4b", "gemma3:12b", "gemma3:27b", "gpt-oss:20b"), requiresApiKey = false),
    KnownProvider("MiMo (Xiaomi) — Anthropic", "anthropic", "https://token-plan-cn.xiaomimimo.com/anthropic",
        listOf("mimo-v2.5-pro")),
    KnownProvider("SenseAudio", "senseaudio", "https://api.senseaudio.cn",
        listOf("senseaudio-s2", "senseaudio-s2-flash", "deepseek-v4-flash", "deepseek-v4-pro",
            "glm-5.1", "kimi-k2.6", "MiniMax-M2.7-highspeed", "MiniMax-M2.7")),
    KnownProvider("AIHubMix", "aihubmix", "https://aihubmix.com/v1",
        listOf("gpt-5.5", "gpt-4o", "gpt-4o-mini", "claude-opus-4-8", "claude-sonnet-4-5",
            "claude-haiku-4-5", "gemini-2.0-flash", "deepseek-chat", "deepseek-reasoner")),
)

/** Protocol tabs (API_PROTOCOL_TABS) with labels + key placeholders. */
data class ProtocolTab(
    val id: String,
    val label: String,
    val defaultBaseUrl: String,
    val keyPlaceholder: String,
)

val PROTOCOL_TABS: List<ProtocolTab> = listOf(
    ProtocolTab("anthropic", "Anthropic", "https://api.anthropic.com/v1", "sk-ant-..."),
    ProtocolTab("openai", "OpenAI", "https://api.openai.com/v1", "sk-..."),
    ProtocolTab("azure", "Azure OpenAI", "", "azure key"),
    ProtocolTab("google", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta", "AIza... or AQ...."),
    ProtocolTab("ollama", "Ollama Cloud", "https://ollama.com", "Ollama API key"),
    ProtocolTab("senseaudio", "SenseAudio", "https://api.senseaudio.cn", "SenseAudio API key"),
    ProtocolTab("aihubmix", "AIHubMix", "https://aihubmix.com/v1", "sk-..."),
)

/** FALLBACK_MAX_TOKENS upstream (state/maxTokens.ts). */
const val FALLBACK_MAX_TOKENS = 8192
