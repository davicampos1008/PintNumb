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
        // ==================== DESTAQUES GRÁTIS (TODAS AS CATEGORIAS & DIFICULDADES) ====================
        Artwork(
            id = "hero_spider_skyline",
            title = "Herói dos Arranha-Céus",
            subtitle = "Salto acrobático sobre a cidade iluminada pelo pôr do sol",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_spider_skyline_1797506267675,
            colorCount = 26,
            totalRegions = 91,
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
            colorCount = 18,
            totalRegions = 81,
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
            colorCount = 25,
            totalRegions = 90,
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
            totalRegions = 84,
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
            colorCount = 20,
            totalRegions = 88,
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
            colorCount = 25,
            totalRegions = 100,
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
            colorCount = 23,
            totalRegions = 93
        ),
        Artwork(
            id = "mandala_lotus_bloom",
            title = "Flor de Lótus",
            subtitle = "Mandala simétrica com pétalas turquesa, coral e ouro",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_lotus_mandala_1797505372254,
            colorCount = 13,
            totalRegions = 75
        ),
        Artwork(
            id = "landscape_sunset_beach",
            title = "Pôr do Sol na Praia",
            subtitle = "Ondas turquesa, coqueiros e hibiscos no fim de tarde",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.EASY,
            unlockCost = 0,
            drawableResId = R.drawable.art_sunset_beach_1797505417088,
            colorCount = 23,
            totalRegions = 99
        ),
        Artwork(
            id = "hero_amazon_warrior",
            title = "Guerreira das Amazonas",
            subtitle = "Escudo dourado, laço brilhante e templo grego ao entardecer",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_amazon_warrior_1797506300391,
            colorCount = 78,
            totalRegions = 291,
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
            colorCount = 64,
            totalRegions = 303,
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
            colorCount = 66,
            totalRegions = 288,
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
            colorCount = 71,
            totalRegions = 295,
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
            colorCount = 78,
            totalRegions = 320,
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
            colorCount = 54,
            totalRegions = 232
        ),
        Artwork(
            id = "mandala_solar_eclipse",
            title = "Mandala Sol e Lua",
            subtitle = "Vitral dourado e índigo celebrando o encontro celeste",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_solar_mandala,
            colorCount = 28,
            totalRegions = 306
        ),
        Artwork(
            id = "landscape_fuji_blossom",
            title = "Monte Fuji em Flor",
            subtitle = "Cerejeiras em flor, pagode vermelho e reflexo no lago",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 0,
            drawableResId = R.drawable.art_fuji_blossom_1797505419433,
            colorCount = 55,
            totalRegions = 263
        ),
        Artwork(
            id = "hero_panther_throne",
            title = "Trono da Pantera",
            subtitle = "Cidade futurista e guerreiro sob luzes violeta ancestrais",
            category = ArtworkCategory.CINEMA,
            difficulty = Difficulty.HARD,
            unlockCost = 0,
            drawableResId = R.drawable.art_panther_throne_1797506361482,
            colorCount = 145,
            totalRegions = 639,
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
            colorCount = 162,
            totalRegions = 636,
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
            colorCount = 150,
            totalRegions = 591,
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
            colorCount = 23,
            totalRegions = 107,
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
            colorCount = 23,
            totalRegions = 81,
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
            colorCount = 66,
            totalRegions = 308,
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
            colorCount = 71,
            totalRegions = 308,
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
            colorCount = 59,
            totalRegions = 291,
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
            colorCount = 125,
            totalRegions = 667,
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
            colorCount = 144,
            totalRegions = 652,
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
            colorCount = 129,
            totalRegions = 656,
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
            colorCount = 25,
            totalRegions = 84,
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
            colorCount = 26,
            totalRegions = 96,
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
            colorCount = 67,
            totalRegions = 294,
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
            colorCount = 49,
            totalRegions = 270,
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
            colorCount = 62,
            totalRegions = 283,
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
            colorCount = 121,
            totalRegions = 616,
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
            colorCount = 123,
            totalRegions = 614,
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
            colorCount = 96,
            totalRegions = 635,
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
            colorCount = 21,
            totalRegions = 75,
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
            colorCount = 21,
            totalRegions = 87,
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
            colorCount = 31,
            totalRegions = 300,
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
            colorCount = 61,
            totalRegions = 310,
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
            colorCount = 137,
            totalRegions = 666,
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
            colorCount = 112,
            totalRegions = 641,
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
            colorCount = 123,
            totalRegions = 630,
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
            colorCount = 158,
            totalRegions = 658,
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
            colorCount = 25,
            totalRegions = 88,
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
            colorCount = 23,
            totalRegions = 88,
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
            colorCount = 72,
            totalRegions = 293,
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
            colorCount = 72,
            totalRegions = 316,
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
            colorCount = 71,
            totalRegions = 293,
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
            colorCount = 119,
            totalRegions = 663,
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
            colorCount = 137,
            totalRegions = 676,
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
            colorCount = 144,
            totalRegions = 610,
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
            colorCount = 27,
            totalRegions = 102,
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
            totalRegions = 94,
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
            colorCount = 27,
            totalRegions = 104,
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
            colorCount = 70,
            totalRegions = 309,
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
            colorCount = 67,
            totalRegions = 304,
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
            colorCount = 143,
            totalRegions = 567,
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
            colorCount = 139,
            totalRegions = 671,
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
            colorCount = 143,
            totalRegions = 603,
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
            colorCount = 144,
            totalRegions = 652,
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
            colorCount = 25,
            totalRegions = 86
        ),
        Artwork(
            id = "animal_sleepy_koala",
            title = "Coala Sonolento",
            subtitle = "Coala fofo descansando entre folhas de eucalipto floridas",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.EASY,
            unlockCost = 45,
            drawableResId = R.drawable.art_sleepy_koala_1797506594196,
            colorCount = 25,
            totalRegions = 107
        ),
        Artwork(
            id = "animal_starlight_whale",
            title = "Baleia Estrelada",
            subtitle = "Baleia cósmica saltando das ondas luminosas sob a aurora",
            category = ArtworkCategory.ANIMALS,
            difficulty = Difficulty.HARD,
            unlockCost = 115,
            drawableResId = R.drawable.art_starlight_whale_1797505371698,
            colorCount = 131,
            totalRegions = 643
        ),
        Artwork(
            id = "mandala_sakura_zen",
            title = "Mandala Cerejeira Zen",
            subtitle = "Pétalas rosadas, folhas jade e pérolas douradas em harmonia",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.MEDIUM,
            unlockCost = 65,
            drawableResId = R.drawable.art_sakura_mandala,
            colorCount = 35,
            totalRegions = 341
        ),
        Artwork(
            id = "mandala_peacock_royal",
            title = "Mandala Pavão Real",
            subtitle = "Plumas esmeralda, safira e filigrana dourada real",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 110,
            drawableResId = R.drawable.art_peacock_mandala_1797505373070,
            colorCount = 100,
            totalRegions = 624
        ),
        Artwork(
            id = "mandala_cosmic_prism",
            title = "Mandala Prisma Cósmico",
            subtitle = "Vitral caleidoscópico de 32 pontas em tons de galáxia",
            category = ArtworkCategory.MANDALAS,
            difficulty = Difficulty.HARD,
            unlockCost = 125,
            drawableResId = R.drawable.art_cosmic_mandala,
            colorCount = 65,
            totalRegions = 740
        ),
        Artwork(
            id = "landscape_aurora_cabin",
            title = "Aurora na Cabana",
            subtitle = "Cabana iluminada na neve sob luzes dançantes da aurora",
            category = ArtworkCategory.LANDSCAPES,
            difficulty = Difficulty.HARD,
            unlockCost = 120,
            drawableResId = R.drawable.art_aurora_cabin_1797505447370,
            colorCount = 134,
            totalRegions = 633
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
