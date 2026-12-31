package com.example.domain

import com.example.data.repository.BibleSearchNormalizer

enum class PersonQuestionAspect {
    WHO,
    ACTIONS,
    END,
    LESSON
}

data class CharacterActionMilestone(
    val label: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val summaryPt: String
)

data class BiblicalCharacterProfile(
    val id: String,
    val namePt: String,
    val isFemale: Boolean = false,
    val aliases: List<String>,
    val roleLabel: String,
    val whoWasPt: String,
    val whatDidPt: String,
    val howEndedPt: String,
    val spiritualLessonPt: String,
    val keyActions: List<CharacterActionMilestone>,
    val relatedNames: List<String> = emptyList(),
    val strongCodes: List<String> = emptyList()
)

/**
 * Perfis biográficos estruturados 100% offline dos principais personagens bíblicos,
 * estritamente ancorados em referências canônicas verificáveis no texto bíblico do Emet.
 */
object BiblicalCharacterCatalog {

    val profiles: List<BiblicalCharacterProfile> = listOf(
        BiblicalCharacterProfile(
            id = "jezabel",
            namePt = "Jezabel",
            isFemale = true,
            aliases = listOf("jezabel", "gezabel", "jesabel", "jezebel"),
            roleLabel = "Rainha de Israel, esposa de Acabe",
            whoWasPt = "Jezabel era princesa fenícia, filha de Etbaal, rei dos sidônios, que se tornou rainha do Reino do Norte (Israel) ao se casar com o rei Acabe. Na Bíblia, ela é o principal símbolo de idolatria persistente, perseguição aos profetas do Senhor e abuso de poder.",
            whatDidPt = "Ela introduziu oficialmente o culto a Baal e Aserá em Israel, sustentou centenas de falsos profetas à sua mesa e ordenou a perseguição e morte dos profetas do Senhor. Após o episódio do monte Carmelo, jurou matar Elias. Também forjou cartas com o selo real de Acabe para acusar falsamente Nabote, apedrejá-lo e tomar sua vinha.",
            howEndedPt = "Seu fim cumpriu a profecia dada por meio de Elias: quando Jeú assumiu o trono e entrou em Jezreel, servos do palácio lançaram Jezabel de uma janela alta. Ela foi pisoteada pelos cavalos e teve o corpo devorado pelos cães, sobrando apenas crânio, pés e palmas das mãos.",
            spiritualLessonPt = "A história de Jezabel mostra que poder político e idolatria podem silenciar temporariamente a verdade, mas não escapam do juízo de Deus. Em Apocalipse 2:20, Jesus usa seu nome para alertar a igreja de Tiatira contra tolerar ensinos sedutores que conduzem à idolatria e à imoralidade.",
            keyActions = listOf(
                CharacterActionMilestone("1 Reis 16:31", 11, 16, 31, "Casa-se com Acabe e leva o culto a Baal para Israel."),
                CharacterActionMilestone("1 Reis 18:4", 11, 18, 4, "Persegue e extermina os profetas do Senhor enquanto Obadias esconde cem deles."),
                CharacterActionMilestone("1 Reis 19:2", 11, 19, 2, "Ameaça Elias de morte após a vitória de Deus sobre os profetas de Baal."),
                CharacterActionMilestone("1 Reis 21:7", 11, 21, 7, "Conspira contra Nabote com falsas testemunhas para tomar sua vinha."),
                CharacterActionMilestone("2 Reis 9:33", 12, 9, 33, "É lançada da janela na chegada de Jeú, cumprindo a sentença profética."),
                CharacterActionMilestone("Apocalipse 2:20", 66, 2, 20, "Citada por Cristo como alerta contra a falsa profecia e a idolatria em Tiatira.")
            ),
            relatedNames = listOf("Acabe", "Elias", "Nabote", "Jeú"),
            strongCodes = listOf("H0348", "G2403")
        ),
        BiblicalCharacterProfile(
            id = "acabe",
            namePt = "Acabe",
            aliases = listOf("acabe", "acab", "ahab"),
            roleLabel = "Rei de Israel (Reino do Norte)",
            whoWasPt = "Acabe foi filho de Onri e sétimo rei de Israel, governando em Samaria por 22 anos. Casou-se com Jezabel e ficou conhecido por fazer mais mal aos olhos do Senhor do que todos os reis que o antecederam.",
            whatDidPt = "Construiu templo e altar para Baal em Samaria, tolerou a perseguição de Jezabel aos profetas e testemunhou o desafio de Elias no monte Carmelo. Cobrou a vinha de Nabote e, quando sua esposa tramou a morte do proprietário, apropriou-se dela. Ainda assim, humilhou-se brevemente diante da repreensão de Elias, o que adiou parte do juízo sobre sua casa.",
            howEndedPt = "Mesmo disfarçado em batalha contra a Síria em Ramote-Gileade, foi atingido por uma flecha disparada aparentemente ao acaso e morreu ao entardecer em seu carro de guerra, cumprindo a palavra do profeta Micaías.",
            spiritualLessonPt = "Acabe revela o perigo da omissão espiritual: ceder repetidamente à pressão do mal destrói a integridade e arrasta toda uma nação. Ao mesmo tempo, o adiamento do juízo mostra que Deus percebe até a menor humilhação sincera.",
            keyActions = listOf(
                CharacterActionMilestone("1 Reis 16:30", 11, 16, 30, "Assume o trono e supera os reis anteriores em idolatria."),
                CharacterActionMilestone("1 Reis 18:17", 11, 18, 17, "Enfrenta Elias e assiste ao fogo do céu no monte Carmelo."),
                CharacterActionMilestone("1 Reis 21:16", 11, 21, 16, "Toma posse da vinha de Nabote após a conspiração de Jezabel."),
                CharacterActionMilestone("1 Reis 22:34", 11, 22, 34, "É ferido mortalmente por uma flecha em Ramote-Gileade.")
            ),
            relatedNames = listOf("Jezabel", "Elias", "Nabote", "Micaías")
        ),
        BiblicalCharacterProfile(
            id = "elias",
            namePt = "Elias",
            aliases = listOf("elias", "elyas", "elijah"),
            roleLabel = "Profeta de Israel (tisbita)",
            whoWasPt = "Elias foi um dos maiores profetas do Antigo Testamento, enviado ao Reino do Norte durante o reinado idolátrico de Acabe e Jezabel para chamar Israel de volta à adoração exclusiva ao Senhor.",
            whatDidPt = "Anunciou uma longa seca em Israel, multiplicou a farinha e o azeite da viúva de Sarepta e ressuscitou o filho dela. No monte Carmelo, desafiou os 450 profetas de Baal e Deus respondeu com fogo do céu. Mesmo após grande vitória, fugiu assustado pelas ameaças de Jezabel e foi restaurado por Deus no monte Horebe com uma voz mansa e delicada. Depois ungiu Eliseu como sucessor.",
            howEndedPt = "Elias não morreu da forma comum: enquanto caminhava com Eliseu junto ao Jordão, um carro e cavalos de fogo os separaram e Elias foi levado ao céu em um redemoinho. Mais tarde aparece ao lado de Moisés na transfiguração de Jesus.",
            spiritualLessonPt = "Tiago lembra que Elias era um homem sujeito às mesmas fraquezas que nós, mas orou com fervor e viu Deus responder. Ele mostra que fidelidade corajosa e fragilidade humana podem coexistir — e que Deus sustenta seus servos quando estão esgotados.",
            keyActions = listOf(
                CharacterActionMilestone("1 Reis 17:1", 11, 17, 1, "Anuncia a seca em Israel e depende da provisão diária de Deus."),
                CharacterActionMilestone("1 Reis 18:38", 11, 18, 38, "Clama no monte Carmelo e o fogo do Senhor consome o sacrifício."),
                CharacterActionMilestone("1 Reis 19:12", 11, 19, 12, "Ouve a voz mansa e delicada de Deus em Horebe após fugir de Jezabel."),
                CharacterActionMilestone("2 Reis 2:11", 12, 2, 11, "É transladado ao céu em um redemoinho diante de Eliseu."),
                CharacterActionMilestone("Tiago 5:17", 59, 5, 17, "Exemplo de oração fervorosa e perseverante.")
            ),
            relatedNames = listOf("Eliseu", "Acabe", "Jezabel")
        ),
        BiblicalCharacterProfile(
            id = "eliseu",
            namePt = "Eliseu",
            aliases = listOf("eliseu", "elizeu", "elisha"),
            roleLabel = "Profeta de Israel, sucessor de Elias",
            whoWasPt = "Eliseu, filho de Safate, foi chamado por Elias enquanto arava a terra com doze juntas de bois. Tocou fielmente o ministério profético em Israel após a partida de Elias, pedindo porção dobrada do seu espírito.",
            whatDidPt = "Realizou numerosos milagres de provisão e restauração: purificou águas amargas, multiplicou o azeite da viúva, profetizou o nascimento e ressuscitou o filho da sunamita, curou Naamã da lepra no rio Jordão e deu alimento aos famintos em Samaria.",
            howEndedPt = "Morreu de enfermidade durante o reinado de Jeoás, deixando um legado de cuidado pastoral e firmeza profética. Até após sua morte, um homem morto recobrou a vida ao tocar seus ossos no sepulcro.",
            spiritualLessonPt = "Eliseu demonstra que o poder de Deus não se manifesta apenas em grandes confrontos, mas também em gestos diários de misericórdia, cura e fidelidade a pessoas comuns e marginalizadas.",
            keyActions = listOf(
                CharacterActionMilestone("1 Reis 19:19", 11, 19, 19, "Recebe a capa de Elias e deixa tudo para segui-lo."),
                CharacterActionMilestone("2 Reis 4:4", 12, 4, 4, "Multiplica o azeite da viúva para livrar seus filhos da escravidão."),
                CharacterActionMilestone("2 Reis 5:14", 12, 5, 14, "Orienta Naamã a mergulhar sete vezes no Jordão e ele é curado."),
                CharacterActionMilestone("2 Reis 13:14", 12, 13, 14, "Adoece na velhice e ainda profetiza vitória para Israel.")
            ),
            relatedNames = listOf("Elias", "Naamã")
        ),
        BiblicalCharacterProfile(
            id = "davi",
            namePt = "Davi",
            aliases = listOf("davi", "david"),
            roleLabel = "Pastor, salmista e rei de Israel",
            whoWasPt = "Davi foi o filho mais novo de Jessé, de Belém, ungido ainda jovem por Samuel para suceder Saul. Tornou-se o maior rei de Israel, autor de grande parte dos Salmos e ancestral do Messias Jesus Cristo.",
            whatDidPt = "Derrotou Golias confiando no nome do Senhor, serviu lealmente sob Saul mesmo perseguido e unificou as doze tribos estabelecendo Jerusalém como capital. Também pecou gravemente no caso de Bate-Seba e Urias, mas, confrontado pelo profeta Natã, arrependeu-se profundamente e escreveu o Salmo 51.",
            howEndedPt = "Reinou quarenta anos e morreu em boa velhice, deixando preparada a sucessão de seu filho Salomão e o projeto do templo do Senhor.",
            spiritualLessonPt = "Davi é lembrado como homem segundo o coração de Deus não por perfeição impecável, mas pela fé sincera, adoração verdadeira e arrependimento quebrantado quando confrontado pelo pecado.",
            keyActions = listOf(
                CharacterActionMilestone("1 Samuel 16:13", 9, 16, 13, "É ungido por Samuel enquanto o Senhor olha para o coração."),
                CharacterActionMilestone("1 Samuel 17:45", 9, 17, 45, "Enfrenta Golias confiando no Senhor dos Exércitos."),
                CharacterActionMilestone("2 Samuel 12:13", 10, 12, 13, "Confessa seu pecado diante de Natã e recebe perdão."),
                CharacterActionMilestone("Salmos 23:1", 19, 23, 1, "Celebra o cuidado fiel do Senhor como seu Pastor."),
                CharacterActionMilestone("1 Reis 2:10", 11, 2, 10, "Morre após 40 anos de reinado e é sepultado em Jerusalém.")
            ),
            relatedNames = listOf("Saul", "Samuel", "Salomão", "Bate-Seba")
        ),
        BiblicalCharacterProfile(
            id = "moises",
            namePt = "Moisés",
            aliases = listOf("moises", "moizes", "moses"),
            roleLabel = "Libertador, legislador e profeta de Israel",
            whoWasPt = "Moisés foi o líder israelita preservado ainda bebê nas águas do Nilo e educado na corte egípcia. Deus o chamou na sarça ardente para libertar o povo da escravidão no Egito e entregar a Lei no monte Sinai.",
            whatDidPt = "Confrontou Faraó durante as dez pragas, conduziu a travessia do mar Vermelho, intercedeu repetidamente pelo povo no deserto e recebeu as tábuas da Aliança e o modelo do tabernáculo. Também escreveu os livros da Torá.",
            howEndedPt = "Por ter desobedecido em Meribá ao ferir a rocha em vez de falar a ela, contemplou a Terra Prometida do monte Nebo e morreu ali em paz, sendo sepultado pelo próprio Senhor.",
            spiritualLessonPt = "Moisés une mansidão e firmeza de liderança: ele preferiu o opróbrio de Cristo aos tesouros do Egito e mostra que o verdadeiro líder é sobretudo um intercessor pelo povo.",
            keyActions = listOf(
                CharacterActionMilestone("Êxodo 3:10", 2, 3, 10, "Recebe o chamado na sarça ardente para libertar Israel."),
                CharacterActionMilestone("Êxodo 14:21", 2, 14, 21, "Estende a mão e o mar Vermelho se abre para o povo passar."),
                CharacterActionMilestone("Êxodo 20:1", 2, 20, 1, "Recebe os Dez Mandamentos no monte Sinai."),
                CharacterActionMilestone("Deuteronômio 34:5", 5, 34, 5, "Contempla a Terra Prometida no monte Nebo e morre em paz.")
            ),
            relatedNames = listOf("Arão", "Josué")
        ),
        BiblicalCharacterProfile(
            id = "abraao",
            namePt = "Abraão",
            aliases = listOf("abraao", "abrao", "abrao", "abraham"),
            roleLabel = "Patriarca da fé e amigo de Deus",
            whoWasPt = "Originalmente chamado Abrão, foi escolhido por Deus em Ur dos caldeus para sair de sua terra e se tornar o pai de uma grande nação por meio da qual todas as famílias da terra seriam abençoadas.",
            whatDidPt = "Pela fé deixou sua parentela sem saber exatamente para onde ia, creu na promessa de um filho mesmo em idade avançada, intercedeu por Sodoma e gerou Isaque na velhice. Quando provado no monte Moriá, demonstrou obediência radical entregando sua confiança total ao Senhor, que proveu o carneiro.",
            howEndedPt = "Morreu em boa velhice aos 175 anos, saciado de dias, e foi sepultado por Isaque e Ismael na caverna de Macpela junto de Sara.",
            spiritualLessonPt = "No Novo Testamento, Abraão é o modelo da justificação pela fé: creu no Senhor e isso lhe foi imputado como justiça, mesmo antes das obras da Lei.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 12:1", 1, 12, 1, "Responde ao chamado de Deus para sair de sua terra."),
                CharacterActionMilestone("Gênesis 15:6", 1, 15, 6, "Crê na promessa de descendência e é declarado justo."),
                CharacterActionMilestone("Gênesis 22:8", 1, 22, 8, "Confia que Deus proverá o cordeiro no monte Moriá."),
                CharacterActionMilestone("Romanos 4:3", 45, 4, 3, "Citado por Paulo como pai de todos os que creem pela fé.")
            ),
            relatedNames = listOf("Sara", "Isaque", "Jacó")
        ),
        BiblicalCharacterProfile(
            id = "sara",
            namePt = "Sara",
            isFemale = true,
            aliases = listOf("sara", "sarai", "sarah"),
            roleLabel = "Matriarca de Israel, esposa de Abraão",
            whoWasPt = "Sara (antes Sarai) foi esposa de Abraão e mãe de Isaque. Apesar de enfrentar décadas de esterilidade, tornou-se a mãe da descendência da promessa.",
            whatDidPt = "Acompanhou Abraão em sua peregrinação por Canaã e no Egito. Em momento de impaciência, propôs o nascimento de Ismael por meio de Hagar, o que gerou tensões familiares. Ainda assim, Deus cumpriu Sua promessa e Sara concebeu Isaque aos noventa anos.",
            howEndedPt = "Morreu aos 127 anos em Quiriate-Arba (Hebrom) e foi sepultada por Abraão na caverna de Macpela.",
            spiritualLessonPt = "Hebreus 11:11 elogia Sara porque ela considerou fiel Aquele que fez a promessa. Sua história mostra que a fidelidade de Deus vence tanto a impossibilidade biológica quanto nossas tentativas apressadas.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 17:15", 1, 17, 15, "Recebe de Deus o novo nome Sara, mãe de nações."),
                CharacterActionMilestone("Gênesis 21:2", 1, 21, 2, "Dá à luz Isaque no tempo determinado por Deus."),
                CharacterActionMilestone("Hebreus 11:11", 58, 11, 11, "Destacada pela fé na fidelidade da promessa divina.")
            ),
            relatedNames = listOf("Abraão", "Isaque")
        ),
        BiblicalCharacterProfile(
            id = "jose",
            namePt = "José",
            aliases = listOf("jose", "joseph"),
            roleLabel = "Filho de Jacó e governador do Egito",
            whoWasPt = "José foi o filho predileto de Jacó e Raquel, vendido como escravo pelos próprios irmãos e elevado por Deus à posição de segundo homem mais poderoso do Egito.",
            whatDidPt = "Manteve integridade diante da tentação na casa de Potifar, foi injustamente preso, interpretou sonhos na prisão e diante de Faraó, e administrou a colheita que salvou o Egito e sua própria família da fome. Por fim, perdoou plenamente os irmãos que o traíram.",
            howEndedPt = "Morreu no Egito aos 110 anos, fazendo os filhos de Israel jurarem que levariam seus ossos quando Deus os conduzisse de volta à Terra Prometida.",
            spiritualLessonPt = "José resume a providência divina em Gênesis 50:20: o mal intencionado por pessoas Deus pode transformar em bem para preservar muitas vidas.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 37:28", 1, 37, 28, "É vendido pelos irmãos por vinte moedas de prata."),
                CharacterActionMilestone("Gênesis 39:9", 1, 39, 9, "Recusa o pecado diante da esposa de Potifar por temor a Deus."),
                CharacterActionMilestone("Gênesis 41:41", 1, 41, 41, "É nomeado governador de todo o Egito por Faraó."),
                CharacterActionMilestone("Gênesis 50:20", 1, 50, 20, "Perdoa os irmãos reconhecendo a soberana providência de Deus.")
            ),
            relatedNames = listOf("Jacó")
        ),
        BiblicalCharacterProfile(
            id = "jaco",
            namePt = "Jacó",
            aliases = listOf("jaco", "israel", "jacob"),
            roleLabel = "Patriarca, pai das doze tribos de Israel",
            whoWasPt = "Jacó foi filho de Isaque e Rebeca e irmão gêmeo de Esaú. Após lutar com Deus em Peniel, recebeu o nome Israel, tornando-se pai das doze tribos.",
            whatDidPt = "Comprou o direito de primogenitura de Esaú, obteve a bênção paterna por engano, fugiu para Harã, trabalhou longos anos por Raquel e Lia, e acabou reconciliando-se com Esaú depois de ser transformado pelo encontro em Peniel.",
            howEndedPt = "Desceu ao Egito para reencontrar José, abençoou profeticamente cada um de seus doze filhos e morreu aos 147 anos em paz.",
            spiritualLessonPt = "A trajetória de Jacó mostra como Deus trabalha com pessoas falhas e astutas, quebrando sua autossuficiência para transformá-las em instrumentos de Sua graça.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 28:12", 1, 28, 12, "Vê a escada que liga a terra ao céu em Betel."),
                CharacterActionMilestone("Gênesis 32:28", 1, 32, 28, "Luta em Peniel e recebe o nome Israel."),
                CharacterActionMilestone("Gênesis 49:1", 1, 49, 1, "Abençoa profeticamente seus filhos antes de morrer.")
            ),
            relatedNames = listOf("Abraão", "Isaque", "José")
        ),
        BiblicalCharacterProfile(
            id = "isaque",
            namePt = "Isaque",
            aliases = listOf("isaque", "isaac"),
            roleLabel = "Patriarca, filho da promessa",
            whoWasPt = "Isaque foi o filho nascido milagrosamente a Abraão e Sara na velhice, herdando a aliança prometida por Deus. Seu nome significa \"riso\".",
            whatDidPt = "Acompanhou Abraão ao monte Moriá em submissão, casou-se com Rebeca, permaneceu na terra durante a fome confiando na direção do Senhor e evitou conflitos reabrindo poços antigos em paz. Foi pai de Esaú e Jacó.",
            howEndedPt = "Morreu em Hebrom aos 180 anos e foi sepultado por seus filhos Esaú e Jacó junto aos patriarcas.",
            spiritualLessonPt = "Isaque ensina o valor da perseverança pacífica: em vez de disputar o que outros tomavam, seguiu adiante abrindo poços e confiando na fidelidade da aliança.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 21:3", 1, 21, 3, "Nasce como cumprimento da promessa a Abraão e Sara."),
                CharacterActionMilestone("Gênesis 26:22", 1, 26, 22, "Busca paz diante dos conflitos e cava o poço de Reobote."),
                CharacterActionMilestone("Gênesis 35:29", 1, 35, 29, "Morre aos 180 anos em Hebrom.")
            ),
            relatedNames = listOf("Abraão", "Sara", "Jacó")
        ),
        BiblicalCharacterProfile(
            id = "noe",
            namePt = "Noé",
            aliases = listOf("noe", "noah"),
            roleLabel = "Patriarca do dilúvio",
            whoWasPt = "Noé foi um homem justo e íntegro em sua geração, que encontrou graça aos olhos do Senhor em meio a um mundo corrompido pela violência.",
            whatDidPt = "Em obediência e reverência, construiu a arca exatamente conforme as instruções divinas durante décadas, preservando sua família e os animais durante o dilúvio. Ao sair da arca, edificou um altar e recebeu o sinal da aliança no arco-íris.",
            howEndedPt = "Viveu após o dilúvio e morreu aos 950 anos, deixando o legado da aliança de preservação com toda a criação.",
            spiritualLessonPt = "Noé ilustra obediência paciente quando ninguém mais acredita no aviso de Deus. Ele mostra que a salvação nasce primeiro da graça divina e se expressa em fé prática.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 6:8", 1, 6, 8, "Encontra graça diante do Senhor em meio à corrupção."),
                CharacterActionMilestone("Gênesis 6:22", 1, 6, 22, "Executa tudo exatamente como Deus lhe ordenou."),
                CharacterActionMilestone("Gênesis 9:13", 1, 9, 13, "Recebe o arco-íris como sinal perpétuo da aliança.")
            ),
            relatedNames = listOf("Adão", "Abraão")
        ),
        BiblicalCharacterProfile(
            id = "adao",
            namePt = "Adão",
            aliases = listOf("adao", "adam"),
            roleLabel = "Primeiro ser humano criado por Deus",
            whoWasPt = "Adão foi o primeiro homem, formado por Deus do pó da terra e feito à Sua imagem e semelhança para cuidar do jardim do Éden em comunhão com o Criador.",
            whatDidPt = "Deu nome aos animais, recebeu Eva como companheira e foi encarregado de cultivar e guardar o jardim. Contudo, desobedeceu ao comer do fruto proibido, introduzindo o pecado, a vergonha e a morte no mundo.",
            howEndedPt = "Viveu 930 anos fora do Éden, trabalhando a terra com suor, e voltou ao pó conforme a sentença anunciada por Deus.",
            spiritualLessonPt = "Em Romanos 5 e 1 Coríntios 15, Adão contrasta com Cristo: pela desobediência do primeiro veio o pecado; pela obediência perfeita do último Adão (Jesus) vem a justificação e a vida.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 2:7", 1, 2, 7, "É formado do pó da terra e recebe o fôlego de vida."),
                CharacterActionMilestone("Gênesis 3:6", 1, 3, 6, "Desobedece ao comer do fruto proibido com Eva."),
                CharacterActionMilestone("Romanos 5:19", 45, 5, 19, "Contrastado com a obediência de Cristo que traz vida.")
            ),
            relatedNames = listOf("Eva", "Jesus")
        ),
        BiblicalCharacterProfile(
            id = "eva",
            namePt = "Eva",
            isFemale = true,
            aliases = listOf("eva", "eve"),
            roleLabel = "Primeira mulher, mãe de todos os viventes",
            whoWasPt = "Eva foi a primeira mulher, formada por Deus a partir de Adão como auxiliadora idônea e parceira na missão de cuidar da criação.",
            whatDidPt = "Enganada pela serpente ao duvidar da bondade da palavra de Deus, comeu do fruto proibido e deu também a Adão. Após a queda, deu à luz Caim, Abel e Sete.",
            howEndedPt = "A Bíblia não registra a idade nem a cena de sua morte, destacando seu papel como mãe de todos os viventes e destinatária da promessa de redenção em Gênesis 3:15.",
            spiritualLessonPt = "Mesmo diante do fracasso no Éden, Deus pronuncia em favor de Eva a primeira promessa do Evangelho: a descendência da mulher esmagaria a cabeça da serpente.",
            keyActions = listOf(
                CharacterActionMilestone("Gênesis 2:22", 1, 2, 22, "É formada por Deus e apresentada a Adão."),
                CharacterActionMilestone("Gênesis 3:6", 1, 3, 6, "É seduzida pela serpente e come do fruto proibido."),
                CharacterActionMilestone("Gênesis 3:15", 1, 3, 15, "Recebe a promessa da semente que venceria o mal.")
            ),
            relatedNames = listOf("Adão")
        ),
        BiblicalCharacterProfile(
            id = "rute",
            namePt = "Rute",
            isFemale = true,
            aliases = listOf("rute", "ruth"),
            roleLabel = "Moabita, bisavó do rei Davi",
            whoWasPt = "Rute foi uma jovem viúva moabita que se tornou nora de Noemi e decidiu segui-la até Belém, abraçando o Deus de Israel com lealdade inabalável.",
            whatDidPt = "Declarou a Noemi que o Deus dela seria o seu Deus, trabalhou humildemente respigando espigas no campo de Boaz e pediu proteção sob o direito do resgatador. Casou-se com Boaz e tornou-se ancestral direta de Davi e de Jesus Cristo.",
            howEndedPt = "O texto bíblico encerra seu relato com bênção e restauração: o nascimento de Obede e sua inclusão na linhagem messiânica registrada em Mateus 1:5.",
            spiritualLessonPt = "Rute mostra que a graça de Deus não se restringe a fronteiras étnicas: lealdade, humildade e confiança no Senhor transformam dor em redenção.",
            keyActions = listOf(
                CharacterActionMilestone("Rute 1:16", 8, 1, 16, "Jura lealdade a Noemi e declara fé no Deus de Israel."),
                CharacterActionMilestone("Rute 2:3", 8, 2, 3, "Trabalha respigando espigas nos campos de Boaz."),
                CharacterActionMilestone("Rute 4:13", 8, 4, 13, "Casa-se com Boaz e entra na genealogia de Davi e Cristo.")
            ),
            relatedNames = listOf("Boaz", "Davi")
        ),
        BiblicalCharacterProfile(
            id = "samuel",
            namePt = "Samuel",
            aliases = listOf("samuel"),
            roleLabel = "Último juiz e grande profeta de Israel",
            whoWasPt = "Samuel foi filho de Ana, consagrado a Deus desde menino no tabernáculo em Siló. Serviu como ponte entre o período dos juízes e o início da monarquia em Israel.",
            whatDidPt = "Ouviu o chamado de Deus ainda criança, liderou o arrependimento nacional em Mispa, ungiu Saul como primeiro rei e mais tarde, por ordem do Senhor, ungiu Davi em Belém.",
            howEndedPt = "Morreu respeitado por toda a nação, que se reuniu para pranteá-lo em Ramá, com a consciência limpa de nunca ter extorquido ou oprimido o povo.",
            spiritualLessonPt = "Samuel ensina a ouvir a voz de Deus com coração disponível (\"Fala, porque o teu servo ouve\") e lembra que obedecer é melhor do que sacrificar.",
            keyActions = listOf(
                CharacterActionMilestone("1 Samuel 3:10", 9, 3, 10, "Responde ao chamado do Senhor ainda menino no templo."),
                CharacterActionMilestone("1 Samuel 15:22", 9, 15, 22, "Declara que obedecer é melhor do que oferecer sacrifícios."),
                CharacterActionMilestone("1 Samuel 16:13", 9, 16, 13, "Unge o jovem Davi em Belém como próximo rei.")
            ),
            relatedNames = listOf("Saul", "Davi")
        ),
        BiblicalCharacterProfile(
            id = "saul",
            namePt = "Saul",
            aliases = listOf("saul"),
            roleLabel = "Primeiro rei de Israel",
            whoWasPt = "Saul, filho de Quis da tribo de Benjamim, foi o primeiro rei ungido de Israel. Começou humilde e vitorioso, mas perdeu o favor real por desobediência e ciúme.",
            whatDidPt = "Venceu inimigos como os amonitas e filisteus no início, mas assumiu funções sacerdotais sem permissão, desobedeceu à ordem divina quanto a Amaleque e passou anos perseguindo Davi movido por inveja.",
            howEndedPt = "Após buscar orientação proibida em En-Dor, foi cercado pelos filisteus no monte Gilboa e tirou a própria vida ao cair sobre sua espada.",
            spiritualLessonPt = "Saul alerta que começar bem não garante terminar bem: aparência e cargo não substituem obediência sincera à palavra de Deus.",
            keyActions = listOf(
                CharacterActionMilestone("1 Samuel 10:1", 9, 10, 1, "É ungido por Samuel como primeiro rei de Israel."),
                CharacterActionMilestone("1 Samuel 15:23", 9, 15, 23, "É rejeitado como rei após desobedecer à palavra do Senhor."),
                CharacterActionMilestone("1 Samuel 31:4", 9, 31, 4, "Morre no monte Gilboa derrotado pelos filisteus.")
            ),
            relatedNames = listOf("Samuel", "Davi")
        ),
        BiblicalCharacterProfile(
            id = "salomao",
            namePt = "Salomão",
            aliases = listOf("salomao", "solomon"),
            roleLabel = "Rei de Israel, filho de Davi",
            whoWasPt = "Salomão sucedeu Davi como terceiro rei de Israel unido. Ficou famoso pela sabedoria extraordinária que pediu a Deus, pela construção do primeiro templo em Jerusalém e pelos escritos de Provérbios, Eclesiastes e Cantares.",
            whatDidPt = "Pediu a Deus um coração sábio para julgar o povo, edificou o glorioso templo do Senhor e conduziu Israel ao auge econômico e cultural. Na velhice, porém, seus casamentos políticos desviaram seu coração para deuses estranhos.",
            howEndedPt = "Reinou quarenta anos em Jerusalém e morreu deixando o reino à beira da divisão entre Judá e Israel.",
            spiritualLessonPt = "Salomão prova que sabedoria intelectual não substitui vigilância constante do coração; no final de Eclesiastes ele resume tudo: teme a Deus e guarda os Seus mandamentos.",
            keyActions = listOf(
                CharacterActionMilestone("1 Reis 3:9", 11, 3, 9, "Pede a Deus sabedoria para discernir entre o bem e o mal."),
                CharacterActionMilestone("1 Reis 8:10", 11, 8, 10, "Dedica o templo e a glória do Senhor enche o lugar."),
                CharacterActionMilestone("1 Reis 11:4", 11, 11, 4, "Seu coração se desvia na velhice por causa da idolatria.")
            ),
            relatedNames = listOf("Davi", "Bate-Seba")
        ),
        BiblicalCharacterProfile(
            id = "josue",
            namePt = "Josué",
            aliases = listOf("josue", "joshua"),
            roleLabel = "Líder militar e sucessor de Moisés",
            whoWasPt = "Josué, filho de Num, serviu fielmente como auxiliar de Moisés e foi escolhido por Deus para conduzir Israel na travessia do Jordão e na conquista da Terra Prometida.",
            whatDidPt = "Foi um dos dois espias fiéis (junto de Calebe), atravessou o Jordão em seco, testemunhou a queda das muralhas de Jericó e distribuiu a herança entre as tribos. No fim da vida desafiou o povo: \"Eu e a minha casa serviremos ao Senhor.\"",
            howEndedPt = "Morreu em paz aos 110 anos em Timnate-Sera, após ver cumpridas todas as promessas de Deus a Israel.",
            spiritualLessonPt = "Coragem bíblica não é ausência de medo, mas obediência firme à promessa de que Deus está conosco por onde andarmos.",
            keyActions = listOf(
                CharacterActionMilestone("Josué 1:9", 6, 1, 9, "É exortado a ser forte e corajoso pela presença de Deus."),
                CharacterActionMilestone("Josué 6:20", 6, 6, 20, "As muralhas de Jericó caem diante da obediência de Israel."),
                CharacterActionMilestone("Josué 24:15", 6, 24, 15, "Reafirma a escolha de servir fielmente ao Senhor.")
            ),
            relatedNames = listOf("Moisés")
        ),
        BiblicalCharacterProfile(
            id = "gideao",
            namePt = "Gideão",
            aliases = listOf("gideao", "gideon"),
            roleLabel = "Juiz de Israel",
            whoWasPt = "Gideão foi um juiz de Israel chamado pelo Anjo do Senhor enquanto malhava trigo escondido no lagar, temendo os midianitas.",
            whatDidPt = "Derrubou o altar de Baal na casa do pai, pediu confirmação paciente a Deus e liderou apenas trezentos homens com trombetas e cântaros para derrotar um imenso exército midianita.",
            howEndedPt = "Recusou tornar-se rei sobre Israel, mas fabricou um éfode de ouro que acabou se tornando tropeço idolátrico; morreu em boa velhice.",
            spiritualLessonPt = "Deus reduz a força humana de 32 mil para 300 para deixar claro que a vitória pertence à Sua graça, não à força dos homens.",
            keyActions = listOf(
                CharacterActionMilestone("Juízes 6:12", 7, 6, 12, "É chamado de homem valoroso mesmo escondido com medo."),
                CharacterActionMilestone("Juízes 7:7", 7, 7, 7, "Vence os midianitas com apenas trezentos homens."),
                CharacterActionMilestone("Juízes 8:23", 7, 8, 23, "Recusa a coroa declarando que só o Senhor deve reinar.")
            ),
            relatedNames = listOf("Sansão", "Samuel")
        ),
        BiblicalCharacterProfile(
            id = "sansao",
            namePt = "Sansão",
            aliases = listOf("sansao", "samson"),
            roleLabel = "Juiz de Israel de força extraordinária",
            whoWasPt = "Sansão foi nazireu desde o ventre e juiz de Israel durante vinte anos, dotado de força sobrenatural pelo Espírito do Senhor para começar a livrar Israel dos filisteus.",
            whatDidPt = "Realizou feitos impressionantes contra os filisteus, mas cedeu repetidamente aos próprios impulsos e à traição de Dalila, revelando o segredo de seu voto de nazireu.",
            howEndedPt = "Capturado e cego pelos filisteus, orou em arrependimento no templo de Dagom e derrubou as colunas principais, morrendo com os inimigos de Israel.",
            spiritualLessonPt = "Dons espirituais não substituem caráter e domínio próprio — mas a misericórdia de Deus ainda responde a um clamor sincero de restauração.",
            keyActions = listOf(
                CharacterActionMilestone("Juízes 13:5", 7, 13, 5, "Nasce separado como nazireu desde o ventre."),
                CharacterActionMilestone("Juízes 16:17", 7, 16, 17, "Revela a Dalila o segredo de sua consagração."),
                CharacterActionMilestone("Juízes 16:28", 7, 16, 28, "Clama por força uma última vez e derrota os filisteus.")
            ),
            relatedNames = listOf("Gideão")
        ),
        BiblicalCharacterProfile(
            id = "ester",
            namePt = "Ester",
            isFemale = true,
            aliases = listOf("ester", "esther", "hadassa"),
            roleLabel = "Rainha da Pérsia e libertadora do povo judeu",
            whoWasPt = "Ester (Hadassa) foi uma jovem judia órfã criada por seu primo Mordecai, escolhida como rainha do império persa pelo rei Assuero.",
            whatDidPt = "Quando Hamã tramou o extermínio de todos os judeus, convocou jejum de três dias e arriscou a própria vida ao se apresentar diante do rei sem ser chamada, intercedendo com sabedoria e livrando seu povo.",
            howEndedPt = "Viu o decreto mortal revertido, Hamã derrotado e instituiu a festa de Purim para celebrar o livramento de Deus.",
            spiritualLessonPt = "Mesmo quando o nome de Deus não aparece explicitamente no texto, Sua providência age nos bastidores colocando cada servo no lugar certo para um tempo como este.",
            keyActions = listOf(
                CharacterActionMilestone("Ester 4:14", 17, 4, 14, "É lembrada de que talvez tenha chegado ao reino para este momento."),
                CharacterActionMilestone("Ester 4:16", 17, 4, 16, "Convoca jejum e decide interceder mesmo correndo risco de morte."),
                CharacterActionMilestone("Ester 7:3", 17, 7, 3, "Expõe a trama de Hamã e salva o povo judeu.")
            ),
            relatedNames = listOf("Mordecai")
        ),
        BiblicalCharacterProfile(
            id = "jo",
            namePt = "Jó",
            aliases = listOf("jo", "job"),
            roleLabel = "Patriarca íntegro da terra de Uz",
            whoWasPt = "Jó foi um homem íntegro, reto e temente a Deus que perdeu abruptamente bens, filhos e saúde em meio a uma prova espiritual severa.",
            whatDidPt = "Permaneceu adorando no auge da perda, debateu honestamente sua dor diante de amigos que o acusavam injustamente e finalmente se rendeu humildemente diante da grandeza do Criador.",
            howEndedPt = "Deus repreendeu os amigos que distorceram Seu caráter, restaurou a sorte de Jó em dobro e o fez viver mais 140 anos vendo até a quarta geração.",
            spiritualLessonPt = "Sofrimento nem sempre é punição direta pelo pecado. É legítimo lamentar com sinceridade diante de Deus enquanto confiamos em Sua sabedoria soberana.",
            keyActions = listOf(
                CharacterActionMilestone("Jó 1:21", 18, 1, 21, "Adora a Deus mesmo após perder bens e filhos."),
                CharacterActionMilestone("Jó 19:25", 18, 19, 25, "Confessa em meio à dor que o seu Redentor vive."),
                CharacterActionMilestone("Jó 42:10", 18, 42, 10, "Ora pelos amigos e tem sua sorte restaurada em dobro.")
            ),
            relatedNames = listOf("Abraão")
        ),
        BiblicalCharacterProfile(
            id = "daniel",
            namePt = "Daniel",
            aliases = listOf("daniel"),
            roleLabel = "Profeta e estadista na Babilônia e Pérsia",
            whoWasPt = "Daniel foi um jovem judeu exilado na Babilônia que serviu fielmente sob vários reis pagãos sem negociar sua devoção ao Deus de Israel.",
            whatDidPt = "Recusou contaminar-se com as iguarias do rei, interpretou sonhos proféticos de Nabucodonosor e a escrita na parede de Belsazar, continuou orando três vezes ao dia mesmo proibido e saiu ileso da cova dos leões. Também recebeu visões sobre o reino eterno do Messias.",
            howEndedPt = "Serviu com excelência até o reinado de Ciro, recebendo a promessa de descansar e ressuscitar para a sua herança no fim dos dias.",
            spiritualLessonPt = "Daniel demonstra que integridade silenciosa e vida constante de oração preservam a fé mesmo em culturas hostis.",
            keyActions = listOf(
                CharacterActionMilestone("Daniel 1:8", 27, 1, 8, "Propõe em seu coração não se contaminar no exílio."),
                CharacterActionMilestone("Daniel 6:10", 27, 6, 10, "Mantém suas três orações diárias mesmo diante da ameaça dos leões."),
                CharacterActionMilestone("Daniel 6:22", 27, 6, 22, "Deus envia Seu anjo e fecha a boca dos leões.")
            ),
            relatedNames = listOf("Ezequiel", "Jeremias")
        ),
        BiblicalCharacterProfile(
            id = "jonas",
            namePt = "Jonas",
            aliases = listOf("jonas", "jonah"),
            roleLabel = "Profeta enviado a Nínive",
            whoWasPt = "Jonas, filho de Amitai, foi um profeta israelita enviado para pregar contra a grande cidade pagã de Nínive.",
            whatDidPt = "Fugiu inicialmente de navio para Társis, foi lançado ao mar durante a tempestade e engolido por um grande peixe, onde orou em arrependimento. Depois pregou em Nínive e a cidade inteira se arrependeu — mas Jonas ainda ficou indignado com a misericórdia de Deus.",
            howEndedPt = "O livro termina com uma pergunta penetrante de Deus a Jonas sobre Sua compaixão por milhares de pessoas e até animais.",
            spiritualLessonPt = "Jonas confronta o coração orgulhoso que celebra a graça para si, mas resiste quando Deus oferece perdão aos inimigos.",
            keyActions = listOf(
                CharacterActionMilestone("Jonas 1:3", 32, 1, 3, "Foge da presença do Senhor rumo a Társis."),
                CharacterActionMilestone("Jonas 2:1", 32, 2, 1, "Ora de dentro do grande peixe e reconhece que a salvação vem do Senhor."),
                CharacterActionMilestone("Jonas 3:5", 32, 3, 5, "Prega em Nínive e o povo crê em Deus e se arrepende.")
            ),
            relatedNames = listOf("Elias")
        ),
        BiblicalCharacterProfile(
            id = "isaias",
            namePt = "Isaías",
            aliases = listOf("isaias", "isaiah"),
            roleLabel = "Profeta em Judá",
            whoWasPt = "Isaías, filho de Amoz, profetizou em Jerusalém durante o reinado de quatro reis de Judá. Seus escritos são tão ricos em profecias messiânicas que muitos os chamam de \"o quinto Evangelho\".",
            whatDidPt = "Teve a visão da santidade do Senhor no templo, respondeu \"Eis-me aqui, envia-me a mim\", anunciou o nascimento do Emanuel e descreveu com clareza o Servo Sofredor que levaria sobre si nossas dores.",
            howEndedPt = "A Bíblia encerra seu ministério com grandiosas promessas de novos céus e nova terra; a tradição judaica afirma que sofreu martírio sob Manassés.",
            spiritualLessonPt = "Diante da santidade absoluta de Deus, nossa resposta não é autodefesa, mas confissão sincera, purificação pela graça e prontidão para servir.",
            keyActions = listOf(
                CharacterActionMilestone("Isaías 6:8", 23, 6, 8, "Responde prontamente ao chamado divino após ser purificado."),
                CharacterActionMilestone("Isaías 7:14", 23, 7, 14, "Profetiza o nascimento de Emanuel, Deus conosco."),
                CharacterActionMilestone("Isaías 53:5", 23, 53, 5, "Anuncia o Servo ferido pelas nossas transgressões.")
            ),
            relatedNames = listOf("Jeremias", "Jesus")
        ),
        BiblicalCharacterProfile(
            id = "jeremias",
            namePt = "Jeremias",
            aliases = listOf("jeremias", "jeremiah"),
            roleLabel = "Profeta conhecido como o profeta chorão",
            whoWasPt = "Jeremias foi chamado jovem durante o reinado de Josias para advertir Judá sobre o exílio babilônico e anunciar a Nova Aliança.",
            whatDidPt = "Pregou arrependimento por décadas enfrentando rejeição, prisão, cisterna e açoites. Escreveu o livro de Lamentações e prometeu que Deus escreveria Sua lei no coração do povo.",
            howEndedPt = "Após a queda de Jerusalém, foi levado contra sua vontade para o Egito por remanescentes rebeldes.",
            spiritualLessonPt = "Fidelidade no ministério não se mede por aplauso imediato, mas por anunciar com lágrimas e coragem a verdade que restaura.",
            keyActions = listOf(
                CharacterActionMilestone("Jeremias 1:5", 24, 1, 5, "É chamado e separado por Deus desde o ventre."),
                CharacterActionMilestone("Jeremias 29:11", 24, 29, 11, "Promete esperança e futuro mesmo no exílio."),
                CharacterActionMilestone("Jeremias 31:31", 24, 31, 31, "Anuncia a Nova Aliança gravada no coração.")
            ),
            relatedNames = listOf("Isaías", "Daniel")
        ),
        BiblicalCharacterProfile(
            id = "neemias",
            namePt = "Neemias",
            aliases = listOf("neemias", "nehemiah"),
            roleLabel = "Copeiro real e reconstrutor dos muros de Jerusalém",
            whoWasPt = "Neemias serviu como copeiro do rei Artaxerxes na Pérsia até ouvir que os muros de Jerusalém continuavam em ruínas.",
            whatDidPt = "Chorou, jejuou e orou antes de falar ao rei. Obteve permissão e materiais, organizou as famílias para trabalhar com uma mão na obra e outra na defesa e reconstruiu os muros em apenas 52 dias.",
            howEndedPt = "Atuou como governador zeloso, combatendo injustiça econômica e renovando a obediência do povo à Lei de Deus.",
            spiritualLessonPt = "Neemias une oração dependente e planejamento prático: fé verdadeira ora como se tudo dependesse de Deus e trabalha com diligência e coragem.",
            keyActions = listOf(
                CharacterActionMilestone("Neemias 1:4", 16, 1, 4, "Chora, jejua e ora pela restauração de Jerusalém."),
                CharacterActionMilestone("Neemias 4:17", 16, 4, 17, "Reúne o povo trabalhando com vigilância constante."),
                CharacterActionMilestone("Neemias 6:15", 16, 6, 15, "Conclui a reconstrução do muro em 52 dias.")
            ),
            relatedNames = listOf("Daniel", "Ester")
        ),
        BiblicalCharacterProfile(
            id = "jesus",
            namePt = "Jesus",
            aliases = listOf("jesus", "cristo", "messias", "yeshua"),
            roleLabel = "O Filho de Deus, Salvador e Senhor",
            whoWasPt = "Jesus de Nazaré é o Verbo eterno feito carne, o Cristo prometido no Antigo Testamento, plenamente Deus e plenamente homem, enviado pelo Pai para salvar pecadores.",
            whatDidPt = "Ensinou com autoridade sobre o Reino de Deus (como no Sermão do Monte e nas parábolas), curou enfermos, libertou oprimidos, perdoou pecados e viveu em obediência perfeita. Na cruz entregou Sua vida como sacrifício substitutivo pelos pecados do mundo.",
            howEndedPt = "Morreu crucificado sob Pôncio Pilatos, foi sepultado e ressuscitou corporalmente ao terceiro dia, subiu aos céus à direita do Pai e voltará em glória.",
            spiritualLessonPt = "Toda a Escritura aponta para Jesus: nEle encontramos perdão, reconciliação com Deus, transformação de vida e esperança eterna.",
            keyActions = listOf(
                CharacterActionMilestone("João 1:14", 43, 1, 14, "O Verbo se fez carne e habitou entre nós cheio de graça e verdade."),
                CharacterActionMilestone("Mateus 5:3", 40, 5, 3, "Ensina as bem-aventuranças no Sermão do Monte."),
                CharacterActionMilestone("João 3:16", 43, 3, 16, "Anuncia o amor de Deus que dá vida eterna a quem crê."),
                CharacterActionMilestone("Lucas 24:6", 42, 24, 6, "Ressuscita vitorioso ao terceiro dia conforme prometido.")
            ),
            relatedNames = listOf("Pedro", "João", "Paulo", "Maria")
        ),
        BiblicalCharacterProfile(
            id = "maria",
            namePt = "Maria",
            isFemale = true,
            aliases = listOf("maria", "mary"),
            roleLabel = "Mãe de Jesus de Nazaré",
            whoWasPt = "Maria foi uma jovem fiel de Nazaré escolhida por graça divina para conceber pelo Espírito Santo e dar à luz o Salvador Jesus Cristo.",
            whatDidPt = "Respondeu ao anúncio do anjo Gabriel com humildade (\"faça-se em mim segundo a tua palavra\"), entoou o cântico do Magnificat, guardou os fatos da infância de Jesus no coração e esteve presente junto à cruz e na oração antes do Pentecostes.",
            howEndedPt = "Aparece pela última vez no texto bíblico reunida com os discípulos em oração no cenáculo em Atos 1:14.",
            spiritualLessonPt = "Maria é modelo de fé submissa e adoração centrada em Deus: sua última orientação registrada nos Evangelhos aponta sempre para Jesus (\"Fazei tudo o que ele vos disser\").",
            keyActions = listOf(
                CharacterActionMilestone("Lucas 1:38", 42, 1, 38, "Aceita o chamado divino como serva do Senhor."),
                CharacterActionMilestone("João 2:5", 43, 2, 5, "Orienta os serventes a fazerem tudo o que Jesus disser."),
                CharacterActionMilestone("Atos 1:14", 44, 1, 14, "Persevera em oração com os discípulos antes do Pentecostes.")
            ),
            relatedNames = listOf("Jesus", "João")
        ),
        BiblicalCharacterProfile(
            id = "pedro",
            namePt = "Pedro",
            aliases = listOf("pedro", "simao pedro", "cefas", "peter"),
            roleLabel = "Apóstolo de Jesus",
            whoWasPt = "Originalmente Simão, pescador da Galileia, foi chamado por Jesus e renomeado Pedro (rocha). Tornou-se porta-voz dos doze apóstolos e coluna da igreja primitiva.",
            whatDidPt = "Confessou que Jesus era o Cristo, andou brevemente sobre as águas, mas também negou Jesus três vezes na noite da prisão. Restaurado pelo Senhor ressurreto, pregou no Pentecostes convertendo cerca de três mil pessoas e abriu a pregação aos gentios na casa de Cornélio.",
            howEndedPt = "Escreveu duas epístolas pastorais confortando cristãos perseguidos; Jesus profetizou que ele glorificaria a Deus por meio do martírio.",
            spiritualLessonPt = "Pedro prova que uma queda dolorosa não é o ponto final quando há arrependimento verdadeiro: a graça de Cristo restaura e capacita novamente.",
            keyActions = listOf(
                CharacterActionMilestone("Mateus 16:16", 40, 16, 16, "Confessa que Jesus é o Cristo, o Filho do Deus vivo."),
                CharacterActionMilestone("João 21:17", 43, 21, 17, "É restaurado por Jesus à beira do mar da Galileia."),
                CharacterActionMilestone("Atos 2:14", 44, 2, 14, "Prega com ousadia no dia de Pentecostes.")
            ),
            relatedNames = listOf("Jesus", "João", "Paulo")
        ),
        BiblicalCharacterProfile(
            id = "paulo",
            namePt = "Paulo",
            aliases = listOf("paulo", "saulo", "saulo de tarso", "paul"),
            roleLabel = "Apóstolo aos gentios",
            whoWasPt = "Saulo de Tarso foi um fariseu erudito e perseguidor feroz da igreja até encontrar Jesus ressurreto no caminho de Damasco. Transformado, tornou-se o apóstolo Paulo, maior missionário e teólogo do Novo Testamento.",
            whatDidPt = "Realizou três grandes viagens missionárias plantando igrejas por toda a Ásia Menor e Europa, enfrentou prisões e naufrágios pelo Evangelho e escreveu treze cartas que fundamentam a doutrina cristã sobre graça, fé e igreja.",
            howEndedPt = "Foi levado preso a Roma, onde continuou pregando; em 2 Timóteo 4:7 declara ter combatido o bom combate, acabado a carreira e guardado a fé.",
            spiritualLessonPt = "Paulo é a maior demonstração viva da graça: quem antes perseguia Cristo tornou-se instrumento escolhido para proclamar que a salvação é pela graça mediante a fé.",
            keyActions = listOf(
                CharacterActionMilestone("Atos 9:4", 44, 9, 4, "Encontra o Senhor ressurreto no caminho de Damasco."),
                CharacterActionMilestone("Romanos 1:16", 45, 1, 16, "Declara não se envergonhar do Evangelho, poder de Deus."),
                CharacterActionMilestone("2 Timóteo 4:7", 55, 4, 7, "Testemunha fidelidade até o fim da carreira.")
            ),
            relatedNames = listOf("Pedro", "Barnabé", "Timóteo")
        ),
        BiblicalCharacterProfile(
            id = "joao_batista",
            namePt = "João Batista",
            aliases = listOf("joao batista", "batista"),
            roleLabel = "Precursor do Messias",
            whoWasPt = "João Batista foi filho de Zacarias e Isabel, o profeta enviado para preparar o caminho do Senhor no deserto e apresentar Jesus como o Cordeiro de Deus.",
            whatDidPt = "Pregou arrependimento sincero, batizou multidões no rio Jordão, batizou o próprio Jesus e confrontou corajosamente o pecado de Herodes Antipas.",
            howEndedPt = "Foi preso e decapitado por ordem de Herodes Antipas durante um banquete, a pedido de Herodias e sua filha.",
            spiritualLessonPt = "João Batista define a humildade cristã: \"Convém que ele cresça e que eu diminua.\"",
            keyActions = listOf(
                CharacterActionMilestone("João 1:29", 43, 1, 29, "Aponta para Jesus como o Cordeiro de Deus que tira o pecado do mundo."),
                CharacterActionMilestone("João 3:30", 43, 3, 30, "Declara que Cristo deve crescer enquanto ele diminui."),
                CharacterActionMilestone("Mateus 14:10", 40, 14, 10, "É martirizado na prisão por ordem de Herodes.")
            ),
            relatedNames = listOf("Jesus")
        ),
        BiblicalCharacterProfile(
            id = "judas",
            namePt = "Judas Iscariotes",
            aliases = listOf("judas iscariotes", "judas", "iscariotes"),
            roleLabel = "Discípulo que traiu Jesus",
            whoWasPt = "Judas Iscariotes foi um dos doze apóstolos e tesoureiro do grupo, mas permitiu que a ganância corrompesse seu coração até trair Jesus por trinta moedas de prata.",
            whatDidPt = "Queixou-se do perfume derramado sobre Jesus, retirou dinheiro da bolsa comum e entregou o Mestre com um beijo no jardim do Getsêmani.",
            howEndedPt = "Tomado de remorso destrutivo sem arrependimento voltado à graça, devolveu as moedas aos principais sacerdotes e tirou a própria vida.",
            spiritualLessonPt = "A proximidade física com as coisas de Deus não garante transformação interior; convém distinguir remorso desesperado de arrependimento que busca perdão.",
            keyActions = listOf(
                CharacterActionMilestone("Mateus 26:15", 40, 26, 15, "Negocia trair Jesus por trinta moedas de prata."),
                CharacterActionMilestone("Lucas 22:48", 42, 22, 48, "Entrega o Filho do Homem com um beijo no Getsêmani."),
                CharacterActionMilestone("Mateus 27:3", 40, 27, 3, "É tomado de remorso e devolve a prata.")
            ),
            relatedNames = listOf("Jesus", "Pedro")
        ),
        BiblicalCharacterProfile(
            id = "zaqueu",
            namePt = "Zaqueu",
            aliases = listOf("zaqueu", "zacchaeus"),
            roleLabel = "Chefe dos publicanos em Jericó",
            whoWasPt = "Zaqueu foi um rico coletor de impostos de Jericó, desprezado pela sociedade por colaborar com Roma e enriquecer com cobranças injustas.",
            whatDidPt = "Subiu em um sicômoro para enxergar Jesus na multidão, recebeu o Mestre com alegria em sua casa e anunciou restituição quádrupla a quem havia lesado e metade dos bens aos pobres.",
            howEndedPt = "A Bíblia encerra seu encontro com a declaração de Jesus de que a salvação havia chegado àquela casa.",
            spiritualLessonPt = "O encontro genuíno com a graça de Jesus gera transformação concreta de vida, quebrando o apego ao dinheiro.",
            keyActions = listOf(
                CharacterActionMilestone("Lucas 19:4", 42, 19, 4, "Sobe em um sicômoro para ver quem era Jesus."),
                CharacterActionMilestone("Lucas 19:8", 42, 19, 8, "Compromete-se a restituir o que defraudou e repartir seus bens."),
                CharacterActionMilestone("Lucas 19:9", 42, 19, 9, "Recebe de Jesus a palavra de salvação em sua casa.")
            ),
            relatedNames = listOf("Jesus")
        ),
        BiblicalCharacterProfile(
            id = "nicodemos",
            namePt = "Nicodemos",
            aliases = listOf("nicodemos", "nicodemus"),
            roleLabel = "Fariseu e mestre em Israel",
            whoWasPt = "Nicodemos foi um líder religioso e membro do Sinédrio que procurou Jesus de noite com perguntas sinceras sobre o Reino de Deus.",
            whatDidPt = "Ouviu de Jesus o ensino sobre nascer de novo e sobre o amor salvador de Deus (João 3:16), defendeu o direito de Jesus ser ouvido diante do Sinédrio e mais tarde trouxe especiarias para sepultá-Lo.",
            howEndedPt = "Passou da busca discreta à coragem pública ao honrar o corpo de Jesus após a crucificação.",
            spiritualLessonPt = "A fé verdadeira pode começar tímida, mas cresce em direção à luz e à coragem pública à medida que contemplamos a cruz.",
            keyActions = listOf(
                CharacterActionMilestone("João 3:3", 43, 3, 3, "Ouve de Jesus que é necessário nascer de novo."),
                CharacterActionMilestone("João 7:51", 43, 7, 51, "Defende que Jesus não seja julgado sem ser ouvido."),
                CharacterActionMilestone("João 19:39", 43, 19, 39, "Ajuda José de Arimateia a sepultar o corpo de Jesus.")
            ),
            relatedNames = listOf("Jesus")
        )
    )

    private val byId: Map<String, BiblicalCharacterProfile> = profiles.associateBy { it.id }

    fun findById(id: String): BiblicalCharacterProfile? = byId[id]

    fun findInKeywords(keywords: List<String>, rawQuestion: String): BiblicalCharacterProfile? {
        if (keywords.isEmpty() && rawQuestion.isBlank()) return null
        val normQ = " " + BibleSearchNormalizer.normalizeForBibleSearch(rawQuestion) + " "
        val normKeywords = keywords.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }.toSet()

        // 1) Multi-word aliases first (e.g., "joao batista", "judas iscariotes")
        for (p in profiles) {
            for (alias in p.aliases) {
                val normAlias = BibleSearchNormalizer.normalizeForBibleSearch(alias)
                if (normAlias.contains(' ') && normQ.contains(" $normAlias ")) {
                    return p
                }
            }
        }
        // 2) Exact single-word alias match
        for (p in profiles) {
            if (p.aliases.any { BibleSearchNormalizer.normalizeForBibleSearch(it) in normKeywords }) {
                return p
            }
        }
        // 3) Bounded typo tolerance on character names length >= 5 (handles "gezabel", "jezael", "saloma", etc.)
        val longKeywords = normKeywords.filter { it.length >= 5 }
        if (longKeywords.isNotEmpty()) {
            var bestProfile: BiblicalCharacterProfile? = null
            var bestDist = Int.MAX_VALUE
            for (p in profiles) {
                for (alias in p.aliases) {
                    val normAlias = BibleSearchNormalizer.normalizeForBibleSearch(alias)
                    if (normAlias.contains(' ') || normAlias.length < 5) continue
                    for (kw in longKeywords) {
                        val maxAllowed = if (normAlias.length >= 7) 2 else 1
                        val d = OfflineReferenceDetector.boundedEditDistance(kw, normAlias, maxAllowed)
                        if (d <= maxAllowed && d < bestDist) {
                            bestDist = d
                            bestProfile = p
                        }
                    }
                }
            }
            if (bestProfile != null) return bestProfile
        }
        return null
    }

    fun detectAspect(rawQuestion: String): PersonQuestionAspect {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(rawQuestion)
        return when {
            norm.contains("morreu") || norm.contains("morte") || norm.contains("matou") && norm.contains("como") ||
                norm.contains("fim d") || norm.contains("final d") || norm.contains("terminou") ||
                norm.contains("destino") || norm.contains("sepult") -> PersonQuestionAspect.END
            norm.contains("licao") || norm.contains("aprend") || norm.contains("aplica") ||
                norm.contains("ensina") || norm.contains("significa para nos") ||
                norm.contains("moral") -> PersonQuestionAspect.LESSON
            norm.contains("fez") || norm.contains("fizeram") || norm.contains("aconteceu") ||
                norm.contains("acoes") || norm.contains("atos") || norm.contains("obras") ||
                norm.contains("pecad") || norm.contains("milagre") || norm.contains("historia") ||
                norm.contains("depois") -> PersonQuestionAspect.ACTIONS
            else -> PersonQuestionAspect.WHO
        }
    }

    fun isNarrativePronounFollowUp(rawQuestion: String): Boolean {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(rawQuestion)
        val hasPronoun = Regex("""\b(?:ela|ele|del[ae]|n[ae]l[ae]|eles|elas)\b""").containsMatchIn(norm)
        val hasNarrativeCue = norm.contains("fez") || norm.contains("fizeram") || norm.contains("morreu") ||
            norm.contains("aconteceu") || norm.contains("depois") || norm.contains("fim") ||
            norm.contains("terminou") || norm.contains("licao") || norm.contains("aprend") ||
            norm.contains("mais sobre") || norm.contains("historia") || norm.contains("quem era") ||
            norm.contains("quem foi") || norm.contains("como foi")
        return (hasPronoun && hasNarrativeCue) ||
            norm.contains("o que fez") || norm.contains("e depois") || norm.contains("como morreu") ||
            norm.contains("qual a licao") || norm.contains("o que aprendemos")
    }
}
