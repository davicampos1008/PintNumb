package com.example.data.artworks

import com.example.R
import com.example.model.Artwork
import com.example.model.ArtworkCategory
import com.example.model.Difficulty

object ArtworkCatalog {

    const val SUB_HEROES = "Super-Heróis"
    const val SUB_MAGIC = "Mundo Bruxo"
    const val SUB_WOLVES = "Lobo & Mistério"
    const val SUB_FAIRYTALE = "Contos Clássicos"
    const val SUB_ANIMATION = "Animações 3D"

    val cinemaSubThemes = listOf(
        SUB_HEROES,
        SUB_MAGIC,
        SUB_WOLVES,
        SUB_FAIRYTALE,
        SUB_ANIMATION
    )

    val allArtworks: List<Artwork> = listOf(
        // ==================== NOVOS CLÁSSICOS DISNEY & PIXAR ====================
        Artwork(
            id = "disney_aloha_surf_cove",
            title = "Enseada Aloha ao Pôr do Sol",
            subtitle = "Onda turquesa, prancha, ukulele e hibiscos no paraíso havaiano",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_aloha_surf_cove,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_bamboo_blossom_temple",
            title = "Templo das Cerejeiras",
            subtitle = "Pagode carmesim cercado por flores de cerejeira e ponte sobre carpas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_bamboo_blossom_temple,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_neverland_pirate_cove",
            title = "Enseada da Terra do Nunca",
            subtitle = "Galeão pirata sob rastro dourado de pó de fada e cachoeira mágica",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_neverland_pirate_cove,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_balloon_house_clouds",
            title = "Casa dos Balões nas Nuvens",
            subtitle = "Casinha colorida flutuando com balões arco-íris sobre cachoeiras",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_balloon_house_clouds,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        // ==================== LANÇAMENTOS DE HOJE: 40% CARROS + 60% DISNEY ====================
        Artwork(
            id = "car_crimson_track_racer",
            title = "Turbo na Costa Azul",
            subtitle = "Esportivo vermelho fazendo curva radical na pista litorânea",
            category = ArtworkCategory.CARS,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_car_crimson_track_racer,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "car_mint_coast_convertible",
            title = "Conversível na Praia",
            subtitle = "Clássico menta com prancha de surfe ao pôr do sol tropical",
            category = ArtworkCategory.CARS,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_car_mint_coast_convertible,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "car_neon_tokyo_coupe",
            title = "Cupê Neon em Tóquio",
            subtitle = "Esportivo azul e magenta entre lanternas e cerejeiras à noite",
            category = ArtworkCategory.CARS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_car_neon_tokyo_coupe,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "disney_savanna_sunrise",
            title = "Amanhecer na Pedra do Rei",
            subtitle = "Filhote de leão contemplando cachoeiras e savana dourada",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_savanna_sunrise,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_sky_lantern_lake",
            title = "Lago das Lanternas Reais",
            subtitle = "Barco iluminado sob centenas de lanternas flutuantes ao entardecer",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_disney_sky_lantern_lake,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        // ==================== DESTAQUES GRÁTIS (TODAS AS CATEGORIAS & DIFICULDADES) ====================
        Artwork(
            id = "hero_spider_skyline",
            title = "Herói dos Arranha-Céus",
            subtitle = "Salto acrobático sobre a cidade iluminada pelo pôr do sol",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_spider_skyline_1797506267675,
            colorCount = 24,
            totalRegions = 1049,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_bat_signal",
            title = "Sinal na Noite Gótica",
            subtitle = "Guardião sombrio observando a cidade sob o holofote no céu",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_bat_signal_1797506267960,
            colorCount = 24,
            totalRegions = 912,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "magic_messenger_owl",
            title = "Coruja Mensageira",
            subtitle = "Coruja branca das neves com carta lacrada sob a lua mágica",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_wizard_owl_1797505264928,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "pixar_reef_clownfish",
            title = "Peixinho do Recife",
            subtitle = "Peixinho-palhaço e sua amiga azul entre corais vibrantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_reef_clownfish_1797505267656,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "wolf_emblem",
            title = "Símbolo da Alcateia",
            subtitle = "Emblema místico do lobo sob a lua prateada na floresta",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_wolf_emblem_1797506410912,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "disney_mermaid_lagoon",
            title = "Fundo do Mar Encantado",
            subtitle = "Concha gigante luminosa, cavalos-marinhos e corais tropicais",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_mermaid_lagoon_1797505342607,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "animal_forest_fox",
            title = "Raposa do Bosque",
            subtitle = "Raposinha ruiva em uma clareira mágica de outono",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_forest_fox_1797505345131,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "mandala_lotus_bloom",
            title = "Flor de Lótus",
            subtitle = "Mandala simétrica com pétalas turquesa, coral e ouro",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_lotus_mandala_1797505372254,
            colorCount = 24,
            totalRegions = 1467
        ),
        Artwork(
            id = "landscape_sunset_beach",
            title = "Pôr do Sol na Praia",
            subtitle = "Ondas turquesa, coqueiros e hibiscos no fim de tarde",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_sunset_beach_1797505417088,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "hero_amazon_warrior",
            title = "Guerreira das Amazonas",
            subtitle = "Escudo dourado, laço brilhante e templo grego ao entardecer",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_amazon_warrior_1797506300391,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "series_blood_moon_wolf",
            title = "Lobo da Lua Vermelha",
            subtitle = "Lobo alfa de olhos rubi uivando na floresta sob a lua cheia",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_blood_wolf_1797505265820,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "magic_sorting_hat",
            title = "Chapéu da Seleção",
            subtitle = "Chapéu mágico com velas flutuantes, grimório e poções",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_sorting_hat_1797505297271,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "cinema_enchanted_rose",
            title = "Rosa Encantada",
            subtitle = "Rosa rubi flutuando na redoma de cristal no salão real",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_enchanted_rose_1797505299365,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "pixar_star_robot",
            title = "Robô das Estrelas",
            subtitle = "Pequeno robô guardião da plantinha sob a galáxia",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_star_robot_1797505324153,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "animal_monarch_butterfly",
            title = "Borboleta Real",
            subtitle = "Borboleta monarca sobre peônias cor-de-rosa e lavandas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_monarch_butterfly_1797505372035,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "mandala_solar_eclipse",
            title = "Mandala Sol e Lua",
            subtitle = "Vitral dourado e índigo celebrando o encontro celeste",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_solar_mandala,
            colorCount = 38,
            totalRegions = 1250
        ),
        Artwork(
            id = "landscape_fuji_blossom",
            title = "Monte Fuji em Flor",
            subtitle = "Cerejeiras em flor, pagode vermelho e reflexo no lago",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_fuji_blossom_1797505419433,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "hero_panther_throne",
            title = "Trono da Pantera",
            subtitle = "Cidade futurista e guerreiro sob luzes violeta ancestrais",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 0,
            drawableResId = R.drawable.art_panther_throne_1797506361482,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "cinema_magic_express",
            title = "Expresso da Magia",
            subtitle = "Locomotiva escarlate cruzando o viaduto de pedra no outono",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 0,
            drawableResId = R.drawable.art_magic_express_1797505445677,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "disney_enchanted_casita",
            title = "Casita Encantada",
            subtitle = "Casa mágica cercada por buganvílias, borboletas e montanhas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 0,
            drawableResId = R.drawable.art_enchanted_casita_1797506484940,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),

        // ==================== SUPER-HERÓIS (MARVEL & DC) ====================
        Artwork(
            id = "hero_star_shield",
            title = "Escudo da Estrela",
            subtitle = "Escudo metálico reluzente em meio a fagulhas heroicas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_star_shield_1797506270171,
            colorCount = 24,
            totalRegions = 603,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_lightning_runner",
            title = "Corredor Relâmpago",
            subtitle = "Rastros de raios dourados rasgando a avenida noturna",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_lightning_runner_1797506269669,
            colorCount = 24,
            totalRegions = 1184,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_emerald_ring",
            title = "Anel da Lanterna Verde",
            subtitle = "Energia cósmica esmeralda brilhando entre nebulosas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_emerald_ring_1797506300475,
            colorCount = 40,
            totalRegions = 1287,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_storm_hammer",
            title = "Martelo da Tempestade",
            subtitle = "Martelo nórdico envolto em relâmpagos sobre a ponte arco-íris",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_storm_hammer_1797506331732,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_ocean_trident",
            title = "Tridente de Atlântida",
            subtitle = "Tridente real dourado brilhando no reino submerso",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_ocean_trident_1797506386757,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_cosmos_gems",
            title = "Joias do Infinito",
            subtitle = "Seis gemas cósmicas irradiando energia no coração da galáxia",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_cosmos_gems_1797506331486,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_sky_guardian",
            title = "Guardião do Horizonte",
            subtitle = "Capa escarlate voando acima das nuvens douradas da metrópole",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_sky_guardian_1797506331410,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_mystic_portal",
            title = "Portal do Mago Supremo",
            subtitle = "Runas flamejantes abrindo dimensões místicas no santuário",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_mystic_portal_1797506362362,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),

        // ==================== MUNDO BRUXO (HARRY POTTER) ====================
        Artwork(
            id = "magic_golden_snitch",
            title = "Pomo Alado Dourado",
            subtitle = "Esfera mágica com asas de filigrana no estádio nas nuvens",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_golden_snitch_1797506364573,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_broomstick_flight",
            title = "Voo na Vassoura Mágica",
            subtitle = "Voo noturno sob a lua cheia entre estrelas cintilantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_broomstick_flight_1797506388654,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_potion_shop",
            title = "Atelier de Poções",
            subtitle = "Prateleiras de frascos luminosos e caldeirão encantado",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_potion_shop_1797506390858,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_patronus_stag",
            title = "Cervo Guardião de Luz",
            subtitle = "Espírito prateado iluminando o lago da floresta proibida",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_patronus_stag_1797506389578,
            colorCount = 39,
            totalRegions = 1314,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_wand_alley",
            title = "Beco das Varinhas",
            subtitle = "Vitrines encantadas e lanternas quentes na rua de pedra",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_wand_alley_1797506409267,
            colorCount = 40,
            totalRegions = 1363,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_wizard_castle",
            title = "Castelo dos Bruxos",
            subtitle = "Torres góticas iluminadas refletidas no lago sob a lua cheia",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_wizard_castle_1797505321859,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_great_hall",
            title = "Grande Salão das Velas",
            subtitle = "Céu estrelado e centenas de velas flutuantes no banquete",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_great_hall_1797506413042,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_phoenix_library",
            title = "Fênix da Biblioteca",
            subtitle = "Ave dourada em chamas sobre livros antigos e ampulhetas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 135,
            drawableResId = R.drawable.art_phoenix_library_1797506409544,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),

        // ==================== LOBO & MISTÉRIO (TEEN WOLF) ====================
        Artwork(
            id = "wolf_moon_paw",
            title = "Pegada Lunar",
            subtitle = "Marca mística da alcateia envolta em névoa azulada",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_wolf_moon_paw_1797506437105,
            colorCount = 24,
            totalRegions = 1069,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_misty_pup",
            title = "Filhote da Neblina",
            subtitle = "Jovem lobo prateado entre vagalumes na clareira noturna",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_wolf_misty_pup_1797506437468,
            colorCount = 24,
            totalRegions = 904,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_amber_eyes",
            title = "Olhar Dourado do Beta",
            subtitle = "Retrato intenso de lobo negro com olhos âmbar brilhantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_wolf_amber_eyes_1797506439240,
            colorCount = 40,
            totalRegions = 1381,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_forest_trail",
            title = "Trilha de Beacon",
            subtitle = "Pinheiros altos e névoa misteriosa sob a luz do luar",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_wolf_forest_trail_1797506438616,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "series_blue_moon_alpha",
            title = "Alcateia sob a Lua Azul",
            subtitle = "Três lobos de olhos safira na névoa prateada da superlua",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_blue_wolf_1797505298053,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_eclipse",
            title = "Eclipse Sobrenatural",
            subtitle = "Lobo alfa no penhasco diante do eclipse lunar carmesim",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_wolf_eclipse_1797506458295,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_hunter",
            title = "Flecha de Prata",
            subtitle = "Arco luminoso e guardiões na floresta sob a tempestade",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_wolf_hunter_1797506459809,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_kitsune_flame",
            title = "Chama da Kitsune",
            subtitle = "Raposa de fogo mística cercada por faíscas elétricas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_kitsune_flame_1797506459325,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),

        // ==================== CONTOS CLÁSSICOS (DISNEY) ====================
        Artwork(
            id = "disney_glass_slipper",
            title = "Sapatinho de Cristal",
            subtitle = "Sapatinho cintilante sobre almofada real à meia-noite",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_glass_slipper_1797506459797,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_poison_apple",
            title = "Maçã da Floresta",
            subtitle = "Maçã rubi encantada com brilho mágico no bosque sombrio",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_poison_apple_1797506483420,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "cinema_lantern_castle",
            title = "Castelo das Lanternas",
            subtitle = "Torres reais sobre o lago sob lanternas douradas no céu",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_lantern_castle_1797505268331,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_arabian_carpet",
            title = "Tapete na Noite Árabe",
            subtitle = "Voo mágico sobre palácios dourados e lua crescente",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_arabian_carpet_1797505446512,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_island_voyager",
            title = "Navegadora dos Mares",
            subtitle = "Canoa polinésia cortando ondas turquesa sob o sol tropical",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_island_voyager_1797506510131,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_savanna_kingdom",
            title = "Reino da Savana",
            subtitle = "Leão majestoso no rochedo ao nascer do sol africano",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_savanna_kingdom_1797505416685,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "cinema_ice_palace",
            title = "Palácio de Gelo",
            subtitle = "Castelo de cristal reluzente sob a aurora boreal no pico nevado",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_ice_palace_1797505419435,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_wonderland_tea",
            title = "Chá das Maravilhas",
            subtitle = "Mesa fantástica com bules, relógios e rosas no jardim mágico",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_wonderland_tea_1797506487323,
            colorCount = 55,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),

        // ==================== ANIMAÇÕES 3D (PIXAR) ====================
        Artwork(
            id = "cinema_balloon_house",
            title = "Casa dos Balões",
            subtitle = "Casinha encantada voando alto sobre nuvens douradas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_balloon_house_1797505322414,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_magic_doors",
            title = "Portas dos Sonhos",
            subtitle = "Portinhas coloridas flutuando na fábrica de risadas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_magic_doors_1797506509452,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_space_ranger",
            title = "Patrulheiro Espacial",
            subtitle = "Aventura intergaláctica entre planetas e foguetes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_space_ranger_1797506510266,
            colorCount = 24,
            totalRegions = 796,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_paris_chef",
            title = "Pequeno Chef de Paris",
            subtitle = "Bistrô aconchegante com vista para a torre iluminada",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_paris_chef_1797506511578,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_race_car",
            title = "Pista do Deserto",
            subtitle = "Carro vermelho veloz na rota dos cânions ao pôr do sol",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_race_car_1797506566121,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_marigold_guitar",
            title = "Violão das Flores",
            subtitle = "Violão artesanal entre flores laranja, velas e notas musicais",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_marigold_guitar_1797505345092,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_emotion_orbs",
            title = "Esferas da Memória",
            subtitle = "Orbes luminosas coloridas na ilha da imaginação",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_emotion_orbs_1797506566405,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_italian_coast",
            title = "Verão na Riviera",
            subtitle = "Vilarejo colorido à beira-mar com vespa e barcos no cais",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 135,
            drawableResId = R.drawable.art_italian_coast_1797506566485,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_highland_bear",
            title = "Terras Altas Místicas",
            subtitle = "Floresta escocesa com fogos-fátuos azuis e pedras antigas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 145,
            drawableResId = R.drawable.art_highland_bear_1797506568201,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),

        // ==================== ANIMAIS, MANDALAS & PAISAGENS DESBLOQUEÁVEIS ====================
        Artwork(
            id = "animal_baby_panda",
            title = "Pandinha no Bambuzal",
            subtitle = "Filhote de panda abraçado a brotos verdes sob luz suave",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_baby_panda_1797506591831,
            colorCount = 24,
            totalRegions = 931
        ),
        Artwork(
            id = "animal_sleepy_koala",
            title = "Coala Sonolento",
            subtitle = "Coala fofo descansando entre folhas de eucalipto floridas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_sleepy_koala_1797506594196,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "animal_starlight_whale",
            title = "Baleia Estrelada",
            subtitle = "Baleia cósmica saltando das ondas luminosas sob a aurora",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_starlight_whale_1797505371698,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "mandala_sakura_zen",
            title = "Mandala Cerejeira Zen",
            subtitle = "Pétalas rosadas, folhas jade e pérolas douradas em harmonia",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 65,
            drawableResId = R.drawable.art_sakura_mandala,
            colorCount = 39,
            totalRegions = 1250
        ),
        Artwork(
            id = "mandala_peacock_royal",
            title = "Mandala Pavão Real",
            subtitle = "Plumas esmeralda, safira e filigrana dourada real",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_peacock_mandala_1797505373070,
            colorCount = 55,
            totalRegions = 1885
        ),
        Artwork(
            id = "mandala_cosmic_prism",
            title = "Mandala Prisma Cósmico",
            subtitle = "Vitral caleidoscópico de 32 pontas em tons de galáxia",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_cosmic_mandala,
            colorCount = 54,
            totalRegions = 1750
        ),
        Artwork(
            id = "landscape_aurora_cabin",
            title = "Aurora na Cabana",
            subtitle = "Cabana iluminada na neve sob luzes dançantes da aurora",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_aurora_cabin_1797505447370,
            colorCount = 56,
            totalRegions = 1750
        ),

        // ==================== NOVA COLEÇÃO FULL HD EXPANDIDA (123 TELAS) ====================,
        Artwork(
            id = "hero_emerald_archer",
            title = "Arqueiro da Torre",
            subtitle = "Atirador esmeralda vigiando a cidade iluminada ao crepúsculo",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_emerald_archers_watch,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_iron_workshop",
            title = "Oficina da Armadura",
            subtitle = "Laboratório high-tech com reatores brilhantes e hologramas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_iron_workshop,
            colorCount = 40,
            totalRegions = 1275,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_gotham_rooftop",
            title = "Vigília na Torre Gótica",
            subtitle = "Capa esvoaçante sobre gárgulas sob chuva iluminada",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_gotham_rooftop,
            colorCount = 40,
            totalRegions = 1477,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_cyber_speed",
            title = "Circuito Supersônico",
            subtitle = "Raios néon azuis e dourados rasgando a arena futurista",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 90,
            drawableResId = R.drawable.art_cyber_speed_arena,
            colorCount = 40,
            totalRegions = 1292,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_scarlet_nexus",
            title = "Magia do Caos Escarlate",
            subtitle = "Runas rubi flutuantes moldando a realidade estelar",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_scarlet_nexus_magic,
            colorCount = 55,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "hero_mirror_dimension",
            title = "Dimensão Espelhada",
            subtitle = "Torres geométricas dobrando o céu em cristais místicos",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 145,
            drawableResId = R.drawable.art_mirror_dimension_bridge,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_HEROES
        ),
        Artwork(
            id = "magic_herbology_greenhouse",
            title = "Estufa de Herbologia",
            subtitle = "Plantas mágicas luminosas sob o teto de vidro antigo",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_hogwarts_greenhouse,
            colorCount = 24,
            totalRegions = 1404,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_marauder_oak",
            title = "Carvalho dos Marotos",
            subtitle = "Grande árvore mística com mapa brilhante e cervo ao luar",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_marauder_stag_oak,
            colorCount = 40,
            totalRegions = 1326,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_quidditch_arena",
            title = "Arena da Taça Mágica",
            subtitle = "Estandartes escarlate e dourado prontos para a partida",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_quidditch_cup_tent,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_forbidden_treehouse",
            title = "Refúgio da Floresta Proibida",
            subtitle = "Cabana acolhedora com lanternas entre raízes gigantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_forbidden_treehouse,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "magic_astronomy_tower",
            title = "Torre de Astronomia",
            subtitle = "Planetário dourado de latão sob constelações brilhantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_astronomy_tower_orrery,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_MAGIC
        ),
        Artwork(
            id = "wolf_school_corridor",
            title = "Corredor da Meia-Noite",
            subtitle = "Armários escolares envoltos em névoa e olhares intensos",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_werewolf_locker_hall,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_banshee_lake",
            title = "Lago da Banshee",
            subtitle = "Reflexo prateado e névoa violeta sobre as águas calmas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_banshee_moon_lake,
            colorCount = 39,
            totalRegions = 1250,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_triskelion_shrine",
            title = "Santuário do Triskelion",
            subtitle = "Símbolo ancestral esculpido em pedra coberto por musgo",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_triskelion_forest_shrine,
            colorCount = 40,
            totalRegions = 1253,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_silver_ridge",
            title = "Penhasco da Alcateia",
            subtitle = "Lobos guardiões observando o vale iluminado pela lua",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_silver_pack_ridge,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "wolf_nemeton_sanctuary",
            title = "Raízes do Nemeton",
            subtitle = "Árvore sagrada brilhando com energia sobrenatural azulada",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_pack_sanctuary_vault,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_WOLVES
        ),
        Artwork(
            id = "disney_bayou_lanterns",
            title = "Barco no Pântano Iluminado",
            subtitle = "Passeio entre ciprestes e vaga-lumes dourados à noite",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_disney_bayou_boat,
            colorCount = 24,
            totalRegions = 1047,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_floating_lanterns",
            title = "Noite das Lanternas",
            subtitle = "Milhares de lanternas brilhantes subindo sobre o lago",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_disney_floating_lanterns,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_pumpkin_carriage",
            title = "Carruagem da Meia-Noite",
            subtitle = "Carruagem dourada encantada diante do palácio real",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_disney_pumpkin_carriage,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_coral_palace",
            title = "Palácio de Coral Real",
            subtitle = "Castelo subaquático cintilante com torres de pérola",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_disney_coral_palace,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "pixar_balloon_sky",
            title = "Céu dos Mil Balões",
            subtitle = "Balões coloridos subindo entre nuvens macias ao sol",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_pixar_balloon_sky,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_jazz_cat",
            title = "Clube de Jazz Estelar",
            subtitle = "Gatinho músico sob luzes néon e notas musicais douradas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_pixar_jazz_cat,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_coral_submarine",
            title = "Submarino dos Corais",
            subtitle = "Explorando cavernas marinhas bioluminescentes vibrantes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 90,
            drawableResId = R.drawable.art_pixar_coral_submarine,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "pixar_floating_bakery",
            title = "Padaria dos Sonhos",
            subtitle = "Doceria mágica cheia de croissants dourados e luz acolhedora",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 135,
            drawableResId = R.drawable.art_pixar_floating_bakery,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "animal_red_panda",
            title = "Panda-Vermelho Curioso",
            subtitle = "Panda-vermelho descansando em galho de bambu florido",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_red_panda,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "animal_golden_retriever",
            title = "Cachorrinho no Jardim",
            subtitle = "Filhote alegre entre girassóis e borboletas ao sol",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_golden_retriever_garden,
            colorCount = 24,
            totalRegions = 960
        ),
        Artwork(
            id = "animal_toucan_jungle",
            title = "Tucano Tropical",
            subtitle = "Tucano vibrante entre folhagens e orquídeas da mata",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_toucan_jungle,
            colorCount = 24,
            totalRegions = 948
        ),
        Artwork(
            id = "animal_hummingbird_hibiscus",
            title = "Beija-Flor e Hibisco",
            subtitle = "Beija-flor cintilante colhendo néctar sob raios dourados",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_hummingbird_hibiscus,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "animal_coral_sea_turtle",
            title = "Tartaruga do Recife",
            subtitle = "Tartaruga marinha nadando entre anêmonas coloridas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_coral_sea_turtle,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "animal_arctic_fox_aurora",
            title = "Raposa do Ártico",
            subtitle = "Raposa branca contemplando a aurora boreal na neve",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_arctic_fox_aurora,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "animal_koi_pond",
            title = "Carpa no Lago Zen",
            subtitle = "Carpas coloridas nadando sob vitórias-régias e libélulas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_koi_dragonfly_pond,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "animal_snow_leopard",
            title = "Leopardo das Neves",
            subtitle = "Felino majestoso sobre rochas nevadas ao entardecer",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_snow_leopard,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "animal_golden_stag",
            title = "Cervo Dourado da Mata",
            subtitle = "Cervo imponente em clareira iluminada por raios solares",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_golden_stag_meadow,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "animal_scarlet_macaw",
            title = "Arara-Vermelha na Copa",
            subtitle = "Arara colorida abrindo as asas na floresta tropical",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_scarlet_macaw_canopy,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "animal_emerald_peacock",
            title = "Pavão do Jardim Real",
            subtitle = "Pavão de cauda aberta entre fontes e flores exóticas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_emerald_peacock_garden,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "mandala_butterfly_garden",
            title = "Mandala das Borboletas",
            subtitle = "Asas simétricas em tons suaves e filigrana floral",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_butterfly_mandala,
            colorCount = 24,
            totalRegions = 1137
        ),
        Artwork(
            id = "mandala_sunflower_gold",
            title = "Mandala Girassol Solar",
            subtitle = "Pétalas radiantes amarelo-ouro e folhas esmeralda",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_sunflower_mandala,
            colorCount = 21,
            totalRegions = 1385
        ),
        Artwork(
            id = "mandala_ocean_pearls",
            title = "Mandala Conchas do Mar",
            subtitle = "Estrelas-do-mar, conchas e ondas turquesa em espiral",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_ocean_mandala,
            colorCount = 19,
            totalRegions = 1082
        ),
        Artwork(
            id = "mandala_celtic_emerald",
            title = "Mandala Nó Celta",
            subtitle = "Entrelaçados esmeralda e dourado em geometria sagrada",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_celtic_mandala,
            colorCount = 39,
            totalRegions = 1323
        ),
        Artwork(
            id = "mandala_tulip_vitral",
            title = "Mandala Vitral de Tulipas",
            subtitle = "Vitral primaveril com tulipas coral, lilás e rubi",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_tulip_stained_mandala,
            colorCount = 37,
            totalRegions = 1367
        ),
        Artwork(
            id = "mandala_moon_wolf",
            title = "Mandala Lobo Lunar",
            subtitle = "Rosácea celestial prateada e índigo sob a lua cheia",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_moon_wolf_mandala,
            colorCount = 40,
            totalRegions = 1329
        ),
        Artwork(
            id = "mandala_gemstone_crown",
            title = "Mandala Joias Reais",
            subtitle = "Facetas de safira, ametista e esmeralda cintilantes",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_gemstone_mandala,
            colorCount = 55,
            totalRegions = 1750
        ),
        Artwork(
            id = "mandala_rose_mosaic",
            title = "Mandala Mosaico de Rosas",
            subtitle = "Rosácea intrincada com centenas de pétalas em degradê",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_rose_mosaic_mandala,
            colorCount = 55,
            totalRegions = 1750
        ),
        Artwork(
            id = "mandala_jade_dragon",
            title = "Mandala Dragão de Jade",
            subtitle = "Escamas esmeralda e nuvens orientais em simetria perfeita",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 140,
            drawableResId = R.drawable.art_jade_dragon_mandala,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "landscape_venice_canal",
            title = "Canais de Veneza",
            subtitle = "Gôndolas navegando sob pontes floridas ao entardecer",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_venice_canal,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "landscape_lavender_windmill",
            title = "Moinho da Lavanda",
            subtitle = "Moinho histórico entre campos roxos e céu dourado",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_lavender_windmill,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "landscape_santorini_sunset",
            title = "Pôr do Sol em Santorini",
            subtitle = "Cúpulas azuis e casas brancas frente ao mar Egeu",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.EASY,
            unlockCost = 50,
            drawableResId = R.drawable.art_santorini_sunset,
            colorCount = 24,
            totalRegions = 850
        ),
        Artwork(
            id = "landscape_balloon_valley",
            title = "Vale dos Balões",
            subtitle = "Balões coloridos flutuando sobre cânions ao amanhecer",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 70,
            drawableResId = R.drawable.art_balloon_valley,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "landscape_autumn_lighthouse",
            title = "Farol de Outono",
            subtitle = "Farol clássico nas rochas entre árvores avermelhadas",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_autumn_lighthouse,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "landscape_cherry_tea_garden",
            title = "Jardim das Cerejeiras",
            subtitle = "Casa de chá cercada por pétalas e ponte vermelha",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 80,
            drawableResId = R.drawable.art_cherry_tea_garden,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "landscape_lavender_cottage_hill",
            title = "Chalé na Colina",
            subtitle = "Casinha campestre envolta em flores silvestres e riacho",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 85,
            drawableResId = R.drawable.art_lavender_cottage_hill,
            colorCount = 40,
            totalRegions = 1250
        ),
        Artwork(
            id = "landscape_alpine_lake_train",
            title = "Trem dos Alpes",
            subtitle = "Trem panorâmico cruzando o viaduto diante dos picos nevados",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_alpine_lake_train,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "landscape_desert_canyon_stars",
            title = "Via Láctea no Cânion",
            subtitle = "Céu estrelado refletido no rio entre rochas imponentes",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_desert_canyon_stars,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "landscape_enchanted_waterfall",
            title = "Cascata Esmeralda",
            subtitle = "Cachoeira cristalina rodeada por flores e arco-íris suave",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 130,
            drawableResId = R.drawable.art_enchanted_waterfall_meadow,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "landscape_amalfi_terrace",
            title = "Terraço de Limoeiros",
            subtitle = "Varanda mediterrânea florida com vista para o mar azul",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 135,
            drawableResId = R.drawable.art_amalfi_lemon_terrace,
            colorCount = 56,
            totalRegions = 1750
        ),
        // ==================== COLEÇÃO CARROS & CONTOS DISNEY (LANÇAMENTOS) ====================
        Artwork(
            id = "car_alpine_rally_garage",
            title = "Garagem dos Clássicos",
            subtitle = "Cupê de rali e conversível vintage diante dos picos alpinos",
            category = ArtworkCategory.CARS,
            difficulty = Difficulty.HARD,
            unlockCost = 95,
            drawableResId = R.drawable.art_car_alpine_rally_garage,
            colorCount = 56,
            totalRegions = 1750
        ),
        Artwork(
            id = "disney_pacific_outrigger",
            title = "Veleiro do Pacífico",
            subtitle = "Canoa polinésia cruzando ondas turquesa rumo à ilha verde",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 40,
            drawableResId = R.drawable.art_disney_pacific_outrigger,
            colorCount = 24,
            totalRegions = 850,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_woodland_cottage",
            title = "Chalé da Floresta Encantada",
            subtitle = "Casinha florida cercada por cervos, coelhos e pássaros azuis",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 75,
            drawableResId = R.drawable.art_disney_woodland_cottage,
            colorCount = 40,
            totalRegions = 1250,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_rose_library",
            title = "Biblioteca da Rosa Encantada",
            subtitle = "Salão dourado com vitrais e a rosa mágica sob redoma de cristal",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_disney_rose_library,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_frost_aurora",
            title = "Palácio da Aurora Boreal",
            subtitle = "Castelo de cristal gelado sobre o fiorde sob luzes verdes",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_disney_frost_aurora,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_FAIRYTALE
        ),
        Artwork(
            id = "disney_fiesta_marigold_bridge",
            title = "Ponte das Calêndulas",
            subtitle = "Ponte luminosa de pétalas douradas até a cidade festiva sob as estrelas",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 95,
            drawableResId = R.drawable.art_disney_fiesta_marigold_bridge,
            colorCount = 56,
            totalRegions = 1750,
            inspirationTag = SUB_ANIMATION
        ),
        Artwork(
            id = "disney_olympus_cloud_temple",
            title = "Templo do Olimpo",
            subtitle = "Templo grego dourado sobre nuvens com Pégaso cruzando o arco-íris",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_disney_olympus_cloud_temple,
            colorCount = 56,
            totalRegions = 1623,
            inspirationTag = SUB_FAIRYTALE
        )
    )

    private val byId: Map<String, Artwork> = allArtworks.associateBy { it.id }

    fun getById(id: String): Artwork? = byId[id]

    fun filter(
        category: ArtworkCategory?,
        difficulty: Difficulty?,
        inspirationSubTag: String? = null
    ): List<Artwork> = allArtworks.filter { art ->
        (category == null || art.category == category) &&
            (difficulty == null || art.difficulty == difficulty) &&
            (inspirationSubTag == null || matchesSubTheme(art, inspirationSubTag))
    }

    private fun matchesSubTheme(artwork: Artwork, subTheme: String): Boolean {
        val tag = artwork.inspirationTag.orEmpty()
        return when (subTheme) {
            SUB_HEROES -> tag == SUB_HEROES
            SUB_MAGIC -> tag == SUB_MAGIC
            SUB_WOLVES -> tag == SUB_WOLVES
            SUB_FAIRYTALE -> tag == SUB_FAIRYTALE || tag == "Conto Clássico" || tag == "Reino Gelado"
            SUB_ANIMATION -> tag == SUB_ANIMATION || tag == "Animação 3D"
            else -> true
        }
    }
}
