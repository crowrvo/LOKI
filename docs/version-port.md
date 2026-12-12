# Port de versão do Minecraft

Checklist para quando sair a próxima versão (26.5, 27.0...). O LOKI mira sempre a mais nova; marque cada item ao portar e acrescente aqui o que quebrou de novo.

## 1. Versões e metadados

- [ ] `gradle.properties`: `minecraft_version`, `loader_version`, `loom_version`, `fabric_api_version`, `modmenu_version` (conferir em fabricmc.net/develop e no Modrinth do ModMenu).
- [ ] `src/main/resources/fabric.mod.json`: `"minecraft": "~26.4"` e `fabricloader`.
- [ ] `tools/devpack/pack.mcmeta`: `min_format`/`max_format` = pack format de recursos da versão nova (senão o `loki-dev` aparece como incompatível).
- [ ] Java: se a versão nova exigir outro Java, `compatibilityLevel` em todos os `loki.*.mixins.json` e o toolchain do Gradle.
- [ ] Prism: instância "Loki - Dev" na versão nova (Fabric Loader + Fabric API + ModMenu, com o `-agentlib:jdwp` do hot reload) e `lokiReleaseModsDir` no `~/.gradle/gradle.properties` apontando para a instância da versão nova.
- [ ] Mods de apoio da instância (cloth-config, YACL, lithium, entityculling, placeholder-api, fabric-language-kotlin): versões da versão nova.
- [ ] `CLAUDE.md` (Stack, e a lista "Desde o 26.4" com o que mudou agora) e a memória `latest-minecraft.md`.

## 2. Compilar e casar os mixins

`./gradlew compileJava` primeiro; depois abrir o jogo, porque todo `loki.*.mixins.json` tem `defaultRequire: 1` e um alvo que sumiu derruba o jogo no carregamento (o log diz qual). Fontes da versão: `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/<versão>/*-sources.jar`.

| Feature | Mixin / accessor | Alvo |
|---|---|---|
| chat | `ChatComponentMixin`, `ChatComponentAccessor` | `ChatComponent` (`addMessage`; constante 40 do topo do chat usada em `MenuBar.chatBottom`) |
| chat | `ChatScreenMixin`, `ChatScreenAccessor` | `ChatScreen` (abas antes das sugestões) |
| chat | `CommandSuggestionsAccessor`, `SuggestionsListAccessor` | `CommandSuggestions`, `CommandSuggestions.SuggestionsList` |
| combat | `DamageTagMixin` | `EntityRenderer` (tag de dano) |
| nameplates | `NameTagMixin` | `EntityRenderer` (tag de mob) |
| dev | `DataLogHudMixin`, `DataLogBossMixin` | `Hud`, `BossHealthOverlay` |
| hud | `HudHotbarMixin`, `HudAccessor` | `Hud` (sprites `hud/hotbar`, `hud/hotbar_selection`) |
| inventory | `InventoryScreenMixin` | `InventoryScreen` (blit da textura de fundo) |
| inventory | `InventorySlotIconMixin` | `SlotWidget` (ícones cinza de armadura) |
| inventory | `OffhandSlotMixin` | `Slot` |
| inventory | `InventoryEffectsMixin` | `EffectsInInventory` |
| inventory | `RecipeBookScreenAccessor` | `AbstractRecipeBookScreen` |
| lock | `LockClickMixin`, `LockDropMixin` | `AbstractContainerScreen.slotClicked`, `MultiPlayerGameMode` |
| packs | `ItemModelsMixin`, `ConditionalPropertiesMixin`, `SelectPropertiesMixin`, `RangePropertiesMixin` | `bootstrap` de `ItemModels` e das propriedades de modelo de item (registra os tipos `catharsis:*`) |
| packs | `ItemModelResolverMixin` | `ItemModelResolver.appendItemLayers` / `shouldPlaySwapAnimation` / `swapAnimationScale`: o `ItemStack.get(ITEM_MODEL)` |
| packs | `EquipmentLayerMixin` | `EquipmentLayerRenderer.renderLayers` de 11 argumentos (descritor completo no `@Inject`) |
| skyblock | `MenuRedesignScreenMixin`, `MenuRedesignBackgroundMixin`, `PlayerTabOverlayAccessor` | `AbstractContainerScreen`, `ContainerScreen`, `PlayerTabOverlay` |
| title | `TitleScreenMixin`, `LogoRendererMixin`, `TitleButtonMixin`, `LoadingOverlayMixin` | `TitleScreen`, `LogoRenderer`, `AbstractButton`, `LoadingOverlay` |
| ui | `ContainerScreenAccessor`, `FontAccessor` | `AbstractContainerScreen`, `Font` |

## 3. APIs que já mudaram uma vez (conferir de novo)

- [ ] Entrada: SDL desde o 26.4 (`InputConstants.KEY_*`, botões 1/3, `isLeftMouse`/`isRightMouse`, `Menus.button(event)`).
- [ ] Render de GUI: `GuiGraphicsExtractor` (telas e peças da HUD recebem só ele), `GuiPipeline` nos blits, `SlotWidget` nos containers, `shared/render/Textures` (`put`, `canvas` + `upload`).
- [ ] HUD: ids `VanillaHudElements` substituídos/escondidos (AIR_BAR, ARMOR_BAR, BOSS_BAR, CHAT, CROSSHAIR, EXPERIENCE_LEVEL, FOOD_BAR, HEALTH_BAR, HELD_ITEM_TOOLTIP, HOTBAR, INFO_BAR, MOUNT_HEALTH, OVERLAY_MESSAGE, SCOREBOARD, SPECTATOR_TOOLTIP) e o `HudElementRegistry`.
- [ ] Chat: o `addMessage` ainda descarta o que não passa no `visibleMessageFilter`? (regra do `CLAUDE.md`: nunca usar o filtro vanilla); a fase `GAME` do Fabric ainda roda antes do `addMessage` (diálogo de NPC).
- [ ] `shared/ui/WorldProjection` (`projectPointToScreen`), `viewer/ui/Doll` (`RemotePlayer`, `playerSkinRenderCache`), `commands/ui/HypixelCommands` (`ServerboundChatCommandPacket`), `prices/ui/PriceTooltip` (`ItemTooltipCallback`), `garden/ui/GardenHud`.
- [ ] Componentes de item: `custom_data`, `item_model`, `lore`, `dyed_color`, `profile` (lidos em `SkyItems`, `SkyLooks`, `packs/infra/SkyData`, `LockStore`, `PriceRepo`).
- [ ] Fabric API: `ResourceCondition.test` (o tipo do parâmetro já mudou: hoje `HolderGetter.Provider`), `ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener`, `FabricOverlayMetadataSection` (`fabric:overlays` com condição no `pack.mcmeta`).

## 4. Packs do Catharsis (FurfSky)

O LOKI lê sozinho os packs feitos para o Catharsis (`packs/`); o Catharsis em si não é necessário nem deve estar na instância (com ele carregado o LOKI não registra nada).

- [ ] Registros do cliente: os registros de modelo de item continuam congelando no `bootstrap`? Se a versão nova trouxer API do Fabric para registrar tipos de modelo de item/propriedades, trocar os quatro mixins de bootstrap por ela.
- [ ] `ConditionalItemModelProperty`, `SelectItemModelProperty` (`Type.create`, `SelectItemModel.UnbakedSwitch`/`SwitchCase`), `RangeSelectItemModelProperty`, `ItemModel.Unbaked` (`bake`, `resolveDependencies`): assinaturas.
- [ ] `ModelManager.getItemModel` ainda devolve a mesma instância de "missing" para ids desconhecidos (`SkyModels.has` depende disso).
- [ ] `EquipmentClientInfo.LayerType` (HUMANOID, HUMANOID_LEGGINGS), `RenderTypes.armorCutoutNoCull(Glint)` e `SubmitNodeCollector.submitModel` (9 argumentos).
- [ ] Pack format: o FurfSky declara `max_format: 255`; se a versão nova passar disso, o pack aparece incompatível (funciona mesmo assim, mas avisa).
- [ ] Ver se saiu Catharsis/FurfSky novo: tipos `catharsis:*` novos nos JSON (`grep -rhoE '"(type|property)":"catharsis:[a-z_]+"'` no pack descompactado) que o `SkyModels`/`ArmorLooks` não conhecem. Hoje: modelos `fallthrough`; condições `data_type`, `is_data_type_present`, `has_gemstones`; seleções `data_type`, `skyblock_island`, `dungeon_class`; faixa `data_type`; armaduras `texture`, `fallthrough`, `model` (.geo, cai no vanilla). GUIs (`catharsis/guis`, `gui_modifiers`) e blocos por área (`block_replacements`, `virtual_block_states`) não são portados.
- [ ] Em jogo: Hyperion/armadura do FurfSky com "Override server pack" ligado, drill com e sem combustível (`fuel`), Midas Staff, armadura tingida (`has_dye_fallback`), capacete com skin (`has_skin_fallback`), `/loki pack` lista e muda opções (recarrega os recursos).

## 5. Validação

- [ ] `./gradlew test` (inclui `ArchitectureTest` e `ConfigSchemaTest`) e `./gradlew build` sem warnings novos.
- [ ] Abrir a instância de dev: o log não pode ter `Mixin apply failed`/`InvalidInjectionException`.
- [ ] Passar pelas telas principais: título, inventário (E) com Codex e Crônica, um menu redesenhado (SkyBlock Menu, HotM), chat com abas e sugestões, HUD completa e o editor (`/loki hud`), nameplates e números de dano, F1.
- [ ] `./gradlew hotswap` ainda conecta (o agente JDI de `tools/HotSwap.java`).
- [ ] `./gradlew release` e testar o jar final na instância de release.

## 26.3

A branch `mc/26.3` é a `main` (26.4) portada para trás. Ao trazer um commit da `main`, conferir:

- [ ] Blits: `GuiPipeline.TEXTURED` vira `RenderPipelines.GUI_TEXTURED` (`net.minecraft.client.renderer.RenderPipelines`); nos mixins o descritor usa `Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;`.
- [ ] Telas: `extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a)` (e `super` com os mesmos argumentos); `extractBackground(g, mouseX, mouseY, a)`; widgets filhos também recebem mouse e `a`. `g.mouseX()`/`g.mouseY()` não existem.
- [ ] HUD: `HudElement` e `replaceElement` recebem `(g, DeltaTracker)`; `g.deltaTracker()` não existe (`Nameplates` usa o `DeltaTracker`; `DialogueBox` lê o mouse de `Minecraft.mouseHandler.getScaledXPos/YPos`).
- [ ] Eventos de tela do Fabric (`afterBackground`, `afterForeground`, `afterExtract`) recebem `(screen, g, mouseX, mouseY, delta)`.
- [ ] Mouse: `event.button() == 0`/`1` no lugar de `isLeftMouse()`/`isRightMouse()`; `Menus.button(event)` devolve `event.button()`.
- [ ] Containers: `Slot` no lugar de `SlotWidget` (`LockClickMixin` mira `slotClicked(Slot, int, int, ContainerInput)` com descritor, porque existe uma sobrecarga privada com `MouseButtonEvent`; `InventorySlotIconMixin` mira `AbstractContainerScreen.extractSlot`; o accessor lê o campo `hoveredSlot`, que só é atualizado quando o desenho vanilla roda).
- [ ] Mixins com assinatura diferente: `ChatScreenMixin` (alvo `CommandSuggestions.extractRenderState(g, II)`), `MenuRedesignScreenMixin`, `MenuRedesignBackgroundMixin`, `InventoryEffectsMixin`, `InventoryScreenMixin.extractLabels(g, xm, ym)`, `HudHotbarMixin` (`Hud.extractSlot` leva `DeltaTracker`), `TitleScreenMixin` (`extractPanorama(g, a)`), `EquipmentLayerMixin` (`renderLayers` é `void`: cancela em vez de devolver a ordem).
- [ ] Texto: `Component.visit(...)` no lugar de `visitUnbounded(...)`.
- [ ] Texturas: `shared/render/Textures` usa `DynamicTexture` + `TextureManager.register/release`.
- [ ] Packs: não existe `BuiltInClientRegistries`; os registros de modelo de item são `ItemModels.ID_MAPPER`, `ConditionalItemModelProperties.ID_MAPPER`, `SelectItemModelProperties.ID_MAPPER`, `RangeSelectItemModelProperties.ID_MAPPER` (`LateBoundIdMapper.put`), os mixins de `bootstrap` não recebem argumento, e o tipo de seleção por id sai de `SelectItemModelProperties.CODEC`; `ResourceCondition.test(RegistryOps.@Nullable RegistryInfoLookup)`.
- [ ] Outros: `SharedSuggestionProvider.suggest` no lugar de `SuggestionContext.suggest`; `SimpleSoundInstance.forUI(SoundEvent, pitch, volume)` (sem `Holder`); `MultiPlayerGameMode.releaseUsingItem(player)` no lugar de `LocalPlayer.cancelUsingItem` (`EscapeMenu`).
- [ ] `tools/devpack/pack.mcmeta`: `min_format`/`max_format` = 97 (26.3).
