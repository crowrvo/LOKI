# Roadmap do LOKI

Planejamento de dezembro/2026, já triado (Sim / Talvez / Não). Ordem das fases = ordem sugerida.

## Fase 0 — Skin "Plain" (versão sem texturas) — Feito (falta conferir no jogo)

Todas as features funcionando sem nenhuma arte do LOKI: lançar antes do artista, opção para quem prefere visual limpo e referência de layout para o artista.

- `Theme.skin` = `NORSE` / `PLAIN` (categoria Menus). Em `PLAIN` o `Theme` desenha retângulos chapados, borda de 1px e cores da paleta, com fonte vanilla.
- Hoje 13 classes desenham sprites fora do `Theme` (`MenuBar`, `StatusHud`, `InfoHud`, `HudHotbarMixin`, `HallArt`, `HallScreen`, `HeartScreen`, `PinHud`, `ChatOverlay`, `DmToast`, `SkyItems`, `ImageCache`, `LokiClient`). Passo 1: toda arte passa por métodos do `Theme` (`panel`, `well`, `button`, `bar`, `icon`...), que decidem pela skin; `ArchitectureTest` barra `blitSprite` fora deles.
- Fallbacks: HUD em barras chapadas; hotbar vanilla; barra inferior com botões de texto/glifo; Salão força `MINIMAL`; HotM/HotF em grade de nós sem fundo; inventário vanilla; painéis chapados no resto.

## Fase 1 — Arte — Em andamento (guia, manifesto e paleta prontos; falta escala inteira nas cenas e refazer a arte)

A arte do GPT fica como placeholder; o trabalho é deixar a troca sem tocar em código.

- **Paleta única** (~32 cores) aplicada a todas as folhas por `tools/Palette.java` no `art.sh`.
- **Escala única** de pixel (hoje: HUD 10.14px, botões em meia resolução, Salão esticado, Heart período 6); Salão e Heart só em escala inteira.
- **`docs/art-guide.md`**: paleta, escala, luz do canto superior esquerdo, contorno 1px só por fora, 3-4 tons por material, sem dithering em peça < 32px.
- **Pacote para o artista**: manifesto de sprites gerado por script (nome, tamanho, nine-slice, estados, onde aparece), folhas-modelo no formato que `Slice`/`Icons`/`HallSprites` cortam, ordem de encomenda (kit de UI → ícones → HUD → fonte → cenas → pets), contrato com cessão e fontes com camadas no repo.
- Refazer primeiro o que está sempre na tela: barra inferior + HUD > inventário/Codex > Crônica > Salão > Heart > Perfis.

## Fase 2 — Preços — Feito (falta conferir no jogo)

Bazaar (API pública do Hypixel) e lowest BIN (Coflnet; o lowestbin do NEU em moulberry.codes está fora do ar) no tooltip de todo item do SkyBlock e do Codex. Próximos usos: custo no Supercrafter, networth no PV, valor nas notificações de loot.

## Fase 3 — Melhorias no que já existe — Sim

- ~~HUD: escala por peça e grade/encaixe no editor~~ (feito).
- ~~Barra inferior: slots configuráveis~~ (já existia em HUD > Menu Buttons; somados Fast Travel, Accessory Bag, Trades, Quiver, Settings e Garden Desk, só no Garden).
- ~~Chat: regras de aba por regex~~ (feito: "Extra Regex" já existia; agora "Hide Regex" esconde).
- ~~Codex: favoritos; filtros por raridade/categoria~~ (feito: aba ★, tecla A, `@raridade` na busca; categorias já existiam).
- ~~Supercrafter: custo em coins do que falta; comprar vs craftar por etapa~~ (feito).
- ~~Crônica: toast + som quando um timer acaba~~ (feito; `shared/ui/Toasts` serve às notificações de loot).
- ~~HotM/HotF: planejador~~ (feito: modo Plan na tela, custo por pó contra o saldo, plano salvo por profile; HotM com layout solto em Λ como o HotF). Perfis de perks nomeados: não (o Hypixel já troca árvores pelo Loadout e automatizar arrisca o ToS); o planejador mostra o efeito de cada perk no nível atual e no planejado.
- ~~Perfis: comparar dois profiles lado a lado~~ (feito no PV: "Compare with…").
- Profile Viewer: ver seção própria abaixo.
- ~~Config: restaurar padrão por categoria, exportar/importar~~ (feito).

## Fase 3b — Profile Viewer refeito — Sim

**Status**: primeira leva feita (ficha com abas Overview/Gear/Inventories/Pets/Skills+Heart/Dungeons/Slayers/Other, comparação lado a lado). Networth feito (sem estrelas/reforges). Boneco 3D feito (aba Gear). Wardrobe feito (aba Inventories). Networth com reforge stone e estrelas (essência a 75%, master stars). Collections e minions feitos (aba Collections), bestiário (aba Bestiary) e Rift (em Other). Falta: Garden e museu (endpoints próprios da API). Acessórios faltantes com preço feitos (aba Accessories).

Hoje: uma tela só (`ViewerScreen`, desenho à mão) com skills, Catacombs, classes, slayers, pet ativo, purse/bank/fairy souls/idade e armadura/equipment. Falta quase tudo e o visual não segue o resto do LOKI.

**Visual**: livro/ficha de personagem nórdica (mesmo kit de painéis do Salão e dos Perfis; versão `PLAIN` da Fase 0). Cabeçalho fixo com skin 3D do jogador (boneco com a armadura, girável), nome com rank, seletor de profile (cartas como em Perfis) e resumo: Skyblock level, networth, skill average, Catacombs, magical power. Abas na lateral, cada uma uma página.

**Páginas**:
- Geral: resumo, purse/bank, idade, fairy souls, membros do co-op (clicáveis).
- Equipamento: armadura, equipment, wardrobe, armas da hotbar; tooltip completo pelo Codex.
- Inventários: inventário, ender chest, backpacks, sacks, vault, personal/quiver (o que a API liberar; aviso "API desligada" por seção).
- Acessórios: accessory bag, magical power, power selecionado, faltantes mais baratos (com Preços).
- Pets: todos, com nível/raridade/item; pet ativo em destaque.
- Skills: barras com XP para o próximo e para o máximo; HotM/HotF (árvore em miniatura, powders).
- Dungeons: Catacombs, classes, floors (runs, melhor tempo/score), secrets.
- Slayers: níveis, kills por tier, XP para o próximo.
- Collections e minions: tiers e crafts únicos.
- Outros (aos poucos): Garden, Rift, Crimson Isle/Kuudra, trophy fish, bestiário, museu.

**Networth**: soma dos itens com Preços (Fase 2) + modificadores (recombobulator, reforge, enchants, gemas, stars) e quebra por categoria; marcar soulbound/API desligada.

**Comparação**: dois jogadores (ou eu vs ele, ou dois profiles meus) lado a lado em cada página, com diferença destacada (verde/vermelho) e linha "falta para alcançar".

**Técnico**: `SkyPlayer` cresce por página com parsers puros e testados (fixture `technoblade.json` + uma de jogador ativo); `PvItems` decodifica todos os inventários; a Worker continua só como proxy com cache. Páginas carregam sob demanda do JSON já baixado.

## Fase 4 — Visão MMO e áreas — Sim

- ~~Notificações de loot como toasts com raridade~~ (feito: drops, pet drops, catches, pragas, RNG meter na peça do Slayer).
- ~~Nameplates estilizadas~~ (feito para mobs; jogadores e NPCs seguem vanilla).
- ~~Quadro de party estilo MMO~~ (feito pelo chat; na dungeon, classe do tab e vida do time da sidebar, formato a conferir numa run).
- ~~Travar slot/item contra drop e venda~~ (feito, com cadeado na hotbar).
- ~~Slayer: progresso, tempo de boss, XP/h~~ (feito, com RNG meter e drops da sessão por boss).
- ~~Garden: visitantes (custo/recompensa), pragas, contest do Jacob~~ (feito; conferir o formato do menu do visitante).
- ~~Mineração: powder/h e commissions~~ (feito; waypoints de commission pedem coordenadas das áreas).
- ~~Pesca: alerta de sea creature rara~~ (feito; frases conferir no DataLog).
- ~~Waypoints: fairy souls com tracker de coletados~~ (feito; relics faltam: o NEU não tem as coordenadas).
- ~~Busca no storage (ender chest/backpacks) pelo `Stash`~~ (feito: `/loki find`).

Checar as regras do Hypixel antes de cada uma; nada que automatize ação.

## Fase 4b — Pedidos de dezembro — Sim

- ~~Capítulos de ilha (Golemforge) como quests no rastreador~~ (feito: `quests/`).
- ~~Telas Wardrobe, Equipment Sets e Loadouts~~ (feito: `wardrobe/`; Tab volta ao menu do Hypixel para mover peças).
- ~~Fundo de raridade nos slots~~ (feito).
- ~~Anti-lag das nameplates~~ (feito: limite de placas, linha de visão só nas mais próximas).
- ~~Quadro de alvo (barra do mob atacado), números de dano, missões próprias~~ (feito: `combat/` e "My Quests" com progresso de item pelo Stash; formato do dano crítico a conferir).
- Jar lite fica para o fim.

## Fase 5 — Extras — Sim

- ~~Sons de UI nórdicos (com volume)~~ (feito).
- ~~Level up cinemático de skill~~ (feito; coleções viram toast).
- ~~Diário de conquistas na Crônica~~ (feito: aba Journal).
- ~~Tela de título e loading temáticas~~ (feito).
- ~~Modo foto~~ (o F1 do 26.2 já esconde tudo que o LOKI desenha na HUD).

## Talvez (decidir depois)

- **Jar lite**: jar sem `assets/loki/textures`, com `PLAIN` fixo. Só se o tamanho do jar ou a distribuição pedirem.
- **Quadro de alvo**: retrato do mob mirado/acertado com nome, nível, barra de vida e raridade, no topo da tela. Dados do armor stand do nome; o Hypixel não manda vida exata de todo mob.
- **Números de dano**: reestilizar os armor stands de dano (fonte rúnica, cor por tipo, crit maior, animação de subir e sumir).
- **Fundo de raridade nos slots**: cor da raridade atrás do item em todo inventário/menu; com a skin norse vira uma gema ou brilho no canto do slot.
- **Mapa de dungeon**: mapa ao lado da tela montado do mapa do jogo, com salas, portas, secrets, score e timers.
- **Rift**: waypoints de enigma souls e Montezuma, Salão do Rift (cena própria) e espelho entre Midgard e o Rift com sprite provisório, motes na asa da barra, vida vanilla e barra provisória do tempo na gaveta da vitalidade (feito). Em 2026-12-11: motes só na barra de baixo, tempo do Rift como medidor acima da barra de XP (peça `RIFT_TIME`), peça `RIFT` (motes/h, timecharms, Enigma, Montezuma, efígies), Rift Guide do NEU no rastreador e waypoints das efígies (feito; conferir no jogo o menu do Rift Guide e a linha "Effigies:" no DataLog). Arte do espelho do GPT aplicada (vidro tirado do buraco da moldura). Falta: timecharms faltantes por nome (o tab só dá a contagem).
- **Bússola rúnica**: faixa no topo com direção (N/L/S/O em runas) e marcadores de waypoints, missão e party.
- **Missões próprias**: objetivos do jogador no rastreador de missões (ex.: "160 diamantes" ligado a um pin, "matar 50 X"), com progresso lido do inventário/Stash.
- **Outros temas de skin**: mesmo layout com outra arte (ex.: élfico, abissal), habilitado pela Fase 0.

## Não

- Busca e histórico persistido no chat.
