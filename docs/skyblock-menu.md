# SkyBlock Menu — o Salão (Hall) e os Perfis

A tela que mais se abre no jogo vira a cara do LOKI. Em vez de uma grade de vidro preto ou de painéis empilhados, uma **cena ilustrada**: o interior de um salão nórdico em que cada botão é um objeto do salão (o trono, a mesa de mapas, os baús, a estante, o altar de Loki). Mesmo princípio do HotF: um fundo do GPT inteiro, e por cima o LOKI desenha só o brilho dos objetos, as placas com valores e as informações vivas.

Config: Menus > SkyBlock Menu = `FULL` | `MINIMAL` | `OFF` (enum em `MenusConfig`), e Menus > Profiles = liga/desliga a tela de perfis.
- **Full**: a cena em tela cheia. Se a tela não comporta (menos de 420x250 px de GUI), cai sozinho no Minimal.
- **Minimal**: do tamanho do baú vanilla, ícones com selos de progresso, sem cena.
- **Off**: menu vanilla.

Regras de sempre: todo clique vai ao slot original (`Menus`), o hover mostra o tooltip do item original (tudo que o Hypixel escreve continua lá), e o que o LOKI acrescenta roda comando ou abre tela do mod. Ações destrutivas (apagar profile) sempre passam pela confirmação do próprio Hypixel.

## O que os jogadores pedem (pesquisa)

O Reddit não pôde ser lido (bloqueia acesso automatizado). Fontes: fóruns do Hypixel e o que os mods mais usados oferecem (SkyHanni, Skyblocker, NEU, profile viewers), que é o melhor termômetro do que o jogador quer ver sem abrir menus.

| Pedido | Fonte | Como entra |
|---|---|---|
| Memória muscular: quem reorganiza o menu quebra o hábito; o mais usado deve ficar onde o cursor já está | fórum "Suggestions for SkyBlock Menu" | posições fixas e estáveis de cada objeto, tecla por botão, os mais usados (Storage, Pets, Travel, Wardrobe) junto ao centro |
| Saber qual profile é qual antes de trocar (trocar errado custa ~2 min); renomear profiles | fórum "Renaming Profiles…" | apelido, cor e brasão locais por profile; cartões com resumo e equipamento na tela de perfis |
| Ver co-op: membros, online, ilha atual, purse, armadura, contribuição | patch "Profiles Update" (/coop) | resumo do co-op no cartão do profile e na tela de detalhe |
| Networth do profile | profile viewers (Skyblocker fork, SkyBlock Profile Viewer, BetterPV) | fase 2: estimativa local com o `Stash` × preços do bazaar/lowest BIN |
| Magical power / accessory bag | profile viewers | lido ao abrir o Accessory Bag, mostrado no Herói |
| Prefeito e perks, próximas eleições | SkyHanni (Mayor overlay) | placa do calendário: mayor + minister + perks, eleição |
| Timers: Jacob's Contest (culturas), Dark Auction, eventos, cookie, God Potion, forja, juros | SkyHanni / Crônica | estandartes da Crônica no salão |
| Pet ativo com nível e XP | todos | cartão do pet junto ao trono |
| Slayer, Catacombs, skills perto do próximo nível | profile viewers / tab | troféus da parede (slayer/dungeons) e quadro de skills |
| Bank e purse | tab (`Bank: 45M`) | topo |

Dados disponíveis sem API: lore do próprio SkyBlock Menu e do Profile Management (skills de cada profile, collection %, recipe %, armadura, purse, idade, co-op), widgets da tab (Profile, Bank, Pet, Slayer, Jacob's Contest, Commissions, Powders…), sidebar e o que o LOKI já guarda por profile (`Stash`, `Equipment`, Crônica, árvores HotM/HotF).

## Full — a cena

Fundo do GPT 16:9: interior de casa longa à noite, visto de frente. Cada objeto tem uma **área clicável** num mapa JSON junto ao fundo (`textures/gui/hall/hall_bg.json`, retângulos em px da imagem, como o mapa do HotF), escalada com a tela. Hover: contorno dourado no objeto (máscara do próprio sprite), a placa sobe e mostra o cartão com a prévia; o tooltip original aparece ao lado.

```
 ┌───────────────────────────────────────────────────────────────────────────────┐
 │ [Strawberry ▾][Peach ♲][+]   ═══ estandarte: SKYBLOCK ═══   ⛁ 1.2M  ⚱ 45M  ✦ 4,769 │  abas de profile + placa
 │ ┌───────┐   escudos na parede = SLAYER / DUNGEONS            ☀ 13th Late Summer │
 │ │ janela│   ( 106 )  medalhão de nível sobre a lareira        Mayor Finnegan   │
 │ │ sol/  │      ▲                                              Feast 4d 1h       │
 │ │ lua = │   [TROFÉUS]   COLLECTIONS 72%    [ESTANTE] RECIPES 56%                │
 │ │CALEND.│                                                                       │
 │ └───────┘   [ARMEIRO] SKILLS 25     [ TRONO = HERÓI ]     [QUADRO] QUESTS        │
 │  estandarte  ⚔ ⚒ ⛏                   boneco 3D sentado                         │
 │  CRÔNICA     [LOBO junto ao fogo] PET Wolf 72 ▰▰▱       [MESA DE MAPAS] TRAVEL  │
 │  cookie ✖    [BAÚS] STORAGE   [SACOS] BAGS   [ARMÁRIO] WARDROBE/LOADOUTS        │
 │  feast 4d    [BIGORNA] CRAFTING   [COFRE] BANK 🔒                               │
 │  jacob 12m   ╔ ALTAR DE LOKI (fogo roxo) ╗ Codex · Crafts · Crônica · HUD · Config │
 ├───────────────────────────────────────────────────────────────────────────────┤
 │ [Profile] [Settings] [Cookie●] [Advent 18] [Outros…]     teclas     [✖ Close] │
 └───────────────────────────────────────────────────────────────────────────────┘
```

| Objeto na cena | Entrada | Placa sempre visível |
|---|---|---|
| Trono, com o boneco 3D sentado | Stats & Equipment | 4 stats principais; hover: os 7 + armadura/equipment + magical power |
| Medalhão sobre a lareira | SkyBlock Leveling | nível 106, anel 52/100 |
| Armeiro (armas e ferramentas) | Your Skills | média 25; hover: as 3 skills mais perto de subir |
| Parede de troféus | Collections | 72.2%, 65/90 |
| Estante de livros | Recipe Book | 56.3% |
| Quadro de avisos pregado | Quests & Chapters | — |
| Janela com sol/lua | Calendar and Events | data, evento ativo contando, mayor |
| Mesa de mapas com drakkar | Fast Travel | local atual (esquerdo escolhe, direito = hub) |
| Baús | Storage | páginas de EC/backpack conhecidas (`Stash`) |
| Sacos pendurados | Your Bags | — |
| Lobo (ou o pet ativo) junto ao fogo | Pets | nome, nível, barra |
| Armário com armadura | Loadouts (+ *Wardrobe* `/wardrobe`) | — |
| Bigorna | Crafting Table | — |
| Cofre de ferro | Personal Bank | trancado com o requisito, ou o saldo |
| Escudos de slayer / caveira de dungeon | *Slayer* / *Catacombs* (atalhos) | nível de cada slayer da tab |
| Altar de Loki, fogo roxo | atalhos do LOKI | Codex, Crafts (pins com %), Crônica, editor da HUD, Config |
| Estandarte lateral | Crônica (só leitura) | cookie, God Potion, eventos, Jacob, Dark Auction, forja, pins |

Itálico = não está no menu do Hypixel. Slot desconhecido (eventos novos) vai para "Outros…" no rodapé com o ícone do próprio item; Advent só aparece quando existe.

### Abas de profile (topo esquerdo)
A aba do profile atual é a cena ao vivo. As outras mostram a mesma cena **congelada com os dados guardados** daquele profile (o que o LOKI viu da última vez, com "visto há 3 dias"), sem cliques de menu, só leitura, e um botão **Trocar para este profile** que abre `/profiles` e já entra na tela de confirmação dele. A aba `+` abre `/profiles`.

### Vida (animações)
O fundo é uma imagem parada (`art/raw/hall_bg.png`, 350x196, pixelada da cena do GPT com período 4.775); tudo que se mexe é desenhado por cima, nos mesmos pixels, usando a paleta da própria cena para não destoar:
- **Fogo** (lareira, dois braseiros nos pilares, altar roxo, velas): máscaras de fogo no mapa da cena; dentro delas o LOKI roda um fogo procedural (calor sobe e esfria linha a linha, estilo "doom fire") com as cores tiradas do fogo original, então a lareira "queima" de verdade sem quadros prontos.
- **Brasas e faíscas** subindo da lareira e dos braseiros; fumaça leve saindo pelo topo.
- **Luz**: o brilho alaranjado da lareira pulsa no chão e nos objetos próximos (overlay aditivo suave), e o roxo do altar faz o mesmo na frente.
- **Janela**: estrelas piscando e nuvem passando na frente da lua; sol/lua conforme a hora do SkyBlock.
- **Lobo**: respiração (2 quadros) e orelha/cauda de vez em quando; vira o pet ativo quando houver sprite dele.
- **Medalhão**: o anel de XP se enche ao abrir e brilha quando há recompensa de nível.
- **Hover**: o objeto clareia e ganha contorno dourado de 1px seguindo a máscara dele na cena (polígonos no mapa), sem precisar de sprites separados.
- Ao abrir: as placas acendem em cascata.
- Gemas pulsam onde há algo a fazer (cookie inativo, advent a resgatar, recompensa de nível, forja pronta).
- Teclas fixas por objeto (S skills, C collections, P pets, T travel, B storage, W wardrobe, R recipes, Q quests, X codex…); Esc fecha. As posições nunca mudam entre versões do Hypixel.

## Minimal (≈ 200x200, no lugar do baú)
Só botões quadrados com ícone e selo de valor, agrupados em Saga, Cofre, Mundo e Forja de Loki, mais a linha do rodapé. Mesmas teclas e cliques. Sem cena e sem abas de profile.

## Perfis (`/profiles`, menu "Profile Management")

O menu traz, na lore de cada profile: modo (♲ Ironman, Stranded, Bingo), co-op e ex-membros, nível de cada skill, collection % e recipe %, peças de armadura, purse, idade, "you are playing on this profile"; slots vazios e o slot #5 pago em gems.

**Tela inicial — o Salão dos Perfis**: uma galeria de cartões grandes, um por profile, como seleção de personagem de MMORPG.
- Cada cartão: brasão e cor (escolhidos pelo jogador, guardados localmente), nome + apelido local, modo, idade, boneco com a armadura daquele profile (itens completos do que o LOKI guardou; senão os nomes da lore), purse e bank, média de skills e as 3 maiores, collection/recipe %, co-op com membros, "visto há X".
- O profile atual tem moldura dourada e a marca "Jogando". Slot vazio = cartão "Novo profile" (solo); slot pago = cartão trancado com o custo em gems.
- Clicar num cartão = clicar no slot original → o Hypixel abre "Profile: <nome>".

**Tela de detalhe** (menu "Profile: <nome>", que o Hypixel usa como confirmação):
- O cartão aberto em página inteira: todas as skills com barras, armadura e equipment com tooltip, pet, collections, crafts fixados daquele profile, timers da Crônica, HotM/HotF (tier), apelido/brasão editáveis.
- Botões: **Voltar** (slot Go Back), **Ir para este profile** (Switch to Profile, só se não é o atual), **Apagar profile** (Delete Profile; em cooldown aparece desabilitado com o motivo).
- Apagar leva ao menu "Delete profile?" do Hypixel, que o LOKI redesenha em vermelho com o nome do profile em destaque e o botão de confirmar exigindo **segurar 2 s**; Cancelar sempre à vista.

## Código

Duas features novas, cada uma dona do próprio menu, falando com `stash`, `chronicle`, `codex`, `heart`, `hud` só pelas APIs públicas:
- `hall/`
  - `domain/HallEntry` — enum dos objetos: nome no menu (ou comando/ação dos atalhos), tecla, tamanho do botão no Minimal.
  - `domain/HallPreview` — lê nome + lore e devolve valor, progresso (0..1), contagem regressiva e trancado. Puro, testado com os JSON gravados.
  - `domain/HallScene` — mapa de áreas do fundo (`hall_bg.json`) e escala para a tela; decide Full → Minimal. Puro, testado.
  - `infra/HallSnapshots` — `ProfileData<HallSnapshot>`: o que a cena mostra (prévias, stats, pet, mayor) salvo por profile, para as abas dos outros profiles.
  - `ui/HallScreen` (registra em `MenuRedesigns` para "SkyBlock Menu"), `ui/HallArt` (fundo, brilhos, placas, fogo).
- `profiles/`
  - `domain/ProfileCard` — lê a lore de cada slot do Profile Management (modo, skills, collection, recipe, armadura, purse, idade, co-op). Puro, testado.
  - `infra/ProfileNotes` — apelido, cor, brasão e "visto em" por profile, em cache local (`config/loki/profiles/<uuid>/notes.json`). O Hypixel não sabe de nada: o apelido só existe no client e aparece onde o LOKI mostra o nome do profile (cartões, abas do Salão, quadro do personagem, `Profile:` da tab redesenhada), sempre ao lado do nome real, que nunca some (é ele que o jogador digita em comandos).
  - `ui/ProfilesScreen` (Profile Management), `ui/ProfileDetailScreen` ("Profile: <nome>"), `ui/ProfileDeleteScreen` ("Delete profile?").
- Opções em `MenusConfig`: `skyblockMenu` (enum) e `profiles` (boolean).

## Arte para o GPT (depois do mock aprovado)

Mesmo estilo: madeira escura, ouro antigo, nós vikings, gemas, fundo #00FF00, processado em `tools/`.
1. **Cena do salão** (16:9) — feita: `art/raw/hall_bg_src.png` (original do GPT, 1672x941) → `hall_bg.png` (350x196). Pets deitados para trocar o lobo pelo pet ativo — feita: `hall_pets.png` (4x3, período 5.8, na escala do lobo da cena): lobo dormindo, lobo de cabeça erguida (respiração alterna os dois), elephant, ender dragon, golden dragon, griffin, black cat, tiger, rabbit, bee, sheep, mooshroom. Pet sem sprite: a cabeça real dele (textura do `SkyLooks`/NEU) numa almofada de pele junto ao fogo, borda na cor da raridade, o que cobre todo pet, inclusive os novos. A tabela `pet → sprite` fica num JSON junto à folha; a meta a longo prazo é ter sprite de todos, em lotes de 12, mas isso fica para depois (cota do GPT reservada para outras telas).
2. **Placas** (nine-slice) — feita: `hall_ui.png`: placa de valor pequena, cartão de hover, estandarte da Crônica, abas de profile, medalhão de nível (anel 48px).
3. **Perfis** — feita: `hall_profiles.png`: moldura de cartão de personagem (normal, atual, vazio, trancado), pedestal do boneco, brasões (8–12 símbolos nórdicos: lobo, corvo, serpente, machado, runa, árvore, navio, martelo…), botões grandes Voltar / Ir / Apagar (vermelho com caveira).
4. **Ícones 24px** — feita: `hall_icons.png` (6x3, período 8), que faltam para o Minimal e o rodapé: recipe book, leveling, quests, bags, crafting table, loadouts, bank, advent, profile, cookie, close, codex, crafts, crônica, hud, config, slayer, catacombs.
5. **Ícones de stat 9px** — feitos à mão em `art/icons.txt` (`*_small`, gerados pelo `Icons.java`): strength, speed, crit chance, crit damage, intelligence, magical power.
6. Fogo: procedural (sem arte).

### Cena do Rift (prompt para o GPT)

Salvar o original como `art/raw/hall_rift_bg_src.png`; vira `hall_rift_bg.png` (350x196) pelo `tools/art.sh` e ganha o mapa `hall_rift_bg.json`. Mesma composição do salão nórdico para o altar e as placas caírem nos mesmos lugares.

> Pixel art scene, 16:9, same style as a dark Norse longhouse interior (dark carved wood, antique gold, knotwork, runes, gems), but inside the Rift: a wizard's tower chamber where time is broken. Front view, symmetric, night. Rich detailed pixel art, crisp pixels, limited palette dominated by deep purple, magenta and teal with warm gold accents, no text, no UI, no characters.
> Layout, left to right:
> – Top left: a shelf of glass jars with floating glowing specimens and crystals (collections).
> – Left wall: a round window showing a purple sky with a cracked clock-face moon and drifting stars; beside it a weapon rack with a curved silver dagger, a crystal pickaxe and a blowgun (skills).
> – Bottom left: a large ornate chest wrapped in violet runes and floating clock gears, glowing from the seams (rift storage).
> – Center back: instead of a fireplace, a huge round brass clock face with roman numerals and broken hands, purple light leaking from the cracks (time / level medallion), flanked by two braziers with purple flames.
> – Center: a tall wizard's chair of dark wood and gold, carved with an hourglass (character / stats), on a purple rug.
> – Left of the chair, on the rug: an empty cushion where a cat would sleep.
> – Right back: a lectern holding a large open glowing book with checkmarks and a quill (rift guide).
> – Right middle: a swirling purple portal in a carved stone doorframe, the Hub's green hills faintly visible inside (back to hub).
> – Bottom right: a crafting table with tools.
> – Bottom center: a low stone altar with four rune stones and a bowl of purple flame (keep this exactly in the bottom center).
> Floating hourglasses and loose clock gears in the air, soft purple glow, dark corners.
