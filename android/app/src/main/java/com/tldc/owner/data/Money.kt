package com.tldc.owner.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Money {
    private val india = Locale("en", "IN")
    private val formatter: NumberFormat = NumberFormat.getCurrencyInstance(india).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }
    private val ist = ZoneId.of("Asia/Kolkata")
    private val isoMillis = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneId.of("UTC"))
    private val display = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.ENGLISH).withZone(ist)
    private val dateOnly = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun format(paise: Long): String = formatter.format(BigDecimal.valueOf(paise, 2))

    fun input(paise: Long): String = BigDecimal.valueOf(paise, 2).stripTrailingZeros().toPlainString()

    fun toPaise(raw: String): Long {
        val s = raw.trim()
        require(Regex("^\\d{1,7}(\\.\\d{1,2})?$").matches(s)) { "Enter a valid amount" }
        return BigDecimal(s).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }

    fun toMilli(raw: String, unit: String): Long {
        val s = raw.trim()
        require(Regex("^\\d{1,4}(\\.\\d{1,3})?$").matches(s)) { "Enter a valid quantity" }
        val milli = BigDecimal(s).movePointRight(3).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        require(milli in 1..1_000_000) { "Enter a valid quantity" }
        require(unit == "kg" || milli % 1000L == 0L) { "Use whole units except for kg" }
        return milli
    }

    fun lineTotal(quantityMilli: Long, ratePaise: Long): Long {
        require(quantityMilli in 1..1_000_000)
        require(ratePaise >= 0)
        return (quantityMilli * ratePaise + 500) / 1000
    }

    fun quantityText(milli: Long): String = BigDecimal.valueOf(milli, 3).stripTrailingZeros().toPlainString()

    fun normalizePhone(raw: String): String {
        var digits = raw.trim().replace(Regex("[\\s()-]"), "").removePrefix("+")
        if (Regex("^0[6-9]\\d{9}$").matches(digits)) digits = digits.substring(1)
        if (Regex("^[6-9]\\d{9}$").matches(digits)) digits = "91$digits"
        require(Regex("^[1-9]\\d{7,14}$").matches(digits)) { "Enter a valid phone number" }
        return "+$digits"
    }

    fun istNow(): ZonedDateTime = ZonedDateTime.now(ist)
    fun businessDateNow(): String = istNow().toLocalDate().toString()
    fun todayStartIso(): String = istNow().toLocalDate().atStartOfDay(ist).toInstant().let(isoMillis::format)
    fun todayEndIso(): String = istNow().toLocalDate().plusDays(1).atStartOfDay(ist).toInstant().let(isoMillis::format)
    fun nowUtcIso(): String = isoMillis.format(Instant.now())
    fun utcFromIst(date: LocalDate, time: LocalTime): String = isoMillis.format(ZonedDateTime.of(date, time, ist).toInstant())
    fun parseIso(value: String?): Instant? = runCatching { value?.let(Instant::parse) }.getOrNull()
    fun istDateKey(value: String?): String = parseIso(value)?.atZone(ist)?.toLocalDate()?.toString().orEmpty()
    fun formatDateTime(value: String?): String = parseIso(value)?.let(display::format) ?: "—"
    fun formatDate(value: String?): String = parseIso(value)?.atZone(ist)?.toLocalDate()?.format(dateOnly) ?: "—"
    fun localDate(value: String?): LocalDate? = parseIso(value)?.atZone(ist)?.toLocalDate()
    fun localTime(value: String?): LocalTime? = parseIso(value)?.atZone(ist)?.toLocalTime()
    fun localDateText(value: String?): String = localDate(value)?.toString() ?: ""
    fun localTimeText(value: String?): String = localTime(value)?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: ""
    fun formatBusinessDate(date: String): String = runCatching { LocalDate.parse(date).format(dateOnly) }.getOrDefault(date)
    fun isoDateKey(value: String?): String = istDateKey(value)
    fun localDateTime(date: LocalDate, time: LocalTime): LocalDateTime = LocalDateTime.of(date, time)
    fun timeText(time: LocalTime): String = time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    fun dateTimeText(date: LocalDate, time: LocalTime): String = "${date.format(dateOnly)}, ${timeText(time)}"
}
