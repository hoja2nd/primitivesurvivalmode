0.28.56은 Distant Horizons를 공식3.3.3-26.3으로 고정합니다.3.3.4+Iris26.3에서 물 한 청크가 거울처럼 밝아지고 낮은 시점에서 수면 전체로 번지며 밤하늘이 플레이어 피부를 가리는 오류를 실제로 비교했습니다.3.3.3에서 물/피부가 정상적으로 보이는 것을 확인했고, Bliss/Complementary ZIP과 기존 선택·음량·거리 설정은 유지합니다. 업데이트 후 게임을 완전히 종료했다가 실행해야 적용됩니다. [상위 프로젝트의 물 렌더링 보고](https://gitlab.com/distant-horizons-team/distant-horizons/-/work_items/1343).

# 기본 셰이더와 원거리 지형 — 0.28.67

기본 셰이더는 **Bliss 2.1.2**입니다. 새 프로필에는 생존 프로필에서 캡처한 비디오·Iris·Sodium·Distant Horizons 설정을 적용합니다. 셰이더와 기존 모드의 통합 문제에 대한 지원은 이 모드팩 제작자가 담당합니다.

| 구성 | 고정 버전 | 기본 설정 |
|---|---|---|
| Minecraft / Fabric / Java |26.3 / 0.19.5 / 25|게임 버전 유지|
|[Iris](https://modrinth.com/mod/iris/version/vTN4NRGW)|1.11.7|셰이더 자동 선택·활성화|
|[Sodium](https://modrinth.com/mod/sodium/version/bAZQdGpg)|0.9.2|Iris가 지정한 안정 버전|
|[Complementary Reimagined](https://modrinth.com/shader/complementary-reimagined/version/Bqen1mJX)|r5.9.3|추가 선택지|
|[Bliss](https://modrinth.com/shader/bliss-shader/version/kC2Y8q1P)|2.1.2|기본 선택|
|[Distant Horizons](https://modrinth.com/mod/distanthorizons/version/TGgEbP9A)|3.3.3|LOD128청크·낮은 품질·2작업 스레드/50% 실행 비율|
|[Lithium](https://modrinth.com/mod/lithium/version/xS0Q8LSi)|0.26.2|통합서버의 AI·물리·블록 처리 CPU 최적화|
|[FerriteCore](https://modrinth.com/mod/ferrite-core/version/d5ddUdiB)|9.0.0|블록 상태 등의 메모리 사용 최적화|
|일반 렌더 / 시뮬레이션|12 / 5청크|사용자 요청값. 시뮬레이션 거리는 몹·작물 등 동작 범위에 영향|

기존 개발/생존 실행기를 그대로 사용합니다. 처음 필요한 파일은 공식 Modrinth CDN에서 해시를 검증해 설치하며, 이후 캐시를 사용합니다. 최초 설정만 적용하고 게임에서 바꾼 품질·거리·셰이더 끄기 설정은 다음 실행에도 유지합니다. 16×16블록/32×32아이템 해상도를 유지합니다.0.8.15는 처트 돌멩이를 수정하고 굽지 않은 분리기 그림 한 개를 추가합니다. 새 월드는 일반 유형을 기본으로 합니다. 그래픽 모드와 셰이더는 원시 생존 JAR에 합쳐 넣지 않습니다. 정식 `.mrpack`을 Modrinth 호환 실행기로 가져오면 Fabric/핵심 모드/최적화 모드/Fabric API와 Complementary·Bliss를 함께 설치합니다. 개별 JAR만 복사하면 다른 의존성은 별도 설치해야 합니다.

프로젝트 실행기의 그래픽 모드는 Java25의 ZGC와 최대6GiB 메모리를 사용해 배경 LOD 생성 중 긴 정지를 줄입니다. Modrinth로 가져온 인스턴스의 메모리/JVM 옵션은 해당 실행기에서 관리합니다.

Iris의 셰이더 메뉴는 비디오 설정 또는 기본 I키에서 열 수 있습니다. 셰이더를 끄거나 Shader Pack Settings의 프로필을 바꿀 수 있습니다. Distant Horizons의 설정 버튼은 Minecraft 옵션 화면에 표시하며 LOD를 끄거나 거리를 조정할 수 있습니다. 일반 렌더 거리와 LOD 거리는 서로 다른 설정입니다.

0.10.7은 바다의 빈 LOD 구역 때문에 주변 청크 단면이 드러나는 문제를 줄입니다. 일반 NoiseBasedChunkGenerator에서는 `SURFACE_THEN_CHUNKS / FEATURES`로 먼 지형의 수면·지표 윤곽을 먼저 채운 뒤 실제 모드 청크의 암석·나무 등으로 정밀화합니다. 미방문 구역의 첫 윤곽은 근사 표시이므로 세부 형태가 이후 바뀔 수 있습니다. 실제 지형·동굴·저장 청크를 바꾸지 않습니다.

지구형 이미지 생성기를 포함한 모든 커스텀 생성기는 별도 호환성 믹스인에서 실제 청크 해상도만 요청합니다. 따라서 일반 노이즈로 지구 이미지 지형을 덮어 그리지 않습니다. 기존 생성 중지와 PRE_EXISTING_ONLY 선택도 유지합니다. 외부 멀티플레이 서버에 DH가 없으면 방문한 지형 범위에 제한됩니다.

생성 작업은2스레드/50% 실행 비율로 하며 빠른 이동 중에도 진행합니다. 서버 과부하 시 일시 정지는 유지합니다. 새128청크 전체가 즉시 채워지지는 않습니다. 과거 기본값인 CHUNKS_ONLY·25%·빠른 이동 시 중지는 실행기에서 한 번만 이관하고 기존 TOML을 `config/DistantHorizons.before-lod-coverage-v1.toml`로 보관합니다. 별도로 바꾼 값과 이후 설정 변경은 보존합니다. 이전 이관 규칙은 기존 프로필에만 적용됩니다.

0.10.3은 예전 오류로 남은 기본 그래픽 복구 기록이 새 버전에서도 계속 셰이더/원거리 지형을 제외하던 문제를 수정합니다. 실제 월드가 정상 표시된 뒤에는 시작 성공을 기록하므로 나중의 종료 오류가 그래픽 구성을 끄지 않습니다. 시작 자체가 실패하면 로그를 남기고 기본 렌더러로 한 번만 재시도하며 같은 빌드에서 복구 상태를 유지합니다. 새 빌드/의존성 구성에서는 한 번 새 시도를 허용합니다. 기존 품질·거리·셰이더 선택·음량은 보존합니다. 실행 중인 게임에는 모드를 즉시 추가할 수 없으므로 게임을 정상 종료하고 기존 실행기로 다시 시작해야 적용됩니다. 필요하면 다음 명령으로 기본 그래픽 또는 재시도를 선택할 수 있습니다.

프로젝트 실행기의 그래픽 모드에서는 Fabric 오류 창이 프로세스 종료를 막지 않도록 `fabric.noGui=true`를 사용합니다. 오류는 로그에 보존하고 즉시 기본 그래픽 재시도로 넘어갑니다. 기본 그래픽에서도 실패하면 자동 재시도를 반복하지 않습니다.

```powershell
.\scripts\Launch.ps1 -Profile dev -BasicGraphics
.\scripts\Launch.ps1 -Profile dev -RetryGraphics
```

배포용 `dist/PrimitiveSurvival-0.28.67.mrpack`은 Modrinth 호환 실행기로 가져옵니다. [Complementary 라이선스1.7](https://github.com/ComplementaryDevelopment/ComplementaryReimagined/blob/main/License.txt)에 따라 Complementary와 [Bliss](https://modrinth.com/shader/bliss-shader/version/kC2Y8q1P) 셰이더 ZIP은 직접 재업로드하거나 수정하지 않고 Modrinth 인덱스의 다운로드 참조로 제공합니다. 나머지 그래픽 의존성과 Fabric API도 같은 방식입니다. 고정 URL·버전·SHA512는 `graphics/lock.json`에 관리합니다. 원래 엔진의 라이선스와 NovoAtlas 대응 소스도 포함합니다.

실제 실행·화면·호환성 검증 결과는 `TESTING.md`에 별도로 기록합니다. 그래픽 성능은 GPU/해상도/새 지형 생성량에 따라 달라집니다.
