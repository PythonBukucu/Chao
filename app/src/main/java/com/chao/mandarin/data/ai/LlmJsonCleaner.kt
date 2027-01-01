package com.chao.mandarin.data.ai

/**
 * Strips optional <think>...</think> reasoning blocks and markdown code fences,
 * then extracts the first balanced JSON object from an LLM text response.
 */
object LlmJsonCleaner {

    private val thinkBlockRegex = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)
    private val codeFenceRegex = Regex("^```(?:json)?\\s*|\\s*```$", RegexOption.IGNORE_CASE)

    fun extractJsonObject(raw: String): String {
        val withoutThink = thinkBlockRegex.replace(raw, "").trim()
        val unfenced = codeFenceRegex.replace(withoutThink, "").trim()

        val start = unfenced.indexOf('{')
        if (start < 0) return unfenced

        var depth = 0
        var inString = false
        var escaped = false

        for (i in start until unfenced.length) {
            val ch = unfenced[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return unfenced.substring(start, i + 1)
                        }
                    }
                }
            }
        }
        return unfenced.substring(start)
    }
}
