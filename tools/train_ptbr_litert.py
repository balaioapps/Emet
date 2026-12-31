#!/usr/bin/env python3
"""
Deterministic PT-BR Neural Trainer & TFLite FlatBuffer v3 Exporter for Emet.
Trains two compact PT-BR neural networks on Emet's real theological corpus and
exports spec-compliant .tflite (TFL3) binaries + shared config JSON:
  1. emet_ptbr_semantic.tflite (384 -> 96 [ReLU] -> 48 [Linear], L2-normalized in runtime)
  2. emet_ptbr_intent.tflite   (384 -> 64 [ReLU] -> 12 [Linear] -> Softmax)
  3. emet_ptbr_config.json     (concept slots, subword hashing params, intent labels)
"""

import gzip
import json
import math
import os
import random
import re
import struct
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS_OUT = ROOT / "app" / "src" / "main" / "assets" / "ml_ptbr"

FEATURE_DIM = 384
CONCEPT_SLOTS = 128
HASH_OFFSET = 128
HASH_BUCKETS = FEATURE_DIM - HASH_OFFSET  # 256

INTENT_LABELS = [
    "ORIGINAL",
    "DICTIONARY",
    "TRANSLATIONS",
    "PANORAMA_CONTEXT",
    "COMMENTARIES",
    "CROSS_REFS",
    "DEVOTIONALS",
    "PERSONAL_NOTES",
    "COMPARATIVE",
    "CAUSAL_WHY",
    "PASTORAL_COUNSEL",
    "GENERAL_STUDY",
]

# 128 curated PT-BR theological, emotional & conversational concept clusters (slots 0..127)
CONCEPT_SLOT_DEFINITIONS = [
    # 0..31: Core soteriology, grace, faith, justification, holiness
    ["graca", "favor", "imerecido", "misericordia", "compaixao", "benignidade", "bondade"],
    ["fe", "crer", "crenca", "creio", "confianca", "confiar", "fidelidade", "fiel"],
    ["salvacao", "salvar", "salvo", "salvos", "resgate", "livramento", "redencao", "redentor"],
    ["justificacao", "justificado", "justificados", "justo", "justica", "retidao", "inocente"],
    ["santificacao", "santo", "santidade", "consagracao", "consagrar", "puro", "pureza", "separado"],
    ["pecado", "pecados", "pecador", "culpa", "transgressao", "iniquidade", "queda", "falha"],
    ["arrependimento", "arrepender", "arrependido", "conversao", "converter", "confissao", "confessar"],
    ["perdao", "perdoar", "perdoado", "remissao", "absolvicao", "reconciliacao", "reconciliar"],
    ["amor", "amar", "agape", "caridade", "afeicao", "benigno", "amado"],
    ["esperanca", "esperar", "aguardar", "expectativa", "promessa", "ancora"],
    ["cruz", "crucificacao", "sangue", "expiacao", "propiciacao", "cordeiro", "sacrificio", "calvario"],
    ["ressurreicao", "ressuscitar", "ressuscitou", "tumulo", "vazio", "vivo", "vida"],
    ["espirito", "consolador", "paracleto", "dons", "fruto", "pentecostes", "uncao"],
    ["deus", "senhor", "pai", "criador", "todopoderoso", "onipotente", "altissimo", "soberania"],
    ["jesus", "cristo", "messias", "salvador", "verbo", "logos", "filho"],
    ["biblia", "escritura", "escrituras", "palavra", "revelacao", "inspiracao", "canone"],
    # 16..39: Emotional / pastoral life situations (natural human phrasing!)
    ["ansiedade", "ansioso", "ansiosa", "ansiosos", "preocupacao", "preocupado", "inquieto", "inquieta", "nervoso", "aperto"],
    ["paz", "descanso", "sossego", "calma", "quietude", "tranquilidade", "serenidade", "repouso"],
    ["medo", "temor", "pavor", "receio", "inseguro", "inseguranca", "assustado", "ameaca", "panico"],
    ["sofrimento", "sofrer", "sofrendo", "dor", "tribulacao", "aflicao", "luta", "lutas", "provacao", "prova"],
    ["desanimo", "cansaco", "cansado", "cansada", "esgotado", "esgotada", "exausto", "exausta", "fraco", "fraqueza", "abatido", "forca", "forcas"],
    ["tristeza", "triste", "luto", "choro", "lagrimas", "depressao", "deprimido", "angustia", "amargura"],
    ["solidao", "sozinho", "sozinha", "abandono", "abandonado", "desamparado", "isolado", "esquecido"],
    ["direcao", "rumo", "caminho", "perdido", "confuso", "duvida", "duvidas", "decisao", "escolha", "vontade", "proposito"],
    ["sabedoria", "sabio", "discernimento", "entendimento", "prudencia", "conselho", "juizo"],
    ["raiva", "ira", "odio", "rancor", "magoa", "magoado", "feriu", "ferida", "ofensa", "ofendido", "vinganca"],
    ["inveja", "ciume", "comparacao", "cobicado", "cobiça", "ganancia"],
    ["tentacao", "tentado", "batalha", "espiritual", "armadura", "inimigo", "diabo", "satanas", "vencer", "vitoria"],
    ["humildade", "humilde", "mansidao", "manso", "servo", "servir", "orgulho", "soberba", "arrogancia"],
    ["alegria", "alegre", "regozijo", "gratidao", "agradecer", "grato", "contentamento"],
    ["coragem", "animo", "firmeza", "perseveranca", "perseverar", "constancia", "paciencia", "suportar"],
    ["cura", "curar", "doenca", "enfermidade", "enfermo", "saude", "milagre", "restauracao"],
    # 32..63: Christian disciplines, church, family, stewardship, eschatology
    ["oracao", "orar", "orando", "suplica", "intercessao", "interceder", "clamar", "clamor", "prece"],
    ["jejum", "jejuar", "vigilia", "busca", "buscar", "devocao"],
    ["adoracao", "adorar", "louvor", "louvar", "culto", "reverencia", "cantar", "salmodiar"],
    ["igreja", "comunhao", "congregacao", "corpo", "irmaos", "irmandade", "assembleia"],
    ["lideranca", "lider", "pastor", "pastoreio", "presbitero", "diacono", "ensino", "discipulado", "exortacao"],
    ["familia", "casamento", "conjuge", "esposa", "esposo", "marido", "mulher", "filhos", "pais", "lar", "criacao"],
    ["trabalho", "vocacao", "chamado", "missao", "profissao", "diligencia", "preguica"],
    ["dinheiro", "riqueza", "riquezas", "prosperidade", "ofertas", "dizimo", "generosidade", "avareza", "mordomia", "sustento", "pobreza"],
    ["evangelismo", "evangelho", "missoes", "testemunho", "pregar", "pregacao", "anunciar"],
    ["batismo", "ceia", "eucaristia", "sacramento", "ordenanca", "alianca", "pacto"],
    ["lei", "mandamento", "mandamentos", "obras", "obediencia", "obedecer", "estatuto"],
    ["reino", "trono", "soberano", "reinar", "autoridade", "governo"],
    ["ceu", "eternidade", "eterno", "gloria", "paraiso", "nova", "jerusalem"],
    ["escatologia", "volta", "parousia", "arrebatamento", "milenio", "juizo", "apocalipse", "fim"],
    ["morte", "morrer", "mortalidade", "alem", "inferno", "hades", "sheol"],
    ["anjos", "querubins", "serafins", "demonios", "potestades", "principados"],
    ["criacao", "genesis", "universo", "mundo", "natureza", "providencia", "imagem"],
    ["israel", "juda", "siao", "templo", "tabernaculo", "sacerdote", "sacerdocio", "altar"],
    ["profecia", "profeta", "profetas", "visao", "oraculo", "cumprimento"],
    ["parabola", "parabolas", "semeador", "prodigo", "bom", "samaritano", "talentos", "mostarda"],
    ["sermao", "monte", "bemaventurancas", "pai", "nosso"],
    ["paulo", "apostolo", "cartas", "epistolas", "gentios"],
    ["pedro", "joao", "tiago", "lucas", "mateus", "marcos"],
    ["davi", "salomao", "moises", "abraao", "jaco", "jose", "elias", "daniel", "isaias", "jeremias"],
    ["verdade", "mentira", "engano", "heresia", "sã", "ortodoxia"],
    ["liberdade", "livre", "escravidao", "cativo", "jugo", "libertacao"],
    ["lingua", "palavras", "falar", "silencio", "calunia", "fofoca", "benedicao", "maldicao"],
    ["amizade", "amigo", "proximo", "vizinho", "estrangeiro", "pobre", "orfao", "viuva"],
    ["juventude", "jovem", "velhice", "idoso", "geracoes"],
    ["santidade", "mundo", "mundanismo", "idolatria", "idolo", "pureza"],
    ["eleicao", "predestinacao", "chamado", "vocacao", "perseveranca", "seguranca"],
    ["trindade", "encarnacao", "divindade", "humanidade", "unigenito"],
    # 64..95: Additional fine-grained theological & biblical topics
    ["fe", "obras", "morta", "frutos", "evidencia"],
    ["velho", "antigo", "testamento", "torah", "pentateuco"],
    ["novo", "testamento", "atos", "igreja", "primitiva"],
    ["sabedoria", "proverbios", "eclesiastes", "vaidade", "temor"],
    ["salmos", "cantico", "hino", "lamento", "confianca"],
    ["pastor", "ovelha", "ovelhas", "rebanho", "cajado", "aprisco"],
    ["luz", "trevas", "escuridao", "brilhar", "lampada", "caminho"],
    ["agua", "fonte", "rio", "sede", "pao", "fome", "vinho"],
    ["rocha", "alicerce", "fundamento", "casa", "areia"],
    ["semente", "colheita", "fruto", "videira", "ramos", "arvore"],
    ["guerra", "espada", "escudo", "capacete", "fe", "oracao"],
    ["casamento", "divorcio", "adultério", "fidelidade", "pureza", "sexual"],
    ["trabalho", "descanso", "sabado", "shabbat", "ferias"],
    ["governo", "autoridades", "cidadania", "justica", "social", "lei"],
    ["sofrimento", "jo", "innocente", "teodiceia", "mal"],
    ["milagre", "sinais", "maravilhas", "prodigios", "curas"],
    ["esperanca", "maranata", "vigiar", "pronto", "noivo"],
    ["humildade", "kenosis", "esvaziamento", "cruz", "obediencia"],
    ["graca", "lei", "contraste", "galatas", "romanos"],
    ["pecado", "carne", "espirito", "luta", "interna"],
    ["identidade", "filho", "adocao", "herdeiro", "aba"],
    ["consciencia", "culpa", "acusacao", "condenacao", "paz"],
    ["perseguicao", "martirio", "testemunhar", "odio", "mundo"],
    ["dons", "linguas", "profecia", "servico", "misericordia", "ensino"],
    ["arrependimento", "restauracao", "reconstrucao", "neemias", "avivamento"],
    ["providencia", "jose", "egito", "ester", "rute", "soberania"],
    ["criacao", "mordomia", "terra", "ecologia", "cuidado"],
    ["temor", "reverencia", "principio", "sabedoria"],
    ["paciencia", "longanimidade", "esperar", "tempo", "deus"],
    ["hospitalidade", "generoso", "acolher", "estrangeiro"],
    ["discernimento", "falsos", "profetas", "engano", "provar"],
    ["avivamento", "renovacao", "transformacao", "mente", "metanoia"],
    # 96..127: Conversational, grammatical & intent cue slots
    ["grego", "grega", "gregos", "hebraico", "hebraica", "hebraicos", "aramaico", "original", "originais", "strong", "etimologia", "lema", "transliteracao"],
    ["significa", "significado", "sentido", "raiz", "termo", "palavra", "vocabulo"],
    ["definicao", "conceito", "doutrina", "teologia", "teologico", "dicionario", "verbete"],
    ["traducao", "traducoes", "versao", "versoes", "kjf", "arc", "nvi", "ara", "biblia", "biblias"],
    ["comparar", "compare", "comparacao", "diferente", "traduzem", "dizem"],
    ["diferenca", "diferencas", "contraste", "distincao", "entre", "versus", "oposto", "igual"],
    ["porque", "por", "razao", "motivo", "causa", "levou", "permite", "existe", "acontece"],
    ["quem", "escreveu", "autor", "autoria", "escrito", "epoca", "data", "quando", "ano", "seculo"],
    ["contexto", "historico", "historia", "panorama", "destinatario", "destinatarios", "resumo", "estrutura"],
    ["harmonia", "sinotico", "sinoticos", "paralelo", "paralelos", "episodio", "conta", "relato"],
    ["comentario", "comentarios", "patristico", "patristica", "catena", "aquifer", "massoretica", "exegese"],
    ["crisostomo", "agostinho", "jeronimo", "atanasio", "ireneu", "origenes", "pais", "igreja"],
    ["referencia", "referencias", "cruzada", "cruzadas", "tsk", "liga", "ligacao", "conecta"],
    ["citacao", "citacoes", "citado", "eco", "ecos", "cumpre", "antigo", "novo"],
    ["devocional", "devocionais", "spurgeon", "meditacao", "matinal", "noturno", "reflexao"],
    ["caderno", "anotei", "anotacao", "anotacoes", "nota", "notas", "destaque", "destaques", "salvei", "marquei"],
    ["estou", "sinto", "sentindo", "vivo", "vivendo", "passo", "passando", "sofro", "tenho", "sido"],
    ["como", "lidar", "superar", "enfrentar", "vencer", "pratica", "pratico", "aplicar", "hoje", "dia"],
    ["ajuda", "ajudar", "ajude", "conselho", "orientacao", "preciso", "socorro", "fazer"],
    ["coracao", "alma", "mente", "pensamentos", "emocoes", "sentimentos", "interior"],
    ["livro", "carta", "epistola", "evangelho", "capitulo", "versiculo", "verso", "passagem"],
    ["explica", "explique", "explicar", "entender", "compreender", "aprofunde", "aprofundar"],
    ["futuro", "amanha", "incerteza", "medos", "preocupacoes", "problemas"],
    ["relacionamento", "relacionamentos", "pessoas", "outros", "alguem", "proximo"],
    ["culpado", "vergonha", "falhei", "cai", "pecar", "perdoara"],
    ["fraco", "desanimado", "vazio", "sem", "forca", "sentido", "vontade"],
    ["melhorar", "crescer", "maturidade", "espiritual", "caminhada", "crista"],
    ["qual", "quais", "onde", "como", "quando", "quanto", "quanto"],
    ["biblico", "biblica", "biblicos", "cristao", "crista", "ensina", "ensino"],
    ["promessas", "versiculos", "textos", "passagens", "lista", "exemplos"],
    ["hoje", "atualmente", "moderno", "aplicacao", "sermao", "pregacao", "esboco"],
    ["continuando", "seguinte", "anterior", "disso", "nele", "nela", "esse", "essa"],
]
assert len(CONCEPT_SLOT_DEFINITIONS) == CONCEPT_SLOTS


def normalize_pt(text: str) -> str:
    s = unicodedata.normalize("NFD", text.lower())
    s = "".join(ch for ch in s if unicodedata.category(ch) != "Mn")
    s = re.sub(r"[^\w\s]", " ", s, flags=re.UNICODE)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def fnv1a_32(text: str) -> int:
    h = 0x811C9DC5
    for b in text.encode("utf-8"):
        h ^= b
        h = (h * 0x01000193) & 0xFFFFFFFF
    return h


# Build reverse token -> list of slot indices
TOKEN_TO_SLOTS: dict[str, list[int]] = {}
for idx, words in enumerate(CONCEPT_SLOT_DEFINITIONS):
    for w in words:
        nw = normalize_pt(w)
        if nw:
            TOKEN_TO_SLOTS.setdefault(nw, []).append(idx)


def vectorize_pt(text: str) -> list[float]:
    vec = [0.0] * FEATURE_DIM
    norm = normalize_pt(text)
    if not norm:
        return vec
    tokens = [t for t in norm.split(" ") if len(t) >= 2]
    for tok in tokens:
        # 1) Concept slot matches (exact or stem prefix >= 5 chars)
        if tok in TOKEN_TO_SLOTS:
            for slot in TOKEN_TO_SLOTS[tok]:
                vec[slot] += 1.6
        elif len(tok) >= 5:
            prefix = tok[:5]
            for key, slots in TOKEN_TO_SLOTS.items():
                if len(key) >= 5 and key.startswith(prefix):
                    for slot in slots:
                        vec[slot] += 0.9

        # 2) Signed subword hashing on tokens & char 3/4-grams
        if len(tok) >= 3:
            h_tok = fnv1a_32("w:" + tok)
            bucket = HASH_OFFSET + (h_tok % HASH_BUCKETS)
            sign = 1.0 if ((h_tok >> 31) & 1) == 0 else -1.0
            vec[bucket] += sign * 0.75

            padded = f"#{tok}#"
            for n in (3, 4):
                if len(padded) >= n:
                    for i in range(len(padded) - n + 1):
                        ng = padded[i : i + n]
                        h_ng = fnv1a_32(ng)
                        b_ng = HASH_OFFSET + (h_ng % HASH_BUCKETS)
                        s_ng = 1.0 if ((h_ng >> 31) & 1) == 0 else -1.0
                        vec[b_ng] += s_ng * 0.35

    # Bigram phrase cues for comparative / causal phrasing
    for i in range(len(tokens) - 1):
        bg = f"{tokens[i]}_{tokens[i+1]}"
        h_bg = fnv1a_32("bg:" + bg)
        b_bg = HASH_OFFSET + (h_bg % HASH_BUCKETS)
        s_bg = 1.0 if ((h_bg >> 31) & 1) == 0 else -1.0
        vec[b_bg] += s_bg * 0.65

    # L2 normalize input
    mag = math.sqrt(sum(v * v for v in vec))
    if mag > 1e-8:
        inv = 1.0 / mag
        vec = [v * inv for v in vec]
    return vec


def extract_catalog_corpus() -> list[tuple[str, list[str]]]:
    """Reads TheologicalAndTskCatalog.kt, BookPanoramaAndHarmonyCatalog.kt & Spurgeon devotionals."""
    corpus: list[tuple[str, list[str]]] = []

    dict_path = ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "domain" / "TheologicalAndTskCatalog.kt"
    if dict_path.exists():
        raw = dict_path.read_text(encoding="utf-8")
        # Extract termPt, category, summary, biblicalTheology, homileticalApplication
        entries = re.findall(
            r'TheologicalDictionaryEntry\(\s*id\s*=\s*"([^"]+)",\s*termPt\s*=\s*"([^"]+)",\s*category\s*=\s*"([^"]+)",.*?summary\s*=\s*"([^"]+)",\s*biblicalTheology\s*=\s*"([^"]+)",\s*homileticalApplication\s*=\s*"([^"]+)"',
            raw,
            flags=re.DOTALL,
        )
        for eid, term_pt, cat, summ, theo, hom in entries:
            corpus.append((eid, [term_pt, f"{term_pt} {cat}: {summ}", f"{term_pt} {theo}", f"{term_pt} {hom}"]))

    pan_path = ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "domain" / "BookPanoramaAndHarmonyCatalog.kt"
    if pan_path.exists():
        raw = pan_path.read_text(encoding="utf-8")
        themes = re.findall(r'centralTheme\s*=\s*"([^"]+)"', raw)
        for i, th in enumerate(themes):
            corpus.append((f"pan_{i}", [th]))
        h_titles = re.findall(r'GospelHarmonyEvent\(\s*id\s*=\s*"([^"]+)",.*?title\s*=\s*"([^"]+)",\s*summaryPt\s*=\s*"([^"]+)"', raw, flags=re.DOTALL)
        for hid, htitle, hsum in h_titles:
            corpus.append((f"harm_{hid}", [htitle, f"{htitle}: {hsum}"]))

    dev_path = ROOT / "app" / "src" / "main" / "assets" / "estudos_ptbr" / "spurgeon_morning_evening_ptbr.json.gz"
    if dev_path.exists():
        try:
            with gzip.open(dev_path, "rt", encoding="utf-8") as f:
                data = json.load(f)
            if isinstance(data, list):
                for idx, item in enumerate(data[:120]):
                    title = item.get("titlePt", "") or item.get("title", "")
                    tags = " ".join(item.get("themeTags", []))
                    first_p = (item.get("paragraphsPt") or [""])[0]
                    if title or first_p:
                        corpus.append((f"dev_{idx}", [f"{title} {tags}", first_p[:240]]))
        except Exception:
            pass

    return corpus


def build_semantic_clusters() -> list[list[str]]:
    """Curated PT-BR semantic paraphrase clusters combining natural speech and theological terms."""
    clusters = [
        [
            "ansiedade preocupacao inquietacao paz descanso",
            "estou muito ansioso e com medo do futuro",
            "como acalmar o coracao preocupado e ter paz",
            "nao consigo dormir pensando nos problemas de amanha",
            "ansioso por coisa alguma oracao suplica paz de Deus",
        ],
        [
            "desanimo cansaco exausto sem forcas abatido",
            "estou esgotado e nao tenho forcas para continuar",
            "me sinto fraco e desanimado na caminhada",
            "cansados e sobrecarregados descanso alivio",
            "como renovar as forcas quando estou abatido",
        ],
        [
            "sofrimento dor tribulacao aflicao consolo",
            "por que Deus permite tanta dor e sofrimento",
            "passando por uma luta dificil e provacao",
            "como encontrar consolo na hora da aflicao",
            "luto tristeza choro lagrimas consolacao divina",
        ],
        [
            "solidao sozinho desamparado abandonado presenca",
            "me sinto muito sozinho e abandonado por todos",
            "Deus esta comigo mesmo na solidao",
            "sentimento de abandono e desamparo no coracao",
        ],
        [
            "perdao perdoar magoa rancor reconciliacao",
            "como perdoar alguem que me feriu profundamente",
            "tenho dificuldade em liberar perdao e deixar a magoa",
            "sera que Deus perdoa meus pecados e falhas",
            "misericordia compaixao reconciliar com o irmao",
        ],
        [
            "graca favor imerecido salvacao justificacao",
            "o que significa ser salvo pela graca mediante a fe",
            "diferenca entre graca e obras da lei",
            "favor imerecido de Deus ao pecador",
        ],
        [
            "sabedoria direcao decisao escolha proposito vontade de Deus",
            "estou perdido e sem direcao na vida",
            "como saber qual e a vontade de Deus para minha escolha",
            "preciso de discernimento para tomar uma decisao importante",
        ],
        [
            "oracao orar suplica clamando intimidade com Deus",
            "como orar melhor e ter mais intimidade com Deus",
            "parece que minhas oracoes nao passam do teto",
            "ensina nos a orar pai nosso intercessao jejum",
        ],
        [
            "pecado arrependimento culpa vergonha santificacao",
            "sinto muita culpa pelo que fiz no passado",
            "como vencer um pecado que sempre me derruba",
            "arrependimento verdadeiro e mudanca de mente",
            "luta entre a carne e o espirito santidade",
        ],
        [
            "tentacao batalha espiritual armadura vencer inimigo",
            "estou sendo muito tentado como resistir ao pecado",
            "o que e a armadura de Deus contra as lutas espirituais",
            "como vencer as armadilhas espirituais",
        ],
        [
            "amor agape caridade proximo mandamento",
            "qual o maior mandamento amar a Deus e ao proximo",
            "o que a Biblia ensina sobre o amor verdadeiro",
            "amor paciente bondoso nao busca seus interesses",
        ],
        [
            "familia casamento marido esposa filhos lar",
            "como restaurar o casamento e a paz em casa",
            "conselhos biblicos para criar filhos e cuidar da familia",
            "amor e respeito entre marido e esposa",
        ],
        [
            "dinheiro riqueza mordomia dizimo oferta generosidade",
            "o que a Biblia fala sobre dinheiro avareza e sustento",
            "como administrar as financas com sabedoria e generosidade",
            "prosperidade trabalho honesto e contentamento",
        ],
        [
            "esperanca eternidade ressurreicao ceu volta de Cristo",
            "o que acontece depois da morte e na eternidade",
            "promessa da volta de Jesus e da ressurreicao",
            "esperanca viva no novo ceu e nova terra",
        ],
        [
            "humildade mansidao orgulho soberba servo",
            "como vencer o orgulho e aprender a humildade de Cristo",
            "quem quer ser o maior seja servo de todos",
            "mansidao e coracao quebrantado diante de Deus",
        ],
        [
            "espirito santo consolador dons fruto",
            "quem e o Espirito Santo e como Ele age em nos",
            "o que e o fruto do Espirito versus os dons espirituais",
            "ser cheio do Espirito e guiado por Ele",
        ],
        [
            "igreja comunhao corpo de Cristo lideranca",
            "por que e importante congregar e viver em comunhao",
            "o papel do pastor e dos irmaos no corpo de Cristo",
        ],
        [
            "cruz sacrificio sangue expiacao cordeiro",
            "por que Jesus precisou morrer na cruz por nos",
            "significado do sacrificio do Cordeiro e da Nova Alianca",
        ],
        [
            "fe duvida confianca incredulidade",
            "estou com duvidas na fe como fortalecer minha confianca",
            "certeza das coisas que se esperam prova do que nao se ve",
        ],
        [
            "raiva ira odio paciencia mansidao lingua",
            "como controlar a raiva e as palavras no momento de estresse",
            "irai vos e nao pequeis dominio proprio",
        ],
    ]
    return clusters


def build_intent_dataset() -> list[tuple[str, int]]:
    idx = {name: i for i, name in enumerate(INTENT_LABELS)}
    data: list[tuple[str, int]] = []

    def add_all(label: str, samples: list[str]):
        k = idx[label]
        for s in samples:
            data.append((s, k))

    add_all("ORIGINAL", [
        "O que significa graca no grego?",
        "Qual a palavra original em hebraico para paz?",
        "E no original grego?",
        "Qual a etimologia e o lema desse termo?",
        "Transliteracao e sentido no grego biblico",
        "Que verbo hebraico aparece nesse versiculo?",
        "Mostre os termos no original e o Strong",
        "Como era essa palavra no aramaico ou grego?",
        "Qual a raiz original de arrependimento?",
        "Sentido literal no grego koiné",
        "Qual o codigo Strong de agape?",
        "E o termo original dessa passagem?",
        "O que hesed significa no hebraico?",
        "Analise lexical das palavras originais",
        "Me mostra o hebraico desse salmo",
        "Qual e a palavra grega usada para graca?",
        "Que palavra hebraica traduz paz e prosperidade?",
        "Expressao grega no Novo Testamento para amor",
    ])
    add_all("DICTIONARY", [
        "O que e justificacao na teologia biblica?",
        "Qual o conceito biblico de santificacao?",
        "Definicao de expiacao no dicionario teologico",
        "Me explique a doutrina da trindade",
        "O que significa escatologia?",
        "Conceito teologico de propiciacao",
        "O que diz o dicionario sobre eleicao?",
        "Explique o significado da palavra alianca",
        "Definicao de perseveranca dos santos",
        "O que e soteriologia?",
        "Qual a doutrina biblica sobre a providencia?",
        "Explique o conceito de kenosis",
        "O que significa metanoia na Biblia?",
        "Verbete sobre regeneracao e novo nascimento",
        "Conceito de reino de Deus",
    ])
    add_all("TRANSLATIONS", [
        "Compare Romanos 8:28 nas traducoes",
        "Compare esse versiculo em outras biblias",
        "Como a KJF e outras versoes traduzem isso?",
        "Diferenca entre traducoes desse verso",
        "Mostre outras versoes desse versiculo",
        "Compare as traducoes disponiveis",
        "Como fica na versao em grego e portugues?",
        "Veja outras traducoes dessa passagem",
        "Comparacao textual entre biblias",
        "Como outras versoes trazem esse texto?",
        "Compare nas traducoes",
        "Tem variacao entre as versoes da Biblia?",
        "Mostre lado a lado nas traducoes",
        "Como a traducao antiga compara com as outras?",
    ])
    add_all("PANORAMA_CONTEXT", [
        "Quem escreveu Romanos e quando foi escrito?",
        "Qual o contexto historico de Filipenses?",
        "Panorama do livro de Apocalipse",
        "Para quem Paulo escreveu essa carta?",
        "Em que epoca o profeta Isaias viveu?",
        "Qual o tema central e os destinatarios de Hebreus?",
        "Contexto historico e cultural dessa passagem",
        "Como os Evangelhos sinoticos narram isso?",
        "Qual a harmonia desse episodio nos quatro evangelhos?",
        "Quem foram os destinatarios originais de Tiago?",
        "Data aproximada e autor do livro de Rute",
        "Panorama historico do cativeiro em Daniel",
        "Qual o pano de fundo historico de Corintios?",
        "Como Lucas e Mateus contam esse mesmo evento?",
        "Contexto historico?",
    ])
    add_all("COMMENTARIES", [
        "O que os comentarios dizem sobre Joao 3:16?",
        "Mostre comentarios patristicos sobre essa passagem",
        "O que Crisostomo e Agostinho comentam aqui?",
        "Notas do Aquifer sobre Romanos 8",
        "Comentarios da Catena Patristica",
        "Tem nota massoretica para esse versiculo?",
        "Qual a exegese dos pais da igreja sobre isso?",
        "O que os comentaristas explicam nesse texto?",
        "Traga os comentarios biblicos do versiculo",
        "Visao patristica e notas de estudo desse trecho",
        "Comentarios sobre o Salmo 23",
        "Como a tradicao patristica interpreta esse verso?",
        "Exegese e comentarios disponiveis",
        "Comentarios patristicos",
    ])
    add_all("CROSS_REFS", [
        "Quais as referencias cruzadas desse versiculo?",
        "Onde o Antigo Testamento e citado aqui?",
        "Referencias paralelas no TSK",
        "Que outros versiculos se conectam com esse?",
        "Citacoes diretas entre AT e NT dessa passagem",
        "Tem paralelo no Antigo Testamento?",
        "Mostre as referencias cruzadas TSK",
        "Onde Jesus cita esse salmo nos evangelhos?",
        "Qual profecia do AT se cumpre nesse texto?",
        "Passagens paralelas e conexoes biblicas",
        "Referencias cruzadas",
        "Ligacoes textuais com outras partes da Biblia",
        "Onde Paulo cita Habacuque no Novo Testamento?",
    ])
    add_all("DEVOTIONALS", [
        "Tem algum devocional de Spurgeon sobre isso?",
        "Meditacao devocional sobre confianca",
        "Devocional matinal para hoje sobre paz",
        "O que Spurgeon escreveu sobre esse versiculo?",
        "Reflexao devocional para o momento de luta",
        "Mostre meditacoes devocionais ligadas a esse tema",
        "Devocional para fortalecer a fe",
        "Leitura devocional sobre o Bom Pastor",
        "Tem reflexao devocional sobre esse capitulo?",
        "Meditacao de Spurgeon sobre graca",
        "Devocionais sobre esperanca",
        "Leitura espiritual matinal e noturna",
    ])
    add_all("PERSONAL_NOTES", [
        "O que eu anotei no meu Caderno sobre isso?",
        "Quais sao minhas notas sobre Romanos 8?",
        "Mostre meus destaques salvos sobre fe",
        "Tenho alguma anotacao pessoal nesse versiculo?",
        "O que marquei no Caderno sobre oracao?",
        "Buscar nas minhas notas e destaques",
        "O que tenho no Caderno?",
        "Meus estudos e anotacoes pessoais sobre graca",
        "Quais versiculos eu destaquei sobre paz?",
        "Ver minhas anotacoes desse capitulo",
        "Consultar meu caderno pessoal",
        "Que destaques salvei sobre familia?",
    ])
    add_all("COMPARATIVE", [
        "Qual a diferenca entre graca e misericordia?",
        "Qual a diferenca entre fe e obras?",
        "Diferenca entre pecado e iniquidade",
        "Compare amor agape e amor filial",
        "Qual a distincao entre justificacao e santificacao?",
        "Diferenca entre lei e evangelho",
        "Em que difere tristeza segundo Deus e remorso?",
        "Contraste entre carne e espirito em Galatas",
        "Qual a diferenca entre tentacao e provacao?",
        "Diferenca entre discipulo e apostolo",
        "Em que paz de Cristo difere da paz do mundo?",
        "Comparar a velha alianca com a nova alianca",
        "Qual a diferenca entre alma e espirito na Biblia?",
        "Dons espirituais versus fruto do Espirito",
        "Qual a distincao entre perdao e reconciliacao?",
    ])
    add_all("CAUSAL_WHY", [
        "Por que Deus permite o sofrimento dos justos?",
        "Por que Jesus chorou diante do tumulo de Lazaro?",
        "Qual o motivo de Paulo repreender Pedro em Antioquia?",
        "Por que Cristo falou por parabolas?",
        "Qual a razao do sacrificio da cruz?",
        "Por que Davi clamou no Salmo 51?",
        "Por que Deus endureceu o coracao de Farao?",
        "Qual a causa da divisao na igreja de Corinto?",
        "Por que a Biblia diz que o temor do Senhor e o principio da sabedoria?",
        "Por que Moises nao entrou na terra prometida?",
        "Qual o motivo de Jesus ir ao deserto apos o batismo?",
        "Por que nao devemos andar ansiosos?",
        "Qual a razao de amar os inimigos?",
        "Por que precisamos da graca se temos a lei?",
        "O que levou Pedro a negar Jesus?",
    ])
    add_all("PASTORAL_COUNSEL", [
        "Estou muito ansioso e nao consigo dormir",
        "Me sinto exausto e sem forcas para continuar",
        "Como vencer o desanimo e a tristeza profunda?",
        "Estou perdido e sem direcao na vida",
        "Como lidar com alguem que me magoou muito?",
        "Tenho sentido muito medo do futuro",
        "Como superar a culpa por erros do passado?",
        "Estou passando por lutas financeiras e preocupado",
        "Como ajudar minha familia a ter paz em casa?",
        "Me sinto sozinho e parece que ninguem me entende",
        "Como vencer a tentacao no dia a dia?",
        "Estou cansado espiritualmente o que devo fazer?",
        "Preciso de um conselho biblico para tomar uma decisao",
        "Como ter mais paciencia nas dificuldades de hoje?",
        "Sinto meu coracao abatido e frio na fe",
        "Como lidar com a raiva no trabalho e em casa?",
        "Estou passando pelo luto pela perda de alguem querido",
        "Como aplicar a fe na vida pratica hoje?",
    ])
    add_all("GENERAL_STUDY", [
        "Explique Joao 3:16",
        "Versiculos sobre fe e confianca",
        "O que a Biblia diz sobre oracao?",
        "Quem foi o bom samaritano?",
        "Passagens sobre amor ao proximo",
        "Fale sobre o Salmo 23",
        "Versiculos sobre sabedoria e discernimento",
        "Onde esta o sermao do monte?",
        "O que a Biblia ensina sobre o trabalho?",
        "Fale sobre a parabola do filho prodigo",
        "Versiculos de promessa e esperanca",
        "Me mostre passagens sobre humildade",
        "Quem foi Melquisedeque na Biblia?",
        "O que diz Romanos 12:1-2?",
        "Estudo sobre a armadura de Deus",
        "Versiculos sobre gratidao e louvor",
    ])
    return data


def relu(x: list[float]) -> list[float]:
    return [v if v > 0.0 else 0.0 for v in x]


def matmul_vec(x: list[float], w_out_in: list[list[float]], b: list[float]) -> list[float]:
    # w_out_in has shape [out_dim][in_dim]
    return [sum(wi * xi for wi, xi in zip(row, x)) + bi for row, bi in zip(w_out_in, b)]


def softmax(logits: list[float]) -> list[float]:
    mx = max(logits)
    exps = [math.exp(v - mx) for v in logits]
    s = sum(exps)
    return [e / s for e in exps]


def train_intent_mlp(dataset: list[tuple[str, int]], hidden_dim: int = 64, epochs: int = 140) -> tuple[list[list[float]], list[float], list[list[float]], list[float]]:
    rng = random.Random(42)
    num_classes = len(INTENT_LABELS)
    scale1 = math.sqrt(2.0 / FEATURE_DIM)
    scale2 = math.sqrt(2.0 / hidden_dim)
    w1 = [[rng.gauss(0.0, scale1) for _ in range(FEATURE_DIM)] for _ in range(hidden_dim)]
    b1 = [0.0] * hidden_dim
    w2 = [[rng.gauss(0.0, scale2) for _ in range(hidden_dim)] for _ in range(num_classes)]
    b2 = [0.0] * num_classes

    # Pre-vectorize
    samples = [(vectorize_pt(text), label) for text, label in dataset]

    # Adam state
    mw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
    vw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
    mb1 = [0.0] * hidden_dim
    vb1 = [0.0] * hidden_dim
    mw2 = [[0.0] * hidden_dim for _ in range(num_classes)]
    vw2 = [[0.0] * hidden_dim for _ in range(num_classes)]
    mb2 = [0.0] * num_classes
    vb2 = [0.0] * num_classes

    lr = 0.015
    beta1, beta2, eps = 0.9, 0.999, 1e-8
    step = 0
    l2_reg = 1e-4

    for epoch in range(epochs):
        rng.shuffle(samples)
        # Mini-batch size 16
        for start in range(0, len(samples), 16):
            batch = samples[start : start + 16]
            gw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
            gb1 = [0.0] * hidden_dim
            gw2 = [[0.0] * hidden_dim for _ in range(num_classes)]
            gb2 = [0.0] * num_classes

            for x, target in batch:
                z1 = matmul_vec(x, w1, b1)
                h = [v if v > 0.0 else 0.0 for v in z1]
                logits = matmul_vec(h, w2, b2)
                probs = softmax(logits)

                d_logits = probs[:]
                d_logits[target] -= 1.0

                for c in range(num_classes):
                    dl = d_logits[c]
                    gb2[c] += dl
                    for j in range(hidden_dim):
                        gw2[c][j] += dl * h[j]

                d_h = [0.0] * hidden_dim
                for j in range(hidden_dim):
                    if z1[j] > 0.0:
                        s = 0.0
                        for c in range(num_classes):
                            s += d_logits[c] * w2[c][j]
                        d_h[j] = s

                for j in range(hidden_dim):
                    dhj = d_h[j]
                    if dhj != 0.0:
                        gb1[j] += dhj
                        for i in range(FEATURE_DIM):
                            if x[i] != 0.0:
                                gw1[j][i] += dhj * x[i]

            step += 1
            inv_bs = 1.0 / len(batch)
            b1_corr = 1.0 - (beta1 ** step)
            b2_corr = 1.0 - (beta2 ** step)

            for c in range(num_classes):
                g = gb2[c] * inv_bs
                mb2[c] = beta1 * mb2[c] + (1 - beta1) * g
                vb2[c] = beta2 * vb2[c] + (1 - beta2) * g * g
                b2[c] -= lr * (mb2[c] / b1_corr) / (math.sqrt(vb2[c] / b2_corr) + eps)
                for j in range(hidden_dim):
                    g = gw2[c][j] * inv_bs + l2_reg * w2[c][j]
                    mw2[c][j] = beta1 * mw2[c][j] + (1 - beta1) * g
                    vw2[c][j] = beta2 * vw2[c][j] + (1 - beta2) * g * g
                    w2[c][j] -= lr * (mw2[c][j] / b1_corr) / (math.sqrt(vw2[c][j] / b2_corr) + eps)

            for j in range(hidden_dim):
                g = gb1[j] * inv_bs
                mb1[j] = beta1 * mb1[j] + (1 - beta1) * g
                vb1[j] = beta2 * vb1[j] + (1 - beta2) * g * g
                b1[j] -= lr * (mb1[j] / b1_corr) / (math.sqrt(vb1[j] / b2_corr) + eps)
                for i in range(FEATURE_DIM):
                    g = gw1[j][i] * inv_bs + l2_reg * w1[j][i]
                    mw1[j][i] = beta1 * mw1[j][i] + (1 - beta1) * g
                    vw1[j][i] = beta2 * vw1[j][i] + (1 - beta2) * g * g
                    w1[j][i] -= lr * (mw1[j][i] / b1_corr) / (math.sqrt(vw1[j][i] / b2_corr) + eps)

    # Evaluate accuracy
    correct = 0
    for x, target in samples:
        h = relu(matmul_vec(x, w1, b1))
        probs = softmax(matmul_vec(h, w2, b2))
        pred = max(range(num_classes), key=lambda k: probs[k])
        if pred == target:
            correct += 1
    print(f"[Intent MLP] Train accuracy: {correct}/{len(samples)} ({100.0 * correct / len(samples):.1f}%)")
    return w1, b1, w2, b2


def train_semantic_encoder(
    clusters: list[list[str]],
    catalog_corpus: list[tuple[str, list[str]]],
    hidden_dim: int = 96,
    embed_dim: int = 48,
    epochs: int = 110,
) -> tuple[list[list[float]], list[float], list[list[float]], list[float]]:
    """
    Trains a 384 -> 96 (ReLU) -> 48 semantic encoder via supervised cluster-prototype +
    catalog alignment loss so paraphrases in everyday PT-BR map near theological targets.
    """
    rng = random.Random(101)
    # Build cluster targets: each cluster + catalog entry forms a semantic group
    all_groups: list[list[list[float]]] = []
    for cl in clusters:
        vecs = [vectorize_pt(t) for t in cl]
        if len(vecs) >= 2:
            all_groups.append(vecs)
    for _, texts in catalog_corpus:
        vecs = [vectorize_pt(t) for t in texts if t.strip()]
        if len(vecs) >= 2:
            all_groups.append(vecs)

    # Assign each group an orthonormal-like fixed prototype direction in 48-d space,
    # OR train with pair similarity + cluster classification head (simpler, faster, rock solid!)
    num_groups = len(all_groups)
    # Fixed normalized random projection anchors for each group's centroid direction (or trained class prototypes)
    scale1 = math.sqrt(2.0 / FEATURE_DIM)
    scale2 = math.sqrt(2.0 / hidden_dim)
    w1 = [[rng.gauss(0.0, scale1) for _ in range(FEATURE_DIM)] for _ in range(hidden_dim)]
    b1 = [0.0] * hidden_dim
    w2 = [[rng.gauss(0.0, scale2) for _ in range(hidden_dim)] for _ in range(embed_dim)]
    b2 = [0.0] * embed_dim

    # Classification head (48 -> num_groups) used ONLY during training to shape the 48-d space
    w_cls = [[rng.gauss(0.0, 0.1) for _ in range(embed_dim)] for _ in range(num_groups)]

    # Flatten training pairs (input_vec, group_id)
    train_pairs: list[tuple[list[float], int]] = []
    for gid, vecs in enumerate(all_groups):
        weight_rep = 3 if gid < len(clusters) else 1  # Emphasize curated paraphrase clusters
        for _ in range(weight_rep):
            for v in vecs:
                train_pairs.append((v, gid))

    lr = 0.012
    mw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
    vw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
    mb1 = [0.0] * hidden_dim
    vb1 = [0.0] * hidden_dim
    mw2 = [[0.0] * hidden_dim for _ in range(embed_dim)]
    vw2 = [[0.0] * hidden_dim for _ in range(embed_dim)]
    mb2 = [0.0] * embed_dim
    vb2 = [0.0] * embed_dim
    mw_c = [[0.0] * embed_dim for _ in range(num_groups)]
    vw_c = [[0.0] * embed_dim for _ in range(num_groups)]

    beta1, beta2, eps = 0.9, 0.999, 1e-8
    step = 0
    l2_reg = 5e-5

    for epoch in range(epochs):
        rng.shuffle(train_pairs)
        for start in range(0, len(train_pairs), 24):
            batch = train_pairs[start : start + 24]
            gw1 = [[0.0] * FEATURE_DIM for _ in range(hidden_dim)]
            gb1 = [0.0] * hidden_dim
            gw2 = [[0.0] * hidden_dim for _ in range(embed_dim)]
            gb2 = [0.0] * embed_dim
            gw_c = [[0.0] * embed_dim for _ in range(num_groups)]

            for x, target in batch:
                z1 = matmul_vec(x, w1, b1)
                h = [v if v > 0.0 else 0.0 for v in z1]
                emb_raw = matmul_vec(h, w2, b2)
                # L2 normalize inside training graph with temperature scale 8.0 for cosine logits
                norm_sq = sum(e * e for e in emb_raw) + 1e-8
                inv_norm = 1.0 / math.sqrt(norm_sq)
                emb = [e * inv_norm for e in emb_raw]

                logits = [sum(w_cls[g][k] * emb[k] for k in range(embed_dim)) * 8.0 for g in range(num_groups)]
                probs = softmax(logits)
                d_logits = probs[:]
                d_logits[target] -= 1.0

                d_emb = [0.0] * embed_dim
                for g in range(num_groups):
                    dlg = d_logits[g] * 8.0
                    for k in range(embed_dim):
                        gw_c[g][k] += dlg * emb[k]
                        d_emb[k] += dlg * w_cls[g][k]

                # Backprop through L2 normalization: d(emb)/d(emb_raw) = inv_norm * (I - emb * emb^T)
                dot_de = sum(d_emb[k] * emb[k] for k in range(embed_dim))
                d_emb_raw = [(d_emb[k] - dot_de * emb[k]) * inv_norm for k in range(embed_dim)]

                for k in range(embed_dim):
                    gb2[k] += d_emb_raw[k]
                    for j in range(hidden_dim):
                        gw2[k][j] += d_emb_raw[k] * h[j]

                d_h = [0.0] * hidden_dim
                for j in range(hidden_dim):
                    if z1[j] > 0.0:
                        s = 0.0
                        for k in range(embed_dim):
                            s += d_emb_raw[k] * w2[k][j]
                        d_h[j] = s

                for j in range(hidden_dim):
                    dhj = d_h[j]
                    if dhj != 0.0:
                        gb1[j] += dhj
                        for i in range(FEATURE_DIM):
                            if x[i] != 0.0:
                                gw1[j][i] += dhj * x[i]

            step += 1
            inv_bs = 1.0 / len(batch)
            b1_corr = 1.0 - (beta1 ** step)
            b2_corr = 1.0 - (beta2 ** step)

            for g in range(num_groups):
                for k in range(embed_dim):
                    grad = gw_c[g][k] * inv_bs + l2_reg * w_cls[g][k]
                    mw_c[g][k] = beta1 * mw_c[g][k] + (1 - beta1) * grad
                    vw_c[g][k] = beta2 * vw_c[g][k] + (1 - beta2) * grad * grad
                    w_cls[g][k] -= lr * (mw_c[g][k] / b1_corr) / (math.sqrt(vw_c[g][k] / b2_corr) + eps)

            for k in range(embed_dim):
                g = gb2[k] * inv_bs
                mb2[k] = beta1 * mb2[k] + (1 - beta1) * g
                vb2[k] = beta2 * vb2[k] + (1 - beta2) * g * g
                b2[k] -= lr * (mb2[k] / b1_corr) / (math.sqrt(vb2[k] / b2_corr) + eps)
                for j in range(hidden_dim):
                    g = gw2[k][j] * inv_bs + l2_reg * w2[k][j]
                    mw2[k][j] = beta1 * mw2[k][j] + (1 - beta1) * g
                    vw2[k][j] = beta2 * vw2[k][j] + (1 - beta2) * g * g
                    w2[k][j] -= lr * (mw2[k][j] / b1_corr) / (math.sqrt(vw2[k][j] / b2_corr) + eps)

            for j in range(hidden_dim):
                g = gb1[j] * inv_bs
                mb1[j] = beta1 * mb1[j] + (1 - beta1) * g
                vb1[j] = beta2 * vb1[j] + (1 - beta2) * g * g
                b1[j] -= lr * (mb1[j] / b1_corr) / (math.sqrt(vb1[j] / b2_corr) + eps)
                for i in range(FEATURE_DIM):
                    g = gw1[j][i] * inv_bs + l2_reg * w1[j][i]
                    mw1[j][i] = beta1 * mw1[j][i] + (1 - beta1) * g
                    vw1[j][i] = beta2 * vw1[j][i] + (1 - beta2) * g * g
                    w1[j][i] -= lr * (mw1[j][i] / b1_corr) / (math.sqrt(vw1[j][i] / b2_corr) + eps)

    def encode(text: str) -> list[float]:
        x = vectorize_pt(text)
        h = relu(matmul_vec(x, w1, b1))
        e = matmul_vec(h, w2, b2)
        m = math.sqrt(sum(v * v for v in e)) + 1e-8
        return [v / m for v in e]

    def cos(a: list[float], b: list[float]) -> float:
        return sum(x * y for x, y in zip(a, b))

    e_tired = encode("estou esgotado e nao aguento mais")
    e_rest = encode("cansados e sobrecarregados descanso alivio")
    e_money = encode("administracao financeira dizimo ofertas")
    print(f"[Semantic MLP] cos(esgotado, descanso)={cos(e_tired, e_rest):.3f} vs cos(esgotado, dinheiro)={cos(e_tired, e_money):.3f}")
    return w1, b1, w2, b2


# ---------------- Minimal Spec-Compliant FlatBuffer Builder (TFL3) ----------------

class FlatBufferBuilder:
    def __init__(self):
        # We build forward inside a bytearray? FlatBuffers writes backwards from end,
        # OR we keep a reversed byte buffer and reverse or prepend! Let's prepend cleanly on bytearray.
        self._buf = bytearray()
        self._vtables: list[tuple[bytes, int]] = []

    @property
    def offset(self) -> int:
        return len(self._buf)

    def _prepend(self, data: bytes):
        self._buf = bytearray(data) + self._buf

    def pad(self, n: int):
        if n > 0:
            self._prepend(b"\x00" * n)

    def align(self, size: int, additional: int = 0):
        cur = len(self._buf) + additional
        pad_len = (-cur) & (size - 1)
        self.pad(pad_len)

    def add_bytes_aligned(self, data: bytes, align_to: int = 16) -> int:
        # Vector of uint8: [length: uint32][data...]
        # Ensure `data` start position (after prepending `data`) is aligned to `align_to`
        self.align(align_to, len(data))
        self._prepend(data)
        self._prepend(struct.pack("<I", len(data)))
        return self.offset

    def add_string(self, s: str) -> int:
        raw = s.encode("utf-8") + b"\x00"
        self.align(4, len(raw) + 4)
        self._prepend(raw)
        self._prepend(struct.pack("<I", len(raw) - 1))
        return self.offset

    def add_int32_vector(self, vals: list[int]) -> int:
        self.align(4, len(vals) * 4 + 4)
        if vals:
            self._prepend(struct.pack(f"<{len(vals)}i", *vals))
        self._prepend(struct.pack("<I", len(vals)))
        return self.offset

    def add_offset_vector(self, offsets: list[int]) -> int:
        self.align(4, len(offsets) * 4 + 4)
        # In FlatBuffers, offsets are relative to the position OF THE OFFSET SLOT itself.
        for off in reversed(offsets):
            slot_pos_after_prepend = len(self._buf) + 4
            rel = slot_pos_after_prepend - off
            self._prepend(struct.pack("<I", rel))
        self._prepend(struct.pack("<I", len(offsets)))
        return self.offset

    def build_table(self, num_fields: int, fields: dict[int, tuple[str, int | float | bool]]) -> int:
        """
        fields maps field_id -> (kind, value) where kind in {'u8', 'i8', 'i32', 'u32', 'f32', 'off'}.
        Written backwards cleanly.
        """
        # Compute field sizes and lay out object backwards
        size_map = {"u8": 1, "i8": 1, "i32": 4, "u32": 4, "f32": 4, "off": 4}
        max_align = 4
        obj_start_len = len(self._buf)

        # Write fields in descending order of alignment (4-byte first, then 1-byte)
        ordered = sorted(fields.items(), key=lambda kv: (-size_map[kv[1][0]], kv[0]))
        rel_offsets_from_end: dict[int, int] = {}

        for fid, (kind, val) in ordered:
            sz = size_map[kind]
            if kind == "off":
                self.align(4)
                slot_pos = len(self._buf) + 4
                rel = slot_pos - int(val)
                self._prepend(struct.pack("<I", rel))
            elif kind == "u8":
                self._prepend(struct.pack("<B", int(val)))
            elif kind == "i8":
                self._prepend(struct.pack("<b", int(val)))
            elif kind == "i32":
                self.align(4)
                self._prepend(struct.pack("<i", int(val)))
            elif kind == "u32":
                self.align(4)
                self._prepend(struct.pack("<I", int(val)))
            elif kind == "f32":
                self.align(4)
                self._prepend(struct.pack("<f", float(val)))
            rel_offsets_from_end[fid] = len(self._buf) - obj_start_len

        # Pad table body up to 4-byte alignment + 4 bytes for soffset_to_vtable
        table_body_len = len(self._buf) - obj_start_len
        pad_needed = (-(table_body_len + 4)) & (max_align - 1)
        self.pad(pad_needed)
        total_obj_size = (len(self._buf) - obj_start_len) + 4

        # Reserve 4 bytes for soffset_to_vtable (placeholder)
        self._prepend(b"\x00\x00\x00\x00")
        table_pos = len(self._buf)

        # Compute field offsets relative to table_pos
        vtable_entries = [0] * num_fields
        for fid, dist_from_obj_end in rel_offsets_from_end.items():
            vtable_entries[fid] = total_obj_size - dist_from_obj_end

        vtable_size = 4 + 2 * num_fields
        vtable_bytes = struct.pack("<HH", vtable_size, total_obj_size) + struct.pack(
            f"<{num_fields}H", *vtable_entries
        )

        # Reuse or append vtable
        existing_vt_pos = None
        for vt_b, vt_p in self._vtables:
            if vt_b == vtable_bytes:
                existing_vt_pos = vt_p
                break

        if existing_vt_pos is None:
            self.align(2)
            self._prepend(vtable_bytes)
            existing_vt_pos = len(self._buf)
            self._vtables.append((vtable_bytes, existing_vt_pos))

        # Patch soffset_to_vtable = table_final_idx - vtable_final_idx = existing_vt_pos - table_pos
        soffset = existing_vt_pos - table_pos
        table_idx_in_cur_buf = len(self._buf) - table_pos
        struct.pack_into("<i", self._buf, table_idx_in_cur_buf, soffset)
        return table_pos

    def finish(self, root_table_pos: int, file_identifier: bytes) -> bytes:
        assert len(file_identifier) == 4
        # Header: [root_offset: uint32][file_identifier: 4 bytes], total buffer aligned to 16 bytes
        self.align(16, 8)
        root_offset = len(self._buf) + 8 - root_table_pos
        self._prepend(file_identifier)
        self._prepend(struct.pack("<I", root_offset))
        return bytes(self._buf)


def flatten_f32(matrix_2d: list[list[float]]) -> bytes:
    flat = [v for row in matrix_2d for v in row]
    return struct.pack(f"<{len(flat)}f", *flat)


def vec_f32(vec: list[float]) -> bytes:
    return struct.pack(f"<{len(vec)}f", *vec)


def export_tflite_mlp(
    out_path: Path,
    description: str,
    layers: list[tuple[list[list[float]], list[float], int]],
    use_softmax: bool,
):
    """
    layers: list of (W[out][in], b[out], fused_activation: 0=NONE, 1=RELU)
    """
    fb = FlatBufferBuilder()

    # Buffers:
    # buffer 0 = empty sentinel
    # buffers 1.. = empty for activation tensors, then weights & biases
    buffer_offsets: list[int] = []

    # In TFLite, buffer 0 is empty, activation tensors can all share buffer 0!
    empty_buf = fb.build_table(1, {})
    buffer_offsets.append(empty_buf)

    layer_weight_buf_idx: list[tuple[int, int]] = []
    for w_mat, b_vec, _ in layers:
        w_bytes_off = fb.add_bytes_aligned(flatten_f32(w_mat), 16)
        w_buf_off = fb.build_table(1, {0: ("off", w_bytes_off)})
        w_idx = len(buffer_offsets)
        buffer_offsets.append(w_buf_off)

        b_bytes_off = fb.add_bytes_aligned(vec_f32(b_vec), 16)
        b_buf_off = fb.build_table(1, {0: ("off", b_bytes_off)})
        b_idx = len(buffer_offsets)
        buffer_offsets.append(b_buf_off)
        layer_weight_buf_idx.append((w_idx, b_idx))

    buffers_vec = fb.add_offset_vector(buffer_offsets)

    # OperatorCodes:
    # 0: FULLY_CONNECTED (code = 9)
    # 1: SOFTMAX (code = 25) if use_softmax
    opcodes: list[int] = []
    opcodes.append(fb.build_table(4, {0: ("i8", 9), 2: ("i32", 1), 3: ("i32", 9)}))
    if use_softmax:
        opcodes.append(fb.build_table(4, {0: ("i8", 25), 2: ("i32", 1), 3: ("i32", 25)}))
    opcodes_vec = fb.add_offset_vector(opcodes)

    # Build Tensors & Operators
    tensor_offsets: list[int] = []
    operator_offsets: list[int] = []

    in_dim = len(layers[0][0][0])
    # Tensor 0: input [1, in_dim]
    t_in_name = fb.add_string("input")
    t_in_shape = fb.add_int32_vector([1, in_dim])
    tensor_offsets.append(fb.build_table(4, {0: ("off", t_in_shape), 1: ("i8", 0), 2: ("u32", 0), 3: ("off", t_in_name)}))
    cur_tensor_idx = 0

    for l_idx, (w_mat, b_vec, act) in enumerate(layers):
        out_dim = len(b_vec)
        prev_in_dim = len(w_mat[0])
        w_buf_idx, b_buf_idx = layer_weight_buf_idx[l_idx]

        # Weight tensor [out_dim, prev_in_dim]
        w_idx = len(tensor_offsets)
        w_name = fb.add_string(f"w_{l_idx}")
        w_shape = fb.add_int32_vector([out_dim, prev_in_dim])
        tensor_offsets.append(fb.build_table(4, {0: ("off", w_shape), 1: ("i8", 0), 2: ("u32", w_buf_idx), 3: ("off", w_name)}))

        # Bias tensor [out_dim]
        b_idx = len(tensor_offsets)
        b_name = fb.add_string(f"b_{l_idx}")
        b_shape = fb.add_int32_vector([out_dim])
        tensor_offsets.append(fb.build_table(4, {0: ("off", b_shape), 1: ("i8", 0), 2: ("u32", b_buf_idx), 3: ("off", b_name)}))

        # Output activation tensor [1, out_dim]
        out_idx = len(tensor_offsets)
        out_name = fb.add_string(f"act_{l_idx}")
        out_shape = fb.add_int32_vector([1, out_dim])
        tensor_offsets.append(fb.build_table(4, {0: ("off", out_shape), 1: ("i8", 0), 2: ("u32", 0), 3: ("off", out_name)}))

        fc_opts = fb.build_table(2, {0: ("i8", act), 1: ("i8", 0)})
        in_vec = fb.add_int32_vector([cur_tensor_idx, w_idx, b_idx])
        out_vec = fb.add_int32_vector([out_idx])
        operator_offsets.append(
            fb.build_table(5, {
                0: ("u32", 0),
                1: ("off", in_vec),
                2: ("off", out_vec),
                3: ("u8", 8),  # BuiltinOptions_FullyConnectedOptions
                4: ("off", fc_opts),
            })
        )
        cur_tensor_idx = out_idx

    if use_softmax:
        last_dim = len(layers[-1][1])
        sm_out_idx = len(tensor_offsets)
        sm_name = fb.add_string("probs")
        sm_shape = fb.add_int32_vector([1, last_dim])
        tensor_offsets.append(fb.build_table(4, {0: ("off", sm_shape), 1: ("i8", 0), 2: ("u32", 0), 3: ("off", sm_name)}))
        sm_opts = fb.build_table(1, {0: ("f32", 1.0)})
        in_vec = fb.add_int32_vector([cur_tensor_idx])
        out_vec = fb.add_int32_vector([sm_out_idx])
        operator_offsets.append(
            fb.build_table(5, {
                0: ("u32", 1),
                1: ("off", in_vec),
                2: ("off", out_vec),
                3: ("u8", 9),  # BuiltinOptions_SoftmaxOptions
                4: ("off", sm_opts),
            })
        )
        cur_tensor_idx = sm_out_idx

    tensors_vec = fb.add_offset_vector(tensor_offsets)
    ops_vec = fb.add_offset_vector(operator_offsets)
    sg_in = fb.add_int32_vector([0])
    sg_out = fb.add_int32_vector([cur_tensor_idx])
    sg_name = fb.add_string("main")
    subgraph = fb.build_table(5, {
        0: ("off", tensors_vec),
        1: ("off", sg_in),
        2: ("off", sg_out),
        3: ("off", ops_vec),
        4: ("off", sg_name),
    })
    subgraphs_vec = fb.add_offset_vector([subgraph])
    desc_off = fb.add_string(description)
    model_off = fb.build_table(5, {
        0: ("u32", 3),
        1: ("off", opcodes_vec),
        2: ("off", subgraphs_vec),
        3: ("off", desc_off),
        4: ("off", buffers_vec),
    })
    raw_bytes = fb.finish(model_off, b"TFL3")
    verify_tflite_flatbuffer(raw_bytes, layers)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_bytes(raw_bytes)
    print(f"Exported {out_path.name}: {len(raw_bytes):,} bytes")


def verify_tflite_flatbuffer(raw: bytes, expected_layers: list[tuple[list[list[float]], list[float], int]]):
    assert raw[4:8] == b"TFL3"
    assert len(raw) % 16 == 0
    root_pos = struct.unpack_from("<I", raw, 0)[0]

    def field_pos(table_pos: int, fid: int) -> int | None:
        soff = struct.unpack_from("<i", raw, table_pos)[0]
        vt = table_pos - soff
        vt_size = struct.unpack_from("<H", raw, vt)[0]
        slot = 4 + 2 * fid
        if slot >= vt_size:
            return None
        foff = struct.unpack_from("<H", raw, vt + slot)[0]
        return None if foff == 0 else table_pos + foff

    def read_u32(table_pos: int, fid: int, default: int = 0) -> int:
        p = field_pos(table_pos, fid)
        return struct.unpack_from("<I", raw, p)[0] if p is not None else default

    def read_off_vec(table_pos: int, fid: int) -> list[int]:
        p = field_pos(table_pos, fid)
        assert p is not None
        vec_pos = p + struct.unpack_from("<I", raw, p)[0]
        n = struct.unpack_from("<I", raw, vec_pos)[0]
        res = []
        for i in range(n):
            elem_slot = vec_pos + 4 + 4 * i
            res.append(elem_slot + struct.unpack_from("<I", raw, elem_slot)[0])
        return res

    version = read_u32(root_pos, 0)
    assert version == 3, f"Bad version {version}"
    subgraphs = read_off_vec(root_pos, 2)
    buffers = read_off_vec(root_pos, 4)
    tensors = read_off_vec(subgraphs[0], 0)
    assert len(tensors) >= 1 + 3 * len(expected_layers)
    # Verify layer 0 weights buffer bytes match expected_layers[0]
    w_buf_idx = read_u32(tensors[1], 2)
    data_slot = field_pos(buffers[w_buf_idx], 0)
    assert data_slot is not None
    vec_pos = data_slot + struct.unpack_from("<I", raw, data_slot)[0]
    byte_len = struct.unpack_from("<I", raw, vec_pos)[0]
    assert (vec_pos + 4) % 16 == 0, f"Buffer data not 16-byte aligned: {(vec_pos + 4)}"
    expected_w0 = flatten_f32(expected_layers[0][0])
    assert byte_len == len(expected_w0)
    assert raw[vec_pos + 4 : vec_pos + 4 + byte_len] == expected_w0


def main():
    corpus = extract_catalog_corpus()
    clusters = build_semantic_clusters()
    intent_data = build_intent_dataset()
    print(f"Loaded {len(corpus)} catalog groups, {len(clusters)} semantic clusters, {len(intent_data)} intent examples.")

    iw1, ib1, iw2, ib2 = train_intent_mlp(intent_data)
    sw1, sb1, sw2, sb2 = train_semantic_encoder(clusters, corpus)

    export_tflite_mlp(
        ASSETS_OUT / "emet_ptbr_intent.tflite",
        "Emet PT-BR Biblical Intent Classifier",
        layers=[(iw1, ib1, 1), (iw2, ib2, 0)],
        use_softmax=True,
    )
    export_tflite_mlp(
        ASSETS_OUT / "emet_ptbr_semantic.tflite",
        "Emet PT-BR Biblical Semantic Encoder",
        layers=[(sw1, sb1, 1), (sw2, sb2, 0)],
        use_softmax=False,
    )

    config = {
        "featureDim": FEATURE_DIM,
        "conceptSlotsCount": CONCEPT_SLOTS,
        "hashOffset": HASH_OFFSET,
        "hashBuckets": HASH_BUCKETS,
        "embeddingDim": 48,
        "intentLabels": INTENT_LABELS,
        "conceptSlots": CONCEPT_SLOT_DEFINITIONS,
    }
    (ASSETS_OUT / "emet_ptbr_config.json").write_text(
        json.dumps(config, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    print("Exported emet_ptbr_config.json cleanly.")


if __name__ == "__main__":
    main()
