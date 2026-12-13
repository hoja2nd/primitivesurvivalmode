# 0.7.3 철 도구 식별성 재디자인 / 2026-10-14

사용자의 “철 칼날 빼고 다시, 더 명확하게” 요청으로 철 곡괭이·철 도끼·곡괭이 머리·도끼 머리·망치 머리5개를 built-in imagegen으로 다시 생성했습니다. 밝은 철색 내부와 어두운 외곽선으로 대비를 높였습니다. 곡괭이는 양쪽 끝과 중앙 구멍, 도끼는 넓은 벌목용 날, 망치는 각진 평면 타격부를 사용해 실루엣을 구분합니다. 철 칼날의 원본/게임 텍스처/모델/아이템 정의는0.7.2와 바이트 단위로 같습니다. 기존 완성 철 칼·철 망치 외형은 유지합니다.

다섯 원본은 `source/iron_*.png`와 `archive/0.7.3-generated`에, 이전 선택 원본과16×16은 `archive/0.7.2-final/source,runtime`에 보존했습니다. 정확한 생성 프롬프트/경로/해시와 유지한 칼날의 해시는 `iron-tools-0.7.3.json`에 있습니다. 실제 게임 텍스처는 엄격16×16/이진 알파이며 `Compile-ItemArt.ps1`의 기계적 프레이밍/최근접 내보내기만 사용합니다. `iron-tools-preview-0.7.3.png`는 실제 게임용16×16 여섯 아이콘을 최근접 확대한 미리보기입니다. 전체96개 규격 검사를 유지합니다.

# 0.7.2 철 도구와 부품

철 곡괭이·철 도끼·곡괭이 머리·도끼 머리·철 칼날·망치 머리6개를 imagegen으로 제작하고 엄격16×16/이진 알파/최근접 내보내기를 적용했습니다. 곡괭이는 실제 양쪽 타격부와 긴 자루, 도끼는 짧고 단단한 벌목용 날을 사용합니다. 최종 정정에서 칼날(v2)은 유지하고 나머지5개(v3)를 다시 생성했습니다. 미리보기에는 이번 여섯 아이콘을 표시하며 기존 완성 철 칼/철 망치 외형은 유지합니다.

미리보기는 `iron-tools-preview-0.7.2.png`, 모든 프롬프트/생성 경로/선택 세대는 `iron-tools-0.7.2.json`, 선택 원본은 `source/iron_*.png`, 모든17개 생성 원본은 `archive/0.7.2-drafts/v1,v2,v3`에 보존했습니다. 최종 게임용 텍스처와 생성 원본의 해시는 manifest/validation에 기록합니다. 바닐라 ID를 유지하는 철 곡괭이/도끼에는 `assets/minecraft/items`의 모델 지정으로 새 외형을 적용합니다. 다른 도구의 기존 공격/채굴 동작은 유지합니다. 전체 게임 아이템/블록 타일은96개입니다.

# 0.7.1 소나무 송진 수정

원목의 기존 pine_log.png는 그대로 유지하고, image_gen으로 생성한 투명 송진 층만 Compile-HearthArt.py에서 최근접16×16/이진 알파로 합성합니다. 별도 돌출 모델 없이 불투명한 한 장의 블록 타일입니다. 전체90개 규격 검사와 원래 껍질 픽셀75% 이상 보존 검사를 수행합니다. 프롬프트/출처는 pine-resin-0.7.1.json, 투명 원본은 block-source/pine_log_resin.png, 이전 원본은 archive/0.7, 생성 참고안은 references에 있습니다. block-preview-0.7.png는 최신 내보내기 결과를 보여 줍니다.

# 0.7.0 추가 디자인

새 아이콘12종: 규암/혼펠스/흑요석 박편, 돌 창, 흑요석 칼/도끼/창, 판자 방패, 섬유 침대, 작은/큰 화덕, 미점화 횃불. 블록 타일10종: 두 화덕의 측면/윗면/정면/점화 정면8개, 섬유 매트1개, 평면 송진 소나무 껍질1개.

원본은 source/block-source, 프롬프트와 원본 경로는 redesign-0.7.json/block-redesign-0.7.json, 미리보기는 preview-0.7.png/block-preview-0.7.png입니다. 모든 게임용 PNG는16×16이며 아이템은 이진 알파/외곽선/최대 변13픽셀 이상을 확인합니다. 원본을 지우거나16×16이라고 표시하지 않습니다.

`Compile-ItemArt.ps1 -Items ...`는 지정한 새 아이콘만 최근접 내보내고 기존 manifest를 유지합니다. `Compile-HearthArt.py`는 새 블록 원본을16×16로 내보냅니다. `Test-Art.ps1`는 전체90개/송진 껍질 완전 불투명을 검사합니다. 아이템 모델의 GUI/손 표시와 설치형 모델은 별도 JSON이며 무작정 예전 전체 모델 생성기를 다시 실행하지 않습니다.

# Native pixel resources — 0.5.0

All 44 runtime item icons and 24 block tiles are exactly **16×16**, with nearest-neighbor sampling and binary alpha. `preview-16.png` shows the complete runtime set enlarged without smoothing. `validation-16.json` records dimensions, alpha and SHA-256. Future packs follow the same default, also recorded in AGENTS.md. The 0.5 redesign adds clear silhouette outlines and larger inventory-slot coverage; six new bedrock pebble icons accompany the new surface geology.

Generation originals are preserved in `source/` and `block-source/`; the previous release originals are archived in `archive/0.4/`, and older 32-pixel work in `archive-32/`. Current prompts and original generation paths are in `redesign-0.5.json` and `pebble-redesign-0.5.json`; earlier prompt records remain for provenance. No image job is pending. `manifest.json` and `block-manifest.json` map runtime textures to their originals and hashes.

Export existing originals with `scripts/Compile-ItemArt.ps1` and `scripts/Compile-BlockArt.ps1`, then run `scripts/Test-Art.ps1`. The check also runs in Validate.ps1 and rejects block models that reference the separate item atlas, icons whose longest occupied dimension is below 13 pixels, and transparent hardened-resin side UVs. `scripts/Build-ArtPreview.ps1` rebuilds the enlarged contact sheet directly from runtime tiles. Resin uses UV 2..14 on its front and an opaque interior strip 7..9 on its sides. High-resolution generation originals are not runtime textures. Entity skins use 64×64 UV atlases at vanilla face density, rather than increasing the pixel density of individual faces.

The `Generate-*Data.ps1` scripts are development generators; some emit placeholder model references before art compilation. After intentionally regenerating data, run `Generate-RecipeLayouts.ps1`, both art compilation scripts and Validate.ps1. Curated loot data, including pine leaves, remains in source control. These generators are not needed for normal play or builds. Blockbench-compatible block models and seven entity reference geometries are in `models/`; Java runtime model changes must be made separately.
