package com.nihongoforge.app

data class Phrase(val jp: String, val romaji: String, val en: String, val si: String)
data class Lesson(val id: String, val title: String, val titleSi: String, val phrases: List<Phrase>)

val coreLessons = listOf(
    Lesson("greetings", "Greetings and Introductions", "ආචාර සහ හඳුන්වා දීම", listOf(
        Phrase("おはようございます", "ohayō gozaimasu", "Good morning", "සුබ උදෑසනක්"),
        Phrase("こんにちは", "konnichiwa", "Hello", "ආයුබෝවන්"),
        Phrase("こんばんは", "konbanwa", "Good evening", "සුබ සන්ධ්‍යාවක්"),
        Phrase("はじめまして", "hajimemashite", "Nice to meet you", "ඔබව මුණගැසීම සතුටක්"),
        Phrase("ありがとうございます", "arigatō gozaimasu", "Thank you", "ස්තූතියි"),
        Phrase("すみません", "sumimasen", "Excuse me / Sorry", "සමාවෙන්න"))),
    Lesson("shopping", "Shopping", "සාප්පු යාම", listOf(
        Phrase("いくらですか", "ikura desu ka", "How much is it?", "මෙය කීයද?"),
        Phrase("これをください", "kore o kudasai", "Please give me this", "මෙය මට දෙන්න"),
        Phrase("カードは使えますか", "kādo wa tsukaemasu ka", "Can I use a card?", "කාඩ්පත භාවිතා කළ හැකිද?"),
        Phrase("袋はいりません", "fukuro wa irimasen", "I don't need a bag", "මට බෑග් එක අවශ්‍ය නැහැ"))),
    Lesson("restaurant", "Restaurants", "ආපන ශාලා", listOf(
        Phrase("メニューをください", "menyū o kudasai", "Menu, please", "මෙනුව දෙන්න"),
        Phrase("水をください", "mizu o kudasai", "Water, please", "වතුර දෙන්න"),
        Phrase("おいしいです", "oishii desu", "It's delicious", "රසයි"))),
    Lesson("emergency", "Emergency Situations", "හදිසි අවස්ථා", listOf(
        Phrase("たすけて", "tasukete", "Help!", "උදව් කරන්න!"),
        Phrase("救急車を呼んでください", "kyūkyūsha o yonde kudasai", "Please call an ambulance", "කරුණාකර ගිලන් රථයක් කැඳවන්න"),
        Phrase("病院はどこですか", "byōin wa doko desu ka", "Where is the hospital?", "රෝහල කොහෙද?"),
        Phrase("道に迷いました", "michi ni mayoimashita", "I'm lost", "මම මග නැති වුණා")))
)

val moreLessons = listOf(
    Lesson("transport", "Transportation", "ප්‍රවාහනය", listOf(
        Phrase("駅はどこですか", "eki wa doko desu ka", "Where is the station?", "දුම්රිය ස්ථානය කොහෙද?"),
        Phrase("この電車は東京に行きますか", "kono densha wa Tōkyō ni ikimasu ka", "Does this train go to Tokyo?", "මේ දුම්රිය ටෝකියෝවට යනවාද?"),
        Phrase("切符を一枚ください", "kippu o ichimai kudasai", "One ticket, please", "ටිකට් පතක් දෙන්න"),
        Phrase("次の駅はどこですか", "tsugi no eki wa doko desu ka", "What is the next station?", "ඊළඟ ස්ථානය කුමක්ද?"))),
    Lesson("renting", "Renting Accommodation", "නේවාසිකාගාර කුලියට ගැනීම", listOf(
        Phrase("部屋を探しています", "heya o sagashite imasu", "I'm looking for a room", "මම කාමරයක් සොයනවා"),
        Phrase("家賃はいくらですか", "yachin wa ikura desu ka", "How much is the rent?", "කුලිය කීයද?"),
        Phrase("敷金と礼金はありますか", "shikikin to reikin wa arimasu ka", "Is there a deposit and key money?", "තැන්පතුවක් සහ යතුරු මුදලක් තිබෙනවාද?"),
        Phrase("見てもいいですか", "mite mo ii desu ka", "May I take a look?", "බලන්න පුළුවන්ද?"))),
    Lesson("health", "Healthcare", "සෞඛ්‍ය සේවා", listOf(
        Phrase("頭が痛いです", "atama ga itai desu", "I have a headache", "මට හිසරදයක් තියෙනවා"),
        Phrase("熱があります", "netsu ga arimasu", "I have a fever", "මට උණ තියෙනවා"),
        Phrase("予約をしたいです", "yoyaku o shitai desu", "I'd like to make an appointment", "මට වේලාවක් වෙන් කරගන්න ඕනේ"),
        Phrase("アレルギーがあります", "arerugī ga arimasu", "I have an allergy", "මට අසාත්මිකතාවයක් තියෙනවා"))),
    Lesson("banking", "Banking", "බැංකු කටයුතු", listOf(
        Phrase("口座を開きたいです", "kōza o hirakitai desu", "I want to open an account", "මට ගිණුමක් විවෘත කරන්න ඕනේ"),
        Phrase("お金を送りたいです", "okane o okuritai desu", "I want to send money", "මට මුදල් යවන්න ඕනේ"),
        Phrase("在留カードです", "zairyū kādo desu", "This is my residence card", "මෙය මගේ පදිංචි කාඩ්පතයි"))),
    Lesson("work", "Workplace Communication", "රැකියා ස්ථානයේ සන්නිවේදනය", listOf(
        Phrase("よろしくお願いします", "yoroshiku onegaishimasu", "Nice to work with you", "ඔබ සමඟ වැඩ කිරීමට ලැබීම සතුටක්"),
        Phrase("もう一度お願いします", "mō ichido onegaishimasu", "One more time, please", "නැවත වරක් කියන්න"),
        Phrase("遅れてすみません", "okurete sumimasen", "Sorry I'm late", "ප්‍රමාද වුණාට සමාවෙන්න"),
        Phrase("わかりました", "wakarimashita", "Understood", "තේරුණා"))),
    Lesson("immigration", "Immigration", "ආගමන කටයුතු", listOf(
        Phrase("パスポートです", "pasupōto desu", "Here is my passport", "මෙන්න මගේ ගමන් බලපත්‍රය"),
        Phrase("観光のために来ました", "kankō no tame ni kimashita", "I came for sightseeing", "මම පැමිණියේ සංචාරය සඳහායි"),
        Phrase("仕事で来ました", "shigoto de kimashita", "I came for work", "මම පැමිණියේ රැකියාවට")))
)

val dailyLessons = listOf(
    Lesson("time", "Time and Days", "වේලාව සහ දවස්", listOf(
        Phrase("今何時ですか", "ima nanji desu ka", "What time is it?", "දැන් වේලාව කීයද?"),
        Phrase("今日", "kyō", "Today", "අද"),
        Phrase("明日", "ashita", "Tomorrow", "හෙට"),
        Phrase("昨日", "kinō", "Yesterday", "ඊයේ"))),
    Lesson("family", "Family", "පවුල", listOf(
        Phrase("母", "haha", "My mother", "මගේ අම්මා"),
        Phrase("父", "chichi", "My father", "මගේ තාත්තා"),
        Phrase("兄", "ani", "My older brother", "මගේ අයියා"),
        Phrase("姉", "ane", "My older sister", "මගේ අක්කා"))),
    Lesson("weather", "Weather", "කාලගුණය", listOf(
        Phrase("暑いですね", "atsui desu ne", "It is hot, isn't it?", "රස්නෙයි නේද?"),
        Phrase("寒いです", "samui desu", "It is cold", "සීතලයි"),
        Phrase("雨です", "ame desu", "It is raining", "වැස්සයි"),
        Phrase("いい天気ですね", "ii tenki desu ne", "Nice weather", "හොඳ කාලගුණයක් නේද"))),
    Lesson("daily", "Daily Life", "එදිනෙදා ජීවිතය", listOf(
        Phrase("いってきます", "ittekimasu", "I'm leaving", "මම ගිහින් එන්නම්"),
        Phrase("ただいま", "tadaima", "I'm home", "මම ආවා"),
        Phrase("いただきます", "itadakimasu", "Said before eating", "කෑමට පෙර කියන වචනය"),
        Phrase("おやすみなさい", "oyasuminasai", "Good night", "සුබ රාත්‍රියක්")))
)

val lessons = coreLessons + moreLessons + dailyLessons
