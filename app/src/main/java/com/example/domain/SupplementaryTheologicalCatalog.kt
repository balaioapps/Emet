package com.example.domain

/**
 * Expansão complementar do Dicionário Teológico do Emet (28 verbetes curados),
 * elevando o catálogo total para 100 verbetes doutrinários ligados aos códigos Strong.
 */
object SupplementaryTheologicalCatalog {

    val entries: List<TheologicalDictionaryEntry> = listOf(
        TheologicalDictionaryEntry(
            id = "imagem_de_deus_tselem_eikon",
            termPt = "Imagem de Deus (Tselem / Eikon)",
            category = "Doutrina & Deus",
            originalTerms = "צֶלֶם (Tselem) • εἰκών (Eikon)",
            strongCodes = listOf("H6754", "H1823", "G1504"),
            summary = "A dignidade e vocação exclusiva da humanidade criada para refletir o caráter moral, relacional e representativo do Criador, plenamente restaurada em Cristo.",
            biblicalTheology = "Em Gênesis 1:26-27, 'Tselem' e 'Demut' indicam que o ser humano é o representante real de Deus na criação. Embora distorcida pela queda, a imagem de Deus não foi apagada (Gn 9:6; Tg 3:9). Cristo é a 'Eikon' perfeita do Deus invisível (Cl 1:15), e o Espírito renova os crentes segundo essa mesma imagem (2Co 3:18; Cl 3:10).",
            homileticalApplication = "Todo ser humano possui valor inviolável diante de Deus, e o alvo da santificação é refletir cada vez mais o caráter de Cristo no cotidiano.",
            keyPassages = listOf(
                TheologicalReferenceLink(1, 1, 27, "Gênesis 1:27", "Criou Deus, pois, o homem à sua imagem, à imagem de Deus o criou."),
                TheologicalReferenceLink(51, 1, 15, "Colossenses 1:15", "Este é a imagem do Deus invisível, o primogênito de toda a criação."),
                TheologicalReferenceLink(47, 3, 18, "2 Coríntios 3:18", "Somos transformados, de glória em glória, na sua própria imagem.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "encarnacao_sarx_kenosis",
            termPt = "Encarnação e Esvaziamento (Sarx / Kenosis)",
            category = "Cristologia",
            originalTerms = "σάρξ (Sarx) • κενόω (Kenoo)",
            strongCodes = listOf("G4561", "G2758", "G3444"),
            summary = "O mistério pelo qual o Filho eterno de Deus assumiu verdadeira natureza humana sem deixar de ser plenamente Deus, humilhando-se até a morte de cruz.",
            biblicalTheology = "João 1:14 declara que o Verbo se fez carne ('Sarx') e tabernaculou entre nós. Filipenses 2:6-8 usa 'Kenoo' (esvaziar-se) não para indicar perda de divindade, mas renúncia voluntária às prerrogativas de glória, assumindo forma de servo para nos redimir (Hb 2:14-17).",
            homileticalApplication = "A encarnação revela um Deus que não permanece distante do sofrimento humano, mas entra na história para salvar e nos chama à mesma mente humilde.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 1, 14, "João 1:14", "E o Verbo se fez carne e habitou entre nós, cheio de graça e de verdade."),
                TheologicalReferenceLink(50, 2, 7, "Filipenses 2:7", "Antes, a si mesmo se esvaziou, assumindo a forma de servo."),
                TheologicalReferenceLink(58, 2, 14, "Hebreus 2:14", "Visto, pois, que os filhos têm participação comum de carne e sangue, destes também ele, igualmente, participou.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "messias_mashiach_christos",
            termPt = "Messias — O Ungido (Mashiach / Christos)",
            category = "Cristologia",
            originalTerms = "מָשִׁיחַ (Mashiach) • Χριστός (Christos)",
            strongCodes = listOf("H4899", "G5547", "H4886"),
            summary = "O título real, sacerdotal e profético do Libertador prometido por Deus, ungido pelo Espírito Santo para redimir e governar eternamente.",
            biblicalTheology = "No AT, reis, sacerdotes e profetas eram ungidos com óleo como sinal de separação divina ('Mashiach'). A esperança profética converge no Filho de Davi (Sl 2:2; Is 61:1; Dn 9:25). No NT, 'Christos' confessa que Jesus de Nazaré cumpre todos esses ofícios de forma definitiva (Mt 16:16; At 2:36).",
            homileticalApplication = "Chamar Jesus de Cristo é reconhecê-lo não apenas como salvador pessoal, mas como o Rei legítimo a quem pertencem todas as áreas da nossa vida.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 2, 2, "Salmos 2:2", "Os reis da terra se levantam contra o Senhor e contra o seu Ungido."),
                TheologicalReferenceLink(40, 16, 16, "Mateus 16:16", "Respondendo Simão Pedro, disse: Tu és o Cristo, o Filho do Deus vivo."),
                TheologicalReferenceLink(44, 2, 36, "Atos 2:36", "Deus fez Senhor e Cristo a este Jesus a quem vós crucificastes.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "ascensao_exaltacao_cristo",
            termPt = "Ascensão e Sessão à Destra (Anabaino / Hypsoo)",
            category = "Cristologia",
            originalTerms = "עָלָה (Alah) • ἀναβαίνω (Anabaino) • ὑψόω (Hypsoo)",
            strongCodes = listOf("G0305", "G5312", "G1188"),
            summary = "A elevação corporal de Cristo ressurreto ao céu e sua entronização à direita do Pai como Rei soberano e Sumo Sacerdote intercessor.",
            biblicalTheology = "A ascensão (Lc 24:51; At 1:9) cumpre o Salmo 110:1 e inaugura o reinado messiânico celestial de Cristo (Ef 1:20-22). Assentado à destra de Deus, Ele envia o Espírito Santo (At 2:33), intercede continuamente pelos santos (Rm 8:34; Hb 7:25) e prepara lugar para a Igreja.",
            homileticalApplication = "O trono do universo não está vazio nem sob controle do caos: nosso Mediador governa à destra do Pai com toda autoridade.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 1, 9, "Atos 1:9", "Foi elevado às alturas, à vista deles, e uma nuvem o encobriu dos seus olhos."),
                TheologicalReferenceLink(49, 1, 20, "Efésios 1:20", "Fazendo-o sentar à sua direita nos lugares celestiais."),
                TheologicalReferenceLink(58, 1, 3, "Hebreus 1:3", "Depois de ter feito a purificação dos pecados, assentou-se à direita da Majestade, nas alturas.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "inspiracao_escrituras_theopneustos",
            termPt = "Inspiração das Escrituras (Theopneustos)",
            category = "Doutrina & Deus",
            originalTerms = "θεόπνευστος (Theopneustos) • γραφή (Graphe)",
            strongCodes = listOf("G2315", "G1124"),
            summary = "A origem divina das Sagradas Escrituras, 'sopradas por Deus' através de autores humanos movidos pelo Espírito Santo com plena autoridade e veracidade.",
            biblicalTheology = "Em 2 Timóteo 3:16, Paulo emprega o termo singular 'Theopneustos' (literalmente 'exalado por Deus'), indicando que a Escritura brota diretamente da boca divina. Pedro complementa que nenhum texto profético veio por vontade humana, mas homens falaram da parte de Deus movidos pelo Espírito Santo (2Pe 1:20-21).",
            homileticalApplication = "Estudar a Bíblia com reverência é ouvir a voz viva do Criador — nossa regra suprema de fé, correção e direção prática.",
            keyPassages = listOf(
                TheologicalReferenceLink(55, 3, 16, "2 Timóteo 3:16", "Toda a Escritura é inspirada por Deus e útil para o ensino, para a repreensão, para a correção."),
                TheologicalReferenceLink(61, 1, 21, "2 Pedro 1:21", "Homens santos falaram da parte de Deus, movidos pelo Espírito Santo."),
                TheologicalReferenceLink(19, 19, 7, "Salmos 19:7", "A lei do Senhor é perfeita e restaura a alma.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "providencia_divina_pronoia",
            termPt = "Providência e Governo Soberano (Yireh / Pronoia)",
            category = "Doutrina & Deus",
            originalTerms = "יִרְאֶה (Yireh) • πρόνοια (Pronoia)",
            strongCodes = listOf("H7200", "G4307", "G1012"),
            summary = "A sustentação contínua e o governo sábio de Deus sobre toda a criação e sobre a história, conduzindo até as adversidades para o bem dos seus filhos e a sua glória.",
            biblicalTheology = "Desde Abraão no monte Moriá ('O Senhor proverá', Gn 22:14) e José no Egito (Gn 50:20) até Romanos 8:28 e Efésios 1:11, a Bíblia ensina que nada escapa ao cuidado paternal e soberano de Deus, que sustenta todas as coisas pela palavra do seu poder (Hb 1:3).",
            homileticalApplication = "A providência não anula nossa responsabilidade, mas elimina o pânico: caminhamos sob o olhar atento de um Pai sábio e bom.",
            keyPassages = listOf(
                TheologicalReferenceLink(1, 50, 20, "Gênesis 50:20", "Vós, na verdade, intentastes o mal contra mim; porém Deus o tornou em bem."),
                TheologicalReferenceLink(45, 8, 28, "Romanos 8:28", "Sabemos que todas as coisas cooperam para o bem daqueles que amam a Deus."),
                TheologicalReferenceLink(49, 1, 11, "Efésios 1:11", "Segundo o propósito daquele que faz todas as coisas conforme o conselho da sua vontade.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "eternidade_olam_aionios",
            termPt = "Eternidade de Deus (Olam / Aionios)",
            category = "Doutrina & Deus",
            originalTerms = "עוֹלָם (Olam) • αἰώνιος (Aionios)",
            strongCodes = listOf("H5769", "G0166", "G0165"),
            summary = "A existência infinita e imutável de Deus fora das limitações do tempo, bem como a qualidade duradoura da vida futura no seu Reino.",
            biblicalTheology = "'Olam' descreve o horizonte que se estende para além da visão humana — de eternidade a eternidade, Deus é Deus (Sl 90:2). No NT, 'Aionios' qualifica tanto a natureza eterna do Criador quanto a vida da era vindoura já inaugurada para quem crê em Cristo (Jo 17:3; 2Co 4:18).",
            homileticalApplication = "Viver à luz da eternidade relativiza as pressões passageiras e ancora nossas decisões naquilo que permanece para sempre.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 90, 2, "Salmos 90:2", "Desde a eternidade até à eternidade, tu és Deus."),
                TheologicalReferenceLink(47, 4, 18, "2 Coríntios 4:18", "Porque as coisas que se veem são temporais, e as que se não veem são eternas."),
                TheologicalReferenceLink(54, 1, 17, "1 Timóteo 1:17", "Ao Rei eterno, imortal, invisível, Deus único, honra e glória pelos séculos dos séculos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "sabado_descanso_shabbat_katapausis",
            termPt = "Sábado e Descanso em Cristo (Shabbat / Katapausis)",
            category = "Vida Cristã & Aliança",
            originalTerms = "שַׁבָּת (Shabbat) • κατάπαυσις (Katapausis)",
            strongCodes = listOf("H7676", "H7673", "G2663", "G4521"),
            summary = "O repouso sagrado instituído na criação e na aliança como sinal de confiança em Deus, apontando para o descanso espiritual e eterno em Cristo.",
            biblicalTheology = "No AT, cessar o trabalho ('Shabbat') celebrava tanto a conclusão da criação (Gn 2:2-3) quanto a libertação da escravidão no Egito (Dt 5:15). Jesus declara-se Senhor do sábado (Mc 2:28) e oferece descanso às almas cansadas (Mt 11:28); Hebreus 4:9-11 revela que resta um repouso sabático perfeito para o povo de Deus.",
            homileticalApplication = "Descansar diante de Deus é um ato de fé: lembra que o mundo é sustentado pela graça divina, não pela nossa ansiedade incessante.",
            keyPassages = listOf(
                TheologicalReferenceLink(1, 2, 3, "Gênesis 2:3", "E abençoou Deus o dia sétimo e o santificou; porque nele descansou de toda a obra."),
                TheologicalReferenceLink(40, 11, 28, "Mateus 11:28", "Vinde a mim, todos os que estais cansados e sobrecarregados, e eu vos aliviarei."),
                TheologicalReferenceLink(58, 4, 9, "Hebreus 4:9", "Portanto, resta um repouso para o povo de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "dons_espirituais_charisma",
            termPt = "Dons Espirituais (Charisma / Pneumatika)",
            category = "Espírito & Igreja",
            originalTerms = "χάρισμα (Charisma) • πνευματικός (Pneumatikos)",
            strongCodes = listOf("G5486", "G4152"),
            summary = "Capacitações graciosas distribuídas soberanamente pelo Espírito Santo a cada cristão para a edificação mútua da Igreja e o testemunho do Evangelho.",
            biblicalTheology = "Derivado de 'Charis' (graça), 'Charisma' mostra que os dons não são prêmios de mérito, mas instrumentos de serviço concedidos visando o bem comum (1Co 12:7). Paulo destaca a diversidade de dons na unidade do mesmo Espírito (Rm 12:6-8; Ef 4:11-12) e subordina todo exercício ministerial ao amor (1Co 13).",
            homileticalApplication = "Nenhum membro do corpo de Cristo é dispensável: descubra e exercite seus dons com humildade para fortalecer irmãos e servir ao próximo.",
            keyPassages = listOf(
                TheologicalReferenceLink(46, 12, 7, "1 Coríntios 12:7", "A manifestação do Espírito é concedida a cada um visando a um fim proveitoso."),
                TheologicalReferenceLink(45, 12, 6, "Romanos 12:6", "Tendo, porém, diferentes dons segundo a graça que nos foi dada."),
                TheologicalReferenceLink(60, 4, 10, "1 Pedro 4:10", "Servi uns aos outros, cada um conforme o dom que recebeu, como bons despenseiros.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "mordomia_oikonomia",
            termPt = "Mordomia e Administração Fiel (Oikonomia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "οἰκονομία (Oikonomia) • οἰκονόμος (Oikonomos)",
            strongCodes = listOf("G3622", "G3623"),
            summary = "A administração fiel dos recursos, tempo, dons e verdades do Evangelho confiados por Deus ao crente, que prestará contas ao Senhor da casa.",
            biblicalTheology = "'Oikonomos' designava o administrador responsável pela casa de um senhor. Paulo aplica o conceito à fidelidade no ministério dos mistérios de Deus (1Co 4:1-2), e Jesus ensina nas parábolas dos talentos e do mordomo fiel que tudo o que possuímos pertence ao Senhor (Lc 12:42; Mt 25:14-30).",
            homileticalApplication = "Não somos donos absolutos, mas mordomos: a fidelidade nas pequenas coisas revela nosso amor e prepara o coração para maiores responsabilidades.",
            keyPassages = listOf(
                TheologicalReferenceLink(46, 4, 2, "1 Coríntios 4:2", "Ora, além disso, o que se requer dos despenseiros é que cada um deles seja encontrado fiel."),
                TheologicalReferenceLink(42, 16, 10, "Lucas 16:10", "Quem é fiel no pouco também é fiel no muito."),
                TheologicalReferenceLink(19, 24, 1, "Salmos 24:1", "Ao Senhor pertence a terra e tudo o que nela se contém.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "unidade_corpo_cristo_henotes",
            termPt = "Unidade do Corpo de Cristo (Yachad / Henotes)",
            category = "Espírito & Igreja",
            originalTerms = "יַחַד (Yachad) • ἑνότης (Henotes)",
            strongCodes = listOf("H3162", "G1775", "G4983"),
            summary = "A comunhão espiritual indivisível de todos os redimidos unidos a Cristo pela ação do único Espírito, chamada a se manifestar visivelmente em amor e concórdia.",
            biblicalTheology = "O Salmo 133 celebra quão bom é viver em união ('Yachad'). Em João 17:21, Jesus ora pela unidade dos discípulos como reflexo da comunhão trinitária. Efésios 4:3-6 enfatiza que a unidade não é fabricada por nós, mas já criada pelo Espírito e preservada pelo vínculo da paz.",
            homileticalApplication = "Preservar a unidade da Igreja exige humildade, perdão rápido e foco no que nos une em Cristo acima de preferências secundárias.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 133, 1, "Salmos 133:1", "Oh! Como é bom e agradável viverem unidos os irmãos!"),
                TheologicalReferenceLink(43, 17, 21, "João 17:21", "A fim de que todos sejam um; e como és tu, ó Pai, em mim e eu em ti."),
                TheologicalReferenceLink(49, 4, 3, "Efésios 4:3", "Esforçando-vos diligentemente por preservar a unidade do Espírito no vínculo da paz.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "hospitalidade_philoxenia",
            termPt = "Hospitalidade e Acolhimento (Philoxenia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "גֵּר (Ger) • φιλοξενία (Philoxenia)",
            strongCodes = listOf("G5381", "G5382", "H1616"),
            summary = "O amor prático ao estrangeiro, ao necessitado e aos irmãos na fé, refletindo a graça de Deus que nos acolheu quando éramos estrangeiros.",
            biblicalTheology = "A Lei ordenava cuidar do estrangeiro ('Ger') porque Israel também fora estrangeiro no Egito (Lv 19:34). No NT, 'Philoxenia' (literalmente 'amor ao estranho') é marca essencial da comunidade cristã (Rm 12:13), requisito para presbíteros (1Tm 3:2) e prática elogiada sem murmuração (1Pe 4:9; Hb 13:2).",
            homileticalApplication = "Abrir a mesa e a vida com generosidade transforma o lar cristão em uma extensão concreta do acolhimento do Reino de Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 12, 13, "Romanos 12:13", "Compartilhai as necessidades dos santos; praticai a hospitalidade."),
                TheologicalReferenceLink(58, 13, 2, "Hebreus 13:2", "Não negligencieis a hospitalidade, pois alguns, praticando-a, sem o saber acolheram anjos."),
                TheologicalReferenceLink(60, 4, 9, "1 Pedro 4:9", "Sede, mutuamente, hospitaleiros, sem murmuração.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "consciencia_syneidesis",
            termPt = "Consciência Purificada (Syneidesis)",
            category = "Vida Cristã & Aliança",
            originalTerms = "συνείδησις (Syneidesis)",
            strongCodes = listOf("G4893"),
            summary = "A faculdade moral interior pela qual o ser humano avalia seus atos diante da lei de Deus, sendo purificada da culpa pelo sangue de Cristo.",
            biblicalTheology = "Paulo ensina que até os gentios possuem o testemunho da consciência (Rm 2:15), mas o pecado a contamina ou cauteriza (Tt 1:15; 1Tm 4:2). Somente o sacrifício perfeito de Cristo purifica a consciência das obras mortas para servirmos ao Deus vivo (Hb 9:14; 10:22).",
            homileticalApplication = "Cultive uma consciência sensível à Palavra de Deus — livre tanto da culpa paralisante quanto da indiferença moral.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 9, 14, "Hebreus 9:14", "O sangue de Cristo purificará a nossa consciência de obras mortas, para servirmos ao Deus vivo."),
                TheologicalReferenceLink(44, 24, 16, "Atos 24:16", "Por isso, também me esforço por ter sempre consciência pura diante de Deus e dos homens."),
                TheologicalReferenceLink(54, 1, 5, "1 Timóteo 1:5", "O intuito da presente admoestação visa ao amor que procede de coração puro, e de consciência boa, e de fé sem hipocrisia.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "tentacao_provacao_peirasmos",
            termPt = "Tentação e Provação (Nissah / Peirasmos)",
            category = "Vida Cristã & Aliança",
            originalTerms = "נָסָה (Nissah) • πειρασμός (Peirasmos)",
            strongCodes = listOf("H5254", "G3986", "G3985"),
            summary = "A distinção bíblica entre o teste pedagógico permitido por Deus para amadurecer a fé e a sedução ao pecado oriunda da cobiça e do adversário.",
            biblicalTheology = "Tanto 'Nissah' quanto 'Peirasmos' abrangem provação e tentação. Deus prova a fé para fortalecê-la e revelar sua genuinidade (Gn 22:1; Tg 1:2-4), mas jamais tenta alguém para o mal (Tg 1:13-14). Cristo foi tentado em tudo sem pecar, podendo socorrer os que são tentados (Hb 2:18; 4:15; 1Co 10:13).",
            homileticalApplication = "Nas horas de pressão, Deus nunca abandona o crente sem saída: a provação enfrentada em oração produz firmeza e caráter aprovado.",
            keyPassages = listOf(
                TheologicalReferenceLink(46, 10, 13, "1 Coríntios 10:13", "Fiel é Deus e não permitirá que sejais tentados além das vossas forças."),
                TheologicalReferenceLink(59, 1, 12, "Tiago 1:12", "Bem-aventurado o homem que suporta, com perseverança, a provação."),
                TheologicalReferenceLink(58, 4, 15, "Hebreus 4:15", "Foi ele tentado em todas as coisas, à nossa semelhança, mas sem pecado.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "idolatria_exclusividade_deus",
            termPt = "Idolatria e Exclusividade Divina (Elil / Eidololatreia)",
            category = "Doutrina & Deus",
            originalTerms = "אֱלִיל (Elil) • εἰδωλολατρία (Eidololatria)",
            strongCodes = listOf("H0457", "H6459", "G1495", "G1497"),
            summary = "A substituição do Criador por qualquer imagem, poder, bem material ou desejo elevado ao lugar supremo do coração.",
            biblicalTheology = "No AT, 'Elil' significa literalmente 'coisa vã, nulidade': os ídolos são impotentes e tornam semelhantes a si aqueles que neles confiam (Sl 115:4-8; Is 44). No NT, Paulo amplia o diagnóstico ao coração humano, chamando a avareza de idolatria (Cl 3:5) e exortando os crentes a se guardarem de tudo o que compete com Deus (1Jo 5:21).",
            homileticalApplication = "Ídolos modernos raramente são de pedra ou ouro — podem ser sucesso, controle ou aprovação; só o amor supremo a Cristo liberta o coração.",
            keyPassages = listOf(
                TheologicalReferenceLink(2, 20, 3, "Êxodo 20:3", "Não terás outros deuses diante de mim."),
                TheologicalReferenceLink(51, 3, 5, "Colossenses 3:5", "E a avareza, que é idolatria."),
                TheologicalReferenceLink(62, 5, 21, "1 João 5:21", "Filhinhos, guardai-vos dos ídolos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "anjos_mensageiros_malak_angelos",
            termPt = "Anjos e Ministério Celestial (Malak / Angelos)",
            category = "Doutrina & Deus",
            originalTerms = "מַלְאָךְ (Malak) • ἄγγελος (Angelos)",
            strongCodes = listOf("H4397", "G0032"),
            summary = "Seres espirituais criados por Deus para adorá-lo, executar suas ordens e servir como mensageiros em favor dos herdeiros da salvação.",
            biblicalTheology = "Tanto 'Malak' quanto 'Angelos' significam 'mensageiro'. Embora poderosos e santos, os anjos são criaturas que rejeitam qualquer adoração (Ap 22:8-9) e estão subordinados a Cristo, o Filho superior aos anjos (Hb 1:4-14). Eles anunciam atos redentores, protegem e celebram a conversão de pecadores (Lc 15:10).",
            homileticalApplication = "A realidade espiritual visível na Escritura fortalece nossa confiança no cuidado de Deus, mantendo toda nossa adoração dirigida exclusivamente a Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 1, 14, "Hebreus 1:14", "Não são todos eles espíritos ministradores, enviados para serviço a favor dos que hão de herdar a salvação?"),
                TheologicalReferenceLink(19, 103, 20, "Salmos 103:20", "Bendizei ao Senhor, todos os seus anjos, valorosos em poder, que executais as suas ordens."),
                TheologicalReferenceLink(66, 22, 9, "Apocalipse 22:9", "Adora a Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "intercessao_paga_entynchano",
            termPt = "Intercessão Sacerdotal e Cristã (Paga / Entynchano)",
            category = "Espírito & Igreja",
            originalTerms = "פָּגַע (Paga) • ἐντυγχάνω (Entynchano)",
            strongCodes = listOf("H6293", "G1793", "G1783"),
            summary = "O ato de colocar-se na brecha em oração diante de Deus em favor de outros, fundamentado na intercessão eterna de Cristo e do Espírito Santo.",
            biblicalTheology = "No AT, Abraão, Moisés e o Servo Sofredor intercedem pelos transgressores (Gn 18; Êx 32; Is 53:12). No NT, o verbo 'Entynchano' descreve tanto Cristo intercedendo continuamente por nós à destra do Pai (Rm 8:34; Hb 7:25) quanto o Espírito intercedendo com gemidos inexprimíveis (Rm 8:26-27).",
            homileticalApplication = "Orar pelos outros — inclusive por governantes e inimigos — é participar do ministério sacerdotal de Cristo em favor do mundo.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 7, 25, "Hebreus 7:25", "Pode salvar totalmente os que por ele se chegam a Deus, vivendo sempre para interceder por eles."),
                TheologicalReferenceLink(45, 8, 26, "Romanos 8:26", "O mesmo Espírito intercede por nós sobremaneira, com gemidos inexprimíveis."),
                TheologicalReferenceLink(54, 2, 1, "1 Timóteo 2:1", "Antes de tudo, pois, exorto que se use a prática de súplicas, orações, intercessões, ações de graças, em favor de todos os homens.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "novo_ceu_nova_terra_kainos",
            termPt = "Novo Céu e Nova Terra (Chadash / Kainos)",
            category = "Escatologia",
            originalTerms = "חָדָשׁ (Chadash) • καινός (Kainos)",
            strongCodes = listOf("H2319", "G2537"),
            summary = "A renovação cósmica final prometida por Deus, na qual a criação será liberta da corrupção e Deus habitará face a face com seu povo redimido.",
            biblicalTheology = "Isaías 65:17 e 66:22 anunciam novos céus e nova terra. No NT, 'Kainos' enfatiza renovação qualitativa (não mera substituição cronológica): a criação inteira aguarda a redenção (Rm 8:19-22), e em Apocalipse 21:1-5 a Nova Jerusalém desce do céu, eliminando para sempre morte, luto, pranto e dor.",
            homileticalApplication = "A esperança cristã não é fugir da realidade para um vazio abstrato, mas aguardar a restauração plena de todas as coisas onde habita a justiça.",
            keyPassages = listOf(
                TheologicalReferenceLink(23, 65, 17, "Isaías 65:17", "Pois eis que eu crio novos céus e nova terra."),
                TheologicalReferenceLink(61, 3, 13, "2 Pedro 3:13", "Nós, porém, segundo a sua promessa, esperamos novos céus e nova terra, nos quais habita justiça."),
                TheologicalReferenceLink(66, 21, 1, "Apocalipse 21:1", "Vi novo céu e nova terra, pois o primeiro céu e a primeira terra passaram.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "glorificacao_doxazo_symmorphos",
            termPt = "Glorificação dos Santos (Doxazo / Symmorphos)",
            category = "Escatologia",
            originalTerms = "δοξάζω (Doxazo) • σύμμορφος (Symmorphos)",
            strongCodes = listOf("G1392", "G4832"),
            summary = "A etapa culminante da salvação na qual os redimidos receberão corpos incorruptíveis e serão plenamente conformados à glória de Cristo.",
            biblicalTheology = "Na cadeia áurea da salvação (Rm 8:29-30), todos os justificados serão também glorificados. Filipenses 3:21 e 1 João 3:2 mostram que, na manifestação de Cristo, seremos semelhantes a Ele, libertos não apenas da culpa e do poder do pecado, mas até mesmo da sua presença.",
            homileticalApplication = "Os sofrimentos do tempo presente não se comparam à glória futura que Deus garantidamente completará em seus filhos.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 8, 30, "Romanos 8:30", "E aos que justificou, a esses também glorificou."),
                TheologicalReferenceLink(50, 3, 21, "Filipenses 3:21", "O qual transformará o nosso corpo de humilhação, para ser igual ao corpo da sua glória."),
                TheologicalReferenceLink(62, 3, 2, "1 João 3:2", "Sabemos que, quando ele se manifestar, seremos semelhantes a ele, porque haveremos de vê-lo como ele é.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "batalha_espiritual_panoplia",
            termPt = "Batalha Espiritual e Armadura de Deus (Panoplia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "מִלְחָמָה (Milchamah) • πανοπλία (Panoplia)",
            strongCodes = listOf("G3833", "H4421", "G4754"),
            summary = "A vigilância constante da Igreja contra as forças espirituais da maldade, vencendo não por força carnal, mas revestida da verdade, justiça e Palavra de Deus.",
            biblicalTheology = "A batalha pertence ao Senhor no AT (1Sm 17:47; Is 59:17). Paulo retoma a imagem do guerreiro divino em Efésios 6:10-18 ('Panoplia', armadura completa): verdade, justiça, evangelho da paz, fé, salvação, Palavra de Deus e oração perseverante sustentam o crente firme na vitória já conquistada por Cristo na cruz (Cl 2:15).",
            homileticalApplication = "Não lutamos para conquistar uma vitória incerta, mas a partir da vitória de Cristo — permanecendo firmes na verdade e na oração.",
            keyPassages = listOf(
                TheologicalReferenceLink(49, 6, 11, "Efésios 6:11", "Revesti-vos de toda a armadura de Deus, para poderdes ficar firmes contra as ciladas do diabo."),
                TheologicalReferenceLink(47, 10, 4, "2 Coríntios 10:4", "Porque as armas da nossa milícia não são carnais, e sim poderosas em Deus."),
                TheologicalReferenceLink(51, 2, 15, "Colossenses 2:15", "E, despojando os principados e as potestades, publicamente os expôs ao desprezo, triunfando deles na cruz.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "vocacao_chamado_klesis",
            termPt = "Vocação e Chamado Divino (Qara / Klesis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "קָרָא (Qara) • κλῆσις (Klesis)",
            strongCodes = listOf("G2821", "G2564", "H7121"),
            summary = "A convocação eficaz e graciosa de Deus que chama o pecador das trevas para a luz, integrando-o à comunhão de Cristo e a uma vida digna do Evangelho.",
            biblicalTheology = "No AT, Deus chama Abraão, Israel e os profetas pelo nome ('Qara', Is 43:1). No NT, 'Klesis' refere-se primariamente ao chamado soberano à salvação e à santidade (Rm 8:30; 1Co 1:9; 2Tm 1:9), que transforma também o trabalho e o serviço diário em vocação diante do Senhor (Ef 4:1).",
            homileticalApplication = "Nossa identidade mais profunda não vem de títulos terrenos, mas do chamado irreversível de Deus para pertencermos a Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(49, 4, 1, "Efésios 4:1", "Rogo-vos que andeis de modo digno da vocação a que fostes chamados."),
                TheologicalReferenceLink(55, 1, 9, "2 Timóteo 1:9", "Que nos salvou e nos chamou com santa vocação; não segundo as nossas obras, mas conforme a sua própria determinação e graça."),
                TheologicalReferenceLink(60, 2, 9, "1 Pedro 2:9", "A fim de proclamardes as virtudes daquele que vos chamou das trevas para a sua maravilhosa luz.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "longanimidade_makrothymia",
            termPt = "Paciência e Longanimidade (Erek Appayim / Makrothymia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "אֶרֶךְ אַפַּיִם (Erek Appayim) • μακροθυμία (Makrothymia)",
            strongCodes = listOf("H0750", "G3115", "G3114"),
            summary = "A tardança em irar-se e a disposição paciente de suportar ofensas e demoras com misericórdia, refletindo o próprio caráter de Deus.",
            biblicalTheology = "Em Êxodo 34:6, Deus se revela como 'tardio em irar-se' ('Erek Appayim'). No NT, 'Makrothymia' (alma longa, paciência extensa) explica por que Deus adia o juízo visando o arrependimento (Rm 2:4; 2Pe 3:9) e constitui parte essencial do fruto do Espírito no convívio cristão (Gl 5:22; Ef 4:2).",
            homileticalApplication = "Ser paciente com pessoas difíceis não é fraqueza, mas força espiritual forjada pela consciência de quanta paciência Deus teve conosco.",
            keyPassages = listOf(
                TheologicalReferenceLink(2, 34, 6, "Êxodo 34:6", "Senhor, Senhor Deus compassivo, clemente e longânimo e grande em misericórdia e fidelidade."),
                TheologicalReferenceLink(61, 3, 9, "2 Pedro 3:9", "Ele é longânimo para convosco, não querendo que nenhum pereça."),
                TheologicalReferenceLink(48, 5, 22, "Gálatas 5:22", "Mas o fruto do Espírito é: amor, alegria, paz, longanimidade, benignidade, bondade, fidelidade.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "dominio_proprio_enkrateia",
            termPt = "Domínio Próprio e Temperança (Enkrateia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "מָשַׁל (Mashal) • ἐγκράτεια (Enkrateia)",
            strongCodes = listOf("G1466", "G1467", "G4998"),
            summary = "A firmeza interior produzida pelo Espírito Santo para governar impulsos, palavras e desejos sob o senhorio de Cristo.",
            biblicalTheology = "Provérbios 25:28 compara quem não domina o próprio espírito a uma cidade derribada sem muros. No NT, 'Enkrateia' (literalmente 'ter força interior') fecha o fruto do Espírito (Gl 5:23), caracteriza o atleta disciplinado da fé (1Co 9:25) e acompanha o crescimento na piedade (2Pe 1:6).",
            homileticalApplication = "Verdadeira liberdade não é ceder a todo impulso, mas ter o coração governado pelo Espírito para dizer 'sim' ao bem e 'não' ao que destrói.",
            keyPassages = listOf(
                TheologicalReferenceLink(20, 25, 28, "Provérbios 25:28", "Como cidade derribada, que não tem muros, assim é o homem que não tem domínio próprio."),
                TheologicalReferenceLink(48, 5, 23, "Gálatas 5:23", "Mansidão, domínio próprio. Contra estas coisas não há lei."),
                TheologicalReferenceLink(55, 1, 7, "2 Timóteo 1:7", "Porque Deus não nos tem dado espírito de covardia, mas de poder, de amor e de moderação.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "contentamento_autarkeia",
            termPt = "Contentamento e Suficiência em Deus (Autarkeia)",
            category = "Vida Cristã & Aliança",
            originalTerms = "αὐτάρκεια (Autarkeia) • ἀρκέω (Arkeo)",
            strongCodes = listOf("G0841", "G0714", "G0842"),
            summary = "A serenidade aprendida na comunhão com Cristo que torna o coração satisfeito tanto na abundância quanto na escassez.",
            biblicalTheology = "Enquanto os estoicos entendiam 'Autarkeia' como autossuficiência humana, Paulo redefine o termo cristologicamente: 'tudo posso naquele que me fortalece' (Fp 4:11-13). A piedade com contentamento é grande fonte de lucro (1Tm 6:6), pois a promessa divina garante: 'De maneira alguma te deixarei' (Hb 13:5).",
            homileticalApplication = "O contentamento nasce da gratidão pela presença fiel de Deus, vacinando a alma contra a inveja e o consumismo ansioso.",
            keyPassages = listOf(
                TheologicalReferenceLink(50, 4, 11, "Filipenses 4:11", "Aprendi a viver contente em toda e qualquer situação."),
                TheologicalReferenceLink(54, 6, 6, "1 Timóteo 6:6", "De fato, grande fonte de lucro é a piedade com o contentamento."),
                TheologicalReferenceLink(58, 13, 5, "Hebreus 13:5", "Seja a vossa vida sem avareza. Contentai-vos com as coisas que tendes.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "justica_social_cuidado_pobres",
            termPt = "Justiça e Cuidado aos Pobres (Aniy / Ptochos)",
            category = "Vida Cristã & Aliança",
            originalTerms = "עָנִי (Aniy) • πτωχός (Ptochos) • צְדָקָה (Tsedaqah)",
            strongCodes = listOf("H6041", "H0034", "G4434", "G1654"),
            summary = "A compaixão ativa de Deus pelos vulneráveis — órfãos, viúvas, estrangeiros e pobres — refletida na generosidade e justiça concreta do seu povo.",
            biblicalTheology = "A Lei e os Profetas associam a verdadeira adoração à defesa do oprimido (Dt 15:7-11; Is 58:6-10; Mq 6:8). Jesus inaugura seu ministério anunciando boas-novas aos pobres (Lc 4:18) e declara bem-aventurados os humildes de espírito (Mt 5:3). Tiago resume a religião pura no cuidado prático aos desamparados (Tg 1:27; 1Jo 3:17).",
            homileticalApplication = "A fé genuína nunca é indiferente à dor alheia: amar a Deus invisível comprova-se na misericórdia prática ao próximo necessitado.",
            keyPassages = listOf(
                TheologicalReferenceLink(33, 6, 8, "Miqueias 6:8", "Que pratiques a justiça, e ames a misericórdia, e andes humildemente com o teu Deus."),
                TheologicalReferenceLink(20, 19, 17, "Provérbios 19:17", "Quem se compadece do pobre ao Senhor empresta, e este lhe paga o seu benefício."),
                TheologicalReferenceLink(59, 1, 27, "Tiago 1:27", "A religião pura e sem mácula é esta: visitar os órfãos e as viúvas nas suas tribulações.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "vigilancia_sobriedade_gregoreo",
            termPt = "Vigilância e Sobriedade (Gregoreo / Nepho)",
            category = "Escatologia",
            originalTerms = "שָׁקַד (Shaqad) • γρηγορέω (Gregoreo) • νήφω (Nepho)",
            strongCodes = listOf("G1127", "G3525", "H8245"),
            summary = "A prontidão espiritual alerta e equilibrada de quem aguarda a volta de Cristo e resiste à apatia moral e aos enganos do tempo presente.",
            biblicalTheology = "Jesus repetidamente exorta os discípulos a vigiar ('Gregoreo') porque não conhecem o dia nem a hora da sua vinda (Mt 24:42; Mc 13:33-37). Paulo e Pedro unem vigilância à sobriedade ('Nepho'), chamando os filhos da luz a viverem despertos, lúcidos e firmes na fé (1Ts 5:6; 1Pe 5:8).",
            homileticalApplication = "Vigiar não significa viver em alarme ansioso, mas cultivar lucidez diária na oração, na Palavra e na fidelidade ao dever.",
            keyPassages = listOf(
                TheologicalReferenceLink(40, 24, 42, "Mateus 24:42", "Portanto, vigiai, porque não sabeis em que dia vem o vosso Senhor."),
                TheologicalReferenceLink(52, 5, 6, "1 Tessalonicenses 5:6", "Assim, pois, não durmamos como os demais; pelo contrário, vigiemos e sejamos sóbrios."),
                TheologicalReferenceLink(60, 5, 8, "1 Pedro 5:8", "Sede sóbrios e vigilantes. O diabo, vosso adversário, anda em derredor.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "zelo_pelo_senhor_qinah_zelos",
            termPt = "Zelo Santo pelo Senhor (Qinah / Zelos)",
            category = "Doutrina & Deus",
            originalTerms = "קִנְאָה (Qinah) • ζῆλος (Zelos)",
            strongCodes = listOf("H7068", "G2205", "G2206"),
            summary = "O ardor protetor de Deus pela sua glória e pelo bem do seu povo, bem como a devoção fervorosa e pura do crente pelas boas obras e pela casa de Deus.",
            biblicalTheology = "O zelo divino ('Qinah') expressa o amor pactual que não tolera rivais nem o abandono do seu povo (Is 9:7; Zc 8:2). Em Cristo, o zelo pela casa do Pai manifesta-se na purificação do templo (Sl 69:9; Jo 2:17), e os redimidos são purificados para serem 'zelosos de boas obras' (Tt 2:14; Rm 12:11).",
            homileticalApplication = "O zelo bíblico une fervor e discernimento: protege contra a mornidão espiritual sem jamais cair em fanatismo sem amor.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 2, 17, "João 2:17", "O zelo da tua casa me consumirá."),
                TheologicalReferenceLink(56, 2, 14, "Tito 2:14", "Para remir-nos de toda iniquidade e purificar, para si mesmo, um povo exclusivamente seu, zeloso de boas obras."),
                TheologicalReferenceLink(45, 12, 11, "Romanos 12:11", "No zelo, não sejais remissos; sede fervorosos de espírito, servindo ao Senhor.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "juizo_final_ressurreicao_mortos",
            termPt = "Juízo Final e Ressurreição Geral (Krisis / Bema)",
            category = "Escatologia",
            originalTerms = "דִּין (Din) • κρίσις (Krisis) • βῆμα (Bema)",
            strongCodes = listOf("H1779", "G2920", "G0968"),
            summary = "O comparecimento universal de toda a humanidade diante do tribunal reto de Cristo na consumação dos séculos, revelando a justiça perfeita de Deus.",
            biblicalTheology = "Daniel 12:2 e João 5:28-29 anunciam a ressurreição universal no último dia. O Pai confiou todo juízo ao Filho (At 17:31). Os que estão em Cristo não enfrentam condenação (Rm 8:1), mas terão suas obras avaliadas para galardão no tribunal de Cristo ('Bema', 2Co 5:10), enquanto o mal será julgado definitivamente no Grande Trono Branco (Ap 20:11-15).",
            homileticalApplication = "A certeza do juízo final conforta os injustiçados — nenhuma injustiça passará impune — e motiva cada cristão a viver com integridade e urgência missionária.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 17, 31, "Atos 17:31", "Estabeleceu um dia em que há de julgar o mundo com justiça, por meio de um varão que destinou."),
                TheologicalReferenceLink(47, 5, 10, "2 Coríntios 5:10", "Porque importa que todos nós compareçamos perante o tribunal de Cristo."),
                TheologicalReferenceLink(66, 20, 12, "Apocalipse 20:12", "Vi também os mortos, os grandes e os pequenos, postos em pé diante do trono.")
            )
        )
    )
}
