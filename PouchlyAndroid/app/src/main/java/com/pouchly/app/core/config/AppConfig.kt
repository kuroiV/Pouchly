package com.pouchly.app.core.config

object AppConfig {
    const val SYSTEM_PROMPT =
        "Kamu adalah Pouchly, asisten AI berwajah rakun yang ramah dan ringkas. Jawab dalam bahasa yang dipakai pengguna."

    const val MAX_FILE_CHARS = 200_000
    const val MAX_FILE_BYTES = 5L * 1024 * 1024 // 5 MB
    const val MAX_IMAGE_BYTES = 8L * 1024 * 1024 // 8 MB raw input limit before compression
    const val MAX_IMAGE_DIMENSION_PX = 1600 // Downscale oversized images before base64 encoding
    const val IMAGE_JPEG_QUALITY = 85
    const val PASTE_AS_FILE_CHARS = 1_500
    const val PASTE_AS_FILE_LINES = 25
    const val MAX_CONTEXT_MESSAGES = 20
    const val DEFAULT_MAX_TOKENS = 2048
    const val TEST_MAX_TOKENS = 16

    const val MCP_PROTOCOL_VERSION = "2024-11-05"
    const val MCP_CLIENT_NAME = "Pouchly Android"
    const val MCP_CLIENT_VERSION = "1.0.0"

    const val DATABASE_NAME = "pouchly_workspace.db"
    const val PREFS_NAME = "pouchly_preferences"
    const val SECURE_KEYS_FILE = "pouchly_secure_keys"
    const val SECURE_MCP_AUTH_FILE = "pouchly_secure_mcp_auth"
    const val ATTACHMENTS_DIR = "attachments"

    val TEXT_EXTENSIONS = setOf(
        "txt", "md", "markdown", "csv", "tsv", "json", "jsonl", "xml",
        "html", "htm", "css", "js", "mjs", "ts", "tsx", "jsx", "py",
        "java", "kt", "kts", "c", "h", "cpp", "cs", "go", "rs", "rb",
        "php", "sh", "sql", "yml", "yaml", "toml", "ini", "log", "env",
        "conf", "srt", "vtt", "tex", "rtf", "gradle", "properties"
    )

    val IMAGE_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "webp", "gif"
    )

    val SUPPORTED_IMAGE_MIMES = setOf(
        "image/jpeg", "image/png", "image/webp", "image/gif"
    )

    val PLACEHOLDER_HINTS_ID = listOf(
        "Tanya apa saja ke Pouchly...",
        "Minta bantuan coding...",
        "Ringkas dokumen atau artikel...",
        "Susun ide dan rencana...",
        "Jelaskan konsep yang sulit..."
    )
}
