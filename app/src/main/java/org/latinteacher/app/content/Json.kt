package org.latinteacher.app.content

/**
 * A small JSON reader for the lists and objects stored in the content database.
 * Returns Map, List, String, Double, Boolean or null. Written here so the same
 * code runs on a phone and in plain unit tests.
 */
object Json {
    fun parse(text: String): Any? {
        val p = Parser(text)
        val v = p.value()
        p.space()
        require(p.i == text.length) { "text after the end of the JSON value" }
        return v
    }

    private class Parser(val s: String) {
        var i = 0

        fun space() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(): Any? {
            space()
            return when (val c = s[i]) {
                '{' -> obj()
                '[' -> list()
                '"' -> string()
                't' -> word("true", true)
                'f' -> word("false", false)
                'n' -> word("null", null)
                else -> if (c == '-' || c.isDigit()) number() else error("unexpected '$c' at $i")
            }
        }

        fun word(w: String, v: Any?): Any? {
            require(s.startsWith(w, i)) { "bad literal at $i" }
            i += w.length
            return v
        }

        fun number(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            return s.substring(start, i).toDouble()
        }

        fun string(): String {
            val out = StringBuilder()
            i++
            while (s[i] != '"') {
                if (s[i] == '\\') {
                    i++
                    when (val e = s[i]) {
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'r' -> out.append('\r')
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000c')
                        'u' -> {
                            out.append(s.substring(i + 1, i + 5).toInt(16).toChar())
                            i += 4
                        }
                        else -> out.append(e)
                    }
                } else {
                    out.append(s[i])
                }
                i++
            }
            i++
            return out.toString()
        }

        fun list(): List<Any?> {
            val out = ArrayList<Any?>()
            i++
            space()
            if (s[i] == ']') {
                i++
                return out
            }
            while (true) {
                out.add(value())
                space()
                if (s[i] == ',') i++ else break
            }
            require(s[i] == ']') { "expected ] at $i" }
            i++
            return out
        }

        fun obj(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            i++
            space()
            if (s[i] == '}') {
                i++
                return out
            }
            while (true) {
                space()
                val k = string()
                space()
                require(s[i] == ':') { "expected : at $i" }
                i++
                out[k] = value()
                space()
                if (s[i] == ',') i++ else break
            }
            require(s[i] == '}') { "expected } at $i" }
            i++
            return out
        }
    }
}
