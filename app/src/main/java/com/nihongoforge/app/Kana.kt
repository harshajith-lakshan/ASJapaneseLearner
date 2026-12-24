package com.nihongoforge.app

data class Kana(val ch: String, val romaji: String)

private const val RAW = "あ a,い i,う u,え e,お o,か ka,き ki,く ku,け ke,こ ko,さ sa,し shi,す su,せ se,そ so," +
    "た ta,ち chi,つ tsu,て te,と to,な na,に ni,ぬ nu,ね ne,の no,は ha,ひ hi,ふ fu,へ he,ほ ho," +
    "ま ma,み mi,む mu,め me,も mo,や ya,ゆ yu,よ yo,ら ra,り ri,る ru,れ re,ろ ro,わ wa,を wo,ん n"

val hiragana: List<Kana> = RAW.split(",").map { val (c, r) = it.split(" "); Kana(c, r) }

private const val KRAW = "ア a,イ i,ウ u,エ e,オ o,カ ka,キ ki,ク ku,ケ ke,コ ko,サ sa,シ shi,ス su,セ se,ソ so," +
    "タ ta,チ chi,ツ tsu,テ te,ト to,ナ na,ニ ni,ヌ nu,ネ ne,ノ no,ハ ha,ヒ hi,フ fu,ヘ he,ホ ho," +
    "マ ma,ミ mi,ム mu,メ me,モ mo,ヤ ya,ユ yu,ヨ yo,ラ ra,リ ri,ル ru,レ re,ロ ro,ワ wa,ヲ wo,ン n"

val katakana: List<Kana> = KRAW.split(",").map { val (c, r) = it.split(" "); Kana(c, r) }

val kanaSet: Set<String> = (hiragana + katakana).map { it.ch }.toSet()

/** Simple Sinhala sound guide for absolute beginners (approximate pronunciation). */
fun kanaSinhalaSound(kana: Kana): String = when (kana.romaji) {
    "a" -> "අ"; "i" -> "ඉ"; "u" -> "උ"; "e" -> "එ"; "o" -> "ඔ"
    "ka" -> "ක"; "ki" -> "කි"; "ku" -> "කු"; "ke" -> "කෙ"; "ko" -> "කො"
    "sa" -> "ස"; "shi" -> "ෂි"; "su" -> "සු"; "se" -> "සෙ"; "so" -> "සො"
    "ta" -> "ත"; "chi" -> "චි"; "tsu" -> "ත්සු"; "te" -> "තෙ"; "to" -> "තො"
    "na" -> "න"; "ni" -> "නි"; "nu" -> "නු"; "ne" -> "නෙ"; "no" -> "නො"
    "ha" -> "හ"; "hi" -> "හි"; "fu" -> "ෆු"; "he" -> "හෙ"; "ho" -> "හො"
    "ma" -> "ම"; "mi" -> "මි"; "mu" -> "මු"; "me" -> "මෙ"; "mo" -> "මො"
    "ya" -> "ය"; "yu" -> "යු"; "yo" -> "යො"
    "ra" -> "ර"; "ri" -> "රි"; "ru" -> "රු"; "re" -> "රෙ"; "ro" -> "රො"
    "wa" -> "ව"; "wo" -> "ඔ"; "n" -> "න්"
    else -> kana.romaji
}
