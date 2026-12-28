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

## Android (APK)

O projeto inclui um app Android nativo baseado em **GameActivity**, com orientação horizontal, tela imersiva, ícone e pacote próprio:

- **Application ID:** `com.thayllon.selva`
- **ABI:** ARM64 (`arm64-v8a`), para celulares Android atuais.
- **Min SDK:** Android 8.0 (API 26).
- **Target SDK:** API 36.
- **Permissões:** nenhuma permissão sensível é solicitada. O jogo atual não usa câmera, microfone, localização, contatos nem armazenamento compartilhado.
- **Renderização:** Vulkan/OpenGL ES conforme suporte do aparelho e do driver.

### Gerar pelo GitHub Actions

Abra a aba **Actions** do repositório e execute **SELVA Android APK**. Ao terminar, baixe o artefato **SELVA-Android-arm64**.

### Assinatura

O workflow assina o APK para instalação e valida a assinatura com `apksigner`. Sem segredos de assinatura configurados, usa uma chave temporária de CI: serve para teste/instalação, mas não para publicar atualizações na Play Store. Para uma identidade de publicação permanente, configure os segredos do repositório `SELVA_KEYSTORE_BASE64`, `SELVA_KEYSTORE_PASSWORD`, `SELVA_KEY_ALIAS` e `SELVA_KEY_PASSWORD` com uma chave de publicação criada e guardada pelo proprietário.

### Compilar localmente

Com Android SDK, NDK, JDK 21, Rust stable e `cargo-ndk` instalados:

```bash
cd SelvaRust
rustup target add aarch64-linux-android
cargo ndk -t arm64-v8a -P 26 -o android/app/src/main/jniLibs build --release --lib
cd android
gradle assembleRelease
```

O APK só será considerado pronto depois que o workflow terminar com sucesso e o artefato for validado.
