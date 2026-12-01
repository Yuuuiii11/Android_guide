package com.example.scenicguide.voice

/**
 * 把长文本切成不超过 500 字的片段，优先在句末标点处断开，避免把句子拦腰截断。
 */
object TtsTextSplitter {
    const val MAX_LENGTH = 500

    /**
     * 保留汉字与中文标点，去掉英文、数字、箭头、括号等符号和 emoji。
     * 中文标点保留下来，TTS 才能按逗号/句号自然停顿。
     * 断句仍在原文上进行，所以分批逻辑不受影响。
     */
    fun toSpeakable(text: String): String =
        text.filter { it in '\u4e00'..'\u9fff' || it in CHINESE_PUNCTUATION }

    /** 过滤后是否还有可朗读的汉字（避免整段只剩标点）。 */
    fun hasSpeakableContent(text: String): Boolean =
        text.any { it in '\u4e00'..'\u9fff' }

    fun split(text: String, maxLength: Int = MAX_LENGTH): List<String> {
        require(maxLength > 0) { "maxLength must be positive" }
        val normalized = text.trim()
        if (normalized.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        val paragraph = StringBuilder()

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                result += paragraph.toString()
                paragraph.setLength(0)
            }
        }

        for (line in normalized.split('\n')) {
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) continue

            for (sentence in splitSentences(trimmedLine)) {
                if (sentence.length > maxLength) {
                    flushParagraph()
                    result += sentence.chunked(maxLength)
                    continue
                }
                if (paragraph.length + sentence.length > maxLength) {
                    flushParagraph()
                }
                paragraph.append(sentence)
            }
        }
        flushParagraph()
        return result
    }

    private fun splitSentences(text: String): List<String> {
        val sentences = mutableListOf<String>()
        val buffer = StringBuilder()
        for (char in text) {
            buffer.append(char)
            if (char in SENTENCE_ENDS) {
                sentences += buffer.toString()
                buffer.setLength(0)
            }
        }
        if (buffer.isNotEmpty()) sentences += buffer.toString()
        return sentences
    }

    private const val SENTENCE_ENDS = "。！？；.!?;"

    /** 允许送进 TTS 的中文标点，用于保留自然停顿 */
    private const val CHINESE_PUNCTUATION = "，。！？；：、（）《》〈〉「」『』“”‘’…—·【】"
}
