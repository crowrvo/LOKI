# Análise contínua no client

Levantamento de tudo que o LOKI recalcula sozinho (por frame, por tick ou a cada leitura do mundo), para atacar o lag. Os custos são estimados lendo o código, não foram medidos: antes de otimizar, confirmar com o profiler (F3 + L grava um perfil JFR de 10 s) ou com `System.nanoTime` em volta do suspeito.

Frequências: frame = 60–240×/s; tick = 20×/s; `WorldInfo` = 4×/s; `afterTick` de tela = 20×/s enquanto o menu está aberto.

## Por frame (pior caso: roda mesmo sem nada mudar)

| Onde | O que faz | Custo estimado | Ideia |
|---|---|---|---|
| `stash/ui/PinHud.render` | Para cada pin: `Codex.plan`, `Codex.tree` + `Codex.finish` (com Craft costs ligado), e `StashTracker.total` dos pins juntos. Recursão na receita inteira até o material base, com consulta ao estoque e aos preços | Resolvido: passa por `stash/infra/Plans` | — |
| `codex/ui/CodexPanel` (aba Crafts e Breakdown) | Os cartões chamam `plan` + `tree` + `finish` por pin, e o Breakdown chama `tree` + `finish` + `choice` em todo frame com o inventário aberto | Resolvido: passa por `stash/infra/Plans` | — |
| `hud/ui/InfoHud` (rastreador) | Chama os fornecedores de `addQuests` em todo frame: `Goals.lines` (com `StashTracker.owned`, `CollectionTracker`, `BestiaryTracker.tiers`, que procura a família em ~360 entradas e pode cair no `Goals.sameMob` com regex), capítulos, Rift, `WorldInfo.text` de cada linha | Resolvido: rastreador (grupos + largura) e painéis C/J/O montados no máximo 4×/s | — |
| `heart/ui/HeartScreen` | `HeartCosts.total(tree)` e efeitos por perk em todo frame | Médio, só com a tela aberta | Recalcular ao mudar o plano |
| `nameplates/ui/Nameplates`, `combat/ui/TargetFrame`/`DamageNumbers`, `waypoints/ui/SoulWaypoints`/`NpcBeacon`, `rift/ui/EffigyWaypoints` | Projeção na tela (`WorldProjection`) de cada placa, número ou waypoint | Baixo a médio (souls: até 250 pontos por ilha) | Souls: descartar por distância e frustum antes de projetar |
| `inventory/ui/RarityBackground`, `packs/infra/SkyData` | Raridade e data types por item | Baixo (cache por `ItemStack` em `WeakHashMap`) | — |

## Por tick

| Onde | O que faz | Custo estimado | Ideia |
|---|---|---|---|
| `nameplates/ui/Nameplates.collect` | Percorre todas as entidades renderizáveis, parseia as tags (com cache por nome), ordena e faz `hasLineOfSight` (raycast) para até `maxPlates` | Resolvido: coleta a cada 2 ticks (vida lida ao vivo no desenho) e linha de visão de cada placa guardada por 4 ticks | — |
| `combat/infra/Combatants` | `collectHits`: percorre todas as entidades atrás de armor stands de dano novos, com `hasLineOfSight` em cada um. `pickTarget`: `getEntitiesOfClass` em volta do alvo e `MobTag` de cada stand | Resolvido: só armor stands recém-carregados (`ClientEntityEvents.ENTITY_LOAD`, examinados por 10 ticks) viram candidatos a dano; tag do alvo relida a cada 2 ticks | — |
| `stash/ui/CraftWatch.tick` | Para cada pin, `codex.pinned` + contagem do item no inventário inteiro | Baixo | A cada 5 ticks, ou só com menu de craft aberto |
| `quests/infra/KillTracker` | Só os mobs atacados nos últimos 6 s, com `Combatants.tagOf` de cada um | Baixo, só com missão de kills ativa | — |
| `hud/ui/MenuBar`, `dialogue/ui/DialogueBox`, `shared/skyblock/infra/Menus`, `LokiClient` | Teclas, fila de cliques, fechar a caixa de diálogo | Desprezível | — |
| A cada 10–40 ticks: `StashTracker` (inventário 2×/s), `SkyLooks` (inventário 1×/s), `ChronicleTracker` (1×/s: tab, rodapé, sidebar), `MobBook` (todas as entidades a cada 2 s, com cache por nome) | Leitura e contagem | Baixo (o `Discovered.learn` sai cedo para ids que já conhece) | — |

## Leitura do mundo (`WorldInfo.refresh`, 4×/s)

Converte toda a tab (~80 linhas), o rodapé e a sidebar com `RawText.toLegacy`, parseia os widgets e chama todos os ouvintes de `WorldInfo.listen`: `DataLog` (diff), `GardenHud`, `MiningHud`, `SlayerTracker`, `CollectionTracker`, `BestiaryTracker`, `RiftWatch`, `SkyModels`. Cada ouvinte refaz o próprio parse da mesma leitura.

Resolvido: o texto de cada linha da tab fica guardado pela identidade do componente (só linha nova é convertida), o rodapé só é refeito quando o componente muda, e o parse e os ouvintes só rodam quando alguma linha mudou, com um aviso de segurança 1×/s para os timers (slayer, powder/h, motes/h).

## Com menu aberto (`ScreenEvents.afterTick`, 20×/s)

Cada um relê o menu inteiro em todo tick, mesmo quando nada mudou:

| Onde | Em quais menus | O que faz | Custo estimado |
|---|---|---|---|
| `codex/infra/SkyLooks` | **Todos** | `SkyItems.idOf` + `Discovered.learn` em todos os slots, inventário incluído | Médio |
| `codex/infra/LearnedRecipes` | **Todo container de 54 slots** | `readShop` converte o nome de todos os slots e busca o lojista no Codex; depois monta a grade e roda `HypixelRecipe.read` | Médio |
| `stash/infra/StashTracker.readMenu` | Storage, sacks, wardrobe (o título é checado antes) | Lore de todos os slots convertida e parseada | Médio nesses menus |
| `inventory/infra/Equipment` | Equipment, Loadouts | Serializa 4 itens com `ItemStack.CODEC` | Baixo a médio |
| `quests/infra/CollectionTracker`, `BestiaryTracker`, `ChapterTracker`, `rift/infra/RiftWatch` | Só os próprios menus | `Menus.slots` (lore convertida de todos os slots) | Baixo |

Resolvido: todos passam por `Menus.onChange`, que só chama a leitura quando o `stateId` do container muda (o servidor o atualiza a cada slot alterado) ou, por segurança, 1×/s. O `Discovered.learn` agora vê se já conhece o id antes de converter a lore.

## Por evento (ok)

Chat (`ClientReceiveMessageEvents`: Chronicle, loot, party, slayer, diálogo, discovery, fishing, level up, souls, stash) e tooltips (`PriceTooltip`, `GardenHud`) rodam só quando a mensagem ou o tooltip chega. A classificação do chat é feita uma vez por mensagem. Não são fonte de lag contínuo.

## Ordem sugerida

1. ~~Cache do `Codex.plan`/`tree`/`finish` (`PinHud` + `CodexPanel`).~~ Feito: `Plans` guarda plano, árvore, custo para terminar e o Total por receita e quantidade (identidade da `Recipe`), e descarta tudo a cada 500 ms (o estoque é lido 2×/s) ou quando um pin ou uma quantidade muda (`Plans.forget`).
2. ~~`Nameplates` e `Combatants`: menos varreduras e raycasts.~~ Feito.
3. ~~`DataLog`~~: fica de fora, é ferramenta de dev.
4. ~~Leitores `afterTick` só quando o container mudar.~~ Feito (`Menus.onChange`).
5. ~~`WorldInfo` e `InfoHud`.~~ Feito.
