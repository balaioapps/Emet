package com.example.domain

import com.example.data.repository.EmetRepository
import java.util.Locale

data class StrongFamilyRelation(
    val code: String,
    val isCrossTestament: Boolean,
    val relationTag: String
)

/**
 * Grafo de famílias de palavras, raízes semânticas e equivalentes AT ↔ NT do léxico Strong.
 * Combina automaticamente os 100 verbetes bilíngues do Dicionário Teológico, os pares clássicos
 * de comparação semântica e grupos curados de raízes Hebraicas e Gregas.
 */
object StrongFamilyCatalog {

    private val curatedGroups: List<List<String>> = listOf(
        // Amor, misericórdia, compaixão
        listOf("H0157", "H0160", "H2617", "H7355", "H7356", "G0026", "G0025", "G5368", "G5360", "G4698", "G1656"),
        // Fé, fidelidade, crer, verdade, amém
        listOf("H0539", "H0530", "H0571", "H0543", "G4102", "G4100", "G4103", "G0571", "G0225", "G0226", "G0281"),
        // Graça, favor, dom gratuito
        listOf("H2580", "H2603", "H2617", "G5485", "G5486", "G5487", "G5483"),
        // Palavra, Verbo, falar, oráculo
        listOf("H1697", "H1696", "H0559", "H0561", "G3056", "G4487", "G3004", "G2980"),
        // Pecado, transgressão, iniquidade, erro
        listOf("H2403", "H2398", "H5771", "H6588", "H7562", "G0266", "G0264", "G0458", "G3847", "G0093"),
        // Justiça, justificar, reto, juízo
        listOf("H6664", "H6666", "H6662", "H6663", "H4941", "G1343", "G1344", "G1342", "G1345", "G2920"),
        // Santidade, santo, santificar, consagrar
        listOf("H6944", "H6918", "H6942", "H2623", "G0040", "G0037", "G0038", "G3741"),
        // Salvação, salvar, redenção, resgate
        listOf("H3444", "H3467", "H3468", "H1350", "H6299", "G4991", "G4982", "G4990", "G0629", "G3083", "G3084"),
        // Sabedoria, entendimento, conhecimento, discernimento
        listOf("H2451", "H2450", "H1847", "H3045", "H0998", "G4678", "G4680", "G1108", "G1097", "G4907", "G5428"),
        // Vida, alma, espírito, sopro, coração
        listOf("H2416", "H2421", "H5315", "H7307", "H3820", "H3824", "G2222", "G2198", "G5590", "G4151", "G2588"),
        // Paz, repouso, alegria, regozijo
        listOf("H7965", "H4496", "H5117", "H8057", "H8055", "G1515", "G0372", "G2663", "G5479", "G5463"),
        // Aliança, reino, glória, temor reverente
        listOf("H1285", "H4438", "H4428", "H3519", "H3374", "H3372", "G1242", "G0932", "G0935", "G1391", "G5401"),
        // Oração, adoração, louvor, súplica
        listOf("H8605", "H6419", "H7812", "H8416", "H1984", "G4335", "G4336", "G1162", "G4352", "G0134", "G1392"),
        // Esperança, paciência, perseverança, eternidade, tempo
        listOf("H8615", "H6960", "H5769", "H6256", "G1680", "G1679", "G5281", "G3115", "G0165", "G2540", "G5550"),
        // Cruz, sacrifício, cordeiro, sangue, propiciação
        listOf("H2077", "H2076", "H3532", "H7716", "H1818", "H3722", "G4716", "G2378", "G0286", "G0721", "G0129", "G2435"),
        // Igreja, assembleia, pastor, ovelha, corpo
        listOf("H6951", "H5712", "H7462", "H6629", "G1577", "G4166", "G4165", "G4263", "G4983", "G2842"),
        // Luz, trevas, caminho, porta, verdade
        listOf("H0216", "H0215", "H2822", "H1870", "H6607", "G5457", "G5461", "G4655", "G3598", "G2374"),
        // Criação, fazer, formar, mundo, céu
        listOf("H1254", "H6213", "H3335", "H0776", "H8064", "G2936", "G2937", "G4160", "G2889", "G3772"),
        // Lei, mandamento, estatuto, testemunho
        listOf("H8451", "H4687", "H2706", "H5715", "G3551", "G1785", "G1345", "G3142"),
        // Perdão, arrependimento, conversão, purificação
        listOf("H5545", "H5547", "H7725", "H5162", "H2891", "G0859", "G0863", "G3341", "G3340", "G1994", "G2511"),
        // Poder, força, autoridade, vitória
        listOf("H3581", "H1369", "H5797", "H3444", "G1411", "G1849", "G2479", "G3528", "G3529"),
        // Bênção, herança, promessa, galardão
        listOf("H1293", "H1288", "H5159", "H7939", "G2129", "G2127", "G2817", "G1860", "G3408"),
        // Servo, ministério, apóstolo, profeta, mensageiro
        listOf("H5650", "H5647", "H5030", "H4397", "G1401", "G1248", "G1249", "G0652", "G4396", "G0032")
    )

    private val relatedGraph: Map<String, LinkedHashSet<String>> by lazy {
        val map = HashMap<String, LinkedHashSet<String>>()

        fun connectGroup(rawCodes: Collection<String>) {
            val canonical = rawCodes
                .map { EmetRepository.canonicalStrongCode(it) }
                .filter { it.length >= 2 }
                .distinct()
            if (canonical.size < 2) return
            for (source in canonical) {
                val bucket = map.getOrPut(source) { LinkedHashSet() }
                for (target in canonical) {
                    if (!target.equals(source, ignoreCase = true)) {
                        bucket.add(target)
                    }
                }
            }
        }

        curatedGroups.forEach(::connectGroup)
        TheologicalAndTskCatalog.dictionaryEntries.forEach { entry ->
            connectGroup(entry.strongCodes)
        }
        StrongComparisonCatalog.classicPairs.forEach { pair ->
            connectGroup(listOf(pair.codeA, pair.codeB))
        }
        map
    }

    private val theologicalDirectEquivalents: Map<String, Set<String>> by lazy {
        val map = HashMap<String, MutableSet<String>>()
        fun addDirect(codes: Collection<String>) {
            val canon = codes.map { EmetRepository.canonicalStrongCode(it) }.filter { it.length >= 2 }.distinct()
            if (canon.size < 2) return
            for (s in canon) {
                val set = map.getOrPut(s) { HashSet() }
                canon.filterTo(set) { !it.equals(s, ignoreCase = true) }
            }
        }
        TheologicalAndTskCatalog.dictionaryEntries.forEach { addDirect(it.strongCodes) }
        StrongComparisonCatalog.classicPairs.forEach { addDirect(listOf(it.codeA, it.codeB)) }
        map
    }

    /**
     * Resolve códigos relacionados de família lexical e equivalência AT ↔ NT para um código Strong,
     * garantindo equilíbrio entre cognatos do mesmo idioma e equivalentes teológicos no outro Testamento.
     */
    fun resolveRelatedCodes(
        code: String,
        existingRelated: String = "",
        limit: Int = 10
    ): List<String> {
        val canonical = EmetRepository.canonicalStrongCode(code)
        if (canonical.isBlank() || limit <= 0) return emptyList()

        val merged = LinkedHashSet<String>()
        existingRelated
            .split(',', ';', ' ')
            .map { EmetRepository.canonicalStrongCode(it) }
            .filter { it.length >= 2 && !it.equals(canonical, ignoreCase = true) }
            .forEach { merged.add(it) }

        relatedGraph[canonical]?.forEach { rel ->
            if (!rel.equals(canonical, ignoreCase = true)) {
                merged.add(rel)
            }
        }

        if (merged.isEmpty()) return emptyList()

        val sourceIsHebrew = canonical.startsWith("H", ignoreCase = true)
        val directSet = theologicalDirectEquivalents[canonical].orEmpty()
        val sameLang = merged
            .filter { it.startsWith("H", ignoreCase = true) == sourceIsHebrew }
            .sortedWith(compareBy({ it !in directSet }, { it }))
        val crossLang = merged
            .filter { it.startsWith("H", ignoreCase = true) != sourceIsHebrew }
            .sortedWith(compareBy({ it !in directSet }, { it }))

        val crossQuota = minOf(crossLang.size, maxOf(limit / 2, limit - sameLang.size))
        val sameQuota = minOf(sameLang.size, limit - crossQuota)
        return (sameLang.take(sameQuota) + crossLang.take(crossQuota)).take(limit)
    }

    fun resolveRelatedCsv(code: String, existingRelated: String = "", limit: Int = 10): String {
        return resolveRelatedCodes(code, existingRelated, limit).joinToString(",")
    }

    fun describeRelation(sourceCode: String, targetCode: String): StrongFamilyRelation {
        val src = EmetRepository.canonicalStrongCode(sourceCode)
        val dst = EmetRepository.canonicalStrongCode(targetCode)
        val isCross = src.firstOrNull() != dst.firstOrNull()
        val dictMatch = TheologicalAndTskCatalog.dictionaryEntries.firstOrNull { entry ->
            val codes = entry.strongCodes.map { EmetRepository.canonicalStrongCode(it) }
            src in codes && dst in codes
        }
        val tag = when {
            dictMatch != null && isCross -> "Equivalente AT ↔ NT"
            dictMatch != null -> "Mesmo campo teológico"
            isCross -> "Conexão AT ↔ NT"
            else -> "Família de raiz/sentido"
        }
        return StrongFamilyRelation(
            code = dst,
            isCrossTestament = isCross,
            relationTag = tag
        )
    }
}
