package com.nihongoforge.app

val formNames = listOf("ます-form", "ない-form", "て-form", "た-form")
fun groupName(g: Int) = when (g) { 1 -> "Group 1 (godan)"; 2 -> "Group 2 (ichidan)"; else -> "Group 3 (irregular)" }

private val iRow = mapOf('う' to 'い', 'く' to 'き', 'ぐ' to 'ぎ', 'す' to 'し', 'つ' to 'ち', 'ぬ' to 'に', 'ぶ' to 'び', 'む' to 'み', 'る' to 'り')
private val aRow = mapOf('う' to 'わ', 'く' to 'か', 'ぐ' to 'が', 'す' to 'さ', 'つ' to 'た', 'ぬ' to 'な', 'ぶ' to 'ば', 'む' to 'ま', 'る' to 'ら')

/** kind: 0 ます, 1 ない, 2 て, 3 た. Works on both the written form and the kana reading. */
fun conj(d: String, group: Int, kind: Int): String {
    if (group == 3) return when {
        d.endsWith("する") -> d.dropLast(2) + listOf("します", "しない", "して", "した")[kind]
        d.endsWith("来る") -> d.dropLast(2) + listOf("来ます", "来ない", "来て", "来た")[kind]
        d.endsWith("くる") -> d.dropLast(2) + listOf("きます", "こない", "きて", "きた")[kind]
        else -> d
    }
    if (group == 2) return d.dropLast(1) + listOf("ます", "ない", "て", "た")[kind]
    val last = d.last(); val stem = d.dropLast(1)
    return when (kind) {
        0 -> stem + (iRow[last] ?: last) + "ます"
        1 -> if (d == "ある") "ない" else stem + (aRow[last] ?: last) + "ない"
        else -> {
            val mid = when {
                d == "行く" || d == "いく" -> "っ"
                last == 'う' || last == 'つ' || last == 'る' -> "っ"
                last == 'む' || last == 'ぶ' || last == 'ぬ' -> "ん"
                last == 'く' || last == 'ぐ' -> "い"
                last == 'す' -> "し"
                else -> ""
            }
            val voiced = last == 'む' || last == 'ぶ' || last == 'ぬ' || last == 'ぐ'
            stem + mid + (if (kind == 2) (if (voiced) "で" else "て") else (if (voiced) "だ" else "た"))
        }
    }
}
