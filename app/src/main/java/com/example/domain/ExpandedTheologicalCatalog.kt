package com.example.domain

/**
 * Catálogo expandido de verbetes do Dicionário Teológico e passagens-chave exegéticas em PT-BR,
 * ampliando a precisão da síntese teológica para todo o cânon bíblico.
 */
object ExpandedTheologicalCatalog {

    val extraDictionaryEntries: List<TheologicalDictionaryEntry> = listOf(
        TheologicalDictionaryEntry(
            id = "criacao_bara_ktizo",
            termPt = "Criação Soberana (Bara / Ktizo)",
            category = "Doutrina & Deus",
            originalTerms = "בָּרָא (Bara) • κτίζω (Ktizo)",
            strongCodes = listOf("H1254", "G2936", "G2937"),
            summary = "A ação exclusiva de Deus ao trazer o universo e a nova criatura à existência pelo poder da Sua Palavra, sem depender de matéria preexistente.",
            biblicalTheology = "No hebraico do Antigo Testamento, o verbo 'Bara' (H1254) na forma Qal tem exclusivamente Deus como sujeito — seja na criação do cosmos (Gn 1:1) ou na criação de um coração puro (Sl 51:10). No Novo Testamento, 'Ktizo' (G2936) liga a criação original à nova criação em Cristo Jesus (Ef 2:10; 2Co 5:17).",
            homileticalApplication = "O mesmo Deus que chamou a luz à existência no princípio é quem recria o coração humano pela Sua Palavra.",
            keyPassages = listOf(
                TheologicalReferenceLink(1, 1, 1, "Gênesis 1:1", "No princípio, criou Deus os céus e a terra."),
                TheologicalReferenceLink(19, 51, 10, "Salmos 51:10", "Cria em mim, ó Deus, um coração puro e renova dentro de mim um espírito inabalável."),
                TheologicalReferenceLink(51, 1, 16, "Colossenses 1:16", "Pois, nele, foram criadas todas as coisas, nos céus e sobre a terra.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "gloria_kavod_doxa",
            termPt = "Glória de Deus (Kavod / Doxa)",
            category = "Doutrina & Deus",
            originalTerms = "כָּבוֹד (Kavod) • δόξα (Doxa)",
            strongCodes = listOf("H3519", "G1391"),
            summary = "O peso majestoso, o esplendor visível e a perfeição moral da presença de Deus manifestada na criação, no tabernáculo e plenamente em Cristo.",
            biblicalTheology = "'Kavod' (H3519) deriva da raiz 'ser pesado, valioso, majestoso' — Deus não é leve nem trivial; Sua presença preenche o templo (Êx 40:34; Is 6:3). No NT, 'Doxa' (G1391) revela que a glória divina brilha na face de Cristo e até na cruz (Jo 1:14; 2Co 4:6).",
            homileticalApplication = "O propósito último da vida cristã não é buscar aplauso humano, mas refletir o peso e a beleza da glória de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 19, 1, "Salmos 19:1", "Os céus proclamam a glória de Deus, e o firmamento anuncia as obras das suas mãos."),
                TheologicalReferenceLink(45, 3, 23, "Romanos 3:23", "Pois todos pecaram e carecem da glória de Deus."),
                TheologicalReferenceLink(47, 4, 6, "2 Coríntios 4:6", "Resplandeceu em nosso coração, para iluminação do conhecimento da glória de Deus, na face de Cristo.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "sabedoria_chokmah_sophia",
            termPt = "Sabedoria Bíblica (Chokmah / Sophia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "חָכְמָה (Chokmah) • σοφία (Sophia)",
            strongCodes = listOf("H2451", "H2450", "G4678", "G4680"),
            summary = "Habilidade moral e espiritual para viver retamente diante de Deus, enraizada no temor do Senhor e personificada em Cristo.",
            biblicalTheology = "Longe de ser mero acúmulo intelectual, 'Chokmah' (H2451) é discernimento prático em alinhamento com a ordem criada por Deus (Pv 1:7; 9:10). Paulo declara que Cristo se tornou para nós 'sabedoria da parte de Deus' (1Co 1:30), desmontando a soberba humana pela mensagem da cruz.",
            homileticalApplication = "Verdadeira sabedoria começa quando nos curvamos em reverência diante do Senhor e aplicamos Sua Palavra às escolhas diárias.",
            keyPassages = listOf(
                TheologicalReferenceLink(20, 1, 7, "Provérbios 1:7", "O temor do Senhor é o princípio do saber, mas os loucos desprezam a sabedoria e o ensino."),
                TheologicalReferenceLink(59, 1, 5, "Tiago 1:5", "Se, porém, algum de vós necessita de sabedoria, peça-a a Deus, que a todos dá liberalmente."),
                TheologicalReferenceLink(46, 1, 30, "1 Coríntios 1:30", "Cristo Jesus, o qual se nos tornou, da parte de Deus, sabedoria, e justiça, e santificação, e redenção.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "temor_do_senhor_yirah",
            termPt = "Temor do Senhor e Reverência (Yirah / Phobos)",
            category = "Vida Cristã & Aliança",
            originalTerms = "יִרְאָה (Yirah) • φόβος (Phobos)",
            strongCodes = listOf("H3374", "H3372", "G5401", "G5399"),
            summary = "Admiração reverente, assombro santo e submissão filial diante da majestade, santidade e bondade de Deus.",
            biblicalTheology = "O temor bíblico do Senhor ('Yirah', H3374) não é pavor servil que afasta de Deus, mas reverência amorosa que odeia o mal (Pv 8:13) e liberta do medo dos homens. Na igreja primitiva, caminhar 'no temor do Senhor e no conforto do Espírito Santo' (At 9:31) andava sempre junto.",
            homileticalApplication = "Quem teme a Deus com reverência filial não precisa viver escravizado pelo medo das circunstâncias ou da opinião alheia.",
            keyPassages = listOf(
                TheologicalReferenceLink(20, 9, 10, "Provérbios 9:10", "O temor do Senhor é o princípio da sabedoria, e o conhecimento do Santo é prudência."),
                TheologicalReferenceLink(19, 34, 9, "Salmos 34:9", "Temei o Senhor, vós os seus santos, pois nada falta aos que o temem."),
                TheologicalReferenceLink(21, 12, 13, "Eclesiastes 12:13", "Teme a Deus e guarda os seus mandamentos; porque isto é o dever de todo homem.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "pecado_chattath_hamartia",
            termPt = "Pecado e Transgressão (Chattath / Hamartia)",
            category = "Salvação (Soteriologia)",
            originalTerms = "חַטָּאת (Chattath) • ἁμαρτία (Hamartia)",
            strongCodes = listOf("H2403", "H2398", "H5771", "H6588", "G0266", "G0264"),
            summary = "Errar o alvo santo de Deus, rebelar-se contra Sua lei justa e distorcer a criação, produzindo culpa, alienação espiritual e morte.",
            biblicalTheology = "Tanto 'Chattath' (H2403) quanto 'Hamartia' (G0266) significam literalmente 'errar o alvo'; somam-se a 'Avon' (iniquidade/torcer) e 'Pesha' (rebelião). O pecado não é apenas um erro comportamental, mas um poder escravizador que só o sangue de Cristo vence (Rm 6:23; Jo 8:34-36).",
            homileticalApplication = "Só compreendemos a grandeza da graça quando encaramos com honestidade a gravidade do pecado diante da santidade de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 6, 23, "Romanos 6:23", "Porque o salário do pecado é a morte, mas o dom gratuito de Deus é a vida eterna em Cristo Jesus."),
                TheologicalReferenceLink(62, 1, 9, "1 João 1:9", "Se confessarmos os nossos pecados, ele é fiel e justo para nos perdoar os pecados."),
                TheologicalReferenceLink(19, 51, 4, "Salmos 51:4", "Pequei contra ti, contra ti somente, e fiz o que é mal perante os teus olhos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "cruz_stauros_sacrificio",
            termPt = "A Cruz de Cristo (Stauros / Xylon)",
            category = "Cristologia",
            originalTerms = "σταυρός (Stauros) • σταυρόω (Stauroo)",
            strongCodes = listOf("G4716", "G4717"),
            summary = "O centro da história da redenção, onde Cristo assumiu nossa maldição, desarmou os poderes das trevas e revelou a sabedoria e o poder de Deus.",
            biblicalTheology = "No império romano, 'Stauros' (G4716) era símbolo máximo de vergonha e execução; na Escritura, cumpre Deuteronômio 21:23 (Gl 3:13), tornando-se o altar da substituição penal e da reconciliação definitiva (Cl 2:14-15). A cruz define também a forma do discipulado cristão (Lc 9:23).",
            homileticalApplication = "A cruz simultaneamente humilha o orgulho humano e assegura ao coração ferido o valor infinito do amor redentor de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(46, 1, 18, "1 Coríntios 1:18", "Certamente, a palavra da cruz é loucura para os que se perdem, mas para nós, que somos salvos, poder de Deus."),
                TheologicalReferenceLink(48, 6, 14, "Gálatas 6:14", "Mas longe esteja de mim gloriar-me, senão na cruz de nosso Senhor Jesus Cristo."),
                TheologicalReferenceLink(51, 2, 14, "Colossenses 2:14", "Tendo cancelado o escrito de dívida... removeu-o inteiramente, encravando-o na cruz.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "ressurreicao_anastasis",
            termPt = "Ressurreição e Vitória sobre a Morte (Anastasis)",
            category = "Cristologia",
            originalTerms = "ἀνάστασις (Anastasis) • ἐγείρω (Egeiro)",
            strongCodes = listOf("G0386", "G1453", "G0450"),
            summary = "O triunfo histórico e corporal de Jesus sobre a sepultura, que vindica Sua obra na cruz e garante a ressurreição futura de todos os que nEle creem.",
            biblicalTheology = "'Anastasis' (G0386 — levantar-se de novo) é o alicerce indispensável do evangelho (1Co 15:14-20): Cristo é as 'primícias dos que dormem'. Pela união com o Cristo ressurreto, o crente já anda em novidade de vida hoje (Rm 6:4) enquanto aguarda a redenção do corpo.",
            homileticalApplication = "Porque o túmulo está vazio, nenhum trabalho no Senhor é vão e a morte não tem a palavra final sobre o povo de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 11, 25, "João 11:25", "Disse-lhe Jesus: Eu sou a ressurreição e a vida. Quem crê em mim, ainda que morra, viverá."),
                TheologicalReferenceLink(46, 15, 20, "1 Coríntios 15:20", "Mas, de fato, Cristo ressuscitou dentre os mortos, sendo ele as primícias dos que dormem."),
                TheologicalReferenceLink(45, 6, 4, "Romanos 6:4", "Assim como Cristo foi ressuscitado dentre os mortos pela glória do Pai, assim também andemos nós em novidade de vida.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "igreja_qahal_ekklesia",
            termPt = "Igreja e Assembleia de Deus (Qahal / Ekklesia)",
            category = "Espírito & Igreja",
            originalTerms = "קָהָל (Qahal) • ἐκκλησία (Ekklesia)",
            strongCodes = listOf("H6951", "G1577"),
            summary = "O povo convocado e redimido por Deus para fora das trevas, unido a Cristo como Corpo, Noiva, Templo do Espírito e coluna da verdade.",
            biblicalTheology = "A Septuaginta traduziu a 'Qahal' (H6951 — assembleia pactual de Israel no Sinai) por 'Ekklesia' (G1577). No Novo Testamento, a Igreja não é um prédio, mas a comunidade da Nova Aliança comprada pelo sangue de Cristo (At 20:28), formada por judeus e gentios em um só corpo (Ef 2:14-22).",
            homileticalApplication = "Ninguém é chamado a viver a fé isoladamente: Cristo edifica Sua Igreja e nela nos sustenta, corrige e envia ao mundo.",
            keyPassages = listOf(
                TheologicalReferenceLink(40, 16, 18, "Mateus 16:18", "Sobre esta pedra edificarei a minha igreja, e as portas do inferno não prevalecerão contra ela."),
                TheologicalReferenceLink(49, 5, 25, "Efésios 5:25", "Como também Cristo amou a igreja e a si mesmo se entregou por ela."),
                TheologicalReferenceLink(60, 2, 9, "1 Pedro 2:9", "Vós, porém, sois raça eleita, sacerdócio real, nação santa, povo de propriedade exclusiva de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "comunhao_koinonia",
            termPt = "Comunhão e Participação Mútua (Koinonia)",
            category = "Espírito & Igreja",
            originalTerms = "κοινωνία (Koinonia) • κοινωνός (Koinonos)",
            strongCodes = listOf("G2842", "G2844", "G2841"),
            summary = "Participação real e compartilhada na vida da Trindade e na fraternidade solidária entre os membros do Corpo de Cristo.",
            biblicalTheology = "'Koinonia' (G2842) significa sociedade íntima e posse compartilhada: nasce da nossa comunhão vertical com o Pai e o Filho pelo Espírito (1Jo 1:3; 2Co 13:13) e transborda na comunhão horizontal de partilha, oração e apoio mútuo (At 2:42; Fp 1:5).",
            homileticalApplication = "Comunhão cristã vai muito além de encontros sociais; é carregar os fardos uns dos outros porque pertencemos ao mesmo Senhor.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 2, 42, "Atos 2:42", "E perseveravam na doutrina dos apóstolos e na comunhão, no partir do pão e nas orações."),
                TheologicalReferenceLink(62, 1, 3, "1 João 1:3", "A nossa comunhão é com o Pai e com seu Filho, Jesus Cristo."),
                TheologicalReferenceLink(47, 13, 13, "2 Coríntios 13:13", "A graça do Senhor Jesus Cristo, e o amor de Deus, e a comunhão do Espírito Santo sejam com todos vós.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "oracao_tefilah_proseuche",
            termPt = "Oração e Súplica Pactual (Tefilah / Proseuche)",
            category = "Vida Cristã & Aliança",
            originalTerms = "תְּפִלָּה (Tefilah) • προσευχή (Proseuche)",
            strongCodes = listOf("H8605", "H6419", "G4335", "G4336", "G1162"),
            summary = "O diálogo filial, reverente e perseverante do crente com Deus Pai, mediado por Cristo e assistido pela intercessão do Espírito Santo.",
            biblicalTheology = "A oração bíblica ('Tefilah', H8605; 'Proseuche', G4335) une adoração, confissão, gratidão e intercessão. Não serve para convencer um Deus relutante, mas para alinhar o coração humano à vontade soberana do Pai que já conhece nossas necessidades (Mt 6:8-10; Hb 4:16).",
            homileticalApplication = "Orar continuamente é reconhecer na prática que dependemos do Pai em cada decisão, batalha e gratidão do dia.",
            keyPassages = listOf(
                TheologicalReferenceLink(50, 4, 6, "Filipenses 4:6", "Não andeis ansiosos de coisa alguma; em tudo, porém, sejam conhecidas, diante de Deus, as vossas petições."),
                TheologicalReferenceLink(58, 4, 16, "Hebreus 4:16", "Acheguemo-nos, portanto, confiadamente, junto ao trono da graça."),
                TheologicalReferenceLink(52, 5, 17, "1 Tessalonicenses 5:17", "Orai sem cessar.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "adoracao_shachah_proskyneo",
            termPt = "Adoração em Espírito e Verdade (Shachah / Proskyneo)",
            category = "Vida Cristã & Aliança",
            originalTerms = "שָׁחָה (Shachah) • προσκυνέω (Proskyneo) • λατρεία (Latreia)",
            strongCodes = listOf("H7812", "G4352", "G2999", "G3000"),
            summary = "Prostrar o coração e consagrar toda a vida em reverência exclusiva ao Deus Trino, respondendo à Sua revelação com obediência e louvor.",
            biblicalTheology = "Tanto 'Shachah' (H7812) quanto 'Proskyneo' (G4352) retratam o gesto de curvar-se em homenagem ao Rei. Jesus ensina que a adoração da Nova Aliança não está presa a um monte geográfico, mas ocorre 'em espírito e em verdade' (Jo 4:23-24), abrangendo o culto racional de toda a vida (Rm 12:1).",
            homileticalApplication = "Adoração verdadeira não começa na música, mas na rendição sincera da mente e da vontade ao senhorio de Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 4, 24, "João 4:24", "Deus é espírito; e importa que os seus adoradores o adorem em espírito e em verdade."),
                TheologicalReferenceLink(45, 12, 1, "Romanos 12:1", "Que apresenteis o vosso corpo por sacrifício vivo, santo e agradável a Deus, que é o vosso culto racional."),
                TheologicalReferenceLink(19, 95, 6, "Salmos 95:6", "Vinde, adoremos e prostremo-nos; ajoelhemos diante do Senhor, que nos criou.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "luz_or_phos",
            termPt = "Luz Divina e Revelação (Or / Phos)",
            category = "Doutrina & Deus",
            originalTerms = "אוֹר (Or) • φῶς (Phos)",
            strongCodes = listOf("H0216", "G5457"),
            summary = "A pureza moral, a verdade revelada e a presença salvadora de Deus que dissipam as trevas do pecado, do engano e da morte.",
            biblicalTheology = "Desde o primeiro decreto criador ('Haja luz', Gn 1:3) até a Nova Jerusalém iluminada pela glória do Cordeiro (Ap 21:23), a luz ('Or'/'Phos') simboliza a própria santidade e vida de Deus (1Jo 1:5). Cristo declara 'Eu sou a luz do mundo' (Jo 8:12) e chama Seus discípulos a refletirem essa luz.",
            homileticalApplication = "Andar na luz significa viver em transparência diante de Deus e permitir que a verdade de Cristo ilumine cada área oculta do coração.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 8, 12, "João 8:12", "Eu sou a luz do mundo; quem me segue não andará nas trevas; pelo contrário, terá a luz da vida."),
                TheologicalReferenceLink(62, 1, 5, "1 João 1:5", "Deus é luz, e não há nele treva nenhuma."),
                TheologicalReferenceLink(19, 27, 1, "Salmos 27:1", "O Senhor é a minha luz e a minha salvação; de quem terei medo?")
            )
        ),
        TheologicalDictionaryEntry(
            id = "vida_eterna_chay_zoe",
            termPt = "Vida Eterna e Plenitude em Cristo (Chay / Zoe)",
            category = "Salvação (Soteriologia)",
            originalTerms = "חַי (Chay) • ζωή (Zoe)",
            strongCodes = listOf("H2416", "H2421", "G2222"),
            summary = "Mais do que duração interminável, é a comunhão viva e restaurada com o Deus eterno recebida pela fé em Jesus Cristo.",
            biblicalTheology = "No Novo Testamento, 'Zoe' (G2222) distingue-se de mera existência biológica ('bios'): é a própria vida divina comunicada ao crente pelo Filho ('nEle estava a vida', Jo 1:4) e definida por Jesus como conhecer ao único Deus verdadeiro e a Jesus Cristo (Jo 17:3).",
            homileticalApplication = "A vida eterna não começa apenas após a morte; ela já pulsa hoje em quem conhece e caminha em comunhão com Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 17, 3, "João 17:3", "E a vida eterna é esta: que te conheçam a ti, o único Deus verdadeiro, e a Jesus Cristo, a quem enviaste."),
                TheologicalReferenceLink(43, 10, 10, "João 10:10", "Eu vim para que tenham vida e a tenham em abundância."),
                TheologicalReferenceLink(62, 5, 12, "1 João 5:12", "Aquele que tem o Filho tem a vida; aquele que não tem o Filho de Deus não tem a vida.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "esperanca_tiqvah_elpis",
            termPt = "Esperança Firme e Ancorada (Tiqvah / Elpis)",
            category = "Escatologia",
            originalTerms = "תִּקְוָה (Tiqvah) • ἐλπίς (Elpis)",
            strongCodes = listOf("H8615", "H3176", "G1680", "G1679"),
            summary = "Expectativa certa, alegre e inabalável do cumprimento das promessas de Deus, ancorada na ressurreição de Cristo.",
            biblicalTheology = "Diferente do otimismo incerto do mundo, 'Elpis' (G1680) e 'Tiqvah' (H8615 — corda firme estendida) expressam confiança sólida baseada na fidelidade do Deus que não mente (Hb 6:19; 1Pe 1:3). Ela sustenta a perseverança nas tribulações presentes (Rm 5:3-5).",
            homileticalApplication = "A esperança cristã não nega a dor do presente, mas ancora a alma na certeza de que Cristo cumprirá tudo o que prometeu.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 6, 19, "Hebreus 6:19", "A qual temos por âncora da alma, segura e firme."),
                TheologicalReferenceLink(60, 1, 3, "1 Pedro 1:3", "Nos regenerou para uma viva esperança, mediante a ressurreição de Jesus Cristo."),
                TheologicalReferenceLink(45, 15, 13, "Romanos 15:13", "E o Deus da esperança vos encha de todo o gozo e paz no vosso crer.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "alegria_simchah_chara",
            termPt = "Alegria no Senhor (Simchah / Chara)",
            category = "Vida Cristã & Aliança",
            originalTerms = "שִׂמְחָה (Simchah) • χαρά (Chara)",
            strongCodes = listOf("H8057", "H8055", "G5479", "G5463"),
            summary = "Regozijo profundo produzido pelo Espírito Santo na presença de Deus, capaz de subsistir mesmo em meio a provas e aflições.",
            biblicalTheology = "A raiz de 'Chara' (G5479) é aparentada com 'Charis' (graça): a alegria cristã brota da graça recebida e da comunhão com o Senhor (Sl 16:11; Fp 4:4). Em Neemias 8:10, a alegria do Senhor é declarada a própria fortaleza espiritual do Seu povo.",
            homileticalApplication = "Enquanto a euforia depende de circunstâncias favoráveis, a alegria do Espírito nasce de saber que somos amados e guardados por Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(16, 8, 10, "Neemias 8:10", "A alegria do Senhor é a vossa força."),
                TheologicalReferenceLink(50, 4, 4, "Filipenses 4:4", "Alegrai-vos sempre no Senhor; outra vez digo: alegrai-vos."),
                TheologicalReferenceLink(19, 16, 11, "Salmos 16:11", "Na tua presença há plenitude de alegria, na tua destra, delícias perpetuamente.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "perdao_salach_aphesis",
            termPt = "Perdão e Remissão de Pecados (Salach / Aphesis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "סָלַח (Salach) • ἄφεσις (Aphesis) • ἀφίημι (Aphiemi)",
            strongCodes = listOf("H5545", "H5547", "G0859", "G0863", "G5483"),
            summary = "O cancelamento completo da dívida moral e a liberação da culpa concedidos por Deus em Cristo, que capacitam o crente a perdoar o próximo.",
            biblicalTheology = "No AT, 'Salach' (H5545) é usado exclusivamente para o perdão divino. No NT, 'Aphesis' (G0859 — enviar para longe, soltar de uma dívida) e 'Charizomai' (G5483 — perdoar graciosamente, Ef 4:32) mostram que o perdão não minimiza a culpa, mas a quita plenamente no sacrifício da cruz.",
            homileticalApplication = "Quem compreende o tamanho da dívida que Cristo perdoou recebe força espiritual para libertar outros da amargura.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 103, 12, "Salmos 103:12", "Quanto dista o Oriente do Ocidente, assim afasta de nós as nossas transgressões."),
                TheologicalReferenceLink(49, 4, 32, "Efésios 4:32", "Perdoando-vos uns aos outros, como também Deus, em Cristo, vos perdoou."),
                TheologicalReferenceLink(51, 1, 14, "Colossenses 1:14", "No qual temos a redenção, a remissão dos pecados.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "misericordia_racham_eleos",
            termPt = "Misericórdia e Compaixão (Racham / Eleos)",
            category = "Doutrina & Deus",
            originalTerms = "רַחֲמִים (Rachamim) • ἔλεος (Eleos) • σπλαγχνίζομαι (Splagchnizomai)",
            strongCodes = listOf("H7356", "H7355", "G1656", "G1653", "G4697"),
            summary = "A compaixão terna e ativa de Deus que se inclina sobre o miserável e o sofredor, retendo o juízo merecido e estendendo socorro restaurador.",
            biblicalTheology = "'Rachamim' (H7356) vem da mesma raiz de 'ventre materno', descrevendo a ternura visceral de Deus pelos Seus filhos (Sl 103:13). Nos Evangelhos, 'Splagchnizomai' (G4697) retrata Jesus movido de íntima compaixão diante da dor humana antes de curar, alimentar e ensinar.",
            homileticalApplication = "A misericórdia de Deus nos livra da condenação que merecíamos e nos molda para agir com compaixão concreta pelos vulneráveis.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 103, 13, "Salmos 103:13", "Como um pai se compadece de seus filhos, assim o Senhor se compadece dos que o temem."),
                TheologicalReferenceLink(49, 2, 4, "Efésios 2:4", "Mas Deus, sendo rico em misericórdia, por causa do grande amor com que nos amou."),
                TheologicalReferenceLink(40, 5, 7, "Mateus 5:7", "Bem-aventurados os misericordiosos, porque alcançarão misericórdia.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "reconciliacao_katallage",
            termPt = "Reconciliação com Deus (Katallage)",
            category = "Salvação (Soteriologia)",
            originalTerms = "καταλλαγή (Katallage) • καταλλάσσω (Katallasso)",
            strongCodes = listOf("G2643", "G2644", "G0604"),
            summary = "A restauração da paz e amizade entre Deus e pecadores antes inimigos, realizada pela iniciativa graciosa do Pai na morte de Cristo.",
            biblicalTheology = "Na teologia paulina, 'Katallage' (G2643) enfatiza que Deus mesmo tomou a iniciativa de remover a inimizade ('Deus estava em Cristo reconciliando consigo o mundo', 2Co 5:19), confiando à Igreja o ministério e a palavra da reconciliação.",
            homileticalApplication = "Reconciliados com Deus pela cruz, somos chamados a ser embaixadores de paz e reconciliação em um mundo dividido.",
            keyPassages = listOf(
                TheologicalReferenceLink(47, 5, 19, "2 Coríntios 5:19", "A saber, que Deus estava em Cristo reconciliando consigo o mundo, não imputando aos homens as suas transgressões."),
                TheologicalReferenceLink(45, 5, 10, "Romanos 5:10", "Se nós, quando inimigos, fomos reconciliados com Deus mediante a morte do seu Filho..."),
                TheologicalReferenceLink(51, 1, 20, "Colossenses 1:20", "E que, havendo feito a paz pelo sangue da sua cruz, por meio dele, reconciliasse consigo mesmo todas as coisas.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "evangelho_besorah_euangelion",
            termPt = "Evangelho — Boas-Novas do Reino (Besorah / Euangelion)",
            category = "Cristologia",
            originalTerms = "בְּשׂוֹרָה (Besorah) • εὐαγγέλιον (Euangelion)",
            strongCodes = listOf("H1309", "H1319", "G2098", "G2097"),
            summary = "A proclamação jubilosa do que Deus realizou historicamente em Jesus Cristo — Sua encarnação, cruz, ressurreição e reinado — para salvação de todo o que crê.",
            biblicalTheology = "Enraizado em Isaías 52:7 ('os pés do que anuncia boas-novas', 'Basar' H1319), 'Euangelion' (G2098) não é uma lista de conselhos morais sobre o que devemos fazer para agradar a Deus, mas o anúncio oficial da vitória já conquistada por Cristo (Rm 1:16; 1Co 15:1-4).",
            homileticalApplication = "O Evangelho não é apenas a porta de entrada para a fé; é o poder diário que renova o coração do cristão até o fim.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 1, 16, "Romanos 1:16", "Pois não me envergonho do evangelho, porque é o poder de Deus para a salvação de todo aquele que crê."),
                TheologicalReferenceLink(23, 52, 7, "Isaías 52:7", "Que formosos são sobre os montes os pés do que anuncia as boas-novas, que faz ouvir a paz."),
                TheologicalReferenceLink(46, 15, 3, "1 Coríntios 15:3", "Que Cristo morreu pelos nossos pecados, segundo as Escrituras, e que foi sepultado e ressuscitou ao terceiro dia.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "eleicao_bachar_eklektos",
            termPt = "Eleição e Chamado Soberano (Bachar / Eklektos)",
            category = "Doutrina & Deus",
            originalTerms = "בָּחַר (Bachar) • ἐκλεκτός (Eklektos) • ἐκλέγομαι (Eklegomai)",
            strongCodes = listOf("H0977", "G1588", "G1586", "G1589"),
            summary = "A escolha graciosa e soberana de Deus, fundamentada unicamente em Seu amor e propósito em Cristo, para formar um povo santo que proclame Sua glória.",
            biblicalTheology = "Tanto a eleição de Israel (Dt 7:7-8) quanto a escolha dos crentes 'antes da fundação do mundo' em Cristo (Ef 1:4) nunca se baseiam em mérito humano, mas conduzem à humildade, gratidão, santidade e missão (1Pe 2:9).",
            homileticalApplication = "A doutrina da eleição na Bíblia nunca incentiva orgulho nem acomodação, mas profunda humildade e segurança no amor eterno de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(49, 1, 4, "Efésios 1:4", "Assim como nos escolheu nele antes da fundação do mundo, para sermos santos e irrepreensíveis perante ele."),
                TheologicalReferenceLink(5, 7, 7, "Deuteronômio 7:7", "Não vos teve o Senhor afeição, nem vos escolheu porque fôsseis mais numerosos... mas porque o Senhor vos amava."),
                TheologicalReferenceLink(43, 15, 16, "João 15:16", "Não fostes vós que me escolhestes a mim; pelo contrário, eu vos escolhi a vós outros.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "humildade_anav_tapeinos",
            termPt = "Humildade e Mansidão (Anav / Tapeinophrosyne)",
            category = "Vida Cristã & Aliança",
            originalTerms = "עָנָו (Anav) • ταπεινοφροσύνη (Tapeinophrosyne) • πραΰτης (Prautes)",
            strongCodes = listOf("H6035", "H6038", "G5012", "G5011", "G4236", "G4239"),
            summary = "Avaliação sóbria de si mesmo diante da grandeza de Deus, expressa em dependência confiante e serviço abnegado ao próximo segundo a mente de Cristo.",
            biblicalTheology = "Enquanto o mundo greco-romano desprezava 'tapeinos' como fraqueza, o Evangelho eleva a humildade como virtude central do Reino porque o próprio Filho de Deus se esvaziou e assumiu forma de servo (Fp 2:3-8; Mt 11:29). Deus resiste aos soberbos, mas dá graça aos humildes (Tg 4:6).",
            homileticalApplication = "Humildade não é pensar menos de si mesmo, mas pensar menos em si mesmo e mais na glória de Cristo e no bem do próximo.",
            keyPassages = listOf(
                TheologicalReferenceLink(50, 2, 3, "Filipenses 2:3", "Nada façais por partidarismo ou vanglória, mas por humildade, considerando cada um os outros superiores a si mesmo."),
                TheologicalReferenceLink(59, 4, 6, "Tiago 4:6", "Deus resiste aos soberbos, mas dá graça aos humildes."),
                TheologicalReferenceLink(33, 6, 8, "Miqueias 6:8", "Que pratiques a justiça, e ames a misericórdia, e andes humildemente com o teu Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "perseveranca_hypomone",
            termPt = "Perseverança e Firmeza (Hypomone)",
            category = "Vida Cristã & Aliança",
            originalTerms = "ὑπομονή (Hypomone) • ὑπομένω (Hypomeno)",
            strongCodes = listOf("G5281", "G5278", "G3115"),
            summary = "Permanecer firme e fiel sob pressão, provações ou oposição, sustentado pela graça de Deus e pela esperança da coroa eterna.",
            biblicalTheology = "'Hypomone' (G5281 — literalmente 'permanecer debaixo do peso') é coragem ativa, não resignação passiva. Paulo e Tiago ensinam que a provação da fé produz perseverança, e a perseverança molda o caráter aprovado de Cristo em nós (Rm 5:3-4; Tg 1:3-4; Hb 12:1-2).",
            homileticalApplication = "As provações não são prova do abandono de Deus; são a oficina onde Ele forja firmeza e maturidade na nossa fé.",
            keyPassages = listOf(
                TheologicalReferenceLink(59, 1, 3, "Tiago 1:3", "Sabendo que a provação da vossa fé, uma vez confirmada, produz perseverança."),
                TheologicalReferenceLink(58, 12, 1, "Hebreus 12:1", "Corramos, com perseverança, a carreira que nos está proposta, olhando firmemente para Jesus."),
                TheologicalReferenceLink(45, 5, 3, "Romanos 5:3", "Também nos gloriamos nas próprias tribulações, sabendo que a tribulação produz perseverança.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "consolo_nacham_paraklesis",
            termPt = "Consolação e Encorajamento (Nacham / Paraklesis)",
            category = "Espírito & Igreja",
            originalTerms = "נָחַם (Nacham) • παράκλησις (Paraklesis)",
            strongCodes = listOf("H5162", "G3874", "G3870"),
            summary = "A presença fortalecedora do Deus de toda consolação que cura o abatido e o capacita a consolar outros em qualquer aflição.",
            biblicalTheology = "Em Isaías 40:1 ('Consolai, consolai o meu povo', 'Nacham' H5162) e em 2 Coríntios 1:3-4 ('Paraklesis' G3874 — mesma raiz de 'Parakletos', o Espírito Consolador), o consolo divino não apaga artificialmente a dor, mas infunde coragem e esperança viva ao lado do sofredor.",
            homileticalApplication = "Deus nunca desperdiça as lágrimas dos Seus filhos: o consolo que recebemos dEle se torna ministério para feridos ao nosso redor.",
            keyPassages = listOf(
                TheologicalReferenceLink(47, 1, 3, "2 Coríntios 1:3", "Pai de misericórdias e Deus de toda consolação! É ele que nos conforta em toda a nossa tribulação."),
                TheologicalReferenceLink(23, 40, 1, "Isaías 40:1", "Consolai, consolai o meu povo, diz o vosso Deus."),
                TheologicalReferenceLink(19, 34, 18, "Salmos 34:18", "Perto está o Senhor dos que têm o coração quebrantado e salva os de espírito oprimido.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "juizo_mishpat_krisis",
            termPt = "Juízo Reto e Justiça Divina (Mishpat / Krisis)",
            category = "Escatologia",
            originalTerms = "מִשְׁפָּט (Mishpat) • κρίσις (Krisis)",
            strongCodes = listOf("H4941", "H8199", "G2920", "G2919"),
            summary = "O governo moral reto de Deus que defende o oprimido, expõe o mal e julgará o mundo com retidão perfeita por meio de Cristo.",
            biblicalTheology = "Na Bíblia, o juízo de Deus ('Mishpat', H4941; 'Krisis', G2920) é boa notícia para os injustiçados e alerta solene aos impenitentes: o mal não reinará para sempre. Para quem está em Cristo, o juízo condenatório já foi satisfeito na cruz ('nenhuma condenação há', Rm 8:1).",
            homileticalApplication = "Saber que o Juiz de toda a terra fará justiça nos liberta do desejo de vingança e nos chama a viver com integridade.",
            keyPassages = listOf(
                TheologicalReferenceLink(1, 18, 25, "Gênesis 18:25", "Não fará justiça o Juiz de toda a terra?"),
                TheologicalReferenceLink(45, 8, 1, "Romanos 8:1", "Agora, pois, já nenhuma condenação há para os que estão em Cristo Jesus."),
                TheologicalReferenceLink(58, 9, 27, "Hebreus 9:27", "Aos homens está ordenado morrerem uma só vez, vindo, depois disto, o juízo.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "cordeiro_seh_amnos",
            termPt = "O Cordeiro de Deus (Seh / Amnos / Arnion)",
            category = "Cristologia",
            originalTerms = "שֶׂה (Seh) • ἀμνός (Amnos) • ἀρνίον (Arnion)",
            strongCodes = listOf("H7716", "H3532", "G0286", "G0721"),
            summary = "Cristo como o sacrifício perfeito e sem defeito, prefigurado na Páscoa e em Isaías 53, que tira o pecado do mundo e reina no trono em Apocalipse.",
            biblicalTheology = "Da pergunta de Isaque ('Onde está o cordeiro para o holocausto?', Gn 22:7) ao sangue pascal no Êxodo (Êx 12) e ao Servo mudo de Isaías 53:7, toda a tipologia sacrificial culmina no anúncio de João Batista ('Eis o Cordeiro de Deus', Jo 1:29) e na adoração eterna ao Cordeiro vencedor em Apocalipse 5.",
            homileticalApplication = "Em Cristo, mansidão e soberania se encontram: Ele venceu o mal não esmagando pecadores, mas entregando-Se como Cordeiro por nós.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 1, 29, "João 1:29", "Eis o Cordeiro de Deus, que tira o pecado do mundo!"),
                TheologicalReferenceLink(66, 5, 12, "Apocalipse 5:12", "Digno é o Cordeiro que foi morto de receber o poder, e riqueza, e sabedoria, e força, e honra, e glória."),
                TheologicalReferenceLink(60, 1, 19, "1 Pedro 1:19", "Mas pelo precioso sangue, como de cordeiro sem defeito e sem mácula, o sangue de Cristo.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "pastor_raah_poimen",
            termPt = "O Bom Pastor e Cuidado Pastoral (Raah / Poimen)",
            category = "Cristologia",
            originalTerms = "רָעָה (Raah) • ποιμήν (Poimen)",
            strongCodes = listOf("H7462", "G4166", "G4165"),
            summary = "A liderança íntima, protetora e sacrificial de Deus em favor do Seu rebanho, revelada supremamente em Jesus, que dá a vida pelas ovelhas.",
            biblicalTheology = "Enquanto os falsos pastores de Ezequiel 34 exploravam o rebanho, Yahweh prometeu apascentar pessoalmente Suas ovelhas. Jesus cumpre essa promessa como 'o Bom Pastor' (Jo 10:11) e 'Supremo Pastor' (1Pe 5:4), conhecendo cada ovelha pelo nome e conduzindo-a em segurança.",
            homileticalApplication = "Descansamos seguros não porque somos fortes como ovelhas, mas porque pertencemos a um Pastor fiel que nunca dorme.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 23, 1, "Salmos 23:1", "O Senhor é o meu pastor; nada me faltará."),
                TheologicalReferenceLink(43, 10, 11, "João 10:11", "Eu sou o bom pastor. O bom pastor dá a vida pelas ovelhas."),
                TheologicalReferenceLink(26, 34, 15, "Ezequiel 34:15", "Eu mesmo apascentarei as minhas ovelhas e eu as farei repousar, diz o Senhor Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "servo_eved_doulos",
            termPt = "Servo Fiel e Ministério (Eved / Doulos / Diakonos)",
            category = "Vida Cristã & Aliança",
            originalTerms = "עֶבֶד (Eved) • δοῦλος (Doulos) • διάκονος (Diakonos)",
            strongCodes = listOf("H5650", "G1401", "G1249", "G1248"),
            summary = "A vocação honrosa de pertencer integralmente ao Senhor e servir ao próximo com abnegação, seguindo o padrão do Servo Sofredor.",
            biblicalTheology = "No AT, 'Eved Yahweh' (Servo do Senhor) é título de honra dado a Moisés, Davi e, supremamente, ao Messias em Isaías 42–53. No NT, os apóstolos apresentam-se com alegria como 'doulos' (servos comprados) de Cristo (Rm 1:1), redefinindo grandeza no Reino como serviço humilde (Mc 10:43-45).",
            homileticalApplication = "No Reino de Deus, o caminho para a verdadeira grandeza passa sempre pela toalha e pela bacia do serviço humilde.",
            keyPassages = listOf(
                TheologicalReferenceLink(41, 10, 45, "Marcos 10:45", "O próprio Filho do Homem não veio para ser servido, mas para servir e dar a sua vida em resgate por muitos."),
                TheologicalReferenceLink(50, 2, 7, "Filipenses 2:7", "Antes, a si mesmo se esvaziou, assumindo a forma de servo."),
                TheologicalReferenceLink(45, 1, 1, "Romanos 1:1", "Paulo, servo de Jesus Cristo, chamado para ser apóstolo, separado para o evangelho de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "coracao_lev_kardia",
            termPt = "Coração — Centro Moral e Espiritual (Lev / Kardia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "לֵב (Lev) • καρδία (Kardia)",
            strongCodes = listOf("H3820", "H3824", "G2588"),
            summary = "O núcleo mais profundo da pessoa humana — abrangendo mente, afeições, consciência e vontade — onde ocorre a verdadeira conversão a Deus.",
            biblicalTheology = "Na antropologia bíblica, 'Lev' (H3820) e 'Kardia' (G2588) não designam apenas emoções, mas o centro de comando do ser humano (Pv 4:23; Mt 15:19). Porque o coração caído é enganoso (Jr 17:9), a promessa central da Nova Aliança é a cirurgia espiritual de um novo coração (Ez 36:26).",
            homileticalApplication = "Deus não se satisfaz com religiosidade externa; Ele sonda e transforma o coração, de onde procedem todas as saídas da vida.",
            keyPassages = listOf(
                TheologicalReferenceLink(20, 4, 23, "Provérbios 4:23", "Sobre tudo o que se deve guardar, guarda o coração, porque dele procedem as fontes da vida."),
                TheologicalReferenceLink(26, 36, 26, "Ezequiel 36:26", "Dar-vos-ei coração novo e porei dentro de vós espírito novo."),
                TheologicalReferenceLink(40, 5, 8, "Mateus 5:8", "Bem-aventurados os limpos de coração, porque verão a Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "lei_torah_nomos",
            termPt = "Lei e Instrução Divina (Torah / Nomos)",
            category = "Doutrina & Deus",
            originalTerms = "תּוֹרָה (Torah) • νόμος (Nomos)",
            strongCodes = listOf("H8451", "G3551"),
            summary = "A instrução santa e boa de Deus que revela Seu caráter, expõe nossa necessidade de graça e aponta como pedagogo para Cristo.",
            biblicalTheology = "'Torah' (H8451) significa primariamente 'instrução, direção paterna' (Sl 19:7; 119:97). Embora a Lei não possa justificar o pecador caído (Rm 3:20), ela é santa e justa (Rm 7:12), cumprida perfeitamente por Cristo (Mt 5:17) e gravada no coração pelo Espírito na Nova Aliança.",
            homileticalApplication = "Não guardamos os mandamentos de Deus para conquistar salvação, mas porque, já salvos em Cristo, amamos a vontade do Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 19, 7, "Salmos 19:7", "A lei do Senhor é perfeita e restaura a alma; o testemunho do Senhor é fiel e dá sabedoria aos símplices."),
                TheologicalReferenceLink(40, 5, 17, "Mateus 5:17", "Não penseis que vim revogar a Lei ou os Profetas; não vim para revogar, vim para cumprir."),
                TheologicalReferenceLink(48, 3, 24, "Gálatas 3:24", "De maneira que a lei nos serviu de aio para nos conduzir a Cristo, a fim de que fôssemos justificados por fé.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "discipulado_mathetes",
            termPt = "Discipulado e Seguimento (Mathetes / Akoloutheo)",
            category = "Espírito & Igreja",
            originalTerms = "μαθητής (Mathetes) • ἀκολουθέω (Akoloutheo)",
            strongCodes = listOf("G3101", "G3100", "G0190"),
            summary = "Caminhar diariamente após Jesus como aprendiz submisso, negando a si mesmo para ser moldado à Sua imagem e fazer novos discípulos.",
            biblicalTheology = "'Mathetes' (G3101) não é apenas um aluno teórico, mas alguém que vincula sua vida inteira ao Mestre ('Akoloutheo' G0190 — seguir no mesmo caminho). Na Grande Comissão (Mt 28:19-20), fazer discípulos de todas as nações é a missão central da Igreja.",
            homileticalApplication = "Seguir a Cristo custa nossa autonomia, mas entrega em troca a alegria incomparável de caminhar com o Mestre vivo.",
            keyPassages = listOf(
                TheologicalReferenceLink(42, 9, 23, "Lucas 9:23", "Se alguém quer vir após mim, a si mesmo se negue, dia a dia tome a sua cruz e siga-me."),
                TheologicalReferenceLink(40, 28, 19, "Mateus 28:19", "Ide, portanto, fazei discípulos de todas as nações, batizando-os em nome do Pai, e do Filho, e do Espírito Santo."),
                TheologicalReferenceLink(43, 8, 31, "João 8:31", "Se vós permanecerdes na minha palavra, sois verdadeiramente meus discípulos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "promessa_epaggelia",
            termPt = "Promessa e Fidelidade de Deus (Epaggelia)",
            category = "Doutrina & Deus",
            originalTerms = "ἐπαγγελία (Epaggelia) • πιστός (Pistos)",
            strongCodes = listOf("G1860", "G1861", "G4103"),
            summary = "A palavra empenhada pelo Deus imutável que garante bênção, redenção e herança eterna, tendo em Cristo o seu 'Sim' e 'Amém' definitivo.",
            biblicalTheology = "Desde a promessa a Abraão (Gn 12:1-3) até a promessa do Espírito Santo (At 2:39), a história bíblica avança pela palavra fiel de Deus. Paulo resume: 'Quantas sejam as promessas de Deus, tantas têm nele o sim' (2Co 1:20).",
            homileticalApplication = "Quando as circunstâncias parecem contradizer o que Deus falou, nossa fé se apoia na integridade de quem prometeu.",
            keyPassages = listOf(
                TheologicalReferenceLink(47, 1, 20, "2 Coríntios 1:20", "Porque quantas são as promessas de Deus, tantas têm nele o sim; porquanto também por ele é o amém."),
                TheologicalReferenceLink(58, 10, 23, "Hebreus 10:23", "Guardemos firme a confissão da esperança, sem vacilar, pois quem fez a promessa é fiel."),
                TheologicalReferenceLink(61, 3, 9, "2 Pedro 3:9", "Não retarda o Senhor a sua promessa, como alguns a julgam demorada.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "soberania_providencia_kyrios",
            termPt = "Soberania e Senhorio de Cristo (Adonai / Kyrios)",
            category = "Cristologia",
            originalTerms = "יְהוָה (YHWH) • אֲדֹנָי (Adonai) • κύριος (Kyrios)",
            strongCodes = listOf("H0136", "H3068", "G2962", "G3841"),
            summary = "O domínio absoluto, sábio e bondoso do Deus Criador e de Jesus Cristo exaltado como Senhor sobre o universo, a história e a Igreja.",
            biblicalTheology = "A Septuaginta traduziu o nome pactual YHWH (H3068) por 'Kyrios' (G2962). Quando os primeiros cristãos confessavam 'Jesus é Senhor' (Rm 10:9; Fp 2:11), proclamavam Sua plena divindade e autoridade suprema sobre todos os poderes terrenos e celestiais.",
            homileticalApplication = "A soberania de Deus é o travesseiro de paz do crente: nada foge do controle sábio daquele que nos amou até a cruz.",
            keyPassages = listOf(
                TheologicalReferenceLink(50, 2, 11, "Filipenses 2:11", "E toda língua confesse que Jesus Cristo é Senhor, para glória de Deus Pai."),
                TheologicalReferenceLink(45, 8, 28, "Romanos 8:28", "Sabemos que todas as coisas cooperam para o bem daqueles que amam a Deus."),
                TheologicalReferenceLink(19, 103, 19, "Salmos 103:19", "Nos céus, estabeleceu o Senhor o seu trono, e o seu reino domina sobre tudo.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "sangue_dam_haima",
            termPt = "Sangue da Aliança e Purificação (Dam / Haima)",
            category = "Salvação (Soteriologia)",
            originalTerms = "דָּם (Dam) • αἷμα (Haima)",
            strongCodes = listOf("H1818", "G0129"),
            summary = "A vida entregue em sacrifício substitutivo que ratifica a aliança, purifica a consciência e assegura remissão definitiva de pecados.",
            biblicalTheology = "Desde Levítico 17:11 ('a vida da carne está no sangue') até o cálice da Nova Aliança, o sangue representa a vida entregue em lugar do culpado. O sangue de Cristo purifica de todo pecado (1Jo 1:7) e abre livre acesso ao Santo dos Santos (Hb 10:19).",
            homileticalApplication = "Nossa paz com Deus não repousa em mérito próprio, mas no valor eterno e suficiente do sangue de Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 9, 22, "Hebreus 9:22", "Sem derramamento de sangue, não há remissão."),
                TheologicalReferenceLink(62, 1, 7, "1 João 1:7", "O sangue de Jesus, seu Filho, nos purifica de todo pecado."),
                TheologicalReferenceLink(3, 17, 11, "Levítico 17:11", "Porque a vida da carne está no sangue; eu vo-lo tenho dado sobre o altar, para fazer expiação.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "bencao_berakah_eulogia",
            termPt = "Bênção e Bem-Aventurança (Berakah / Eulogia / Makarios)",
            category = "Vida Cristã & Aliança",
            originalTerms = "בְּרָכָה (Berakah) • εὐλογία (Eulogia) • μακάριος (Makarios)",
            strongCodes = listOf("H1293", "H1288", "G2129", "G2127", "G3107"),
            summary = "O favor vivificador e a presença aprovadora de Deus derramados sobre Seu povo em Cristo, capacitando-o a ser canal de bem às nações.",
            biblicalTheology = "Na Escritura, ser abençoado ('Berakah', H1293; 'Makarios', G3107) não equivale a prosperidade material automática, mas a desfrutar da presença e comunhão de Deus (Nm 6:24-26; Mt 5:3-12). Em Cristo já fomos abençoados com toda sorte de bênção espiritual (Ef 1:3).",
            homileticalApplication = "A maior bênção não são as dádivas passageiras, mas o próprio Doador que habita conosco em todas as estações.",
            keyPassages = listOf(
                TheologicalReferenceLink(49, 1, 3, "Efésios 1:3", "Que nos tem abençoado com toda sorte de bênção espiritual nas regiões celestiais em Cristo."),
                TheologicalReferenceLink(4, 6, 24, "Números 6:24", "O Senhor te abençoe e te guarde."),
                TheologicalReferenceLink(1, 12, 2, "Gênesis 12:2", "Abençoar-te-ei... sê tu uma bênção.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "louvor_halal_aineo",
            termPt = "Louvor e Ação de Graças (Halal / Tehillah / Eucharistia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "הָלַל (Halal) • תְּהִלָּה (Tehillah) • αἰνέω (Aineo)",
            strongCodes = listOf("H1984", "H8416", "H3034", "G0134", "G0136", "G2168"),
            summary = "A proclamação alegre e grata das perfeições e obras redentoras de Deus, que reorienta o coração do medo para a confiança.",
            biblicalTheology = "Do verbo hebraico 'Halal' (H1984 — brilhar, celebrar) nasce 'Aleluia' ('Louvai ao Senhor'). No Novo Testamento, o louvor e a ação de graças ('Eucharisteo', G2168) constituem o sacrifício contínuo dos lábios que confessam o nome de Cristo (Hb 13:15).",
            homileticalApplication = "Louvar a Deus no meio das provas declara que o caráter fiel do Senhor é maior do que qualquer circunstância adversa.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 150, 6, "Salmos 150:6", "Todo ser que respira louve ao Senhor. Aleluia!"),
                TheologicalReferenceLink(58, 13, 15, "Hebreus 13:15", "Por meio de Jesus, pois, ofereçamos a Deus, sempre, sacrifício de louvor."),
                TheologicalReferenceLink(52, 5, 18, "1 Tessalonicenses 5:18", "Em tudo, dai graças, porque esta é a vontade de Deus em Cristo Jesus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "sacrificio_zevach_thysia",
            termPt = "Sacrifício e Oferta Perfeita (Zevach / Olah / Thysia)",
            category = "Cristologia",
            originalTerms = "זֶבַח (Zevach) • עֹלָה (Olah) • θυσία (Thysia)",
            strongCodes = listOf("H2077", "H5930", "G2378", "G4376"),
            summary = "O sistema sacrificial do Antigo Testamento apontava para a oferta única e irrepetível de Cristo na cruz, que aperfeiçoou para sempre os santificados.",
            biblicalTheology = "Holocaustos ('Olah', H5930) e ofertas pacíficas ('Zevach', H2077) ensinavam que o pecado custa vida e que a comunhão com Deus exige entrega total. Hebreus 10 revela que Cristo cumpriu e encerrou os sacrifícios de animais oferecendo a Si mesmo uma só vez.",
            homileticalApplication = "Porque Cristo já apresentou o sacrifício definitivo pelo pecado, hoje oferecemos nossa vida como sacrifício vivo de gratidão.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 10, 12, "Hebreus 10:12", "Jesus, porém, tendo oferecido, para sempre, um único sacrifício pelos pecados, assentou-se à destra de Deus."),
                TheologicalReferenceLink(49, 5, 2, "Efésios 5:2", "Cristo nos amou e se entregou a si mesmo por nós, como oferta e sacrifício a Deus."),
                TheologicalReferenceLink(19, 51, 17, "Salmos 51:17", "Sacrifícios agradáveis a Deus são o espírito quebrantado.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "sacerdocio_kohen_hiereus",
            termPt = "Sacerdócio e Mediação de Cristo (Kohen / Archiereus)",
            category = "Cristologia",
            originalTerms = "כֹּהֵן (Kohen) • ἀρχιερεύς (Archiereus)",
            strongCodes = listOf("H3548", "G2409", "G0749"),
            summary = "Jesus Cristo é o Sumo Sacerdote eterno segundo a ordem de Melquisedeque, que intercede continuamente por nós diante do Pai.",
            biblicalTheology = "Enquanto os sacerdotes levíticos ('Kohen', H3548) eram mortais e pecadores, Jesus ('Archiereus', G0749) é santo, compassivo em nossas fraquezas e vive para sempre para interceder (Hb 4:14-16; 7:25). Por meio dEle, toda a Igreja se torna sacerdócio real (1Pe 2:9).",
            homileticalApplication = "Nunca precisamos nos aproximar de Deus com pavor ou intermediários humanos: temos um Sumo Sacerdote fiel junto ao trono da graça.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 4, 14, "Hebreus 4:14", "Tendo, pois, a Jesus, o Filho de Deus, como grande sumo sacerdote... conservemos firmes a nossa confissão."),
                TheologicalReferenceLink(58, 7, 25, "Hebreus 7:25", "Pode salvar totalmente os que por ele se chegam a Deus, vivendo sempre para interceder por eles."),
                TheologicalReferenceLink(60, 2, 9, "1 Pedro 2:9", "Vós, porém, sois raça eleita, sacerdócio real, nação santa.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "templo_hekal_naos",
            termPt = "Templo e Habitação de Deus (Mishkan / Naos)",
            category = "Espírito & Igreja",
            originalTerms = "מִשְׁכָּן (Mishkan) • הֵיכָל (Hekal) • ναός (Naos)",
            strongCodes = listOf("H1964", "H4908", "G3485", "G2411"),
            summary = "O lugar da presença manifesta de Deus com a humanidade — do Éden e Tabernáculo ao corpo de Cristo, à Igreja e à Nova Jerusalém.",
            biblicalTheology = "Jesus identificou Seu próprio corpo como o verdadeiro Templo (Jo 2:19-21). Após Pentecostes, 'Naos' (G3485 — o santuário interior) passa a designar tanto a comunidade dos crentes quanto o corpo de cada cristão habitado pelo Espírito Santo (1Co 3:16; 6:19).",
            homileticalApplication = "Onde quer que o crente esteja, ele carrega a presença santa do Espírito — chamado a honrar a Deus com mente e corpo.",
            keyPassages = listOf(
                TheologicalReferenceLink(46, 6, 19, "1 Coríntios 6:19", "Acaso, não sabeis que o vosso corpo é santuário do Espírito Santo, que está em vós?"),
                TheologicalReferenceLink(49, 2, 21, "Efésios 2:21", "No qual todo o edifício, bem ajustado, cresce para santuário dedicado ao Senhor."),
                TheologicalReferenceLink(66, 21, 22, "Apocalipse 21:22", "Nela, não vi santuário, porque o seu santuário é o Senhor, o Deus Todo-Poderoso, e o Cordeiro.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "profecia_navi_prophetes",
            termPt = "Profecia e Revelação Divina (Navi / Prophetes)",
            category = "Doutrina & Deus",
            originalTerms = "נָבִיא (Navi) • προφήτης (Prophetes)",
            strongCodes = listOf("H5030", "H5012", "G4396", "G4394"),
            summary = "Falar fielmente em nome de Deus, confrontando o pecado, chamando ao arrependimento e anunciando o cumprimento redentor em Cristo.",
            biblicalTheology = "Na Bíblia, o profeta ('Navi', H5030; 'Prophetes', G4396) é antes de tudo porta-voz da aliança de Deus, não mero adivinho do futuro. Toda a profecia bíblica converge para o testemunho de Jesus (Ap 19:10; Hb 1:1-2) e visa edificação, exortação e consolo.",
            homileticalApplication = "Toda palavra profética genuína submete-se à autoridade final das Escrituras e exalta o senhorio de Jesus Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(61, 1, 21, "2 Pedro 1:21", "Homens santos falaram da parte de Deus, movidos pelo Espírito Santo."),
                TheologicalReferenceLink(66, 19, 10, "Apocalipse 19:10", "Pois o testemunho de Jesus é o espírito da profecia."),
                TheologicalReferenceLink(46, 14, 3, "1 Coríntios 14:3", "Mas o que profetiza fala aos homens, edificando, exortando e consolando.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "obediencia_shama_hypakoe",
            termPt = "Obediência da Fé (Shema / Hypakoe)",
            category = "Vida Cristã & Aliança",
            originalTerms = "שָׁמַע (Shama) • ὑπακοή (Hypakoe)",
            strongCodes = listOf("H8085", "G5218", "G5219"),
            summary = "A resposta amorosa e prática de quem ouve atentamente a Palavra de Deus e se submete alegremente à vontade do Pai.",
            biblicalTheology = "Tanto 'Shama' (H8085 — ouvir para obedecer) quanto 'Hypakoe' (G5218 — colocar-se debaixo da escuta) unem audição e ação. Cristo nos salvou por Sua obediência perfeita até a cruz (Rm 5:19) e nos chama à 'obediência por fé' (Rm 1:5; Jo 14:15).",
            homileticalApplication = "Obedecer a Cristo não é legalismo frio, mas a linguagem mais autêntica do amor de quem conhece a bondade do Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 14, 15, "João 14:15", "Se me amais, guardareis os meus mandamentos."),
                TheologicalReferenceLink(45, 5, 19, "Romanos 5:19", "Pela obediência de um só, muitos se tornarão justos."),
                TheologicalReferenceLink(9, 15, 22, "1 Samuel 15:22", "Eis que o obedecer é melhor do que o sacrificar.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "adocao_huiothesia",
            termPt = "Adoção como Filhos de Deus (Huiothesia)",
            category = "Salvação (Soteriologia)",
            originalTerms = "υἱοθεσία (Huiothesia) • τέκνον (Teknon)",
            strongCodes = listOf("G5206", "G5043"),
            summary = "O ato gracioso pelo qual Deus não apenas nos absolve no tribunal, mas nos recebe em Sua família como filhos amados e co-herdeiros com Cristo.",
            biblicalTheology = "'Huiothesia' (G5206 — constituição legal de filho com plenos direitos de herança) é o ápice da graça redentora (Rm 8:15; Gl 4:5-7). O Espírito Santo testifica ao nosso coração que podemos chamar o Criador do universo de 'Aba, Pai'.",
            homileticalApplication = "Não servimos a Deus como escravos temerosos tentando evitar punição, mas como filhos seguros no amor irrevogável do Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 8, 15, "Romanos 8:15", "Recebestes o espírito de adoção, baseados no qual clamamos: Aba, Pai."),
                TheologicalReferenceLink(48, 4, 5, "Gálatas 4:5", "Para resgatar os que estavam sob a lei, a fim de que recebêssemos a adoção de filhos."),
                TheologicalReferenceLink(62, 3, 1, "1 João 3:1", "Vede que grande amor nos tem concedido o Pai, a ponto de sermos chamados filhos de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "regeneracao_paliggenesia",
            termPt = "Regeneração e Novo Nascimento (Paliggenesia)",
            category = "Salvação (Soteriologia)",
            originalTerms = "παλιγγενεσία (Paliggenesia) • ἀναγεννάω (Anagennao)",
            strongCodes = listOf("G3824", "G0313"),
            summary = "A obra soberana do Espírito Santo que concede vida espiritual nova ao pecador morto em delitos, fazendo-o nascer de novo do alto.",
            biblicalTheology = "Jesus declarou a Nicodemos que entrar no Reino exige nascer de novo 'da água e do Espírito' (Jo 3:3-5), cumprindo a promessa de Ezequiel 36:25-27. Em Tito 3:5, 'Paliggenesia' (G3824) descreve esse lavar regenerador operado pela pura misericórdia de Deus.",
            homileticalApplication = "A fé cristã não começa com reforma moral externa, mas com o milagre interior de uma nova vida gerada pelo Espírito.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 3, 3, "João 3:3", "Se alguém não nascer de novo, não pode ver o reino de Deus."),
                TheologicalReferenceLink(56, 3, 5, "Tito 3:5", "Salvou-nos mediante o lavar regenerador e renovador do Espírito Santo."),
                TheologicalReferenceLink(60, 1, 23, "1 Pedro 1:23", "Pois fostes regenerados não de semente corruptível, mas de incorruptível, mediante a palavra de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "heranca_nachalah_kleronomia",
            termPt = "Herança Eterna e Possessão (Nachalah / Kleronomia)",
            category = "Escatologia",
            originalTerms = "נַחֲלָה (Nachalah) • κληρονομία (Kleronomia)",
            strongCodes = listOf("H5159", "G2817", "G2818"),
            summary = "A porção incorruptível reservada nos céus para os filhos de Deus — cuja riqueza suprema é o próprio Senhor e a criação renovada.",
            biblicalTheology = "A terra prometida ('Nachalah', H5159) apontava para uma realidade ainda maior: o próprio Senhor é a herança do Seu povo (Sl 16:5). No Novo Testamento, o Espírito Santo é o penhor ('arrabon') que garante nossa herança incorruptível em Cristo (Ef 1:14; 1Pe 1:4).",
            homileticalApplication = "Quem possui uma herança eterna garantida em Cristo pode viver com generosidade e desapego diante dos bens passageiros deste mundo.",
            keyPassages = listOf(
                TheologicalReferenceLink(60, 1, 4, "1 Pedro 1:4", "Para uma herança incorruptível, sem mácula, imarcescível, reservada nos céus para vós outros."),
                TheologicalReferenceLink(49, 1, 14, "Efésios 1:14", "O qual é o penhor da nossa herança, até ao resgate da sua propriedade."),
                TheologicalReferenceLink(19, 16, 5, "Salmos 16:5", "O Senhor é a porção da minha herança e o meu cálice.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "misterio_raz_mysterion",
            termPt = "Mistério Revelado do Evangelho (Raz / Mysterion)",
            category = "Doutrina & Deus",
            originalTerms = "רָז (Raz) • μυστήριον (Mysterion)",
            strongCodes = listOf("H7328", "G3466"),
            summary = "O plano redentor de Deus outrora oculto nas eras passadas e agora plenamente revelado em Cristo para judeus e gentios.",
            biblicalTheology = "Na Bíblia, 'Mysterion' (G3466) não significa um enigma indecifrável, mas uma verdade divina impossível de descobrir pela razão humana que Deus graciosamente revelou no Evangelho: Cristo em nós, a esperança da glória (Cl 1:26-27; Ef 3:3-6).",
            homileticalApplication = "A sabedoria do Evangelho nos enche de humildade e admiração: conhecemos a Deus porque Ele escolheu Se revelar em Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(51, 1, 27, "Colossenses 1:27", "A riqueza da glória deste mistério entre os gentios, isto é, Cristo em vós, a esperança da glória."),
                TheologicalReferenceLink(49, 3, 6, "Efésios 3:6", "A saber, que os gentios são co-herdeiros, membros do mesmo corpo e co-participantes da promessa em Cristo."),
                TheologicalReferenceLink(45, 16, 25, "Romanos 16:25", "Segundo a revelação do mistério guardado em silêncio nos tempos eternos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "autoridade_exousia_dynamis",
            termPt = "Poder e Autoridade Divina (Koach / Dynamis / Exousia)",
            category = "Doutrina & Deus",
            originalTerms = "כֹּחַ (Koach) • δύναμις (Dynamis) • ἐξουσία (Exousia)",
            strongCodes = listOf("H3581", "G1849", "G1411"),
            summary = "A soberania legítima ('Exousia') e a força eficaz ('Dynamis') de Deus manifestadas na criação, na ressurreição de Cristo e no fortalecimento da Igreja.",
            biblicalTheology = "Enquanto 'Exousia' (G1849) expressa o direito legítimo de governar ('toda autoridade me foi dada', Mt 28:18), 'Dynamis' (G1411) indica poder operante em ação — o mesmo poder que ressuscitou Cristo dentre os mortos opera em favor dos que creem (Ef 1:19-20).",
            homileticalApplication = "Nossa fraqueza não limita a obra de Deus, pois o poder do Evangelho manifesta sua perfeição justamente quando dependemos de Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(40, 28, 18, "Mateus 28:18", "Toda a autoridade me foi dada no céu e na terra."),
                TheologicalReferenceLink(49, 1, 19, "Efésios 1:19", "Qual a suprema grandeza do seu poder para com os que cremos."),
                TheologicalReferenceLink(47, 12, 9, "2 Coríntios 12:9", "Porque o poder se aperfeiçoa na fraqueza.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "testemunho_edut_martyria",
            termPt = "Testemunho Fiel e Missão (Edut / Martyria)",
            category = "Espírito & Igreja",
            originalTerms = "עֵדוּת (Edut) • μαρτυρία (Martyria) • μάρτυς (Martys)",
            strongCodes = listOf("H5715", "G3141", "G3144", "G3140"),
            summary = "Atestar com palavras e vida fiel a realidade histórica e transformadora de Jesus Cristo morto e ressurreto.",
            biblicalTheology = "'Martys' (G3144) designava originalmente a testemunha ocular em um tribunal; pelo preço pago pelos primeiros cristãos, originou o termo 'mártir'. Capacitados pelo Espírito Santo (At 1:8), somos testemunhas do que Cristo fez e da Sua Palavra fiel.",
            homileticalApplication = "Testemunhar não exige retórica impecável, mas fidelidade corajosa em apontar para quem Cristo é e o que Ele realizou.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 1, 8, "Atos 1:8", "Recebereis poder, ao descer sobre vós o Espírito Santo, e sereis minhas testemunhas."),
                TheologicalReferenceLink(66, 12, 11, "Apocalipse 12:11", "Eles, pois, o venceram por causa do sangue do Cordeiro e por causa da palavra do testemunho que deram."),
                TheologicalReferenceLink(62, 5, 11, "1 João 5:11", "E o testemunho é este: que Deus nos deu a vida eterna; e esta vida está no seu Filho.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "batismo_baptizo",
            termPt = "Batismo e União com Cristo (Baptisma)",
            category = "Espírito & Igreja",
            originalTerms = "βάπτισμα (Baptisma) • βαπτίζω (Baptizo)",
            strongCodes = listOf("G0908", "G0907"),
            summary = "O sinal visível da Nova Aliança que proclama nossa união com Cristo em Sua morte, sepultamento e ressurreição para novidade de vida.",
            biblicalTheology = "Ordenado pelo Cristo ressurreto em nome do Pai, do Filho e do Espírito Santo (Mt 28:19), o batismo ('Baptisma', G0908) retrata a purificação do pecado, a identificação pública com o corpo de Cristo e o sepultamento da velha vida (Rm 6:3-4; Gl 3:27).",
            homileticalApplication = "O batismo lembra ao cristão sua nova identidade: fomos sepultados com Cristo para o pecado e ressuscitados para viver para Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 6, 4, "Romanos 6:4", "Fomos, pois, sepultados com ele na morte pelo batismo; para que... andemos nós em novidade de vida."),
                TheologicalReferenceLink(40, 28, 19, "Mateus 28:19", "Batizando-os em nome do Pai, e do Filho, e do Espírito Santo."),
                TheologicalReferenceLink(48, 3, 27, "Gálatas 3:27", "Porque todos quantos fostes batizados em Cristo de Cristo vos revestistes.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "ceia_pao_da_vida",
            termPt = "Pão da Vida e Ceia do Senhor (Lechem / Artos / Deipnon)",
            category = "Espírito & Igreja",
            originalTerms = "לֶחֶם (Lechem) • ἄρτος (Artos) • δεῖπνον (Deipnon)",
            strongCodes = listOf("H3899", "G0740", "G1173"),
            summary = "Cristo como o verdadeiro sustento espiritual que desceu do céu, celebrado na Ceia do Senhor em memória da cruz e em expectativa da Sua volta.",
            biblicalTheology = "Cumprindo o maná do deserto (Êx 16), Jesus se declara 'o pão da vida' (Jo 6:35). Na Ceia do Senhor (1Co 11:23-26), o pão partido e o cálice proclamam a morte substitutiva do Senhor até que Ele venha e selam a unidade da Igreja como um só corpo.",
            homileticalApplication = "À mesa do Senhor olhamos para trás com gratidão pela cruz, para dentro com exame sincero e para frente com esperança no banquete eterno.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 6, 35, "João 6:35", "Eu sou o pão da vida; o que vem a mim jamais terá fome."),
                TheologicalReferenceLink(46, 11, 26, "1 Coríntios 11:26", "Todas as vezes que comerdes este pão e beberdes o cálice, anunciais a morte do Senhor, até que ele venha."),
                TheologicalReferenceLink(42, 22, 19, "Lucas 22:19", "Isto é o meu corpo oferecido por vós; fazei isto em memória de mim.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "jejum_tsom_nesteia",
            termPt = "Jejum e Consagração (Tsom / Nesteia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "צוֹם (Tsom) • νηστεία (Nesteia)",
            strongCodes = listOf("H6685", "H6684", "G3521", "G3522"),
            summary = "Abstinência voluntária diante de Deus para humilhar a alma, intensificar a oração e expressar fome espiritual mais profunda pelo Senhor.",
            biblicalTheology = "Os profetas e Jesus confrontam o jejum hipócrita ou manipulador (Is 58:3-7; Mt 6:16-18): o verdadeiro jejum ('Tsom', H6685; 'Nesteia', G3521) acompanha arrependimento sincero, busca de direção divina e prática concreta de justiça e misericórdia.",
            homileticalApplication = "Jejuar não obriga Deus a agir; antes, silencia nossos apetites imediatos para despertar nossa dependência da Palavra e da presença do Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(40, 6, 17, "Mateus 6:17", "Tu, porém, quando jejuares, unge a cabeça e lava o rosto, com o fim de não parecer aos homens que jejuas."),
                TheologicalReferenceLink(23, 58, 6, "Isaías 58:6", "Porventura, não é este o jejum que escolhi: que soltes as ligaduras da impiedade?"),
                TheologicalReferenceLink(29, 2, 12, "Joel 2:12", "Convertei-vos a mim de todo o vosso coração; e isso com jejuns, com choro e com pranto.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "cura_rapha_iaomai",
            termPt = "Cura e Restauração Divina (Rapha / Iaomai)",
            category = "Doutrina & Deus",
            originalTerms = "רָפָא (Rapha) • ἰάομαι (Iaomai)",
            strongCodes = listOf("H7495", "G2390", "G2323"),
            summary = "A ação compassiva de Deus que restaura a integridade física, emocional e espiritual, tendo seu centro na cura do pecado conquistada na cruz.",
            biblicalTheology = "Yahweh revela-Se como 'o Senhor que te sara' (Êx 15:26). As curas operadas por Jesus nos Evangelhos são sinais visíveis da chegada do Reino de Deus e antecipam a restauração completa do corpo e da criação na ressurreição (Is 53:5; 1Pe 2:24; Ap 21:4).",
            homileticalApplication = "Oramos com fé pela cura hoje sabendo que, em Cristo, a cura mais profunda — o perdão dos pecados e a ressurreição futura — já está garantida.",
            keyPassages = listOf(
                TheologicalReferenceLink(60, 2, 24, "1 Pedro 2:24", "Pelas suas chagas, fostes sarados."),
                TheologicalReferenceLink(19, 103, 3, "Salmos 103:3", "Ele é quem perdoa todas as tuas iniquidades; quem sara todas as tuas enfermidades."),
                TheologicalReferenceLink(2, 15, 26, "Êxodo 15:26", "Porque eu sou o Senhor, que te sara.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "liberdade_padah_eleutheria",
            termPt = "Liberdade Cristã e Livramento (Padah / Eleutheria)",
            category = "Salvação (Soteriologia)",
            originalTerms = "פָּדָה (Padah) • ἐλευθερία (Eleutheria)",
            strongCodes = listOf("H6299", "G1657", "G1659"),
            summary = "A alforria espiritual conquistada por Cristo que liberta o crente da condenação da lei, do poder escravizador do pecado e do medo da morte.",
            biblicalTheology = "A liberdade cristã ('Eleutheria', G1657) nunca é licença para o egoísmo (Gl 5:13), mas a capacidade dada pelo Espírito de amar a Deus e servir ao próximo sem a escravidão do pecado nem da culpa (Jo 8:36; 2Co 3:17).",
            homileticalApplication = "Verdadeira liberdade não é fazer o que nossos impulsos exigem, mas ser livre em Cristo para viver o propósito para o qual fomos criados.",
            keyPassages = listOf(
                TheologicalReferenceLink(48, 5, 1, "Gálatas 5:1", "Para a liberdade foi que Cristo nos libertou. Permanecei, pois, firmes."),
                TheologicalReferenceLink(43, 8, 36, "João 8:36", "Se, pois, o Filho vos libertar, verdadeiramente sereis livres."),
                TheologicalReferenceLink(47, 3, 17, "2 Coríntios 3:17", "Onde está o Espírito do Senhor, aí há liberdade.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "ira_santa_orge",
            termPt = "Ira Santa de Deus (Af / Orge)",
            category = "Doutrina & Deus",
            originalTerms = "אַף (Af) • ὀργή (Orge)",
            strongCodes = listOf("H2534", "G3709"),
            summary = "A oposição santa, justa e constante do caráter de Deus contra todo mal, injustiça e idolatria — plenamente satisfeita por Cristo em favor dos que creem.",
            biblicalTheology = "Longe de ser um descontrole emocional, a ira divina ('Orge', G3709) é o avesso inseparável do Seu amor pela justiça e pela dignidade da criação (Rm 1:18). Na cruz, Jesus bebeu o cálice dessa ira justa em nosso lugar para nos livrar da ira vindoura (1Ts 1:10; Rm 5:9).",
            homileticalApplication = "A seriedade da ira de Deus revela quão sério é o pecado e quão imensurável foi o amor de Cristo ao assumir nosso lugar na cruz.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 5, 9, "Romanos 5:9", "Justificados agora pelo seu sangue, seremos por ele salvos da ira."),
                TheologicalReferenceLink(45, 1, 18, "Romanos 1:18", "A ira de Deus se revela do céu contra toda impiedade e perversão dos homens."),
                TheologicalReferenceLink(43, 3, 36, "João 3:36", "Por isso, quem crê no Filho tem a vida eterna.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "rocha_tsur_petra",
            termPt = "A Rocha Inabalável e Refúgio (Tsur / Petra)",
            category = "Doutrina & Deus",
            originalTerms = "צוּר (Tsur) • πέτρα (Petra)",
            strongCodes = listOf("H6697", "H5553", "G4073"),
            summary = "A imutabilidade, proteção inexpugnável e fidelidade absoluta de Deus como fundamento seguro em meio às tempestades da vida.",
            biblicalTheology = "No Antigo Testamento, 'Tsur' (H6697 — penhasco, rocha) é um dos nomes mais ricos de Deus (Dt 32:4; Sl 18:2). Paulo identifica a rocha espiritual que supria água a Israel no deserto como tipo direto de Cristo (1Co 10:4), a pedra angular sobre a qual edificamos nossa fé.",
            homileticalApplication = "Quando tudo ao redor parece instável, firmar nossa vida na Palavra de Cristo garante um alicerce que nenhuma tempestade abala.",
            keyPassages = listOf(
                TheologicalReferenceLink(5, 32, 4, "Deuteronômio 32:4", "Eis a Rocha! Suas obras são perfeitas, porque todos os seus caminhos são juízo."),
                TheologicalReferenceLink(46, 10, 4, "1 Coríntios 10:4", "Bebiam de uma pedra espiritual que os seguia. E a pedra era Cristo."),
                TheologicalReferenceLink(19, 18, 2, "Salmos 18:2", "O Senhor é a minha rocha, a minha cidadela, o meu libertador.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "fogo_esh_pyr",
            termPt = "Fogo Purificador e Presença Santa (Esh / Pyr)",
            category = "Doutrina & Deus",
            originalTerms = "אֵשׁ (Esh) • πῦρ (Pyr)",
            strongCodes = listOf("H0784", "G4442"),
            summary = "Símbolo da santidade majestosa de Deus que simultaneamente consome a impureza, purifica o ouro da fé e manifesta a presença do Espírito.",
            biblicalTheology = "Da sarça ardente que não se consumia (Êx 3:2) e da coluna de fogo no deserto às línguas de fogo em Pentecostes (At 2:3), o fogo bíblico ('Esh', H0784; 'Pyr', G4442) revela tanto o juízo contra o pecado quanto a ação refinadora do Espírito na Igreja.",
            homileticalApplication = "O fogo de Deus não visa destruir Seus filhos, mas consumir as escórias do pecado para que nossa fé brilhe como ouro purificado.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 12, 29, "Hebreus 12:29", "Porque o nosso Deus é fogo consumidor."),
                TheologicalReferenceLink(44, 2, 3, "Atos 2:3", "E apareceram, distribuídas entre eles, línguas, como de fogo, e pousou uma sobre cada um deles."),
                TheologicalReferenceLink(39, 3, 2, "Malaquias 3:2", "Porque ele é como o fogo do ourives.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "agua_viva_mayim_hydor",
            termPt = "Água Viva e Refrigério do Espírito (Mayim / Hydor)",
            category = "Espírito & Igreja",
            originalTerms = "מַיִם (Mayim) • ὕδωρ (Hydor)",
            strongCodes = listOf("H4325", "G5204"),
            summary = "A plenitude vivificante do Espírito Santo oferecida gratuitamente por Cristo para saciar a sede mais profunda da alma humana.",
            biblicalTheology = "Em terras áridas, água corrente significa vida. Os profetas anunciaram rios de água viva fluindo do santuário (Ez 47; Zc 14:8), e Jesus declarou que quem crê nEle recebe o Espírito como fonte que jorra para a vida eterna (Jo 4:14; 7:37-39; Ap 22:17).",
            homileticalApplication = "Nenhuma fonte passageira deste mundo consegue saciar a sede da alma; somente Cristo oferece a água viva que renova por dentro.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 7, 38, "João 7:38", "Quem crer em mim, como diz a Escritura, do seu interior fluirão rios de água viva."),
                TheologicalReferenceLink(43, 4, 14, "João 4:14", "Aquele, porém, que beber da água que eu lhe der nunca mais terá sede."),
                TheologicalReferenceLink(66, 22, 17, "Apocalipse 22:17", "Quem tem sede venha, e quem quiser receba de graça a água da vida.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "noiva_do_cordeiro_nymphe",
            termPt = "A Noiva do Cordeiro e União Pactual (Kallah / Nymphe)",
            category = "Escatologia",
            originalTerms = "כַּלָּה (Kallah) • νύμφη (Nymphe)",
            strongCodes = listOf("H3618", "G3565", "G3566"),
            summary = "A relação íntima, fiel e eterna de amor pactual entre Cristo, o Noivo celestial, e Sua Igreja redimida e purificada.",
            biblicalTheology = "No Antigo Testamento, Deus retrata Sua aliança com Israel em linguagem esponsal (Is 62:5; Os 2:19). No Novo Testamento, Cristo ama e santifica a Igreja como Sua Noiva (Ef 5:25-27), culminando nas bodas eternas do Cordeiro na Nova Jerusalém (Ap 19:7; 21:2).",
            homileticalApplication = "A Igreja é amada com zelo fiel por Cristo — chamada a guardar pureza de devoção enquanto aguarda o encontro face a face com o Noivo.",
            keyPassages = listOf(
                TheologicalReferenceLink(66, 19, 7, "Apocalipse 19:7", "Porque são chegadas as bodas do Cordeiro, cuja esposa a si mesma já se ataviou."),
                TheologicalReferenceLink(49, 5, 25, "Efésios 5:25", "Como também Cristo amou a igreja e a si mesmo se entregou por ela."),
                TheologicalReferenceLink(23, 62, 5, "Isaías 62:5", "Como o noivo se alegra da noiva, assim de ti se alegrará o teu Deus.")
            )
        )
    )

    val extraKeyVerses: List<DailyVerseShowcase> = listOf(
        DailyVerseShowcase(
            bookId = 1, chapter = 1, verse = 1,
            referenceLabel = "Gênesis 1:1",
            defaultTextPt = "No princípio, criou Deus os céus e a terra.",
            originalWord = "בָּרָא",
            transliteration = "Bara",
            strongCode = "H1254",
            originalMeaning = "Criar do nada pelo poder soberano exclusivo de Deus",
            reflectionPt = "A Escritura abre estabelecendo que o universo não é eterno nem fruto do acaso, mas obra intencional do Deus pessoal e soberano."
        ),
        DailyVerseShowcase(
            bookId = 1, chapter = 1, verse = 27,
            referenceLabel = "Gênesis 1:27",
            defaultTextPt = "Criou Deus, pois, o homem à sua imagem, à imagem de Deus o criou.",
            originalWord = "צֶלֶם",
            transliteration = "Tselem",
            strongCode = "H6754",
            originalMeaning = "Imagem, representação viva e dignidade relacional diante do Criador",
            reflectionPt = "Todo ser humano possui dignidade inalienável por portar a imagem de Deus, restaurada perfeitamente em Cristo."
        ),
        DailyVerseShowcase(
            bookId = 1, chapter = 3, verse = 15,
            referenceLabel = "Gênesis 3:15",
            defaultTextPt = "Porei inimizade entre ti e a mulher, entre a tua descendência e o seu descendente. Este te ferirá a cabeça.",
            originalWord = "זֶרַע",
            transliteration = "Zera",
            strongCode = "H2233",
            originalMeaning = "Descendência, semente prometida que esmagará a serpente",
            reflectionPt = "No próprio cenário da Queda ecoa o Protoevangelho: Deus anuncia o Redentor que vencerá o pecado e Satanás através da cruz."
        ),
        DailyVerseShowcase(
            bookId = 1, chapter = 15, verse = 6,
            referenceLabel = "Gênesis 15:6",
            defaultTextPt = "Ele creu no Senhor, e isso lhe foi imputado para justiça.",
            originalWord = "חָשַׁב",
            transliteration = "Chashav",
            strongCode = "H2803",
            originalMeaning = "Creditar, imputar judicialmente na conta de alguém",
            reflectionPt = "Antes mesmo da Lei do Sinai, a justificação já era pela fé: Deus credita justiça ao pecador que confia em Sua promessa."
        ),
        DailyVerseShowcase(
            bookId = 2, chapter = 3, verse = 14,
            referenceLabel = "Êxodo 3:14",
            defaultTextPt = "Disse Deus a Moisés: EU SOU O QUE SOU.",
            originalWord = "אֶהְיֶה",
            transliteration = "Ehyeh",
            strongCode = "H1961",
            originalMeaning = "Autoexistência eterna e presença ativa fiel ao Seu povo",
            reflectionPt = "O Deus da sarça ardente não depende de ninguém; Ele é eternamente fiel, suficiente e presente para libertar o Seu povo."
        ),
        DailyVerseShowcase(
            bookId = 5, chapter = 6, verse = 4,
            referenceLabel = "Deuteronômio 6:4",
            defaultTextPt = "Ouve, Israel, o Senhor, nosso Deus, é o único Senhor.",
            originalWord = "שָׁמַע",
            transliteration = "Shema",
            strongCode = "H8085",
            originalMeaning = "Ouvir com atenção reverente que produz obediência amorosa",
            reflectionPt = "A confissão central de Israel une monoteísmo e devoção integral: ouvir a Deus na Bíblia significa responder-Lhe com amor obediente."
        ),
        DailyVerseShowcase(
            bookId = 6, chapter = 1, verse = 9,
            referenceLabel = "Josué 1:9",
            defaultTextPt = "Não to mandei eu? Sê forte e corajoso; não temas, nem te espantes, porque o Senhor, teu Deus, é contigo.",
            originalWord = "חָזַק",
            transliteration = "Chazaq",
            strongCode = "H2388",
            originalMeaning = "Firmar-se com vigor e coragem sustentados pela presença divina",
            reflectionPt = "A coragem bíblica não nasce de autoconfiança psicológica, mas da promessa garantida de que o Senhor caminha conosco."
        ),
        DailyVerseShowcase(
            bookId = 18, chapter = 19, verse = 25,
            referenceLabel = "Jó 19:25",
            defaultTextPt = "Porque eu sei que o meu Redentor vive e por fim se levantará sobre a terra.",
            originalWord = "גָּאַל",
            transliteration = "Goel",
            strongCode = "H1350",
            originalMeaning = "Parente Remidor que assume a causa e resgata o oprimido",
            reflectionPt = "Mesmo no abismo do sofrimento sem respostas imediatas, a fé enxerga o Redentor vivo que vindicará os Seus no último dia."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 1, verse = 2,
            referenceLabel = "Salmos 1:2",
            defaultTextPt = "Antes, o seu prazer está na lei do Senhor, e na sua lei medita de dia e de noite.",
            originalWord = "הָגָה",
            transliteration = "Hagah",
            strongCode = "H1897",
            originalMeaning = "Murmurar, ruminar profundamente a Palavra com deleite",
            reflectionPt = "A estabilidade espiritual do justo nasce do prazer constante em absorver e aplicar a Palavra de Deus no cotidiano."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 27, verse = 1,
            referenceLabel = "Salmos 27:1",
            defaultTextPt = "O Senhor é a minha luz e a minha salvação; de quem terei medo?",
            originalWord = "אוֹר",
            transliteration = "Or",
            strongCode = "H0216",
            originalMeaning = "Luz reveladora que afasta a escuridão e guia com segurança",
            reflectionPt = "Quando o próprio Senhor é nossa luz e fortaleza, o temor dos homens perde o poder de paralisar o coração."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 34, verse = 18,
            referenceLabel = "Salmos 34:18",
            defaultTextPt = "Perto está o Senhor dos que têm o coração quebrantado e salva os de espírito oprimido.",
            originalWord = "שָׁבַר",
            transliteration = "Shavar",
            strongCode = "H7665",
            originalMeaning = "Quebrantado, desprovido de orgulho, carente de graça",
            reflectionPt = "Deus não se distancia da nossa dor nem do nosso quebrantamento; Ele se aproxima justamente quando reconhecemos nossa fragilidade."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 46, verse = 1,
            referenceLabel = "Salmos 46:1",
            defaultTextPt = "Deus é o nosso refúgio e fortaleza, socorro bem presente nas tribulações.",
            originalWord = "מַחֲסֶה",
            transliteration = "Machaseh",
            strongCode = "H4268",
            originalMeaning = "Abrigo seguro contra tempestades, refúgio inabalável",
            reflectionPt = "A segurança do povo de Deus não depende da ausência de crises, mas da presença imediata do Altíssimo no meio delas."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 51, verse = 10,
            referenceLabel = "Salmos 51:10",
            defaultTextPt = "Cria em mim, ó Deus, um coração puro e renova dentro de mim um espírito inabalável.",
            originalWord = "בָּרָא",
            transliteration = "Bara",
            strongCode = "H1254",
            originalMeaning = "Ato criador exclusivo de Deus operando regeneração interior",
            reflectionPt = "Davi reconhece que apenas um milagre criador da graça — nunca mero esforço moral — pode purificar e renovar o coração humano."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 91, verse = 1,
            referenceLabel = "Salmos 91:1",
            defaultTextPt = "O que habita no esconderijo do Altíssimo e descansa à sombra do Onipotente...",
            originalWord = "סֵתֶר",
            transliteration = "Seter",
            strongCode = "H5643",
            originalMeaning = "Lugar secreto de comunhão íntima e proteção pactual",
            reflectionPt = "A proteção prometida no Salmo 91 não é um talismã místico, mas o fruto de habitar em comunhão diária e confiança no Altíssimo."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 103, verse = 12,
            referenceLabel = "Salmos 103:12",
            defaultTextPt = "Quanto dista o Oriente do Ocidente, assim afasta de nós as nossas transgressões.",
            originalWord = "רָחַק",
            transliteration = "Rachaq",
            strongCode = "H7368",
            originalMeaning = "Remover para distância infinita e irrecuperável",
            reflectionPt = "O perdão de Deus é tão completo quanto o horizonte infinito: a culpa removida pela graça jamais retorna para condenar."
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 139, verse = 14,
            referenceLabel = "Salmos 139:14",
            defaultTextPt = "Graças te dou, visto que por modo assombrosamente maravilhoso me formaste.",
            originalWord = "פָּלָא",
            transliteration = "Pala",
            strongCode = "H6381",
            originalMeaning = "Fazer algo extraordinário, singular e digno de reverência",
            reflectionPt = "Nossa existência não é acidente biológico; cada vida é tecida com propósito e conhecimento íntimo pelo Criador."
        ),
        DailyVerseShowcase(
            bookId = 20, chapter = 3, verse = 5,
            referenceLabel = "Provérbios 3:5",
            defaultTextPt = "Confia no Senhor de todo o teu coração e não te estribes no teu próprio entendimento.",
            originalWord = "בָּטַח",
            transliteration = "Batach",
            strongCode = "H0982",
            originalMeaning = "Apoiar-se totalmente, lançar todo o peso sobre alguém seguro",
            reflectionPt = "Confiar no Senhor de todo o coração significa submeter nossa razão limitada à sabedoria infinita de Deus em cada encruzilhada."
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 6, verse = 3,
            referenceLabel = "Isaías 6:3",
            defaultTextPt = "Santo, santo, santo é o Senhor dos Exércitos; toda a terra está cheia da sua glória.",
            originalWord = "קָדוֹשׁ",
            transliteration = "Qadosh",
            strongCode = "H6918",
            originalMeaning = "Absolutamente separado, puro e transcendente em perfeição moral",
            reflectionPt = "O único atributo divino repetido três vezes nas Escrituras é a santidade, revelando a majestade absoluta que desperta reverência e purificação."
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 9, verse = 6,
            referenceLabel = "Isaías 9:6",
            defaultTextPt = "Porque um menino nos nasceu, um filho se nos deu... Maravilhoso Conselheiro, Deus Forte, Pai da Eternidade, Príncipe da Paz.",
            originalWord = "שַׂר־שָׁלוֹם",
            transliteration = "Sar-Shalom",
            strongCode = "H7965",
            originalMeaning = "Governante soberano que estabelece paz integral e reconciliação",
            reflectionPt = "Sete séculos antes de Belém, Isaías une humanidade real ('menino nos nasceu') e plena divindade ('Deus Forte') na Pessoa do Messias."
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 41, verse = 10,
            referenceLabel = "Isaías 41:10",
            defaultTextPt = "Não temas, porque eu sou contigo; não te assombres, porque eu sou o teu Deus; eu te fortaleço.",
            originalWord = "אָמֵץ",
            transliteration = "Amats",
            strongCode = "H0553",
            originalMeaning = "Tornar firme, sustentar com mão direita vitoriosa",
            reflectionPt = "O antídoto de Deus contra o medo não é negar a dificuldade, mas reafirmar quatro compromissos pactuais: presença, pertencimento, força e sustento."
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 53, verse = 5,
            referenceLabel = "Isaías 53:5",
            defaultTextPt = "Mas ele foi traspassado pelas nossas transgressões e moído pelas nossas iniquidades.",
            originalWord = "חָלַל",
            transliteration = "Chalal",
            strongCode = "H2490",
            originalMeaning = "Ferido mortalmente em lugar de outro, substituição expiatória",
            reflectionPt = "O coração do Evangelho no Antigo Testamento: o Servo inocente carregou a penalidade dos nossos pecados para conquistar nossa paz com Deus."
        ),
        DailyVerseShowcase(
            bookId = 24, chapter = 29, verse = 11,
            referenceLabel = "Jeremias 29:11",
            defaultTextPt = "Eu é que sei que pensamentos tenho a vosso respeito, diz o Senhor; pensamentos de paz e não de mal.",
            originalWord = "שָׁלוֹם",
            transliteration = "Shalom",
            strongCode = "H7965",
            originalMeaning = "Plenitude restaurada segundo o propósito fiel da aliança",
            reflectionPt = "Escrita a exilados na Babilônia, esta promessa garante que mesmo tempos longos de disciplina estão sob os desígnios redentores de Deus."
        ),
        DailyVerseShowcase(
            bookId = 24, chapter = 31, verse = 33,
            referenceLabel = "Jeremias 31:33",
            defaultTextPt = "Na mente, lhes imprimirei as minhas leis, também no coração lhes inscreverei.",
            originalWord = "בְּרִית",
            transliteration = "Berith",
            strongCode = "H1285",
            originalMeaning = "Nova Aliança interiorizada pelo Espírito e selada no sangue de Cristo",
            reflectionPt = "A Nova Aliança supera as tábuas de pedra: Deus grava Sua vontade no coração regenerado, tornando a obediência fruto de amor."
        ),
        DailyVerseShowcase(
            bookId = 35, chapter = 2, verse = 4,
            referenceLabel = "Habacuque 2:4",
            defaultTextPt = "Eis o soberbo! Sua alma não é reta nele; mas o justo viverá pela sua fé.",
            originalWord = "אֱמוּנָה",
            transliteration = "Emunah",
            strongCode = "H0530",
            originalMeaning = "Fidelidade confiante e apego inabalável à Palavra de Deus",
            reflectionPt = "Citado três vezes no Novo Testamento (Rm 1:17; Gl 3:11; Hb 10:38), este versículo contrasta o orgulho autossuficiente com a vida sustentada pela fé."
        ),
        DailyVerseShowcase(
            bookId = 40, chapter = 5, verse = 3,
            referenceLabel = "Mateus 5:3",
            defaultTextPt = "Bem-aventurados os humildes de espírito, porque deles é o reino dos céus.",
            originalWord = "πτωχός",
            transliteration = "Ptochos",
            strongCode = "G4434",
            originalMeaning = "Espiritualmente indigente que reconhece depender 100% da graça",
            reflectionPt = "O Reino dos Céus começa de mãos vazias: só recebe a riqueza da graça quem admite sua total falência espiritual diante de Deus."
        ),
        DailyVerseShowcase(
            bookId = 40, chapter = 6, verse = 33,
            referenceLabel = "Mateus 6:33",
            defaultTextPt = "Buscai, pois, em primeiro lugar, o seu reino e a sua justiça, e todas estas coisas vos serão acrescentadas.",
            originalWord = "βασιλεία",
            transliteration = "Basileia",
            strongCode = "G0932",
            originalMeaning = "Governo soberano e prioridade absoluta da vontade de Deus",
            reflectionPt = "Jesus cura a ansiedade reordenando nossas prioridades: quando o governo de Deus ocupa o primeiro lugar, o Pai cuida do restante."
        ),
        DailyVerseShowcase(
            bookId = 40, chapter = 11, verse = 28,
            referenceLabel = "Mateus 11:28",
            defaultTextPt = "Vinde a mim, todos os que estais cansados e sobrecarregados, e eu vos aliviarei.",
            originalWord = "ἀναπαύω",
            transliteration = "Anapauo",
            strongCode = "G0373",
            originalMeaning = "Conceder descanso profundo, refrigério e alívio do fardo legalista",
            reflectionPt = "Em vez de impor fardos religiosos esmagadores, Cristo oferece a Si mesmo como o verdadeiro sábado e descanso para a alma cansada."
        ),
        DailyVerseShowcase(
            bookId = 40, chapter = 28, verse = 19,
            referenceLabel = "Mateus 28:19",
            defaultTextPt = "Ide, portanto, fazei discípulos de todas as nações, batizando-os em nome do Pai, e do Filho, e do Espírito Santo.",
            originalWord = "μαθητεύω",
            transliteration = "Matheteuo",
            strongCode = "G3100",
            originalMeaning = "Formar discípulos comprometidos sob o senhorio do Cristo ressurreto",
            reflectionPt = "O imperativo central da Grande Comissão não é apenas anunciar de passagem, mas formar discípulos maduros sob a autoridade do Rei vivo."
        ),
        DailyVerseShowcase(
            bookId = 41, chapter = 10, verse = 45,
            referenceLabel = "Marcos 10:45",
            defaultTextPt = "Pois o próprio Filho do Homem não veio para ser servido, mas para servir e dar a sua vida em resgate por muitos.",
            originalWord = "λύτρον",
            transliteration = "Lytron",
            strongCode = "G3083",
            originalMeaning = "Preço pago para libertar escravos ou prisioneiros da morte",
            reflectionPt = "Jesus revela em uma frase tanto a ética do Reino (serviço abnegado) quanto o propósito da cruz (resgate substitutivo pelos pecadores)."
        ),
        DailyVerseShowcase(
            bookId = 42, chapter = 19, verse = 10,
            referenceLabel = "Lucas 19:10",
            defaultTextPt = "Porque o Filho do Homem veio buscar e salvar o perdido.",
            originalWord = "σῴζω",
            transliteration = "Sozo",
            strongCode = "G4982",
            originalMeaning = "Resgatar da perdição e restaurar integralmente à comunhão com Deus",
            reflectionPt = "A iniciativa da salvação é divina: não foi a humanidade que descobriu Deus, mas o Filho que veio ao encontro dos perdidos."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 1, verse = 12,
            referenceLabel = "João 1:12",
            defaultTextPt = "Mas, a todos quantos o receberam, deu-lhes o poder de serem feitos filhos de Deus, a saber, aos que creem no seu nome.",
            originalWord = "ἐξουσία",
            transliteration = "Exousia",
            strongCode = "G1849",
            originalMeaning = "Autoridade legítima, direito legal de adoção como filhos",
            reflectionPt = "A filiação espiritual não é automática pelo nascimento biológico, mas dom gracioso concedido a todos os que recebem a Cristo pela fé."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 1, verse = 14,
            referenceLabel = "João 1:14",
            defaultTextPt = "E o Verbo se fez carne e habitou entre nós, cheio de graça e de verdade.",
            originalWord = "σκηνόω",
            transliteration = "Skenoo",
            strongCode = "G4637",
            originalMeaning = "Armar tenda, tabernacular — a glória de Deus habitando entre homens",
            reflectionPt = "O verbo grego ecoa o Tabernáculo do Êxodo: em Jesus encarnado, a glória de Deus não fica atrás de um véu, mas caminha entre nós."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 3, verse = 16,
            referenceLabel = "João 3:16",
            defaultTextPt = "Porque Deus amou ao mundo de tal maneira que deu o seu Filho unigênito, para que todo o que nele crê não pereça, mas tenha a vida eterna.",
            originalWord = "ἀγαπάω",
            transliteration = "Agapao",
            strongCode = "G0025",
            originalMeaning = "Amor soberano, voluntário e sacrificial que se entrega pelo bem do amado",
            reflectionPt = "A cruz não persuadiu um Pai relutante a amar o mundo; a cruz é a própria prova suprema do amor eterno do Pai pelos pecadores."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 8, verse = 32,
            referenceLabel = "João 8:32",
            defaultTextPt = "E conhecereis a verdade, e a verdade vos libertará.",
            originalWord = "ἀλήθεια",
            transliteration = "Aletheia",
            strongCode = "G0225",
            originalMeaning = "Realidade divina revelada em Cristo que rompe a escravidão do pecado",
            reflectionPt = "No contexto de João 8, a liberdade prometida não é autonomia para fazer o que queremos, mas libertação da escravidão do pecado pelo Filho."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 14, verse = 6,
            referenceLabel = "João 14:6",
            defaultTextPt = "Respondeu-lhe Jesus: Eu sou o caminho, e a verdade, e a vida; ninguém vem ao Pai senão por mim.",
            originalWord = "ὁδός",
            transliteration = "Hodos",
            strongCode = "G3598",
            originalMeaning = "O único caminho aberto e vivo de acesso direto ao Pai",
            reflectionPt = "Jesus não apenas aponta um método religioso; Ele mesmo é o acesso exclusivo, a revelação definitiva e a fonte de vida junto ao Pai."
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 15, verse = 5,
            referenceLabel = "João 15:5",
            defaultTextPt = "Eu sou a videira, vós, os ramos. Quem permanece em mim, e eu, nele, esse dá muito fruto; porque sem mim nada podeis fazer.",
            originalWord = "μένω",
            transliteration = "Meno",
            strongCode = "G3306",
            originalMeaning = "Permanecer em união vital contínua e dependência frutífera",
            reflectionPt = "Fruto espiritual não nasce de ativismo ansioso, mas da permanência íntima e contínua em Cristo, nossa única fonte de seiva."
        ),
        DailyVerseShowcase(
            bookId = 44, chapter = 1, verse = 8,
            referenceLabel = "Atos 1:8",
            defaultTextPt = "Mas recebereis poder, ao descer sobre vós o Espírito Santo, e sereis minhas testemunhas.",
            originalWord = "δύναμις",
            transliteration = "Dynamis",
            strongCode = "G1411",
            originalMeaning = "Poder espiritual capacitador para testemunhar com ousadia",
            reflectionPt = "O poder do Espírito Santo em Atos tem foco claro: capacitar a Igreja a testemunhar de Cristo em círculos cada vez mais amplos até os confins da terra."
        ),
        DailyVerseShowcase(
            bookId = 44, chapter = 4, verse = 12,
            referenceLabel = "Atos 4:12",
            defaultTextPt = "E não há salvação em nenhum outro; porque abaixo do céu não existe nenhum outro nome, dado entre os homens, pelo qual importa que sejamos salvos.",
            originalWord = "σωτηρία",
            transliteration = "Soteria",
            strongCode = "G4991",
            originalMeaning = "Livramento definitivo concedido exclusivamente no nome de Jesus",
            reflectionPt = "A exclusividade de Cristo não é arrogância humana, mas consequência única de que somente Ele morreu pelos pecados e venceu a morte."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 1, verse = 16,
            referenceLabel = "Romanos 1:16",
            defaultTextPt = "Pois não me envergonho do evangelho, porque é o poder de Deus para a salvação de todo aquele que crê.",
            originalWord = "εὐαγγέλιον",
            transliteration = "Euangelion",
            strongCode = "G2098",
            originalMeaning = "Boas-novas eficazes que operam salvação pelo poder de Deus",
            reflectionPt = "O Evangelho não precisa de artifícios humanos para ter força; a própria mensagem de Cristo crucificado carrega o poder salvador de Deus."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 3, verse = 23,
            referenceLabel = "Romanos 3:23",
            defaultTextPt = "Pois todos pecaram e carecem da glória de Deus.",
            originalWord = "ὑστερέω",
            transliteration = "Hystereo",
            strongCode = "G5302",
            originalMeaning = "Ficar continuamente aquém do padrão glorioso de Deus",
            reflectionPt = "A universalidade do pecado nivela toda a humanidade sob a mesma necessidade absoluta da graça gratuita oferecida no versículo seguinte."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 5, verse = 8,
            referenceLabel = "Romanos 5:8",
            defaultTextPt = "Mas Deus prova o seu próprio amor para conosco pelo fato de ter Cristo morrido por nós, sendo nós ainda pecadores.",
            originalWord = "συνίστημι",
            transliteration = "Synistemi",
            strongCode = "G4921",
            originalMeaning = "Demonstrar de forma pública, histórica e irrefutável",
            reflectionPt = "Deus não esperou que nos tornássemos merecedores para nos amar; a cruz demonstra Seu amor incondicional em nosso pior estado."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 6, verse = 23,
            referenceLabel = "Romanos 6:23",
            defaultTextPt = "Porque o salário do pecado é a morte, mas o dom gratuito de Deus é a vida eterna em Cristo Jesus, nosso Senhor.",
            originalWord = "χάρισμα",
            transliteration = "Charisma",
            strongCode = "G5486",
            originalMeaning = "Presente inteiramente gratuito concedido pela graça soberana",
            reflectionPt = "Paulo contrasta justiça retributiva com graça: a morte é um salário conquistado pelo pecado, mas a vida eterna é um presente imerecido em Cristo."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 8, verse = 1,
            referenceLabel = "Romanos 8:1",
            defaultTextPt = "Agora, pois, já nenhuma condenação há para os que estão em Cristo Jesus.",
            originalWord = "κατάκριμα",
            transliteration = "Katakrima",
            strongCode = "G2631",
            originalMeaning = "Sentença judicial de condenação — totalmente revogada em Cristo",
            reflectionPt = "Estar unido a Cristo remove definitivamente o veredito de condenação: o cristão vive na liberdade da absolvição já selada na cruz."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 8, verse = 28,
            referenceLabel = "Romanos 8:28",
            defaultTextPt = "Sabemos que todas as coisas cooperam para o bem daqueles que amam a Deus.",
            originalWord = "συνεργέω",
            transliteration = "Synergeo",
            strongCode = "G4903",
            originalMeaning = "Operar em conjunto sob a providência soberana rumo ao propósito eterno",
            reflectionPt = "O 'bem' supremo definido no versículo 29 não é conforto imediato, mas sermos moldados à imagem do Filho em todas as circunstâncias."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 12, verse = 1,
            referenceLabel = "Romanos 12:1",
            defaultTextPt = "Rogo-vos, pois, irmãos, pelas misericórdias de Deus, que apresenteis o vosso corpo por sacrifício vivo, santo e agradável a Deus.",
            originalWord = "θυσία",
            transliteration = "Thysia",
            strongCode = "G2378",
            originalMeaning = "Entrega consagrada e viva em resposta grata às misericórdias divinas",
            reflectionPt = "Toda a ética cristã nasce do 'pois' da graça: consagramos nossa vida inteira não para ganhar misericórdia, mas porque já a recebemos."
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 12, verse = 2,
            referenceLabel = "Romanos 12:2",
            defaultTextPt = "E não vos conformeis com este século, mas transformai-vos pela renovação da vossa mente.",
            originalWord = "μεταμορφόω",
            transliteration = "Metamorphoo",
            strongCode = "G3339",
            originalMeaning = "Transformação profunda de dentro para fora pelo Espírito e pela Palavra",
            reflectionPt = "Vencer os moldes deste mundo exige mais do que força de vontade externa; requer uma mente continuamente renovada pela Escritura."
        ),
        DailyVerseShowcase(
            bookId = 47, chapter = 5, verse = 17,
            referenceLabel = "2 Coríntios 5:17",
            defaultTextPt = "E, assim, se alguém está em Cristo, é nova criatura; as coisas antigas já passaram; eis que se fizeram novas.",
            originalWord = "κτίσις",
            transliteration = "Ktisis",
            strongCode = "G2937",
            originalMeaning = "Nova criação escatológica inaugurada no coração pelo Espírito",
            reflectionPt = "A conversão não é uma reforma superficial de hábitos antigos, mas o início real da nova criação de Deus naqueles que estão em Cristo."
        ),
        DailyVerseShowcase(
            bookId = 47, chapter = 12, verse = 9,
            referenceLabel = "2 Coríntios 12:9",
            defaultTextPt = "A minha graça te basta, porque o poder se aperfeiçoa na fraqueza.",
            originalWord = "ἀρκέω",
            transliteration = "Arkeo",
            strongCode = "G0714",
            originalMeaning = "Ser plenamente suficiente e inesgotável em meio à limitação humana",
            reflectionPt = "Quando Deus decide não remover um espinho, Ele oferece algo ainda maior: Sua graça suficiente revelando Seu poder em nossa fraqueza."
        ),
        DailyVerseShowcase(
            bookId = 48, chapter = 2, verse = 20,
            referenceLabel = "Gálatas 2:20",
            defaultTextPt = "Logo, já não sou eu quem vive, mas Cristo vive em mim; e esse viver que, agora, tenho na carne, vivo pela fé no Filho de Deus.",
            originalWord = "συσταυρόω",
            transliteration = "Systauroo",
            strongCode = "G4957",
            originalMeaning = "Crucificado juntamente com Cristo — união vital em Sua morte e vida",
            reflectionPt = "A identidade do crente é redefinida pela união com Cristo: nosso velho eu foi crucificado e agora vivemos sustentados pelo amor do Filho."
        ),
        DailyVerseShowcase(
            bookId = 48, chapter = 5, verse = 22,
            referenceLabel = "Gálatas 5:22",
            defaultTextPt = "Mas o fruto do Espírito é: amor, alegria, paz, longanimidade, benignidade, bondade, fidelidade...",
            originalWord = "καρπός",
            transliteration = "Karpos",
            strongCode = "G2590",
            originalMeaning = "Fruto orgânico no singular — caráter integrado produzido pelo Espírito",
            reflectionPt = "Paulo usa 'fruto' no singular: o Espírito Santo não produz virtudes isoladas, mas o retrato harmonioso do caráter de Cristo em nós."
        ),
        DailyVerseShowcase(
            bookId = 50, chapter = 4, verse = 6,
            referenceLabel = "Filipenses 4:6",
            defaultTextPt = "Não andeis ansiosos de coisa alguma; em tudo, porém, sejam conhecidas, diante de Deus, as vossas petições, pela oração e pela súplica, com ações de graças.",
            originalWord = "μεριμνάω",
            transliteration = "Merimnao",
            strongCode = "G3309",
            originalMeaning = "Ter a mente dividida e consumida por preocupação ansiosa",
            reflectionPt = "A resposta bíblica à ansiedade é transformar cada preocupação em oração específica acompanhada de gratidão pela fidelidade de Deus."
        ),
        DailyVerseShowcase(
            bookId = 50, chapter = 4, verse = 13,
            referenceLabel = "Filipenses 4:13",
            defaultTextPt = "Tudo posso naquele que me fortalece.",
            originalWord = "ἐνδυναμόω",
            transliteration = "Endynamoo",
            strongCode = "G1743",
            originalMeaning = "Infudir vigor interior para permanecer contente em escassez ou fartura",
            reflectionPt = "No contexto de Filipenses 4:11-12, este versículo não promete realização de caprichos, mas contentamento e fidelidade em qualquer circunstância pela força de Cristo."
        ),
        DailyVerseShowcase(
            bookId = 55, chapter = 3, verse = 16,
            referenceLabel = "2 Timóteo 3:16",
            defaultTextPt = "Toda a Escritura é inspirada por Deus e útil para o ensino, para a repreensão, para a correção, para a educação na justiça.",
            originalWord = "θεόπνευστος",
            transliteration = "Theopneustos",
            strongCode = "G2315",
            originalMeaning = "Soprada por Deus — origem divina que garante autoridade e suficiência",
            reflectionPt = "Porque a Bíblia é soprada pelo próprio Deus, ela é plenamente confiável e suficiente para moldar a doutrina e a conduta do servo de Cristo."
        ),
        DailyVerseShowcase(
            bookId = 58, chapter = 11, verse = 1,
            referenceLabel = "Hebreus 11:1",
            defaultTextPt = "Ora, a fé é a certeza de coisas que se esperam, a convicção de fatos que se não veem.",
            originalWord = "ὑπόστασις",
            transliteration = "Hypostasis",
            strongCode = "G5287",
            originalMeaning = "Fundamento sólido, escritura de garantia que torna presente o prometido",
            reflectionPt = "A fé bíblica não é salto no escuro, mas convicção alicerçada no caráter fiel de Deus que torna reais as promessas invisíveis."
        ),
        DailyVerseShowcase(
            bookId = 62, chapter = 1, verse = 9,
            referenceLabel = "1 João 1:9",
            defaultTextPt = "Se confessarmos os nossos pecados, ele é fiel e justo para nos perdoar os pecados e nos purificar de toda injustiça.",
            originalWord = "ὁμολογέω",
            transliteration = "Homologeo",
            strongCode = "G3670",
            originalMeaning = "Dizer a mesma coisa que Deus diz — concordar honestamente sobre o pecado",
            reflectionPt = "Deus é justo ao perdoar porque a penalidade já foi paga por Cristo: confessar com sinceridade restaura a comunhão e purifica a consciência."
        ),
        DailyVerseShowcase(
            bookId = 66, chapter = 21, verse = 4,
            referenceLabel = "Apocalipse 21:4",
            defaultTextPt = "E lhes enxugará dos olhos toda lágrima, e a morte já não existirá, já não haverá luto, nem pranto, nem dor.",
            originalWord = "ἐξαλείφω",
            transliteration = "Exaleipho",
            strongCode = "G1813",
            originalMeaning = "Limpar completamente, apagar para sempre sem deixar vestígio",
            reflectionPt = "A esperança cristã culmina na ternura pessoal de Deus restaurando toda a criação: a dor presente é real, mas tem prazo de validade eterno.",
            targetWordInText = "enxugará"
        ),
        DailyVerseShowcase(
            bookId = 5, chapter = 6, verse = 4,
            referenceLabel = "Deuteronômio 6:4",
            defaultTextPt = "Ouve, ó Israel, o Senhor, nosso Deus, é o único Senhor.",
            originalWord = "אֶחָד",
            transliteration = "Echad",
            strongCode = "H0259",
            originalMeaning = "Um só, unidade singular e indivisível do Deus vivo",
            reflectionPt = "O Shemá proclama a unicidade absoluta de Yahweh, reafirmada por Jesus como fundamento do maior mandamento e expandida em Cristo e no Espírito.",
            targetWordInText = "único"
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 22, verse = 1,
            referenceLabel = "Salmos 22:1",
            defaultTextPt = "Deus meu, Deus meu, por que me desamparaste?",
            originalWord = "עָזַב",
            transliteration = "Azav",
            strongCode = "H5800",
            originalMeaning = "Desamparar, deixar entregue à solidão do juízo e da dor",
            reflectionPt = "Davi ora o lamento do justo sofredor que Jesus assume nos lábios na cruz, carregando o desamparo do nosso pecado para nos reconciliar com o Pai.",
            targetWordInText = "desamparaste"
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 110, verse = 1,
            referenceLabel = "Salmos 110:1",
            defaultTextPt = "Disse o Senhor ao meu Senhor: Assenta-te à minha direita, até que eu ponha os teus inimigos por estrado dos teus pés.",
            originalWord = "יָשַׁב",
            transliteration = "Yashav",
            strongCode = "H3427",
            originalMeaning = "Assentar-se entronizado com autoridade real consumada",
            reflectionPt = "É o salmo mais citado no Novo Testamento: Jesus mostra que o Messias é simultaneamente Filho de Davi e Senhor entronizado à destra do Pai.",
            targetWordInText = "Assenta-te"
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 6, verse = 3,
            referenceLabel = "Isaías 6:3",
            defaultTextPt = "Santo, santo, santo é o Senhor dos Exércitos; toda a terra está cheia da sua glória.",
            originalWord = "קָדוֹשׁ",
            transliteration = "Qadosh",
            strongCode = "H6918",
            originalMeaning = "Transcendentemente puro, separado do comum e glorioso",
            reflectionPt = "A tríplice aclamação dos serafins ecoa no Apocalipse diante do Cordeiro: a santidade gloriosa de Deus é a base tanto da contrição quanto do perdão expiatório.",
            targetWordInText = "Santo"
        ),
        DailyVerseShowcase(
            bookId = 24, chapter = 31, verse = 33,
            referenceLabel = "Jeremias 31:33",
            defaultTextPt = "Na mente, lhes imprimirei as minhas leis, também no coração lhes inscreverei; eu serei o seu Deus, e eles serão o meu povo.",
            originalWord = "בְּרִית",
            transliteration = "Berith",
            strongCode = "H1285",
            originalMeaning = "Aliança soberana gravada internamente pelo Espírito",
            reflectionPt = "Promessa central da Nova Aliança citada em Hebreus 8 e Lucas 22: Deus não apenas dá mandamentos externos, mas transforma o coração por dentro.",
            targetWordInText = "coração"
        ),
        DailyVerseShowcase(
            bookId = 35, chapter = 2, verse = 4,
            referenceLabel = "Habacuque 2:4",
            defaultTextPt = "Eis o soberbo! A sua alma não é reta nele; mas o justo viverá pela sua fé.",
            originalWord = "אֱמוּנָה",
            transliteration = "Emunah",
            strongCode = "H0530",
            originalMeaning = "Fidelidade confiante e firmeza inabalável na promessa divina",
            reflectionPt = "Paulo (Rm 1:17; Gl 3:11) e Hebreus (Hb 10:38) citam este oráculo para demonstrar que toda a vida justa diante de Deus brota e persevera pela fé.",
            targetWordInText = "fé"
        ),
        DailyVerseShowcase(
            bookId = 43, chapter = 1, verse = 14,
            referenceLabel = "João 1:14",
            defaultTextPt = "E o Verbo se fez carne e habitou entre nós, cheio de graça e de verdade.",
            originalWord = "σκηνόω",
            transliteration = "Skenoo",
            strongCode = "G4637",
            originalMeaning = "Armar tenda, tabernacular como na presença do santuário do AT",
            reflectionPt = "Na encarnação, Cristo cumpre o tabernáculo do deserto: a glória (Shekinah) de Deus habita plenamente entre nós em graça e verdade.",
            targetWordInText = "habitou"
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 3, verse = 24,
            referenceLabel = "Romanos 3:24",
            defaultTextPt = "Sendo justificados gratuitamente, por sua graça, mediante a redenção que há em Cristo Jesus.",
            originalWord = "ἀπολύτρωσις",
            transliteration = "Apolytrosis",
            strongCode = "G0629",
            originalMeaning = "Libertação plena mediante o pagamento de um resgate sacrificial",
            reflectionPt = "Graça gratuita, justificação forense e redenção sacrificial convergem na cruz: Deus é ao mesmo tempo justo e justificador daquele que crê em Jesus.",
            targetWordInText = "redenção"
        ),
        DailyVerseShowcase(
            bookId = 58, chapter = 10, verse = 19,
            referenceLabel = "Hebreus 10:19",
            defaultTextPt = "Tendo, pois, irmãos, intrepidez para entrar no Santo dos Santos, pelo sangue de Jesus.",
            originalWord = "παρρησία",
            transliteration = "Parrhesia",
            strongCode = "G3954",
            originalMeaning = "Ousadia alegre, confiança aberta e acesso sem temor à presença santa",
            reflectionPt = "O véu rasgado pelo sangue de Cristo transforma o antigo acesso restrito do sumo sacerdote em entrada confiante para todo crente.",
            targetWordInText = "intrepidez"
        )
    )
}
