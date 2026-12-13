# 직접 픽셀 텍스처 — 0.7.4

아이템 PNG62개는 **32×32**, 블록 PNG34개는 **16×16**입니다. 모두 최종 해상도에서 새로 설계했습니다. 큰 이미지나 생성 이미지를 픽셀 아트로 바꾸지 않습니다.

## 설계와 재생성

- [픽셀 설계 코드](../scripts/pixel_art/designs.py): 재질별 제한 팔레트, 정수 좌표의 실루엣/면/선/광맥/결. 이 파일이 편집 원본입니다.
- [전체 색상 격자](pixels/catalog.json): 각 텍스처의 팔레트와32줄/16줄의 문자 격자, 재질 설명, 반복 여부. 설계 코드에서 자동 내보내는 검토 자료입니다. 직접 수정한 경우 재생성 시 코드의 값으로 대체됩니다.
- [PNG 제작기](../scripts/Generate-PixelArt.py): 각 격자 칸의 RGBA를 `putpixel`로 출력합니다. 이미지 생성 서비스나 입력 이미지가 없습니다.
- `source/`와 `block-source/`: 실행 텍스처와 바이트까지 같은 최종 해상도 PNG 복사본입니다.
- `manifest.json`, `block-manifest.json`: 픽셀 코드/격자/팔레트/크기/런타임 PNG SHA256.
- `validation-pixels.json`:96개 PNG의 실제 해상도·색 수·실루엣 범위·반복 경계·해시.

Python3과 Pillow10.1 이상을 사용합니다. 번들 Python은 스크립트가 자동 탐색하며, 별도 환경은 `PRIMITIVE_PYTHON`에 Python 실행 파일을 지정할 수 있습니다. Pillow는 제작/검증에만 필요하며 게임 JAR에는 들어가지 않습니다.

```powershell
.\scripts\PixelArt.ps1                         # 전체96개 생성 및 미리보기
.\scripts\Test-Art.ps1                         # 읽기 전용 픽셀/팔레트/재현 검사
.\scripts\Build-ArtPreview.ps1                 # 실제 PNG 확대판 재생성
.\scripts\Compile-ItemArt.ps1 -Items iron_knife # 선택 아이템 재생성
.\scripts\Compile-BlockArt.ps1                 # 블록 전체 재생성
.\scripts\Validate.ps1                         # 아트·도구·빌드·서버 검사
```

직접 Python을 사용할 때는 `python scripts/Generate-PixelArt.py`와 `--check`, `--preview-only`, `--category item|block`, `--items ID...`를 사용합니다. 선택 재생성도 전체 같은 종류의 코드/PNG 일관성을 검사하므로 여러 설계를 바꿨다면 전체를 생성합니다. 신규 텍스처는 설계 목록과 해당 모델 참조를 함께 추가합니다.

## 시각 확인

- [도구32×32 확대판](preview-tools-32.png)
- [아이템62개 확대판](preview-items-32.png)
- [블록34개 확대판](preview-blocks-16.png)
- [블록3×3 반복판](preview-blocks-tiled.png)
- [철 칼](preview/iron_knife-32.png), [철 망치](preview/iron_hammer-32.png)

확대판은 실제 실행 PNG의 픽셀을 정수 사각형으로 반복해 표시합니다. 평활화·이미지 보간을 사용하지 않습니다. 인벤토리 슬롯은 게임 UI 배율에 따라 표시 크기가 달라질 수 있으며, 파일 자체의 해상도와는 별개입니다. 블록 아이템의 입체 아이콘은16×16 블록 면을 기존 모델로 렌더링합니다.

광택은 넓은 명암 면과 제한된 하이라이트, 암석은 층리·파단·결정 덩어리로 표현합니다. 반복 재질의 맞닿는 경계 픽셀을 일치시키고 반복판을 확인합니다. 화덕 입구·묘목·횃불처럼 독립 외형인 타일은 반복 암반 검사와 구별합니다.

검증은 PNG 해상도,24색 이하의 선언 팔레트(투명색 포함), 모든 픽셀 색상, 이진 알파, 투명 픽셀의0 RGB, 코드→격자→PNG의 완전 일치,96개 목록과 해시, 블록 atlas 참조, 송진 측면 UV, 송진 밖 껍질75% 이상 동일을 검사합니다. 실제 클라이언트 검사는 `runClientGameTest -PpixelArtClientTest`로 선택하며 기본10개 테스트 진입점은 유지됩니다.

## 이전 자료 보존

`archive/pre-pixel-0.7.3/`에 교체 직전 생성 원본,16×16 실행 PNG,manifest,검증표,미리보기와이전README를 보존했습니다. 과거 `*prompts*.json`, `*redesign*.json`, `iron-tools-0.7.*`, `preview-16.png` 등은 이전 릴리스의 역사 자료이며 현재 제작에 입력하지 않습니다. 이전 생성/축소 경로는 폐지했고 기존 Compile-* 스크립트 이름도 직접 픽셀 제작기를 호출합니다.

Blockbench 참고 모델은 `models/`에 보존합니다. 엔티티 UV atlas와지구 지도는 이번 아이템/블록 규격에 포함하지 않으며 기존 형식으로 유지합니다.
