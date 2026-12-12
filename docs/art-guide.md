# Guia de arte do LOKI

Para quem for desenhar (artista ou nova rodada no GPT). A lista de todas as peças, com tamanho e tipo de escala, está em `docs/art-sprites.md` (`java tools/SpriteManifest.java` refaz).

## Clima

MMORPG épico medieval nórdico: salão viking, madeira escura, ouro antigo, ferro, pano carmesim, runas, nós entrelaçados, gemas. Nada de UI genérica, plástico, neon ou gradiente liso. Referências de tom: interface de RPG clássico (quadro de personagem, barra de ações, livro de missões).

## Regras técnicas

1. **1 pixel da arte = 1 pixel de GUI.** O jogo multiplica pela escala da GUI (2x, 3x, 4x). Nunca desenhar em resolução alta para ser reduzido, nem prever esticar. Os tamanhos estão em `docs/art-sprites.md`.
2. **Paleta única** (`art/palette.txt`, amostras em `art/palette.png`): 24 tons de materiais (madeira, ouro, ferro, pano, pedra, sombra) + 18 de destaque (rampas de 3 tons: esmeralda, rubi, safira, ametista, água; cinzas; branco). Toda peça usa só essas cores. Hoje a arte do GPT tem ~46 mil cores distintas, o principal motivo do aspecto "sujo".
3. **Luz** vinda do canto superior esquerdo; sombra para baixo e para a direita.
4. **Contorno** de 1px no tom mais escuro do material, só por fora. Sem contorno interno preto.
5. **3 a 4 tons por material** em peças até 32px; sem dithering e sem ruído de textura nelas. Detalhe fino só nas cenas grandes.
6. **Sem anti-aliasing** contra o fundo: pixel totalmente opaco ou totalmente transparente (exceção: brilhos e sombras suaves, se pedidos).
7. **Nine-slice**: cantos fixos, bordas e miolo que repetem em ciclo (o jogo nunca estica). Bordas precisam emendar consigo mesmas. A margem de cada peça está na coluna Escala do manifesto (ex.: `nine_slice 6` = cantos de 6px).
8. **Poços ocos**: barras, encaixes, slots e molduras são só o aro; o miolo fica transparente e o jogo desenha o pano carmesim (`cloth`) ou as tábuas (`planks`) por baixo.
9. **Ícones**: grade de 16px (pequenos 9px, grandes 24-32px conforme a tabela), silhueta legível em 1x, contorno escuro, objeto literal (o que o botão abre).
10. **Cenas** (Salão 350x196, Yggdrasil/Nidavellir 170x256): mesma paleta e mesma densidade de pixel das peças. O jogo vai desenhá-las em múltiplos exatos de pixel de tela (pendente no código; ver roadmap).

## Ordem de encomenda

1. Kit de UI: painel, poço, campo, moldura (normal/roxa), botão (normal/hover/selecionado), slot, tábuas, pano.
2. Ícones de menu (16/24/large) e glifos pequenos (moedas, powders, status).
3. HUD: barras grossa/fina, medalhões, encaixes, hotbar, barra inferior (moldura, asas, botões).
4. Fonte rúnica (`art/font.txt`, capitais e versaletes).
5. Inventário, Crônica (quadro, pergaminho, pregos, selo) e Codex.
6. Salão e perfis (placas, estandarte, cartas por modo, brasões).
7. Cenas: Salão, Yggdrasil, Nidavellir, e os nós do HotM/HotF.
8. Pets deitados do Salão.

## Entrega

- Um PNG por folha, no mesmo formato e posições das folhas atuais em `art/raw/` (ou PNG por peça, com o nome do manifesto). Fundo transparente (ou verde #00FF00 nas folhas que passam pelo `Pixelate`).
- Arquivo fonte com camadas (`.aseprite`, `.psd` ou similar) junto, para o repositório.
- `bash tools/art.sh` refaz os sprites a partir das folhas.
- Licença: cessão para distribuir no mod (gratuito e público), com crédito.

## Ferramentas

- `java tools/SpriteManifest.java` → `docs/art-sprites.md` (tamanhos, escala, nº de cores, peça sem uso).
- `java tools/Palette.java [n]` → sem `art/palette.txt`, calcula n tons de materiais (padrão 24) por median cut e soma as rampas de destaque; com o arquivo, usa a paleta dele (edite à mão para fixar). Grava `art/palette.png` e uma prévia de cada sprite quantizado em `art/preview/`, sem tocar nos originais.
