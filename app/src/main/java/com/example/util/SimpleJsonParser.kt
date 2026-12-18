package com.example.util

/**
 * Lightweight, zero-dependency RFC-8259 JSON parser for GitHub API payloads.
 * Runs identically on Android runtime and local JVM unit tests without Android org.json stubs.
 */
internal sealed class JsonElementValue {
    data class Obj(val fields: Map<String, JsonElementValue>) : JsonElementValue()
    data class Arr(val items: List<JsonElementValue>) : JsonElementValue()
    data class Str(val value: String) : JsonElementValue()
    data class Num(val raw: String, val longValue: Long?, val doubleValue: Double?) : JsonElementValue()
    data class Bool(val value: Boolean) : JsonElementValue()
    data object Null : JsonElementValue()

    fun asObjOrNull(): Obj? = this as? Obj
    fun asArrOrNull(): Arr? = this as? Arr
    fun asStringOrNull(): String? = (this as? Str)?.value
    fun asBooleanOrNull(): Boolean? = (this as? Bool)?.value
    fun asLongOrNull(): Long? = (this as? Num)?.longValue
}

internal fun JsonElementValue.Obj.stringOrNull(key: String): String? =
    fields[key]?.asStringOrNull()

internal fun JsonElementValue.Obj.optString(key: String, default: String = ""): String =
    fields[key]?.asStringOrNull() ?: default

internal fun JsonElementValue.Obj.booleanOrNull(key: String): Boolean? =
    fields[key]?.asBooleanOrNull()

internal fun JsonElementValue.Obj.optLong(key: String, default: Long = 0L): Long =
    fields[key]?.asLongOrNull() ?: default

internal fun JsonElementValue.Obj.objOrNull(key: String): JsonElementValue.Obj? =
    fields[key]?.asObjOrNull()

internal fun JsonElementValue.Obj.arrOrNull(key: String): JsonElementValue.Arr? =
    fields[key]?.asArrOrNull()

internal object SimpleJsonParser {

    fun parse(json: String): JsonElementValue {
        val reader = Reader(json)
        val value = reader.readValue()
        reader.skipWhitespace()
        if (!reader.isAtEnd()) {
            throw IllegalArgumentException("Unexpected trailing JSON content at index ${reader.pos}")
        }
        return value
    }

    private class Reader(private val src: String) {
        var pos: Int = 0

        fun isAtEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        fun readValue(): JsonElementValue {
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> JsonElementValue.Str(readString())
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected token '$ch' at index $pos")
            }
        }

        private fun readObject(): JsonElementValue.Obj {
            pos++ // '{'
            val map = LinkedHashMap<String, JsonElementValue>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return JsonElementValue.Obj(map)
            }
            while (true) {
                skipWhitespace()
                if (isAtEnd() || src[pos] != '"') {
                    throw IllegalArgumentException("Expected object key at index $pos")
                }
                val key = readString()
                skipWhitespace()
                if (isAtEnd() || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' after key at index $pos")
                }
                pos++ // ':'
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JsonElementValue.Obj(map)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun readArray(): JsonElementValue.Arr {
            pos++ // '['
            val list = ArrayList<JsonElementValue>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return JsonElementValue.Arr(list)
            }
            while (true) {
                val value = readValue()
                list.add(value)
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JsonElementValue.Arr(list)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun readString(): String {
            pos++ // opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (isAtEnd()) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw IllegalArgumentException("Invalid unicode escape at index $pos")
                                }
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid hex unicode escape: $hex")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun readBoolean(): JsonElementValue.Bool {
            return if (src.startsWith("true", pos)) {
                pos += 4
                JsonElementValue.Bool(true)
            } else if (src.startsWith("false", pos)) {
                pos += 5
                JsonElementValue.Bool(false)
            } else {
                throw IllegalArgumentException("Invalid boolean literal at index $pos")
            }
        }

        private fun readNull(): JsonElementValue.Null {
            if (src.startsWith("null", pos)) {
                pos += 4
                return JsonElementValue.Null
            }
            throw IllegalArgumentException("Invalid null literal at index $pos")
        }

        private fun readNumber(): JsonElementValue.Num {
            val start = pos
            if (src[pos] == '-') pos++
            if (isAtEnd() || src[pos] !in '0'..'9') {
                throw IllegalArgumentException("Invalid number at index $start")
            }
            while (pos < src.length && src[pos] in '0'..'9') pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                if (isAtEnd() || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid fraction at index $start")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (isAtEnd() || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent at index $start")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val raw = src.substring(start, pos)
            val longVal = raw.toLongOrNull() ?: raw.toDoubleOrNull()?.toLong()
            return JsonElementValue.Num(raw = raw, longValue = longVal, doubleValue = raw.toDoubleOrNull())
        }
    }
}
