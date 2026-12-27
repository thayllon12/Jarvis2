# Pocket Billiards
Native Android offline 2-player pool game for one shared phone. Landscape, touch aiming, power control, ball collisions, pockets, turn switching, solids/stripes assignment, score and 8-ball match end.
## Build
Run the **Build Android APK** GitHub Actions workflow. Download the `Pocket-Billiards-debug` artifact.
## Controls
Drag backward from the white cue ball to aim; pull farther for more power; release to shoot. Tap SOUND ON/OFF to mute. Tap after a match ends to rack again.
## Assets
Table, balls and interface are rendered with native Android Canvas. Impact feedback uses Android's built-in tone generator and works offline. Kenney's UI Audio CC0 pack is downloaded by the CI workflow for the app's asset bundle when a matching click sample is available: https://kenney.nl/assets/ui-audio. Kenney assets are CC0; see https://kenney.nl.
