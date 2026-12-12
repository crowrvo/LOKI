# Hypixel SkyBlock: referência para o LOKI

O que o mod precisa saber do jogo para criar a imersão de MMORPG. Marcado **[verificado]** o que foi conferido na wiki oficial (hypixelskyblock.minecraft.wiki) ou no código de mods em uso (Skyblocker); o resto é conhecimento geral do jogo, conferir antes de depender.

## O jogo em uma frase

MMO-sandbox em ilhas: cada jogador tem uma ilha privada e visita ilhas públicas (Hub, Mineshafts, Park, Spider's Den, End, Crimson Isle, Dwarven Mines/Crystal Hollows, Garden, Rift, Galatea...). Progressão por equipamento, skills, coleções, slayers, dungeons e o SkyBlock Level (meta-progressão que soma tudo).

## Status do jogador [verificado]

Cada status tem um glifo; o Hypixel desenha os glifos com caracteres de uso privado do resource pack do servidor (`U+E0xx`).

| Status | Base | Papel |
|---|---|---|
| Health (vida) | 100 | Vida máxima. Glifo na action bar: `U+E010` (ou ❤) |
| Defense (defesa) | 0 | Reduz dano. Effective Health = Health × (Defense/100 + 1). Glifo `U+E008` (ou ❈) |
| True Defense | 0 | Reduz True Damage (✷), que ignora Defense |
| Strength | 0 | Multiplicador de dano |
| Crit Chance | 30% | ≥100% = sempre crítico |
| Crit Damage | 50% | Dano extra no crítico |
| Attack Speed | 0 (máx 100) | Menor cooldown de ataque |
| Ferocity | 0 (máx 500) | A cada 100, um golpe extra garantido |
| Intelligence | 0 | Aumenta Mana e dano mágico. Mana base 100 |
| Ability Damage | 0 | Multiplica dano mágico |
| Mana | 100 + Intelligence | Glifo `U+E003` (ou ✎). **Overflow Mana** (ʬ / `U+E017`) é mana acima do máximo |
| Health Regen | 100 | Regeneração natural |
| **Vitality** | 100 | Reserva gasta por itens de cura (Florid Zombie Sword, Wand of Atonement...), como a mana; regenera 5%/s. Glifo `U+E028`. Aparece na action bar depois do primeiro uso de habilidade de cura. Retrabalhada em 0.26.1 (22/07/2026) |
| Mending | 100 | Aumenta a cura que o jogador aplica nos outros |
| Swing Range | 3 (máx 15) | Alcance do golpe |
| Speed | 100 (máx 400) | Velocidade de movimento |
| Magic Find | 0 (máx 500) | Chance e quantidade de drops raros |
| Pet Luck | 0 | Chance de drop de pets |

Status de coleta: Mining (Mining Speed, Breaking Power, Mining Fortune, Pristine, Gemstone/Ore/Block Fortune), Farming (Farming Fortune por cultura, Overbloom, Bonus Pest Chance), Foraging (Foraging Fortune, Sweep, Timber), Fishing (Fishing Speed, Sea Creature Chance, Double Hook, Treasure/Trophy Chance), Hunting (Pull, Hunting Fortune, ❣ Charm Chance). Wisdoms (☯) aumentam XP de cada skill. Na Rift: Rift Time, Hearts, Rift Damage, Rift Speed.

## Skills [verificado]

13 skills: Combat (60), Farming (60), Fishing (60), Mining (50), Foraging (60), Enchanting (60), Alchemy (60), Carpentry (50), Taming (50), **Hunting** (60, nova do Foraging Update), Dungeoneering (50, nível de Catacombs), Runecrafting (25, cosmética), Social (25, cosmética). Subir de nível dá status permanentes (ex.: Combat → Crit Chance; Farming/Fishing → Health; Mining → Defense; Foraging → Strength; Alchemy/Enchanting → Intelligence).

Ganho de XP aparece na action bar: `+12.5 Farming (1.2%)`.

## Raridades [verificado]

COMMON < UNCOMMON < RARE < EPIC < LEGENDARY < MYTHIC < DIVINE (DIVINE só via Recombobulator em MYTHIC). Fora da escala: SPECIAL, VERY SPECIAL, ULTIMATE, ADMIN. Cores usuais no jogo (conferir): Common §f branco, Uncommon §a verde, Rare §9 azul, Epic §5 roxo, Legendary §6 dourado, Mythic §d rosa, Divine §b ciano, Special/Very Special §c vermelho, Ultimate §4 vermelho escuro.

A última linha da descrição de um item traz a raridade e o tipo: `LEGENDARY SWORD`, `MYTHIC DUNGEON BOW`. Itens recombobulados têm a linha "ofuscada" (§k) nas pontas.

## O que aparece na tela

- **Action bar** [verificado]: `vida/máx❤  defesa❈  mana/máx✎ overflowʬ  vitalidade/máx` separados por vários espaços; a vida pode trazer cura `+120▃`. No lugar da defesa às vezes vem `-50 Mana (Nome da Habilidade)`. Na Rift aparece o tempo restante `…s ф Left`. Parser: `hud/ActionBarStats`.
- **Scoreboard (lateral)**: data do calendário SkyBlock (ex.: `Early Spring 5th`), hora com ☀/☽, local `⏣ Hub`, `Purse: 1,234` (ou `Piggy:`), `Bits: 100`, objetivo atual, missão de slayer (`Slayer Quest`, `Slay the boss!`), eventos. [Skyblocker lê `Purse:`, `Piggy:`, `Bits` e o ícone de área do sidebar — verificado]
- **Tab list**: em SkyBlock é dividida em "widgets" (Area, Server, Profile, Skills, Stats, Pet, Events...). Fonte rica para um painel de grupo/guilda.
- **Nome dos mobs**: armor stand acima do mob, formato `[Lv12] Zombie 100/100❤` (vida também com glifos). Bosses e minibosses têm faixas próprias; corrupção e "Runic" mudam o prefixo. Base para o quadro de alvo.
- **Números de dano**: armor stands temporários; crítico vem como `✧1,234✧` com gradiente de cores, dano normal em cinza. O Skyblocker tem "CompactDamage" que reformata esses números — base para números de dano estilizados.
- **Chat**: `RARE DROP!` / `PRAY RNGESUS!` (drops), `SKILL LEVEL UP Farming XX`, `LVL UP! ➜ Zombie Slayer LVL 5` [verificado no Skyblocker], subida de SkyBlock Level, mensagens de eventos (Mayor, Jerry, Spooky...). Base para as notificações épicas.

## Detecção de SkyBlock e da ilha

O jeito robusto é a **Hypixel Mod API** (mod `hypixel-mod-api`, já instalado): o servidor manda o tipo de jogo (`SKYBLOCK`), o modo/ilha (`map`, `mode`) e o servidor. O Skyblocker usa isso (`Utils.getLocationRaw()`, `getMap()`). Hoje o LOKI deduz "estou no SkyBlock" pela action bar (4s sem status = fora); migrar para a Mod API quando precisarmos saber a ilha.

## Sistemas do jogo (visão geral)

- **Slayers**: chefes invocados com missão (Zombie/Revenant, Spider/Tarantula, Wolf/Sven, Enderman/Voidgloom, Blaze/Inferno, Vampire/Riftstalker); dão Slayer XP e níveis. [nomes verificados no Skyblocker]
- **Dungeons (Catacombs)**: grupos de 5 com classes (Healer, Mage, Berserk, Archer, Tank), andares F1–F7 e Master Mode; nível de Catacombs = Dungeoneering. Puro MMO: quadro de grupo, papéis, chefes.
- **Coleções**: 7 seções, 86 coleções de itens + 8 de chefes; marcos liberam receitas e XP.
- **Pets**: companheiros com nível (até 100, dragões até 200) e raridade; dão status.
- **Accessories / Magical Power**: bolsa de acessórios; o poder mágico vira status via "Power".
- **Mining**: Heart of the Mountain (árvore de talentos), Commissions, gemas.
- **Garden**: fazenda própria com visitantes, pragas (pests) e Farming Fortune.
- **Economia**: Bazaar (bolsa de itens), Auction House, coins, Bits (moeda do Booster Cookie).
- **Eleições de Mayor**: a cada ano SkyBlock um Mayor com perks globais.
- **Calendário**: ano SkyBlock com estações (Spring/Summer/Autumn/Winter, Early/Late); eventos sazonais (Spooky Festival, Season of Jerry, Traveling Zoo, Dark Auction).
- **Rift**: dimensão à parte com status e moeda próprios (Motes, Rift Time).

## Ideias de MMORPG ligadas a cada sistema

- Quadro de alvo ← nome do mob (nível, vida).
- Números de dano épicos ← armor stands de dano (✧crítico✧).
- Banners de conquista ← mensagens de drop, level up de skill/slayer/SkyBlock Level.
- Rastreador de missões ← scoreboard (objetivo, slayer quest, local ⏣, calendário).
- Painel de grupo ← tab list e party/dungeon (classes).
- Relógio/estação nórdico ← calendário SkyBlock.
