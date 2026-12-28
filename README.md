# Ilha Selvagem — jogo 3D em Rust

Projeto de exploração e sobrevivência em ilha, desenvolvido em **Rust + Bevy 0.20.1**.

## Projeto
- Cenário 3D com ilha, praia, oceano, floresta e rochas.
- Abrigo de madeira, fogueira e iluminação dinâmica.
- Personagem controlável com câmera de acompanhamento.
- Materiais PBR e sombras em tempo real.
- Janela redimensionável, com suporte a monitor 4K conforme GPU e monitor.

## Código
Abra `SelvaRust/`.

## Executar
```bash
cd SelvaRust
cargo run --release
```

## Compilação automática
[Acompanhar build Linux no GitHub Actions](.github/workflows/selvarust.yml).

**Observação:** 4K é resolução de renderização/monitor, não uma garantia de assets fotorealistas ou desempenho. Este é um protótipo inicial; ainda não é um clone completo do Rust comercial.
