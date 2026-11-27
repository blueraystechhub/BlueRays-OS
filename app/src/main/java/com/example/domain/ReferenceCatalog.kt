package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

data class CurrencySpec(
    val code: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val unitsPerUsd: Double
)

object CurrencyEngine {
    val supportedCurrencies: List<CurrencySpec> = listOf(
        CurrencySpec("NGN", "Nigerian Naira", "\u20A6", 2, 1620.0),
        CurrencySpec("USD", "US Dollar", "$", 2, 1.0),
        CurrencySpec("GBP", "British Pound", "£", 2, 0.79),
        CurrencySpec("EUR", "Euro", "€", 2, 0.92),
        CurrencySpec("CAD", "Canadian Dollar", "CA$", 2, 1.39),
        CurrencySpec("AUD", "Australian Dollar", "A$", 2, 1.53),
        CurrencySpec("ZAR", "South African Rand", "R", 2, 18.1),
        CurrencySpec("GHS", "Ghanaian Cedi", "GH₵", 2, 15.8),
        CurrencySpec("KES", "Kenyan Shilling", "KSh", 2, 129.0),
        CurrencySpec("AED", "UAE Dirham", "AED ", 2, 3.67),
        CurrencySpec("SAR", "Saudi Riyal", "SAR ", 2, 3.75),
        CurrencySpec("CHF", "Swiss Franc", "CHF ", 2, 0.88),
        CurrencySpec("JPY", "Japanese Yen", "¥", 0, 152.0),
        CurrencySpec("CNY", "Chinese Yuan", "¥", 2, 7.24),
        CurrencySpec("INR", "Indian Rupee", "₹", 2, 84.5)
    )

    fun specFor(code: String): CurrencySpec =
        supportedCurrencies.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: supportedCurrencies.first()

    /**
     * Computes exchange rate from [fromCode] to [toCode] without hardcoding NGN.
     */
    fun rate(fromCode: String, toCode: String): Double {
        if (fromCode.equals(toCode, ignoreCase = true)) return 1.0
        val from = specFor(fromCode)
        val to = specFor(toCode)
        return to.unitsPerUsd / from.unitsPerUsd
    }

    fun convert(amount: Double, fromCode: String, toCode: String): Double {
        return amount * rate(fromCode, toCode)
    }

    fun format(amount: Double, currencyCode: String): String {
        val spec = specFor(currencyCode)
        val pattern = if (spec.decimals == 0) "#,##0" else "#,##0.00"
        val formatter = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
        return "${spec.symbol}${formatter.format(amount)}"
    }
}

data class GradeResult(
    val grade: String,
    val remark: String
)

object GradingEngine {
    val availableSystems = listOf(
        "Nigerian WAEC / SSS",
        "Nigerian JSS / Basic",
        "International IGCSE",
        "US GPA (4.0 Scale)"
    )

    fun evaluate(score: Double, gradingSystem: String): GradeResult {
        val rounded = score.roundToInt().coerceIn(0, 100)
        return when {
            gradingSystem.contains("WAEC", ignoreCase = true) ||
                gradingSystem.contains("NECO", ignoreCase = true) -> when {
                rounded >= 75 -> GradeResult("A1", "Excellent")
                rounded >= 70 -> GradeResult("B2", "Very Good")
                rounded >= 65 -> GradeResult("B3", "Good")
                rounded >= 60 -> GradeResult("C4", "Credit")
                rounded >= 55 -> GradeResult("C5", "Credit")
                rounded >= 50 -> GradeResult("C6", "Credit")
                rounded >= 45 -> GradeResult("D7", "Pass")
                rounded >= 40 -> GradeResult("E8", "Weak Pass")
                else -> GradeResult("F9", "Fail")
            }
            gradingSystem.contains("IGCSE", ignoreCase = true) -> when {
                rounded >= 90 -> GradeResult("A*", "Distinction")
                rounded >= 80 -> GradeResult("A", "Excellent")
                rounded >= 70 -> GradeResult("B", "Very Good")
                rounded >= 60 -> GradeResult("C", "Credit")
                rounded >= 50 -> GradeResult("D", "Pass")
                else -> GradeResult("U", "Ungraded")
            }
            gradingSystem.contains("GPA", ignoreCase = true) -> when {
                rounded >= 90 -> GradeResult("4.0 (A)", "Summa")
                rounded >= 80 -> GradeResult("3.5 (B+)", "Honors")
                rounded >= 70 -> GradeResult("3.0 (B)", "Proficient")
                rounded >= 60 -> GradeResult("2.0 (C)", "Satisfactory")
                else -> GradeResult("1.0 (D)", "Needs Support")
            }
            else -> when {
                rounded >= 75 -> GradeResult("A", "Excellent")
                rounded >= 65 -> GradeResult("B", "Very Good")
                rounded >= 50 -> GradeResult("C", "Credit")
                rounded >= 45 -> GradeResult("D", "Pass")
                rounded >= 40 -> GradeResult("E", "Weak Pass")
                else -> GradeResult("F", "Fail")
            }
        }
    }
}

object ReferenceCatalog {
    val nigerianStatesWithSampleLgas: Map<String, List<String>> = linkedMapOf(
        "Abia" to listOf("Umuahia North", "Aba North", "Aba South", "Ohafia"),
        "Adamawa" to listOf("Yola North", "Yola South", "Mubi North"),
        "Akwa Ibom" to listOf("Uyo", "Eket", "Ikot Ekpene"),
        "Anambra" to listOf("Awka South", "Onitsha North", "Nnewi North"),
        "Bauchi" to listOf("Bauchi", "Azare", "Katagum"),
        "Bayelsa" to listOf("Yenagoa", "Ogbia", "Sagbama"),
        "Benue" to listOf("Makurdi", "Gboko", "Otukpo"),
        "Borno" to listOf("Maiduguri", "Jere", "Biu"),
        "Cross River" to listOf("Calabar Municipal", "Ogoja", "Ikom"),
        "Delta" to listOf("Oshimili South", "Warri South", "Ughelli North"),
        "Ebonyi" to listOf("Abakaliki", "Afikpo North"),
        "Edo" to listOf("Oredo", "Egor", "Esan West"),
        "Ekiti" to listOf("Ado-Ekiti", "Ikole", "Ido-Osi"),
        "Enugu" to listOf("Enugu North", "Nsukka", "Enugu South"),
        "FCT Abuja" to listOf("Abuja Municipal (AMAC)", "Gwagwalada", "Bwari", "Kuje"),
        "Gombe" to listOf("Gombe", "Akko", "Billiri"),
        "Imo" to listOf("Owerri Municipal", "Orlu", "Okigwe"),
        "Jigawa" to listOf("Dutse", "Hadejia", "Gumel"),
        "Kaduna" to listOf("Kaduna North", "Kaduna South", "Zaria"),
        "Kano" to listOf("Kano Municipal", "Nassarawa", "Tarauni"),
        "Katsina" to listOf("Katsina", "Daura", "Funtua"),
        "Kebbi" to listOf("Birnin Kebbi", "Argungu"),
        "Kogi" to listOf("Lokoja", "Okene", "Idah"),
        "Kwara" to listOf("Ilorin West", "Ilorin South", "Offa"),
        "Lagos" to listOf("Ikeja", "Eti-Osa", "Lagos Island", "Surulere", "Alimosho", "Lekki"),
        "Nasarawa" to listOf("Lafia", "Keffi", "Karu"),
        "Niger" to listOf("Chanchaga", "Bida", "Suleja"),
        "Ogun" to listOf("Abeokuta South", "Sagamu", "Ado-Odo/Ota"),
        "Ondo" to listOf("Akure South", "Owo", "Ondo West"),
        "Osun" to listOf("Osogbo", "Ife Central", "Ilesa East"),
        "Oyo" to listOf("Ibadan North", "Ibadan South-West", "Ogbomosho North"),
        "Plateau" to listOf("Jos North", "Jos South", "Pankshin"),
        "Rivers" to listOf("Port Harcourt", "Obio-Akpor", "Eleme"),
        "Sokoto" to listOf("Sokoto North", "Sokoto South"),
        "Taraba" to listOf("Jalingo", "Wukari"),
        "Yobe" to listOf("Damaturu", "Potiskum"),
        "Zamfara" to listOf("Gusau", "Kaura Namoda")
    )

    val countries = listOf("Nigeria", "Ghana", "Kenya", "South Africa", "United Kingdom", "United States", "Canada", "UAE")

    val schoolClasses = listOf(
        "Nursery 2", "Primary 1", "Primary 5", "Primary 6",
        "JSS1", "JSS2", "JSS3", "SS1 Science", "SS2 Science", "SS2 Arts", "SS3 Science", "Year 10 IGCSE"
    )

    val subjects = listOf(
        "Mathematics", "English Language", "Physics", "Chemistry", "Biology",
        "Computer Studies / ICT", "Civic Education", "Economics", "Further Mathematics", "Agricultural Science"
    )

    fun sampleStaff(schoolName: String): List<StaffMember> = listOf(
        StaffMember("STF-001", "Dr. Folake Adeyemi", "Principal", "Executive", "School Leadership", "PhD Ed. Admin", "On Duty"),
        StaffMember("STF-002", "Mr. Babatunde Olanrewaju", "Senior Maths Teacher", "STEM", "Mathematics, Further Maths", "M.Sc Mathematics", "In Class"),
        StaffMember("STF-003", "Mrs. Ngozi Nwosu", "Bursar & Finance Lead", "Finance", "Multi-Currency Accounts", "B.Sc Accounting, ICAN", "On Duty"),
        StaffMember("STF-004", "Mr. Ibrahim Danjuma", "Head of ICT & CBT", "Technology", "ICT, CBT Engine", "B.Eng Computer Eng.", "On Duty"),
        StaffMember("STF-005", "Miss Amina Bello", "Hostel Mistress", "Boarding", "Sapphire Girls Hostel", "B.Ed Guidance", "On Duty"),
        StaffMember("STF-006", "Mr. Tunde Bakare", "Librarian", "Library", "E-Library & Archives", "BLS Library Science", "On Duty")
    )

    val sampleTimetable: List<TimetableSlot> = listOf(
        TimetableSlot("Mon", "08:00 - 08:45", "Mathematics", "SS2 Science", "Mr. Olanrewaju", "Block A-204"),
        TimetableSlot("Mon", "08:45 - 09:30", "Physics", "SS2 Science", "Mr. Danjuma", "Physics Lab 1"),
        TimetableSlot("Mon", "10:00 - 10:45", "English Language", "JSS2", "Mrs. Eze", "Block B-102"),
        TimetableSlot("Tue", "08:00 - 08:45", "Biology", "SS2 Science", "Dr. Kalu", "Bio Lab 2"),
        TimetableSlot("Wed", "09:30 - 10:15", "ICT / Coding", "JSS3", "Mr. Danjuma", "BlueRays ICT Hub")
    )

    val sampleLibrary: List<LibraryBook> = listOf(
        LibraryBook("978-978-081-204", "New General Mathematics for SS2", "M.F. Macrae", "STEM", 18, 24),
        LibraryBook("978-019-839-011", "Senior Secondary Physics (NERDC)", "P.N. Okeke", "Science", 11, 15),
        LibraryBook("978-014-312-991", "Things Fall Apart (School Edition)", "Chinua Achebe", "Literature", 22, 30),
        LibraryBook("978-110-845-202", "Cambridge IGCSE Computer Science", "Sarah Lawrey", "Computing", 9, 12)
    )

    val sampleHostels: List<HostelBlock> = listOf(
        HostelBlock("BlueRays Boys Hostel", "Mr. S. Ogunleye", 112, 120, "Boys"),
        HostelBlock("Sapphire Girls Hostel", "Miss Amina Bello", 104, 120, "Girls"),
        HostelBlock("Sixth-Form Annex", "Mrs. R. Okonkwo", 44, 60, "Co-Ed Wing")
    )

    val sampleTransport: List<TransportRouteInfo> = listOf(
        TransportRouteInfo("BRT-01", "Victoria Island — Lekki Phase 1", "Mr. Musa Abdullahi", "LAG-482-BR", 26, 30),
        TransportRouteInfo("BRT-02", "Ikeja GRA — Maryland — Magodo", "Mr. Segun Adewale", "LAG-915-BR", 29, 30),
        TransportRouteInfo("BRT-03", "Festac — Surulere Express", "Mr. Chidi Nnadi", "LAG-207-BR", 21, 28)
    )
}
