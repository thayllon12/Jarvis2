# Jarvis2 — Projetos de jogos

Este repositório contém dois projetos independentes:

## SELVA — Fronteira Selvagem (Rust)
Protótipo 3D de exploração em ilha, feito em Rust com Bevy 0.20.1.
- Floresta procedural, praia, oceano, pedras e relevo.
- Abrigo de madeira e fogueira com iluminação dinâmica.
- Personagem controlável e câmera de acompanhamento.
- Renderização 3D com materiais PBR e sombras.
- Janela redimensionável; pode rodar em monitor 4K conforme a capacidade do computador.

Código: [SelvaRust](SelvaRust/)  
Build Linux: [GitHub Actions](.github/workflows/selvarust.yml)

Para executar:
```bash
cd SelvaRust
cargo run --release
```

## Rua Neon (Android)
Jogo 3D de direção arcade para Android, com controles por toque e geração de APK.

Código: [RuaNeon](RuaNeon/)  
Build Android: [GitHub Actions](.github/workflows/ruaneon-apk.yml)

> Os projetos têm tecnologias e builds separados.
