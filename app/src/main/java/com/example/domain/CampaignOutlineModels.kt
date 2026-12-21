package com.example.domain

import com.example.data.model.OutlineTopic
import com.example.data.model.SermonOutline
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class CampaignRecurrence(val label: String, val stepDays: Int) {
    DAILY("Diário (1 em 1 dia)", 1),
    WEEKLY("Semanal (7 em 7 dias)", 7),
    MANUAL("Datas manuais", 0)
}

enum class CampaignPreset(
    val title: String,
    val shortLabel: String,
    val description: String,
    val defaultDays: Int,
    val recurrence: CampaignRecurrence,
    val suggestedCampaignTitle: String,
    val suggestedBaseReference: String,
    val suggestedIntro: String,
    val suggestedConclusion: String,
    val labelFormatter: (Int) -> String,
    val sampleThemes: List<String>
) {
    SEVEN_FRIDAYS(
        title = "7 Sextas-feiras de Campanha",
        shortLabel = "7 Sextas",
        description = "Campanha semanal clássica em 7 sextas-feiras com tema e ministrante por culto.",
        defaultDays = 7,
        recurrence = CampaignRecurrence.WEEKLY,
        suggestedCampaignTitle = "Campanha: 7 Sextas-feiras de Vitória",
        suggestedBaseReference = "Josué 6:1-20",
        suggestedIntro = "Propósito semanal de 7 sextas-feiras em oração, Palavra e consagração da igreja.",
        suggestedConclusion = "Culto de encerramento e testemunhos: celebrando a fidelidade do Senhor em toda a campanha.",
        labelFormatter = { idx -> "${idx}ª Sexta-feira" },
        sampleThemes = listOf(
            "Consagração e Alinhamento Espiritual",
            "Perseverança na Oração",
            "Restauração da Família e do Lar",
            "Fé que Vence o Medo",
            "Renovação no Espírito Santo",
            "Fidelidade nos Processos de Deus",
            "Queda das Muralhas e Colheita"
        )
    ),
    TWELVE_DAYS_PLANTING(
        title = "12 Dias de Plantio / Clamor",
        shortLabel = "12 Dias",
        description = "Jornada diária de 12 dias (cada dia representando 1 mês do ano) com escala de pregadores.",
        defaultDays = 12,
        recurrence = CampaignRecurrence.DAILY,
        suggestedCampaignTitle = "Campanha: 12 Dias de Plantio e Clamor",
        suggestedBaseReference = "Salmos 126:5-6",
        suggestedIntro = "Doze dias consecutivos consagrando cada mês do ano diante de Deus com a Palavra e intercessão.",
        suggestedConclusion = "Envio e bênção sacerdotal sobre os doze meses consagrados ao Senhor.",
        labelFormatter = { idx -> "Dia ${String.format(Locale.ROOT, "%02d", idx)}" },
        sampleThemes = listOf(
            "Primícias e Novos Começos (Mês 1)",
            "Coração Ensinável e Direção (Mês 2)",
            "Cura e Restauração Interior (Mês 3)",
            "Sabedoria nas Decisões (Mês 4)",
            "Proteção e Cobertura na Família (Mês 5)",
            "Firmeza nas Provações (Mês 6)",
            "Avivamento e Fome pela Palavra (Mês 7)",
            "Portas Abertas e Provisão (Mês 8)",
            "Frutos do Espírito no Caráter (Mês 9)",
            "Alegria e Força no Serviço (Mês 10)",
            "Gratidão e Generosidade (Mês 11)",
            "Colheita Abundante e Coroação (Mês 12)"
        )
    ),
    THREE_DAY_CONGRESS(
        title = "3 Dias de Congresso / Conferência",
        shortLabel = "3 Dias",
        description = "Estrutura compacta de 3 cultos (Abertura, Plenária e Encerramento) com preletores convidados.",
        defaultDays = 3,
        recurrence = CampaignRecurrence.DAILY,
        suggestedCampaignTitle = "Congresso: 3 Dias de Avivamento",
        suggestedBaseReference = "Atos 2:1-17",
        suggestedIntro = "Três dias de edificação bíblica, adoração e renovação espiritual para toda a igreja.",
        suggestedConclusion = "Apelo missionário e envio da igreja fortalecida pela Palavra.",
        labelFormatter = { idx -> "${idx}º Dia" },
        sampleThemes = listOf(
            "Abertura · O Chamado para Este Tempo",
            "Edificação · Raízes Profundas na Palavra",
            "Encerramento · Enviados no Poder do Espírito"
        )
    ),
    SEVEN_DAYS_PRAYER(
        title = "7 Dias de Oração / Cerco",
        shortLabel = "7 Dias",
        description = "Semana completa de clamores e ministrações diárias com revezamento de pregadores.",
        defaultDays = 7,
        recurrence = CampaignRecurrence.DAILY,
        suggestedCampaignTitle = "7 Dias de Oração e Clamor",
        suggestedBaseReference = "2 Crônicas 7:14",
        suggestedIntro = "Uma semana separada para buscar a face do Senhor em unidade e dependência.",
        suggestedConclusion = "Consagração final e compromisso permanente de vida devocional.",
        labelFormatter = { idx -> "Dia ${String.format(Locale.ROOT, "%02d", idx)}" },
        sampleThemes = listOf(
            "Humilhação e Arrependimento",
            "Santidade e Pureza de Coração",
            "Unidade do Corpo de Cristo",
            "Clamor pelas Famílias",
            "Missões e Salvação de Almas",
            "Sustento e Cura Divina",
            "Ações de Graças e Vitória"
        )
    ),
    TWENTY_ONE_DAYS_DANIEL(
        title = "21 Dias de Jejum (Daniel)",
        shortLabel = "21 Dias",
        description = "Campanha estendida de 21 dias com escala de ministrantes e temas progressivos.",
        defaultDays = 21,
        recurrence = CampaignRecurrence.DAILY,
        suggestedCampaignTitle = "21 Dias de Jejum e Busca",
        suggestedBaseReference = "Daniel 10:2-14",
        suggestedIntro = "Vinte e um dias de disciplina espiritual, leitura bíblica e oração em comunidade.",
        suggestedConclusion = "Celebração de encerramento dos 21 dias e continuidade no discipulado.",
        labelFormatter = { idx -> "Dia ${String.format(Locale.ROOT, "%02d", idx)}" },
        sampleThemes = listOf(
            "Decidindo Não Se Contaminar",
            "Ouvindo a Voz de Deus no Secreto",
            "Renúncia e Dependência"
        )
    ),
    CUSTOM(
        title = "Campanha Personalizada",
        shortLabel = "Personalizado",
        description = "Escolha de 2 a 40 dias, nome do período (ex: Quarta, Noite, Semana) e escala livre.",
        defaultDays = 5,
        recurrence = CampaignRecurrence.WEEKLY,
        suggestedCampaignTitle = "Campanha Especial",
        suggestedBaseReference = "",
        suggestedIntro = "Objetivo espiritual da campanha e orientação geral para os ministrantes.",
        suggestedConclusion = "Conclusão geral, apelo e bênção final da campanha.",
        labelFormatter = { idx -> "Dia ${String.format(Locale.ROOT, "%02d", idx)}" },
        sampleThemes = emptyList()
    )
}

data class CampaignDaySlot(
    val dayNumber: Int,
    val dayLabel: String,
    val scheduledDateLabel: String = "",
    val ministerName: String = "",
    val themeTitle: String = ""
)

data class CampaignRosterSummary(
    val totalDays: Int,
    val assignedMinistersCount: Int,
    val uniqueMinisters: List<String>
)

object CampaignOutlineHelper {

    const val CATEGORY_CAMPAIGN = "Campanha"
    const val MIN_CAMPAIGN_DAYS = 2
    const val MAX_CAMPAIGN_DAYS = 40

    private val PT_BR_LOCALE = Locale.forLanguageTag("pt-BR")

    private val SHORT_WEEKDAYS_PT = mapOf(
        Calendar.SUNDAY to "Dom",
        Calendar.MONDAY to "Seg",
        Calendar.TUESDAY to "Ter",
        Calendar.WEDNESDAY to "Qua",
        Calendar.THURSDAY to "Qui",
        Calendar.FRIDAY to "Sex",
        Calendar.SATURDAY to "Sáb"
    )

    fun isCampaignOutline(outline: SermonOutline, topics: List<OutlineTopic>): Boolean {
        if (outline.category.equals(CATEGORY_CAMPAIGN, ignoreCase = true)) return true
        return topics.any {
            it.dayLabel.isNotBlank() || it.ministerName.isNotBlank() || it.scheduledDateLabel.isNotBlank()
        }
    }

    fun buildRosterSummary(topics: List<OutlineTopic>): CampaignRosterSummary {
        val assigned = topics.count { it.ministerName.isNotBlank() }
        val unique = topics
            .map { it.ministerName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(PT_BR_LOCALE) }
        return CampaignRosterSummary(
            totalDays = topics.size,
            assignedMinistersCount = assigned,
            uniqueMinisters = unique
        )
    }

    fun formatDayLabel(preset: CampaignPreset, customPrefix: String, dayNumber: Int): String {
        val cleanPrefix = customPrefix.trim()
        if (preset == CampaignPreset.CUSTOM && cleanPrefix.isNotBlank()) {
            return if (cleanPrefix.endsWith("ª") || cleanPrefix.endsWith("º")) {
                "$dayNumber$cleanPrefix"
            } else {
                "$cleanPrefix ${String.format(Locale.ROOT, "%02d", dayNumber)}"
            }
        }
        return preset.labelFormatter(dayNumber)
    }

    fun generateDaySlots(
        preset: CampaignPreset,
        dayCount: Int,
        customPrefix: String = "Dia",
        recurrence: CampaignRecurrence = preset.recurrence,
        startDateText: String = "",
        timeLabel: String = "",
        useSampleThemes: Boolean = true,
        preserveExisting: List<CampaignDaySlot> = emptyList()
    ): List<CampaignDaySlot> {
        val clampedCount = dayCount.coerceIn(MIN_CAMPAIGN_DAYS, MAX_CAMPAIGN_DAYS)
        val parsedStart = parseDatePtBr(startDateText)
        val cleanTime = timeLabel.trim()

        return (1..clampedCount).map { dayNum ->
            val existing = preserveExisting.getOrNull(dayNum - 1)
            val computedDate = if (parsedStart != null && recurrence.stepDays > 0) {
                val cal = (parsedStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, (dayNum - 1) * recurrence.stepDays)
                }
                formatSlotDate(cal, cleanTime)
            } else {
                existing?.scheduledDateLabel.orEmpty()
            }

            val defaultTheme = if (useSampleThemes) {
                preset.sampleThemes.getOrNull(dayNum - 1).orEmpty()
            } else {
                ""
            }

            CampaignDaySlot(
                dayNumber = dayNum,
                dayLabel = formatDayLabel(preset, customPrefix, dayNum),
                scheduledDateLabel = computedDate,
                ministerName = existing?.ministerName.orEmpty(),
                themeTitle = existing?.themeTitle?.ifBlank { defaultTheme } ?: defaultTheme
            )
        }
    }

    fun suggestNextDayLabel(existingLabels: List<String>, nextIndexOneBased: Int): String {
        val last = existingLabels.lastOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (last.isBlank()) {
            return "Dia ${String.format(Locale.ROOT, "%02d", nextIndexOneBased)}"
        }
        val ordinalMatch = Regex("""^(\d+)([ªº]\s*.+)$""").find(last)
        if (ordinalMatch != null) {
            val nextNum = (ordinalMatch.groupValues[1].toIntOrNull() ?: (nextIndexOneBased - 1)) + 1
            return "$nextNum${ordinalMatch.groupValues[2]}"
        }
        val prefixMatch = Regex("""^(.+?)\s*(\d+)$""").find(last)
        if (prefixMatch != null) {
            val prefix = prefixMatch.groupValues[1].trim()
            val prevDigits = prefixMatch.groupValues[2]
            val nextNum = (prevDigits.toIntOrNull() ?: (nextIndexOneBased - 1)) + 1
            val formattedNum = if (prevDigits.length >= 2) {
                String.format(Locale.ROOT, "%02d", nextNum)
            } else {
                nextNum.toString()
            }
            return "$prefix $formattedNum"
        }
        return "Dia ${String.format(Locale.ROOT, "%02d", nextIndexOneBased)}"
    }

    fun formatTopicHeaderBadge(
        dayLabel: String,
        scheduledDateLabel: String,
        ministerName: String
    ): String {
        return listOfNotNull(
            dayLabel.trim().takeIf { it.isNotBlank() },
            scheduledDateLabel.trim().takeIf { it.isNotBlank() },
            ministerName.trim().takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
        ).joinToString(" · ")
    }

    internal fun parseDatePtBr(raw: String): Calendar? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val match = Regex("""^(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?$""").find(clean) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val rawYear = match.groupValues[3].toIntOrNull()
        val year = when {
            rawYear == null -> Calendar.getInstance().get(Calendar.YEAR)
            rawYear < 100 -> 2000 + rawYear
            else -> rawYear
        }
        if (month !in 1..12 || day !in 1..31) return null
        return Calendar.getInstance(PT_BR_LOCALE).apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // Validate calendar date
            runCatching { timeInMillis }.getOrNull() ?: return null
        }
    }

    private fun formatSlotDate(cal: Calendar, timeLabel: String): String {
        val weekday = SHORT_WEEKDAYS_PT[cal.get(Calendar.DAY_OF_WEEK)].orEmpty()
        val dateStr = SimpleDateFormat("dd/MM", PT_BR_LOCALE).format(cal.time)
        return buildString {
            if (weekday.isNotBlank()) append(weekday).append(' ')
            append(dateStr)
            if (timeLabel.isNotBlank()) append(" · ").append(timeLabel)
        }
    }
}
