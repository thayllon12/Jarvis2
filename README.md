# Jarvis2 — Rua Neon

**Rua Neon** é o jogo Android 3D deste repositório. Dirija por uma avenida noturna, troque de faixa e desvie dos outros carros para bater seu recorde.

## Jogo
O projeto Android está em [`RuaNeon/`](RuaNeon/).

### Recursos gráficos
- Cidade e elementos repetidos com `THREE.InstancedMesh`.
- Materiais PBR com mapas de cor, rugosidade, metalness e relevo.
- Asfalto molhado com reflexo planar.
- Placas, janelas, faróis e lanternas emissivos.
- Feixes de luz estilizados e pós-processamento cinematográfico.
- Controles por toque para celular, pontuação e recorde local.

## Gerar o APK
1. Abra [GitHub Actions](../../actions/workflows/ruaneon-apk.yml).
2. Selecione **Rua Neon Android APK** e clique em **Run workflow** (ou aguarde o build iniciado por push).
3. Abra a execução concluída e baixe o artefato **RuaNeon-APK**.
