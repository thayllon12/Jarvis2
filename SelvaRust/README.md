# SELVA — Fronteira Selvagem

Protótipo 3D de exploração e sobrevivência feito em **Rust + Bevy 0.20.1**.

## O que já existe
- Ilha 3D com oceano, faixa de areia, relevo e floresta procedural.
- Árvores em camadas, pedras, abrigo de madeira e fogueira com luz dinâmica.
- Personagem controlável e câmera de acompanhamento.
- Iluminação direcional com sombras e materiais PBR.
- Janela inicial 1600×900, redimensionável; pode ser usada em monitor 4K.

## Controles
- **WASD** ou **setas**: mover o personagem.
- A câmera acompanha automaticamente.

## Executar
Requer Rust stable recente e dependências gráficas do sistema.

```bash
cd SelvaRust
cargo run --release
```

Para compilar:
```bash
cargo build --release
```

> 4K é uma resolução de saída, não uma garantia de qualidade visual ou desempenho. O jogo usa resolução de janela redimensionável e renderização 3D em tempo real; a qualidade/performance depende da GPU e do monitor.
