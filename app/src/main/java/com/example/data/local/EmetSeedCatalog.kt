package com.example.data.local

import com.example.data.model.BibleBook

object EmetSeedCatalog {

    const val KJF_ID = "KJF"
    const val WLC_ID = "WLC_HEB"
    const val SBLGNT_ID = "SBLGNT"

    const val DEFAULT_TRANSLATION_ID = KJF_ID
    const val DEFAULT_SECONDARY_ID = SBLGNT_ID

    // Complete canonical list of all 66 Bible books (39 AT + 27 NT)
    val books = listOf(
        // Antigo Testamento (1..39)
        BibleBook(1, "Gênesis", "Gn", "AT", "HEBREW", 50),
        BibleBook(2, "Êxodo", "Êx", "AT", "HEBREW", 40),
        BibleBook(3, "Levítico", "Lv", "AT", "HEBREW", 27),
        BibleBook(4, "Números", "Nm", "AT", "HEBREW", 36),
        BibleBook(5, "Deuteronômio", "Dt", "AT", "HEBREW", 34),
        BibleBook(6, "Josué", "Js", "AT", "HEBREW", 24),
        BibleBook(7, "Juízes", "Jz", "AT", "HEBREW", 21),
        BibleBook(8, "Rute", "Rt", "AT", "HEBREW", 4),
        BibleBook(9, "1 Samuel", "1Sm", "AT", "HEBREW", 31),
        BibleBook(10, "2 Samuel", "2Sm", "AT", "HEBREW", 24),
        BibleBook(11, "1 Reis", "1Rs", "AT", "HEBREW", 22),
        BibleBook(12, "2 Reis", "2Rs", "AT", "HEBREW", 25),
        BibleBook(13, "1 Crônicas", "1Cr", "AT", "HEBREW", 29),
        BibleBook(14, "2 Crônicas", "2Cr", "AT", "HEBREW", 36),
        BibleBook(15, "Esdras", "Ed", "AT", "HEBREW", 10),
        BibleBook(16, "Neemias", "Ne", "AT", "HEBREW", 13),
        BibleBook(17, "Ester", "Et", "AT", "HEBREW", 10),
        BibleBook(18, "Jó", "Jó", "AT", "HEBREW", 42),
        BibleBook(19, "Salmos", "Sl", "AT", "HEBREW", 150),
        BibleBook(20, "Provérbios", "Pv", "AT", "HEBREW", 31),
        BibleBook(21, "Eclesiastes", "Ec", "AT", "HEBREW", 12),
        BibleBook(22, "Cânticos", "Ct", "AT", "HEBREW", 8),
        BibleBook(23, "Isaías", "Is", "AT", "HEBREW", 66),
        BibleBook(24, "Jeremias", "Jr", "AT", "HEBREW", 52),
        BibleBook(25, "Lamentações", "Lm", "AT", "HEBREW", 5),
        BibleBook(26, "Ezequiel", "Ez", "AT", "HEBREW", 48),
        BibleBook(27, "Daniel", "Dn", "AT", "HEBREW", 12),
        BibleBook(28, "Oséias", "Os", "AT", "HEBREW", 14),
        BibleBook(29, "Joel", "Jl", "AT", "HEBREW", 3),
        BibleBook(30, "Amós", "Am", "AT", "HEBREW", 9),
        BibleBook(31, "Obadias", "Ob", "AT", "HEBREW", 1),
        BibleBook(32, "Jonas", "Jn", "AT", "HEBREW", 4),
        BibleBook(33, "Miquéias", "Mq", "AT", "HEBREW", 7),
        BibleBook(34, "Naum", "Na", "AT", "HEBREW", 3),
        BibleBook(35, "Habacuque", "Hc", "AT", "HEBREW", 3),
        BibleBook(36, "Sofonias", "Sf", "AT", "HEBREW", 3),
        BibleBook(37, "Ageu", "Ag", "AT", "HEBREW", 2),
        BibleBook(38, "Zacarias", "Zc", "AT", "HEBREW", 14),
        BibleBook(39, "Malaquias", "Ml", "AT", "HEBREW", 4),
        // Novo Testamento (40..66)
        BibleBook(40, "Mateus", "Mt", "NT", "GREEK", 28),
        BibleBook(41, "Marcos", "Mc", "NT", "GREEK", 16),
        BibleBook(42, "Lucas", "Lc", "NT", "GREEK", 24),
        BibleBook(43, "João", "Jo", "NT", "GREEK", 21),
        BibleBook(44, "Atos", "At", "NT", "GREEK", 28),
        BibleBook(45, "Romanos", "Rm", "NT", "GREEK", 16),
        BibleBook(46, "1 Coríntios", "1Co", "NT", "GREEK", 16),
        BibleBook(47, "2 Coríntios", "2Co", "NT", "GREEK", 13),
        BibleBook(48, "Gálatas", "Gl", "NT", "GREEK", 6),
        BibleBook(49, "Efésios", "Ef", "NT", "GREEK", 6),
        BibleBook(50, "Filipenses", "Fp", "NT", "GREEK", 4),
        BibleBook(51, "Colossenses", "Cl", "NT", "GREEK", 4),
        BibleBook(52, "1 Tessalonicenses", "1Ts", "NT", "GREEK", 5),
        BibleBook(53, "2 Tessalonicenses", "2Ts", "NT", "GREEK", 3),
        BibleBook(54, "1 Timóteo", "1Tm", "NT", "GREEK", 6),
        BibleBook(55, "2 Timóteo", "2Tm", "NT", "GREEK", 4),
        BibleBook(56, "Tito", "Tt", "NT", "GREEK", 3),
        BibleBook(57, "Filemom", "Fm", "NT", "GREEK", 1),
        BibleBook(58, "Hebreus", "Hb", "NT", "GREEK", 13),
        BibleBook(59, "Tiago", "Tg", "NT", "GREEK", 5),
        BibleBook(60, "1 Pedro", "1Pe", "NT", "GREEK", 5),
        BibleBook(61, "2 Pedro", "2Pe", "NT", "GREEK", 3),
        BibleBook(62, "1 João", "1Jo", "NT", "GREEK", 5),
        BibleBook(63, "2 João", "2Jo", "NT", "GREEK", 1),
        BibleBook(64, "3 João", "3Jo", "NT", "GREEK", 1),
        BibleBook(65, "Judas", "Jd", "NT", "GREEK", 1),
        BibleBook(66, "Apocalipse", "Ap", "NT", "GREEK", 22)
    )
}
