package com.example.data

/**
 * One key on the dual-alphabet learning keypad.
 * [common] is the learner's familiar Latin/Roman sound or letter label.
 * [target] is the coinciding character/sign in the language being learned.
 * [note] optional short meaning/reading tooltip for logograms (Kanji/Hanzi/Hanja/Cuneiform).
 */
data class DualKey(
    val common: String,
    val target: String,
    val note: String = ""
)

data class KeypadPage(
    val label: String,
    val keys: List<DualKey>
)

data class DualKeypadLayout(
    val languageName: String,
    val scriptLabel: String,
    val readingDirection: String = "LTR",
    val pages: List<KeypadPage>,
    val note: String = ""
)

private val COMMON_LATIN_KEYS = listOf(
    DualKey("a", "a"), DualKey("b", "b"), DualKey("c", "c"), DualKey("d", "d"),
    DualKey("e", "e"), DualKey("f", "f"), DualKey("g", "g"), DualKey("h", "h"),
    DualKey("i", "i"), DualKey("j", "j"), DualKey("k", "k"), DualKey("l", "l"),
    DualKey("m", "m"), DualKey("n", "n"), DualKey("o", "o"), DualKey("p", "p"),
    DualKey("q", "q"), DualKey("r", "r"), DualKey("s", "s"), DualKey("t", "t"),
    DualKey("u", "u"), DualKey("v", "v"), DualKey("w", "w"), DualKey("x", "x"),
    DualKey("y", "y"), DualKey("z", "z")
)

private val CYRILLIC_RUSSIAN = DualKeypadLayout(
    languageName = "Russian",
    scriptLabel = "Cyrillic (33 letters)",
    pages = listOf(
        KeypadPage(
            "Alphabet",
            listOf(
                DualKey("a", "а"), DualKey("b", "б"), DualKey("v", "в"), DualKey("g", "г"),
                DualKey("d", "д"), DualKey("ye", "е"), DualKey("z", "з"), DualKey("i", "и"),
                DualKey("k", "к"), DualKey("l", "л"), DualKey("m", "м"), DualKey("n", "н"),
                DualKey("o", "о"), DualKey("p", "п"), DualKey("r", "р"), DualKey("s", "с"),
                DualKey("t", "т"), DualKey("u", "у"), DualKey("f", "ф"), DualKey("kh", "х")
            )
        ),
        KeypadPage(
            "Extra Letters",
            listOf(
                DualKey("yo", "ё"), DualKey("zh", "ж"), DualKey("y*", "й"), DualKey("ts", "ц"),
                DualKey("ch", "ч"), DualKey("sh", "ш"), DualKey("shch", "щ"), DualKey("hard", "ъ"),
                DualKey("y", "ы"), DualKey("soft", "ь"), DualKey("e", "э"), DualKey("yu", "ю"),
                DualKey("ya", "я")
            )
        )
    )
)

private val CYRILLIC_UKRAINIAN = DualKeypadLayout(
    languageName = "Ukrainian",
    scriptLabel = "Ukrainian Cyrillic (33 letters)",
    pages = listOf(
        KeypadPage(
            "Alphabet",
            listOf(
                DualKey("a", "а"), DualKey("b", "б"), DualKey("v", "в"), DualKey("h", "г"),
                DualKey("d", "д"), DualKey("e", "е"), DualKey("z", "з"), DualKey("y", "и"),
                DualKey("i", "і"), DualKey("k", "к"), DualKey("l", "л"), DualKey("m", "м"),
                DualKey("n", "н"), DualKey("o", "о"), DualKey("p", "п"), DualKey("r", "р"),
                DualKey("s", "с"), DualKey("t", "т"), DualKey("u", "у"), DualKey("f", "ф")
            )
        ),
        KeypadPage(
            "Extra Letters",
            listOf(
                DualKey("g", "ґ"), DualKey("ye", "є"), DualKey("zh", "ж"), DualKey("yi", "ї"),
                DualKey("y*", "й"), DualKey("kh", "х"), DualKey("ts", "ц"), DualKey("ch", "ч"),
                DualKey("sh", "ш"), DualKey("shch", "щ"), DualKey("soft", "ь"), DualKey("yu", "ю"),
                DualKey("ya", "я"), DualKey("'", "’")
            )
        )
    )
)

private fun greekLayout(isAncient: Boolean) = DualKeypadLayout(
    languageName = if (isAncient) "Ancient Greek" else "Greek",
    scriptLabel = if (isAncient) "Polytonic Greek" else "Greek Alphabet (24 letters)",
    pages = listOf(
        KeypadPage(
            "Alphabet",
            listOf(
                DualKey("a", "α"), DualKey("b/v", "β"), DualKey("g", "γ"), DualKey("d", "δ"),
                DualKey("e", "ε"), DualKey("z", "ζ"), DualKey("e:", "η"), DualKey("th", "θ"),
                DualKey("i", "ι"), DualKey("k", "κ"), DualKey("l", "λ"), DualKey("m", "μ"),
                DualKey("n", "ν"), DualKey("x", "ξ"), DualKey("o", "ο"), DualKey("p", "π"),
                DualKey("r", "ρ"), DualKey("s", "σ"), DualKey("s end", "ς"), DualKey("t", "τ"),
                DualKey("u/y", "υ"), DualKey("ph", "φ"), DualKey("ch", "χ"), DualKey("ps", "ψ"),
                DualKey("o:", "ω")
            )
        ),
        KeypadPage(
            if (isAncient) "Accents & Breathings" else "Capitals & Accents",
            if (isAncient) listOf(
                DualKey("á", "ά"), DualKey("é", "έ"), DualKey("ḗ", "ή"), DualKey("í", "ί"),
                DualKey("ó", "ό"), DualKey("ý", "ύ"), DualKey("ṓ", "ώ"), DualKey("ha", "ἁ"),
                DualKey("a*", "ἀ"), DualKey("he", "ἑ"), DualKey("ho", "ὁ"), DualKey("ᾶ", "ᾶ"),
                DualKey("ῆ", "ῆ"), DualKey("ῶ", "ῶ"), DualKey(";", "·"), DualKey("?", ";")
            ) else listOf(
                DualKey("á", "ά"), DualKey("é", "έ"), DualKey("í", "ί"), DualKey("ó", "ό"),
                DualKey("ý", "ύ"), DualKey("ή", "ή"), DualKey("ώ", "ώ"), DualKey("Α", "Α"),
                DualKey("Β", "Β"), DualKey("Γ", "Γ"), DualKey("Δ", "Δ"), DualKey("Θ", "Θ"),
                DualKey("Λ", "Λ"), DualKey("Π", "Π"), DualKey("Σ", "Σ"), DualKey("Φ", "Φ"),
                DualKey("Ψ", "Ψ"), DualKey("Ω", "Ω")
            )
        )
    )
)

private val ARABIC_LAYOUT = DualKeypadLayout(
    languageName = "Arabic",
    scriptLabel = "Arabic Abjad (28 letters)",
    readingDirection = "RTL",
    pages = listOf(
        KeypadPage(
            "Letters 1–16",
            listOf(
                DualKey("a/ā", "ا"), DualKey("b", "ب"), DualKey("t", "ت"), DualKey("th", "ث"),
                DualKey("j", "ج"), DualKey("ḥ", "ح"), DualKey("kh", "خ"), DualKey("d", "د"),
                DualKey("dh", "ذ"), DualKey("r", "ر"), DualKey("z", "ز"), DualKey("s", "س"),
                DualKey("sh", "ش"), DualKey("ṣ", "ص"), DualKey("ḍ", "ض"), DualKey("ṭ", "ط")
            )
        ),
        KeypadPage(
            "Extra & Vowels",
            listOf(
                DualKey("ẓ", "ظ"), DualKey("ʿ", "ع"), DualKey("gh", "غ"), DualKey("f", "ف"),
                DualKey("q", "ق"), DualKey("k", "ك"), DualKey("l", "ل"), DualKey("m", "م"),
                DualKey("n", "ن"), DualKey("h", "ه"), DualKey("w/ū", "و"), DualKey("y/ī", "ي"),
                DualKey("t-end", "ة"), DualKey("'", "ء"), DualKey("a", "َ"), DualKey("i", "ِ"),
                DualKey("u", "ُ"), DualKey("stop", "ْ"), DualKey("dbl", "ّ")
            )
        )
    )
)

private val PERSIAN_URDU_EXTRA = listOf(
    DualKey("p", "پ"), DualKey("ch", "چ"), DualKey("zh", "ژ"), DualKey("g", "گ")
)

private val HEBREW_LAYOUT = DualKeypadLayout(
    languageName = "Hebrew",
    scriptLabel = "Hebrew Abjad (22 + 5 finals)",
    readingDirection = "RTL",
    pages = listOf(
        KeypadPage(
            "Alphabet",
            listOf(
                DualKey("'", "א"), DualKey("b/v", "ב"), DualKey("g", "ג"), DualKey("d", "ד"),
                DualKey("h", "ה"), DualKey("v/u", "ו"), DualKey("z", "ז"), DualKey("ch", "ח"),
                DualKey("t*", "ט"), DualKey("y/i", "י"), DualKey("k/kh", "כ"), DualKey("l", "ל"),
                DualKey("m", "מ"), DualKey("n", "נ"), DualKey("s", "ס"), DualKey("ʿ", "ע"),
                DualKey("p/f", "פ"), DualKey("ts", "צ"), DualKey("q", "ק"), DualKey("r", "ר"),
                DualKey("sh", "ש"), DualKey("t", "ת")
            )
        ),
        KeypadPage(
            "Finals & Niqqud",
            listOf(
                DualKey("kh end", "ך"), DualKey("m end", "ם"), DualKey("n end", "ן"),
                DualKey("f end", "ף"), DualKey("ts end", "ץ"), DualKey("a", "ַ"),
                DualKey("ā", "ָ"), DualKey("e", "ֶ"), DualKey("ē", "ֵ"), DualKey("i", "ִ"),
                DualKey("o", "ֹ"), DualKey("u", "ֻ"), DualKey("ə", "ְ")
            )
        )
    )
)

private val JAPANESE_LAYOUT = DualKeypadLayout(
    languageName = "Japanese",
    scriptLabel = "Hiragana • Katakana • Starter Kanji",
    pages = listOf(
        KeypadPage(
            "Hiragana",
            listOf(
                DualKey("a", "あ"), DualKey("i", "い"), DualKey("u", "う"), DualKey("e", "え"), DualKey("o", "お"),
                DualKey("ka", "か"), DualKey("ki", "き"), DualKey("ku", "く"), DualKey("ke", "け"), DualKey("ko", "こ"),
                DualKey("sa", "さ"), DualKey("shi", "し"), DualKey("su", "す"), DualKey("se", "せ"), DualKey("so", "そ"),
                DualKey("ta", "た"), DualKey("chi", "ち"), DualKey("tsu", "つ"), DualKey("te", "て"), DualKey("to", "と"),
                DualKey("na", "な"), DualKey("ni", "に"), DualKey("nu", "ぬ"), DualKey("ne", "ね"), DualKey("no", "の")
            )
        ),
        KeypadPage(
            "Hira +",
            listOf(
                DualKey("ha", "は"), DualKey("hi", "ひ"), DualKey("fu", "ふ"), DualKey("he", "へ"), DualKey("ho", "ほ"),
                DualKey("ma", "ま"), DualKey("mi", "み"), DualKey("mu", "む"), DualKey("me", "め"), DualKey("mo", "も"),
                DualKey("ya", "や"), DualKey("yu", "ゆ"), DualKey("yo", "よ"), DualKey("ra", "ら"), DualKey("ri", "り"),
                DualKey("ru", "る"), DualKey("re", "れ"), DualKey("ro", "ろ"), DualKey("wa", "わ"), DualKey("wo", "を"),
                DualKey("n", "ん"), DualKey("゛", "゛"), DualKey("゜", "゜")
            )
        ),
        KeypadPage(
            "Katakana",
            listOf(
                DualKey("a", "ア"), DualKey("i", "イ"), DualKey("u", "ウ"), DualKey("e", "エ"), DualKey("o", "オ"),
                DualKey("ka", "カ"), DualKey("ki", "キ"), DualKey("ku", "ク"), DualKey("ke", "ケ"), DualKey("ko", "コ"),
                DualKey("sa", "サ"), DualKey("shi", "シ"), DualKey("su", "ス"), DualKey("se", "セ"), DualKey("so", "ソ"),
                DualKey("ta", "タ"), DualKey("chi", "チ"), DualKey("tsu", "ツ"), DualKey("te", "テ"), DualKey("to", "ト"),
                DualKey("na", "ナ"), DualKey("ni", "ニ"), DualKey("nu", "ヌ"), DualKey("ne", "ネ"), DualKey("no", "ノ"),
                DualKey("n", "ン"), DualKey("long", "ー")
            )
        ),
        KeypadPage(
            "Kanji",
            listOf(
                DualKey("sun/day", "日", "nichi/hi"), DualKey("moon", "月", "getsu/tsuki"),
                DualKey("water", "水", "sui/mizu"), DualKey("fire", "火", "ka/hi"),
                DualKey("tree", "木", "moku/ki"), DualKey("person", "人", "jin/hito"),
                DualKey("mouth", "口", "kō/kuchi"), DualKey("mtn", "山", "san/yama"),
                DualKey("river", "川", "sen/kawa"), DualKey("big", "大", "dai/ō"),
                DualKey("small", "小", "shō/chī"), DualKey("study", "学", "gaku/mana"),
                DualKey("lang", "語", "go/kata"), DualKey("friend", "友", "yū/tomo"),
                DualKey("love", "愛", "ai"), DualKey("heart", "心", "shin/kokoro")
            )
        )
    )
)

private val KOREAN_LAYOUT = DualKeypadLayout(
    languageName = "Korean",
    scriptLabel = "Hangul Jamo + Hanja Starter",
    pages = listOf(
        KeypadPage(
            "Consonants",
            listOf(
                DualKey("g/k", "ㄱ"), DualKey("n", "ㄴ"), DualKey("d/t", "ㄷ"), DualKey("r/l", "ㄹ"),
                DualKey("m", "ㅁ"), DualKey("b/p", "ㅂ"), DualKey("s", "ㅅ"), DualKey("ng/∅", "ㅇ"),
                DualKey("j", "ㅈ"), DualKey("ch", "ㅊ"), DualKey("k", "ㅋ"), DualKey("t", "ㅌ"),
                DualKey("p", "ㅍ"), DualKey("h", "ㅎ"), DualKey("kk", "ㄲ"), DualKey("tt", "ㄸ"),
                DualKey("pp", "ㅃ"), DualKey("ss", "ㅆ"), DualKey("jj", "ㅉ")
            )
        ),
        KeypadPage(
            "Vowels",
            listOf(
                DualKey("a", "ㅏ"), DualKey("ya", "ㅑ"), DualKey("eo", "ㅓ"), DualKey("yeo", "ㅕ"),
                DualKey("o", "ㅗ"), DualKey("yo", "ㅛ"), DualKey("u", "ㅜ"), DualKey("yu", "ㅠ"),
                DualKey("eu", "ㅡ"), DualKey("i", "ㅣ"), DualKey("ae", "ㅐ"), DualKey("e", "ㅔ"),
                DualKey("wa", "ㅘ"), DualKey("wo", "ㅝ"), DualKey("wi", "ㅟ"), DualKey("ui", "ㅢ")
            )
        ),
        KeypadPage(
            "Hanja",
            listOf(
                DualKey("han", "韓", "Korea"), DualKey("guk", "國", "country"),
                DualKey("hak", "學", "study"), DualKey("eo", "語", "language"),
                DualKey("il", "日", "day/sun"), DualKey("wol", "月", "moon"),
                DualKey("su", "水", "water"), DualKey("hwa", "火", "fire"),
                DualKey("in", "人", "person"), DualKey("sim", "心", "heart"),
                DualKey("dae", "大", "big"), DualKey("so", "小", "small")
            )
        )
    )
)

private fun chineseLayout(label: String) = DualKeypadLayout(
    languageName = label,
    scriptLabel = "Pinyin Tones + Starter Hanzi / Radicals",
    pages = listOf(
        KeypadPage(
            "Hanzi",
            listOf(
                DualKey("rén", "人", "person"), DualKey("kǒu", "口", "mouth"),
                DualKey("rì", "日", "sun/day"), DualKey("yuè", "月", "moon"),
                DualKey("shuǐ", "水", "water"), DualKey("huǒ", "火", "fire"),
                DualKey("mù", "木", "tree/wood"), DualKey("shān", "山", "mountain"),
                DualKey("nǚ", "女", "woman"), DualKey("xīn", "心", "heart"),
                DualKey("shǒu", "手", "hand"), DualKey("yán", "言", "speech"),
                DualKey("xué", "學", "study"), DualKey("yǔ", "語", "language"),
                DualKey("ài", "愛", "love"), DualKey("dào", "道", "way/path")
            )
        ),
        KeypadPage(
            "Pinyin Tones",
            listOf(
                DualKey("a1", "ā"), DualKey("a2", "á"), DualKey("a3", "ǎ"), DualKey("a4", "à"),
                DualKey("e1", "ē"), DualKey("e2", "é"), DualKey("e3", "ě"), DualKey("e4", "è"),
                DualKey("i1", "ī"), DualKey("i2", "í"), DualKey("i3", "ǐ"), DualKey("i4", "ì"),
                DualKey("o1", "ō"), DualKey("o2", "ó"), DualKey("o3", "ǒ"), DualKey("o4", "ò"),
                DualKey("u1", "ū"), DualKey("u2", "ú"), DualKey("u3", "ǔ"), DualKey("u4", "ù"),
                DualKey("ü1", "ǖ"), DualKey("ü2", "ǘ"), DualKey("ü3", "ǚ"), DualKey("ü4", "ǜ")
            )
        )
    )
)

private fun devanagariLayout(name: String) = DualKeypadLayout(
    languageName = name,
    scriptLabel = "Devanagari Abugida",
    pages = listOf(
        KeypadPage(
            "Vowels",
            listOf(
                DualKey("a", "अ"), DualKey("ā", "आ"), DualKey("i", "इ"), DualKey("ī", "ई"),
                DualKey("u", "उ"), DualKey("ū", "ऊ"), DualKey("ṛ", "ऋ"), DualKey("e", "ए"),
                DualKey("ai", "ऐ"), DualKey("o", "ओ"), DualKey("au", "औ"), DualKey("ṃ", "ं"),
                DualKey("ḥ", "ः"), DualKey("virama", "्"), DualKey("।", "।")
            )
        ),
        KeypadPage(
            "Consonants",
            listOf(
                DualKey("k", "क"), DualKey("kh", "ख"), DualKey("g", "ग"), DualKey("gh", "घ"),
                DualKey("ch", "च"), DualKey("chh", "छ"), DualKey("j", "ज"), DualKey("jh", "झ"),
                DualKey("t*", "ट"), DualKey("d*", "ड"), DualKey("ṇ", "ण"), DualKey("t", "त"),
                DualKey("th", "थ"), DualKey("d", "द"), DualKey("dh", "ध"), DualKey("n", "न"),
                DualKey("p", "प"), DualKey("ph", "फ"), DualKey("b", "ब"), DualKey("bh", "भ"),
                DualKey("m", "म"), DualKey("y", "य"), DualKey("r", "र"), DualKey("l", "ल"),
                DualKey("v", "व"), DualKey("sh", "श"), DualKey("s", "स"), DualKey("h", "ह")
            )
        )
    )
)

private val OLD_NORSE_LAYOUT = DualKeypadLayout(
    languageName = "Old Norse",
    scriptLabel = "Younger Futhark Runes + Old Norse Latin",
    pages = listOf(
        KeypadPage(
            "Runes",
            listOf(
                DualKey("f", "ᚠ"), DualKey("u/v", "ᚢ"), DualKey("þ/th", "ᚦ"), DualKey("ą/o", "ᚬ"),
                DualKey("r", "ᚱ"), DualKey("k/g", "ᚴ"), DualKey("h", "ᚼ"), DualKey("n", "ᚾ"),
                DualKey("i/e", "ᛁ"), DualKey("a", "ᛅ"), DualKey("s", "ᛋ"), DualKey("t/d", "ᛏ"),
                DualKey("b/p", "ᛒ"), DualKey("m", "ᛘ"), DualKey("l", "ᛚ"), DualKey("R", "ᛦ")
            )
        ),
        KeypadPage(
            "Latin Extra",
            listOf(
                DualKey("th", "þ"), DualKey("dh", "ð"), DualKey("ae", "æ"), DualKey("oe", "ø"),
                DualKey("o-og", "ǫ"), DualKey("á", "á"), DualKey("é", "é"), DualKey("í", "í"),
                DualKey("ó", "ó"), DualKey("ú", "ú"), DualKey("ý", "ý")
            )
        )
    )
)

private val GOTHIC_LAYOUT = DualKeypadLayout(
    languageName = "Gothic",
    scriptLabel = "Wulfila Gothic Alphabet (27 chars)",
    pages = listOf(
        KeypadPage(
            "Alphabet",
            listOf(
                DualKey("a", "𐌰"), DualKey("b", "𐌱"), DualKey("g", "𐌲"), DualKey("d", "𐌳"),
                DualKey("e", "𐌴"), DualKey("q", "𐌵"), DualKey("z", "𐌶"), DualKey("h", "𐌷"),
                DualKey("þ/th", "𐌸"), DualKey("i", "𐌹"), DualKey("k", "𐌺"), DualKey("l", "𐌻"),
                DualKey("m", "𐌼"), DualKey("n", "𐌽"), DualKey("j", "𐌾"), DualKey("u", "𐌿"),
                DualKey("p", "𐍀"), DualKey("r", "𐍂"), DualKey("s", "𐍃"), DualKey("t", "𐍄"),
                DualKey("w", "𐍅"), DualKey("f", "𐍆"), DualKey("x", "𐍇"), DualKey("hw", "𐍈"),
                DualKey("o", "𐍉")
            )
        )
    )
)

private val COPTIC_LAYOUT = DualKeypadLayout(
    languageName = "Coptic",
    scriptLabel = "Coptic Alphabet (Greek + Demotic)",
    pages = listOf(
        KeypadPage(
            "Greek Core",
            listOf(
                DualKey("a", "ⲁ"), DualKey("b/v", "ⲃ"), DualKey("g", "ⲅ"), DualKey("d", "ⲇ"),
                DualKey("e", "ⲉ"), DualKey("z", "ⲍ"), DualKey("ē", "ⲏ"), DualKey("th", "ⲑ"),
                DualKey("i", "ⲓ"), DualKey("k", "ⲕ"), DualKey("l", "ⲗ"), DualKey("m", "ⲙ"),
                DualKey("n", "ⲛ"), DualKey("x", "ⲝ"), DualKey("o", "ⲟ"), DualKey("p", "ⲡ"),
                DualKey("r", "ⲣ"), DualKey("s", "ⲥ"), DualKey("t", "ⲧ"), DualKey("u", "ⲩ"),
                DualKey("ph", "ⲫ"), DualKey("kh", "ⲭ"), DualKey("ps", "ⲯ"), DualKey("ō", "ⲱ")
            )
        ),
        KeypadPage(
            "Demotic Extra",
            listOf(
                DualKey("sh", "ϣ"), DualKey("f", "ϥ"), DualKey("kh", "ϧ"), DualKey("h", "ϩ"),
                DualKey("j", "ϫ"), DualKey("ch", "ϭ"), DualKey("ti", "ϯ"), DualKey("grave", "̀")
            )
        )
    )
)

private val EGYPTIAN_LAYOUT = DualKeypadLayout(
    languageName = "Ancient Egyptian",
    scriptLabel = "Uniliteral Hieroglyphs (24 sound signs)",
    pages = listOf(
        KeypadPage(
            "Hieroglyphs",
            listOf(
                DualKey("ꜣ (a)", "𓄿"), DualKey("j (i)", "𓇋"), DualKey("y", "𓇌"), DualKey("ꜥ", "𓂝"),
                DualKey("w", "𓅱"), DualKey("b", "𓃀"), DualKey("p", "𓊪"), DualKey("f", "𓆑"),
                DualKey("m", "𓅓"), DualKey("n", "𓈖"), DualKey("r", "𓂋"), DualKey("h", "𓉔"),
                DualKey("ḥ", "𓎛"), DualKey("ḫ", "𓐍"), DualKey("ẖ", "𓄡"), DualKey("s/z", "𓋴"),
                DualKey("š (sh)", "𓈙"), DualKey("q", "𓈎"), DualKey("k", "𓎡"), DualKey("g", "𓎼"),
                DualKey("t", "𓏏"), DualKey("ṯ (tj)", "𓍿"), DualKey("d", "𓂧"), DualKey("ḏ (dj)", "𓆓")
            )
        )
    ),
    note = "Standard Egyptological uniliteral phonetic signs. Biliteral, triliteral & determinative signs are learned in context."
)

private val PHOENICIAN_LAYOUT = DualKeypadLayout(
    languageName = "Phoenician",
    scriptLabel = "Phoenician Abjad (22 letters)",
    readingDirection = "RTL",
    pages = listOf(
        KeypadPage(
            "Abjad",
            listOf(
                DualKey("'", "𐤀"), DualKey("b", "𐤁"), DualKey("g", "𐤂"), DualKey("d", "𐤃"),
                DualKey("h", "𐤄"), DualKey("w", "𐤅"), DualKey("z", "𐤆"), DualKey("ḥ", "𐤇"),
                DualKey("ṭ", "𐤈"), DualKey("y", "𐤉"), DualKey("k", "𐤊"), DualKey("l", "𐤋"),
                DualKey("m", "𐤌"), DualKey("n", "𐤍"), DualKey("s", "𐤎"), DualKey("ʿ", "𐤏"),
                DualKey("p", "𐤐"), DualKey("ṣ", "𐤑"), DualKey("q", "𐤒"), DualKey("r", "𐤓"),
                DualKey("š", "𐤔"), DualKey("t", "𐤕")
            )
        )
    )
)

private fun cuneiformLayout(name: String) = DualKeypadLayout(
    languageName = name,
    scriptLabel = "Starter Attested Cuneiform Signs",
    pages = listOf(
        KeypadPage(
            "Starter Signs",
            listOf(
                DualKey("an/dingir", "𒀭", "sky/god"), DualKey("ki", "𒆠", "earth/place"),
                DualKey("lu", "𒇽", "person"), DualKey("e", "𒂍", "house/temple"),
                DualKey("a", "𒀀", "water/a"), DualKey("kur", "𒆳", "land/mtn"),
                DualKey("me", "𒈨", "me"), DualKey("en", "𒂗", "lord"),
                DualKey("mu", "𒈬", "name/year"), DualKey("ma", "𒈠", "ma"),
                DualKey("ni", "𒉌", "ni"), DualKey("shu", "𒋗", "hand"),
                DualKey("ti", "𒋾", "life/ti"), DualKey("ba", "𒁀", "ba"),
                DualKey("da", "𒁕", "da"), DualKey("na", "𒈾", "na")
            )
        ),
        KeypadPage(
            "Translit.",
            listOf(
                DualKey("š", "š"), DualKey("ḫ", "ḫ"), DualKey("ĝ", "ĝ"), DualKey("ṭ", "ṭ"),
                DualKey("ṣ", "ṣ"), DualKey("ā", "ā"), DualKey("ē", "ē"), DualKey("ī", "ī"),
                DualKey("ū", "ū"), DualKey("-", "-"), DualKey(".", ".")
            )
        )
    ),
    note = "Real starter cuneiform signs from attested Sumerian/Akkadian corpora. Always verify specialized Elamite/Hittite sign values with Archive Scholar AI or CDLI/ORACC."
)

private fun latinExtendedLayout(name: String, extras: List<DualKey>, scriptLabel: String = "Latin + Extra Characters") =
    DualKeypadLayout(
        languageName = name,
        scriptLabel = scriptLabel,
        pages = listOf(
            KeypadPage("Common", COMMON_LATIN_KEYS),
            KeypadPage("Extra / Accents", extras)
        )
    )

fun getDualKeypadLayout(languageName: String): DualKeypadLayout {
    val norm = languageName.trim().lowercase()
    return when {
        "russian" in norm -> CYRILLIC_RUSSIAN
        "ukrainian" in norm -> CYRILLIC_UKRAINIAN
        "ancient greek" in norm -> greekLayout(isAncient = true)
        "greek" in norm -> greekLayout(isAncient = false)
        "persian" in norm || "farsi" in norm || "urdu" in norm -> ARABIC_LAYOUT.copy(
            languageName = languageName,
            scriptLabel = "$languageName Script (Arabic + Extra)",
            pages = listOf(
                ARABIC_LAYOUT.pages[0],
                KeypadPage("Extra & Vowels", PERSIAN_URDU_EXTRA + ARABIC_LAYOUT.pages[1].keys)
            )
        )
        "arabic" in norm -> ARABIC_LAYOUT
        "hebrew" in norm -> HEBREW_LAYOUT
        "japanese" in norm -> JAPANESE_LAYOUT
        "korean" in norm -> KOREAN_LAYOUT
        "mandarin" in norm || "cantonese" in norm || "classical chinese" in norm || "chinese" in norm ->
            chineseLayout(languageName)
        "hindi" in norm || "sanskrit" in norm || "pali" in norm -> devanagariLayout(languageName)
        "old norse" in norm -> OLD_NORSE_LAYOUT
        "gothic" in norm -> GOTHIC_LAYOUT
        "coptic" in norm -> COPTIC_LAYOUT
        "egyptian" in norm -> EGYPTIAN_LAYOUT
        "phoenician" in norm -> PHOENICIAN_LAYOUT
        "sumerian" in norm || "akkadian" in norm || "elamite" in norm || "hittite" in norm || "cuneiform" in norm ->
            cuneiformLayout(languageName)
        "spanish" in norm -> latinExtendedLayout("Spanish", listOf(
            DualKey("n~", "ñ"), DualKey("a'", "á"), DualKey("e'", "é"), DualKey("i'", "í"),
            DualKey("o'", "ó"), DualKey("u'", "ú"), DualKey("u..", "ü"), DualKey("?", "¿"), DualKey("!", "¡")
        ))
        "french" in norm -> latinExtendedLayout("French", listOf(
            DualKey("e'", "é"), DualKey("e`", "è"), DualKey("e^", "ê"), DualKey("e..", "ë"),
            DualKey("a`", "à"), DualKey("a^", "â"), DualKey("c,", "ç"), DualKey("i^", "î"),
            DualKey("o^", "ô"), DualKey("u`", "ù"), DualKey("u^", "û"), DualKey("oe", "œ")
        ))
        "german" in norm -> latinExtendedLayout("German", listOf(
            DualKey("a..", "ä"), DualKey("o..", "ö"), DualKey("u..", "ü"), DualKey("ss", "ß"),
            DualKey("A..", "Ä"), DualKey("O..", "Ö"), DualKey("U..", "Ü")
        ))
        "portuguese" in norm -> latinExtendedLayout("Portuguese", listOf(
            DualKey("a'", "á"), DualKey("a`", "à"), DualKey("a^", "â"), DualKey("a~", "ã"),
            DualKey("c,", "ç"), DualKey("e'", "é"), DualKey("e^", "ê"), DualKey("i'", "í"),
            DualKey("o'", "ó"), DualKey("o^", "ô"), DualKey("o~", "õ"), DualKey("u'", "ú")
        ))
        "old english" in norm -> latinExtendedLayout("Old English", listOf(
            DualKey("th", "þ"), DualKey("dh", "ð"), DualKey("ae", "æ"), DualKey("w", "ƿ"),
            DualKey("ā", "ā"), DualKey("ē", "ē"), DualKey("ī", "ī"), DualKey("ō", "ō"), DualKey("ū", "ū")
        ), "Insular Latin + Runes")
        "hawaiian" in norm -> latinExtendedLayout("Hawaiian", listOf(
            DualKey("stop", "ʻ"), DualKey("ā", "ā"), DualKey("ē", "ē"), DualKey("ī", "ī"),
            DualKey("ō", "ō"), DualKey("ū", "ū")
        ))
        "turkish" in norm -> latinExtendedLayout("Turkish", listOf(
            DualKey("c,", "ç"), DualKey("g˘", "ğ"), DualKey("i-no", "ı"), DualKey("I.", "İ"),
            DualKey("o..", "ö"), DualKey("s,", "ş"), DualKey("u..", "ü")
        ))
        "polish" in norm -> latinExtendedLayout("Polish", listOf(
            DualKey("a,", "ą"), DualKey("c'", "ć"), DualKey("e,", "ę"), DualKey("l/", "ł"),
            DualKey("n'", "ń"), DualKey("o'", "ó"), DualKey("s'", "ś"), DualKey("z'", "ź"), DualKey("z.", "ż")
        ))
        else -> DualKeypadLayout(
            languageName = languageName,
            scriptLabel = "Latin + Pronunciation / Accent Marks",
            pages = listOf(
                KeypadPage("Common", COMMON_LATIN_KEYS),
                KeypadPage("Marks / IPA", listOf(
                    DualKey("a'", "á"), DualKey("a`", "à"), DualKey("ā", "ā"), DualKey("e'", "é"),
                    DualKey("ē", "ē"), DualKey("i'", "í"), DualKey("ī", "ī"), DualKey("o'", "ó"),
                    DualKey("ō", "ō"), DualKey("u'", "ú"), DualKey("ū", "ū"), DualKey("n~", "ñ"),
                    DualKey("c,", "ç"), DualKey("ə", "ə"), DualKey("š", "š"), DualKey("ˈ", "ˈ")
                ))
            ),
            note = "No dedicated custom script table for this language yet — use Common + Marks or ask the AI for exact characters."
        )
    }
}
