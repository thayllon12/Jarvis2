# Rua Neon

Jogo arcade 3D para Android: dirija pela avenida noturna e desvie do trânsito trocando de faixa.

## Recursos
- Cidade e elementos repetidos renderizados com `THREE.InstancedMesh`.
- Materiais PBR com mapas procedurais de cor, rugosidade, metalness e relevo.
- Asfalto molhado com reflexo planar.
- Letreiros, janelas, faróis e lanternas emissivos.
- Feixes de luz estilizados com shader transparente.
- Pós-processamento com bloom, gradação cinematográfica, vinheta e granulação.
- Controles por toque e botões grandes na tela.
- Pontuação e recorde local.

## Gerar APK
1. Abra a aba **Actions** do repositório.
2. Selecione **Rua Neon Android APK**.
3. Clique em **Run workflow**.
4. Ao terminar, baixe o artefato **RuaNeon-APK**.

O workflow baixa Three.js e o módulo Reflector no momento da compilação, empacotando-os nos assets do APK. O jogo é carregado localmente no WebView, sem depender de conexão durante a partida.

## Controles
Toque no lado esquerdo/direito da tela ou use os botões inferiores para mudar de faixa. Após uma colisão, toque para reiniciar.
