package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IndianCurrencyFormatter {

    fun formatPaise(paise: Long, includeDecimalsIfWhole: Boolean = false): String {
        val isNegative = paise < 0
        val absPaise = kotlin.math.abs(paise)
        val rupees = absPaise / 100
        val remPaise = (absPaise % 100).toInt()

        val formattedRupees = formatIndianNumber(rupees)
        val prefix = if (isNegative) "-₹" else "₹"
        return if (remPaise > 0 || includeDecimalsIfWhole) {
            "$prefix$formattedRupees.${remPaise.toString().padStart(2, '0')}"
        } else {
            "$prefix$formattedRupees"
        }
    }

    fun formatIndianNumber(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun amountInWords(paise: Long): String {
        val rupees = paise / 100
        val remPaise = (paise % 100).toInt()
        val rupeeWords = if (rupees == 0L) "Zero" else convertNumberToWords(rupees)
        return if (remPaise > 0) {
            val paiseWords = convertNumberToWords(remPaise.toLong())
            "Rupees $rupeeWords and $paiseWords Paise Only"
        } else {
            "Rupees $rupeeWords Only"
        }
    }

    private fun convertNumberToWords(n: Long): String {
        if (n == 0L) return ""
        val units = arrayOf(
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
        )
        val tens = arrayOf(
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
        )

        fun twoDigits(num: Int): String {
            return if (num < 20) units[num]
            else "${tens[num / 10]}${if (num % 10 > 0) " ${units[num % 10]}" else ""}"
        }

        fun threeDigits(num: Int): String {
            val h = num / 100
            val rem = num % 100
            val prefix = if (h > 0) "${units[h]} Hundred" else ""
            val suffix = if (rem > 0) twoDigits(rem) else ""
            return listOf(prefix, suffix).filter { it.isNotEmpty() }.joinToString(" ")
        }

        val parts = mutableListOf<String>()
        val crores = (n / 10_000_000L).toInt()
        val lakhs = ((n / 100_000L) % 100L).toInt()
        val thousands = ((n / 1_000L) % 100L).toInt()
        val remainder = (n % 1_000L).toInt()

        if (crores > 0) parts += "${convertNumberToWords(crores.toLong())} Crore"
        if (lakhs > 0) parts += "${twoDigits(lakhs)} Lakh"
        if (thousands > 0) parts += "${twoDigits(thousands)} Thousand"
        if (remainder > 0) parts += threeDigits(remainder)

        return parts.joinToString(" ")
    }

    fun formatTimestamp(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("en", "IN"))
        return formatter.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN"))
        return formatter.format(Date(millis))
    }
}
