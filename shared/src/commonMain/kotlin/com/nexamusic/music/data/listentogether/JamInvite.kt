package com.nexamusic.music.data.listentogether

/**
 * The public invite URL for a party, and the only shape that is accepted back.
 *
 * Shared because both applications have to agree on it exactly: a link built on one and opened on
 * the other must resolve to the same code, and a link that is not this shape must be refused on
 * both rather than half-parsed into a join attempt.
 */
object JamInvite {

    const val ORIGIN = "https://nexamusic.kushagrasingh.in"

    /** How many characters a party code carries. */
    const val CODE_LENGTH = 6

    /** The normalized party code, for the public invite URL shape only. */
    fun parse(value: String?): String? {
        val text = value?.trim() ?: return null
        val schemeEnd = text.indexOf("://")
        if (schemeEnd <= 0 || !text.substring(0, schemeEnd).equals("https", ignoreCase = true)) return null

        val remainder = text.substring(schemeEnd + 3)
        val authority = remainder.substringBefore('/')
        val host = authority.lowercase()
        // Bitchord was the original public invite domain; both published domains
        // remain valid, but arbitrary hosts, ports and user-info are rejected.
        if (host != "nexamusic.kushagrasingh.in" && host != "bitchord.kushagrasingh.in") return null

        val path = remainder.substringAfter('/', missingDelimiterValue = "")
            .substringBefore('?')
            .substringBefore('#')
        val segments = path.split('/')
        if (segments.size != 2 || !segments[0].equals("invite", ignoreCase = true)) return null
        val code = segments[1]
        if (code.length != CODE_LENGTH || !code.all(Char::isLetterOrDigit)) return null
        return code.uppercase()
    }

    fun url(code: String): String = "$ORIGIN/invite/${code.uppercase()}"
}
