package com.kelompok.katalogbukupublik.util

object IsbnValidator {

    /**
     * Membersihkan string ISBN dari spasi, tanda hubung, dan mengubah karakter ke huruf kapital.
     */
    fun normalize(rawInput: String?): String {
        if (rawInput.isNullOrBlank()) return ""
        return rawInput.replace("-", "").replace(" ", "").trim().uppercase()
    }

    /**
     * Memeriksa apakah input mentah merupakan ISBN yang valid (ISBN-10 atau ISBN-13).
     */
    fun isValid(rawInput: String?): Boolean {
        val clean = normalize(rawInput)
        return isValidIsbn10(clean) || isValidIsbn13(clean)
    }

    /**
     * Memeriksa keabsahan ISBN-10 (10 karakter, checksum mod 11).
     */
    fun isValidIsbn10(cleanIsbn: String): Boolean {
        if (cleanIsbn.length != 10) return false

        var sum = 0
        for (i in 0 until 9) {
            val char = cleanIsbn[i]
            if (!char.isDigit()) return false
            val digit = char.digitToInt()
            sum += digit * (10 - i)
        }

        val lastChar = cleanIsbn[9]
        val lastValue = when {
            lastChar == 'X' -> 10
            lastChar.isDigit() -> lastChar.digitToInt()
            else -> return false
        }
        sum += lastValue * 1

        return sum % 11 == 0
    }

    /**
     * Memeriksa keabsahan ISBN-13 (13 digit, diawali 978/979, checksum mod 10).
     */
    fun isValidIsbn13(cleanIsbn: String): Boolean {
        if (cleanIsbn.length != 13) return false
        if (!cleanIsbn.all { it.isDigit() }) return false
        if (!cleanIsbn.startsWith("978") && !cleanIsbn.startsWith("979")) return false

        var sum = 0
        for (i in 0 until 13) {
            val digit = cleanIsbn[i].digitToInt()
            val weight = if (i % 2 == 0) 1 else 3
            sum += digit * weight
        }

        return sum % 10 == 0
    }

    /**
     * Mengonversi ISBN-13 (awalan 978) ke bentuk ISBN-10 setara.
     * Mengembalikan null jika bukan ISBN-13 yang diawali 978.
     */
    fun convertIsbn13To10(cleanIsbn13: String): String? {
        if (!isValidIsbn13(cleanIsbn13) || !cleanIsbn13.startsWith("978")) return null
        val digits9 = cleanIsbn13.substring(3, 12)

        var sum = 0
        for (i in 0 until 9) {
            sum += digits9[i].digitToInt() * (10 - i)
        }

        val remainder = (11 - (sum % 11)) % 11
        val checkChar = if (remainder == 10) "X" else remainder.toString()

        val converted = digits9 + checkChar
        return if (isValidIsbn10(converted)) converted else null
    }

    /**
     * Mengonversi ISBN-10 ke bentuk ISBN-13 (awalan 978) setara.
     * Mengembalikan null jika bukan ISBN-10 yang valid.
     */
    fun convertIsbn10To13(cleanIsbn10: String): String? {
        if (!isValidIsbn10(cleanIsbn10)) return null
        val prefix978 = "978" + cleanIsbn10.substring(0, 9)

        var sum = 0
        for (i in 0 until 12) {
            val digit = prefix978[i].digitToInt()
            val weight = if (i % 2 == 0) 1 else 3
            sum += digit * weight
        }

        val checkDigit = (10 - (sum % 10)) % 10
        val converted = prefix978 + checkDigit
        return if (isValidIsbn13(converted)) converted else null
    }
}
