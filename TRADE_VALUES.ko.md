# 거래 가치 기준표 — 0.31.32

금화1개=가치1. 아래는 개당 기본값이며 부족민·창백한 부족민·떠돌이 상인이 함께 사용한다. 게임 화면에는 물품별 가격을 표시하지 않는다. 일반 부족민과 창백한 부족민의 가격은 귀속 어금니 수에 비례해 정가에 가까워지며 128개부터 매입·판매 모두 100%다.

## 현재 채집물·술·흑요석 가격

| 개당 값 | 물품 |
|---:|---|
| 0 | 대량 채집되는 장식용 꽃과 이끼 바닥, 낙엽, 불씨 |
| 0.005 | 모든 돌멩이11종, 작은/중간/큰 나뭇가지, 대나무 |
| 1 | 사금(금 조각과 동일), 숫돌 |
| 0.444444 | 사철(철 조각과 동일) |
| 2 | 에머밀 맥주, 벌꿀주, 수은 병 |
| 3 | 주정 |
| 3 + 함유 약재 값 합계 | 각성주·회복주·궁극의 물약 |
| 0.3 | 흑요석 단검·도끼·창·투창(같은 돌 도구의1.5배) |
| 0.075 | 흑요석 박편(일반 박편0.05의1.5배) |

토기에 담긴 완성 에머밀 맥주·벌꿀주·사탕수수주는 각각 2골드다. 물·발효 중·식초 단계는 이 가격을 적용하지 않는다.
주목 나뭇가지는 기존1골드를 유지한다. 담금주는 실제 HERBAL_DOSE의 함유 약재마다 현재 약재 단가를 한 번씩 더한다. 약재당 0.05골드를 더해 궁극의 물약은 원시에서 3.30골드(6종), 고대에서 3.35골드(7종)다. 약재 없는 병은 주정 기본값3이다. 미지정 물건의 기본값0.05와 기존 매입/판매·명성 보정은 유지한다.

## 지정한 기본 가격

| 개당 값 | 물품 |
|---:|---|
| 0.1 | 모든 판자·모든 원목(벗긴 원목/목재 포함), 유리·색유리·유리판, 유리병, 밧줄 |
| 0.2 | 송진, 돌 단검·도끼·창·망치·돌 투창과 바닐라 돌 도구, 횃불, 가죽, 구운 토기, 모든 생고기·생선 |
| 0.25 | 모든 구운 고기·구운 생선 |
| 0.5 | 바닐라 활, 안장 |
| 1.2 | 주목 나뭇가지로 만든 활 |
| 4.5 | 각궁 |
| 0.7 | 독화살 |
| 0.1 | 뼈 낚시바늘 |
| 0.15 | 부표 |

원목·판자는 실제 아이템 태그로 종류 전체에 적용한다. 구운 토기는 `primitive_survival:fired_pot`이다. 생고기에는 사냥고기·소·돼지·양·닭·토끼, 생선에는 대구·연어·열대어·복어를 포함한다. 썩은 살점은 생고기로 분류하지 않는다.

## 낚싯대

새 낚싯대의 기본값은 뼈 바늘(내구도 32) 0.205, 청동 바늘(64) 0.549444, 철 바늘(96) 0.599444골드다. 큰 나뭇가지·밧줄·바늘의 값을 합하며 내구도가 더 높은 철 바늘형에는 0.05골드를 더한다. 개정 전 낚싯대도 저장된 최대 내구도로 판정한다.
장착한 부표는 0.15, 봉돌은 0.222222골드를 더한다. 두 부착물을 달면 두 값을 합한다. 마지막에 기존 남은 내구도 비율을 적용한다.

## 보석 — 생성 희귀도를 반영한 책정

광맥 시도 수·노출 빈도·지하 제한을 기준으로 정한 게임 내 가격이다. 동일한 생성 규칙의 루비·사파이어·오팔은 같은 값이다. 루비·사파이어·석류석·오팔은 원석만 남기고 세공본은 제거했다. 기존 세공본은 같은 종류의 원석으로 전환된다.

| 종류 | 현재 기본값 | 근거 |
|---|---:|---|
| 석영 | 0.5 | 비교적 흔한 광맥 |
| 청금석 | 0.75 | 비교적 흔한 광맥 |
| 자수정 조각 | 4 | 정동에서 얻는 보석 조각 |
| 석류석 원석 | 8 | 추가 보석 중 노출이 상대적으로 흔함 |
| 루비·사파이어·오팔 원석 | 12 | 석류석보다 드문 표면 노출 |
| 에메랄드 | 20 | 더 적은 광맥 시도 |
| 다이아몬드 | 40 | 적은 지하 시도·표면 노출 없음·피복 제한 |

## 운철

| 물품 | 필요한 운철 덩어리 | 일반 | 무늬 처리 후 |
|---|---:|---:|---:|
| 운철 덩어리 | 1 | 100 | — |
| 운철 단검 | 1 | 100 | 150 |
| 운철 장검 | 2 | 200 | 250 |
| 운철 투구 | 5 | 500 | 550 |
| 운철 흉갑 | 8 | 800 | 850 |

무늬 처리는 실제 `METEORIC_ETCHED` 컴포넌트가 있는 운철 장비에만 +50이다. 이름·광택만 바꾼 물품에는 가산하지 않는다. 정제 전 운철1개는 덩어리16개가 나오므로1600이다.

## 금속 재료와 새로 책정한 제품

목록에 없던 금속 제품은 실제 소비한 금속값의 합÷완성 수량으로 계산했다. 도구 마모·연료·비금속 부재료·별도 공임은 가산하지 않는다. 기존에 가격이 있던 철 단검8·청동 장검10·철 장검16은 이번에 따로 변경하지 않았다.

| 금속 | 주괴 | 조각/너깃(1/9) | 판 | 투구 | 흉갑 |
|---|---:|---:|---:|---:|---:|
| 구리 | 2 | 0.222222 | 0.5 | — | — |
| 주석 | 2 | 0.222222 | 0.5 | — | — |
| 아연 | 2 | 0.222222 | 0.5 | — | — |
| 납 | 2 | 0.222222 | 0.5 | — | — |
| 황동 | 3 | 0.333333 | 0.75 | 3.75 | 6 |
| 청동 | 4 | 0.444444 | 1 | 5 | 8 |
| 철 | 4 | 0.444444 | 2 | 10 | 16 |
| 금 | 9 | 1 | 2.25 | 11.25 | 18 |

| 제품 | 새 기본값 | 금속 계산 |
|---|---:|---|
| 청동 단검 | 8 | 청동 주괴2 |
| 청동 랜턴 | 2.666667 | 청동 너깃6=주괴2/3 |
| 술 증류기 | 3 | 구리 판6 |
| 철 도끼·곡괭이/각 머리 | 12 | 철 주괴3 |
| 철 망치/망치 머리 | 8 | 철 주괴2 |
| 철 단검 날 | 4 | 철 주괴1 |
| 철 창·철 투창 | 4 | 철 주괴1 |
| 금속 못 | 0.111111 | 철조각1에서4개·망치1마모 |
| 나무 문10종 | 0.444444 | 금속 못4 |
| 나무 방패 | 0.222222 | 금속 못2 |
| 괴련철 | 4 | 괴련철 1개에서 철 주괴 1개 |
| 작은 철 조각 | 0.444444 | 조각 9개에서 괴련철 1개 |

주석·아연·납 주괴는 구리와 같은2로 새 책정했다. 분수값은 표에서 소수6자리로 표시하지만 실제 판정은 반올림하지 않은 값으로 계산한다.

## 거래 판정

- 개체 성향 `t=floorMod(UUID.hashCode,13)/100`: 0~0.12, 같은 개체는 재접속해도 동일.
- 플레이어 물품: `기본값 × 수량 × 내구도비율 × (0.92−t/2)` → 기본값의86~92%.
- 상대 물품: `기본값 × 수량 × 내구도비율 × (1.05+t)` → 기본값의105~117%.
- 고대 세계의 성체 피글린이 네더라이트 주조법 금판을 별도로 보유할 확률은 5%이며 기준가는 30골드다. 보루 상자에서는 10% 확률로 발견된다.
- 창백한 부족민 중 약 5%가 네더 화염병 제작법 점토판을 판다. 기준가는 30골드다.
- 제작법 점토판의 플레이어 재판매 가치와 재고 현금화 가치는 0골드다.
- 일반 부족민과 창백한 부족민은 금화를 최대 64개 보유한다. 재고를 현금화할 때 기존 금화의 25%를 올림해 소비한다.
- 금화·위조 금화는 개당1, 성향 보정 없음. 위조가 든 거래는 몇 개든 거래당35%로 한 번만 발각 판정.
- 내구도 비율은 `max(0.02,1−손상/최대내구도)`. 무늬 처리 +50을 더한 장비 기본값 전체에 이 비율을 적용한다. 수명이 끝난 횃불은0.
- 플레이어 제안값>0이면서 상대 요구값 이상이고 공간·거리·거래 상태가 유효하면 실제 물품을 동시에 교환한다. 제안하지 않은 금화 자동 사용/차액 자동 반환은 없다.
- 마법부여·연마 강화·남은 조명 연료에는 추가 값이 없다. 위 규칙/목록에 없는 비금속 물품은 기존 기본값0.05.

## 용병 금속 장비 추가금

고용료는 기본50골드+흑요석 무기25골드+장착 금속 장비 함량 값이다. `metal_content.json`은 실제 제작법의 금속 조각 함량을 유리수로 보존한다. 주괴1=조각9이다. 철판1장은 조각9/2개분이며 철 투구5판은 조각45/2개분, 철 흉갑8판은 조각36개분, 철 각반4판은 조각18개분이다. 청동·황동·금은 판1장에 조각9/4개분, 투구5판에 조각45/4개분, 흉갑8판에 조각18개분이다. 운철은 운철 조각 자체를 기준으로 투구5/흉갑8개다. 각 조각의 위 기본 가격을 곱하고 기존 내구 비율/에칭+50을 반영한 금속 합계만 올림한다. 거래 성향·옛 완성품 고정 가격을 고용 금속 함량 값에 사용하지 않는다.

## 전체 명시 항목

아이템/태그 270항목. 태그 두 항목은 해당 종류 전체를 포함하며, 무늬 처리 +50은 별도 컴포넌트 판정이다.

| 물품/범위 | 개당 기본값 | 아이템/태그 ID |
|---|---:|---|
| 모든 원목·목재 | 0.1 | `#minecraft:logs` |
| 모든 판자 | 0.1 | `#minecraft:planks` |
| 아카시아 문 | 0.444444 | `minecraft:acacia_door` |
| 자수정 조각 | 4 | `minecraft:amethyst_shard` |
| 사과 | 0.25 | `minecraft:apple` |
| 선애기별꽃 | 0 | `minecraft:azure_bluet` |
| 대나무 | 0.005 | `minecraft:bamboo` |
| 소고기 | 0.2 | `minecraft:beef` |
| 자작나무 문 | 0.444444 | `minecraft:birch_door` |
| 검은색 색유리 | 0.1 | `minecraft:black_stained_glass` |
| 검은색 색유리판 | 0.1 | `minecraft:black_stained_glass_pane` |
| 파란색 색유리 | 0.1 | `minecraft:blue_stained_glass` |
| 파란색 색유리판 | 0.1 | `minecraft:blue_stained_glass_pane` |
| 뼈 | 0.1 | `minecraft:bone` |
| 활 | 0.5 | `minecraft:bow` |
| 갈색 색유리 | 0.1 | `minecraft:brown_stained_glass` |
| 갈색 색유리판 | 0.1 | `minecraft:brown_stained_glass_pane` |
| 당근 | 0.15 | `minecraft:carrot` |
| 벚나무 문 | 0.444444 | `minecraft:cherry_door` |
| 닭고기 | 0.2 | `minecraft:chicken` |
| 대구 | 0.2 | `minecraft:cod` |
| 구운 소고기 | 0.25 | `minecraft:cooked_beef` |
| 구운 닭고기 | 0.25 | `minecraft:cooked_chicken` |
| 구운 대구 | 0.25 | `minecraft:cooked_cod` |
| 구운 양고기 | 0.25 | `minecraft:cooked_mutton` |
| 구운 돼지고기 | 0.25 | `minecraft:cooked_porkchop` |
| 구운 토끼고기 | 0.25 | `minecraft:cooked_rabbit` |
| 구운 연어 | 0.25 | `minecraft:cooked_salmon` |
| 구리 주괴 | 2 | `minecraft:copper_ingot` |
| 구리 조각 | 0.222222 | `minecraft:copper_nugget` |
| 수레국화 | 0 | `minecraft:cornflower` |
| crimson_door | 0.444444 | `minecraft:crimson_door` |
| 청록색 색유리 | 0.1 | `minecraft:cyan_stained_glass` |
| 청록색 색유리판 | 0.1 | `minecraft:cyan_stained_glass_pane` |
| 민들레 | 0 | `minecraft:dandelion` |
| 짙은 참나무 문 | 0.444444 | `minecraft:dark_oak_door` |
| 다이아몬드 | 40 | `minecraft:diamond` |
| 에메랄드 | 20 | `minecraft:emerald` |
| 깃털 | 0.15 | `minecraft:feather` |
| 유리 | 0.1 | `minecraft:glass` |
| 유리병 | 0.1 | `minecraft:glass_bottle` |
| 유리판 | 0.1 | `minecraft:glass_pane` |
| gold_block | 81 | `minecraft:gold_block` |
| 금 주괴 | 9 | `minecraft:gold_ingot` |
| 금 조각 | 1 | `minecraft:gold_nugget` |
| 금 흉갑 | 18 | `minecraft:golden_chestplate` |
| 금 투구 | 11.25 | `minecraft:golden_helmet` |
| 회색 색유리 | 0.1 | `minecraft:gray_stained_glass` |
| 회색 색유리판 | 0.1 | `minecraft:gray_stained_glass_pane` |
| 초록색 색유리 | 0.1 | `minecraft:green_stained_glass` |
| 초록색 색유리판 | 0.1 | `minecraft:green_stained_glass_pane` |
| 철 도끼 | 12 | `minecraft:iron_axe` |
| 철 흉갑 | 16 | `minecraft:iron_chestplate` |
| 철 투구 | 10 | `minecraft:iron_helmet` |
| 철 주괴 | 4 | `minecraft:iron_ingot` |
| 철 조각 | 0.444444 | `minecraft:iron_nugget` |
| 철 곡괭이 | 12 | `minecraft:iron_pickaxe` |
| 철 삽 | 8 | `minecraft:iron_shovel` |
| 철 창 | 4 | `minecraft:iron_spear` |
| 정글나무 문 | 0.444444 | `minecraft:jungle_door` |
| 청금석 | 0.75 | `minecraft:lapis_lazuli` |
| 낙엽 | 0 | `minecraft:leaf_litter` |
| 가죽 | 0.2 | `minecraft:leather` |
| 하늘색 색유리 | 0.1 | `minecraft:light_blue_stained_glass` |
| 하늘색 색유리판 | 0.1 | `minecraft:light_blue_stained_glass_pane` |
| 연회색 색유리 | 0.1 | `minecraft:light_gray_stained_glass` |
| 연회색 색유리판 | 0.1 | `minecraft:light_gray_stained_glass_pane` |
| 라일락 | 0 | `minecraft:lilac` |
| 연두색 색유리 | 0.1 | `minecraft:lime_stained_glass` |
| 연두색 색유리판 | 0.1 | `minecraft:lime_stained_glass_pane` |
| 자홍색 색유리 | 0.1 | `minecraft:magenta_stained_glass` |
| 자홍색 색유리판 | 0.1 | `minecraft:magenta_stained_glass_pane` |
| 맹그로브 문 | 0.444444 | `minecraft:mangrove_door` |
| 이끼 바닥 | 0 | `minecraft:moss_carpet` |
| 양고기 | 0.2 | `minecraft:mutton` |
| 참나무 문 | 0.444444 | `minecraft:oak_door` |
| 주황색 색유리 | 0.1 | `minecraft:orange_stained_glass` |
| 주황색 색유리판 | 0.1 | `minecraft:orange_stained_glass_pane` |
| 데이지 | 0 | `minecraft:oxeye_daisy` |
| 창백한 참나무 문 | 0.444444 | `minecraft:pale_oak_door` |
| 모란 | 0 | `minecraft:peony` |
| 분홍 꽃잎 | 0 | `minecraft:pink_petals` |
| 분홍색 색유리 | 0.1 | `minecraft:pink_stained_glass` |
| 분홍색 색유리판 | 0.1 | `minecraft:pink_stained_glass_pane` |
| 포플러 문 | 0.444444 | `minecraft:poplar_door` |
| 양귀비 | 0 | `minecraft:poppy` |
| 돼지고기 | 0.2 | `minecraft:porkchop` |
| 복어 | 0.2 | `minecraft:pufferfish` |
| 보라색 색유리 | 0.1 | `minecraft:purple_stained_glass` |
| 보라색 색유리판 | 0.1 | `minecraft:purple_stained_glass_pane` |
| 석영 | 0.5 | `minecraft:quartz` |
| 토끼고기 | 0.2 | `minecraft:rabbit` |
| 빨간색 색유리 | 0.1 | `minecraft:red_stained_glass` |
| 빨간색 색유리판 | 0.1 | `minecraft:red_stained_glass_pane` |
| 장미 덤불 | 0 | `minecraft:rose_bush` |
| 안장 | 0.5 | `minecraft:saddle` |
| 연어 | 0.2 | `minecraft:salmon` |
| 영혼 횃불 | 0.2 | `minecraft:soul_torch` |
| 가문비나무 문 | 0.444444 | `minecraft:spruce_door` |
| 돌 도끼 | 0.2 | `minecraft:stone_axe` |
| 돌 괭이 | 0.2 | `minecraft:stone_hoe` |
| 돌 곡괭이 | 0.2 | `minecraft:stone_pickaxe` |
| 돌 삽 | 0.2 | `minecraft:stone_shovel` |
| 돌 창 | 0.2 | `minecraft:stone_spear` |
| 돌 검 | 0.2 | `minecraft:stone_sword` |
| 차광 유리 | 0.1 | `minecraft:tinted_glass` |
| 횃불 | 0.2 | `minecraft:torch` |
| 열대어 | 0.2 | `minecraft:tropical_fish` |
| warped_door | 0.444444 | `minecraft:warped_door` |
| 밀 | 0.15 | `minecraft:wheat` |
| 흰색 색유리 | 0.1 | `minecraft:white_stained_glass` |
| 흰색 색유리판 | 0.1 | `minecraft:white_stained_glass_pane` |
| 들꽃 | 0 | `minecraft:wildflowers` |
| 노란색 색유리 | 0.1 | `minecraft:yellow_stained_glass` |
| 노란색 색유리판 | 0.1 | `minecraft:yellow_stained_glass_pane` |
| 아카시아나무 기록 보관대 | 0.222222 | `primitive_survival:acacia_record_shelf` |
| 잿가루 | 0.1 | `primitive_survival:ash` |
| 오록스 뿔 | 2 | `primitive_survival:aurochs_horn` |
| 대나무 기록 보관대 | 0.222222 | `primitive_survival:bamboo_record_shelf` |
| 현무암 돌멩이 | 0.005 | `primitive_survival:basalt_pebble` |
| 자작나무 기록 보관대 | 0.222222 | `primitive_survival:birch_record_shelf` |
| 뼈 낚시바늘 | 0.1 | `primitive_survival:bone_fishing_hook` |
| 중간 나뭇가지 | 0.005 | `primitive_survival:branch` |
| 황동 흉갑 | 6 | `primitive_survival:brass_chestplate` |
| 황동 각반 | 3 | `primitive_survival:brass_greaves` |
| 황동 투구 | 3.75 | `primitive_survival:brass_helmet` |
| 황동 주괴 | 3 | `primitive_survival:brass_ingot` |
| 황동 조각 | 0.333333 | `primitive_survival:brass_nugget` |
| 황동 판 | 0.75 | `primitive_survival:brass_plate` |
| 청동 도끼 | 12 | `primitive_survival:bronze_axe` |
| 청동 도끼 머리 | 12 | `primitive_survival:bronze_axe_head` |
| 청동 흉갑 | 8 | `primitive_survival:bronze_chestplate` |
| 청동 낚시바늘 | 0.444444 | `primitive_survival:bronze_fishing_hook` |
| 청동 각반 | 4 | `primitive_survival:bronze_greaves` |
| 청동 투구 | 5 | `primitive_survival:bronze_helmet` |
| 청동 주괴 | 4 | `primitive_survival:bronze_ingot` |
| 투창 (청동 창) | 4 | `primitive_survival:bronze_javelin` |
| 청동 단검 | 8 | `primitive_survival:bronze_knife` |
| 청동 랜턴 | 2.666667 | `primitive_survival:bronze_lantern` |
| 청동 장검 | 10 | `primitive_survival:bronze_longsword` |
| 청동 조각 | 0.444444 | `primitive_survival:bronze_nugget` |
| 청동 판 | 1 | `primitive_survival:bronze_plate` |
| 청동 삽 | 8 | `primitive_survival:bronze_shovel` |
| 청동 삽 머리 | 8 | `primitive_survival:bronze_shovel_head` |
| 청동 창 | 4 | `primitive_survival:bronze_spear` |
| 청동 창촉 | 4 | `primitive_survival:bronze_spear_head` |
| 벚나무 기록 보관대 | 0.222222 | `primitive_survival:cherry_record_shelf` |
| 처트 돌멩이 | 0.005 | `primitive_survival:chert_pebble` |
| 코카나무 원목 | 0.1 | `primitive_survival:coca_log` |
| 코카나무 판자 | 0.1 | `primitive_survival:coca_planks` |
| 코카나무 기록 보관대 | 0.222222 | `primitive_survival:coca_record_shelf` |
| 구운 야생 고기 | 0.25 | `primitive_survival:cooked_game_meat` |
| 구운 해산물 고기 | 0.25 | `primitive_survival:cooked_seafood_meat` |
| 구리 판 | 0.5 | `primitive_survival:copper_plate` |
| 술 증류기 | 3 | `primitive_survival:copper_still` |
| 위조금화 | 1 | `primitive_survival:counterfeit_gold_coin` |
| 진홍빛 기록 보관대 | 0.222222 | `primitive_survival:crimson_record_shelf` |
| 짙은 참나무 기록 보관대 | 0.222222 | `primitive_survival:dark_oak_record_shelf` |
| 불씨 | 0 | `primitive_survival:ember` |
| 에머밀 맥주 | 2 | `primitive_survival:emmer_beer` |
| 점토그릇 | 0.2 | `primitive_survival:fired_bowl` |
| 구운 토기 | 0.2 | `primitive_survival:fired_pot` |
| 부표 | 0.15 | `primitive_survival:fishing_float` |
| 야생 고기 | 0.2 | `primitive_survival:game_meat` |
| 금 도끼 | 27 | `primitive_survival:gold_axe` |
| 금 팔찌 | 8 | `primitive_survival:gold_bracelet` |
| 금화 | 1 | `primitive_survival:gold_coin` |
| 금 각반 | 9 | `primitive_survival:gold_greaves` |
| 금 장검 | 27 | `primitive_survival:gold_longsword` |
| 금 판 | 2.25 | `primitive_survival:gold_plate` |
| 금 창 | 9 | `primitive_survival:gold_spear` |
| 화강암 돌멩이 | 0.005 | `primitive_survival:granite_pebble` |
| 암염 가루 | 0.25 | `primitive_survival:halite` |
| 각궁 | 4.5 | `primitive_survival:horn_bow` |
| 혼펠스 돌멩이 | 0.005 | `primitive_survival:hornfels_pebble` |
| 철 도끼 머리 | 12 | `primitive_survival:iron_axe_head` |
| 괴련철 | 4 | `primitive_survival:iron_bloom` |
| 철 낚시바늘 | 0.444444 | `primitive_survival:iron_fishing_hook` |
| 철 각반 | 8 | `primitive_survival:iron_greaves` |
| 철망치 | 8 | `primitive_survival:iron_hammer` |
| 철 망치 머리 | 8 | `primitive_survival:iron_hammer_head` |
| 투창 (철 창) | 4 | `primitive_survival:iron_javelin` |
| 철단검 | 8 | `primitive_survival:iron_knife` |
| 철 단검날 | 4 | `primitive_survival:iron_knife_blade` |
| 철 장검 | 16 | `primitive_survival:iron_longsword` |
| 철 곡괭이 머리 | 12 | `primitive_survival:iron_pickaxe_head` |
| 철조각 | 0.444444 | `primitive_survival:iron_piece` |
| 철 판 | 2 | `primitive_survival:iron_plate` |
| 사철 | 0.444444 | `primitive_survival:iron_sand` |
| 철 삽 머리 | 8 | `primitive_survival:iron_shovel_head` |
| 철 창촉 | 4 | `primitive_survival:iron_spear_head` |
| 정글나무 기록 보관대 | 0.222222 | `primitive_survival:jungle_record_shelf` |
| 납 주괴 | 2 | `primitive_survival:lead_ingot` |
| 납 조각 | 0.222222 | `primitive_survival:lead_nugget` |
| 납 판 | 0.5 | `primitive_survival:lead_plate` |
| 석회암 돌멩이 | 0.005 | `primitive_survival:limestone_pebble` |
| 활 (주목 나뭇가지로 제작) | 1.2 | `primitive_survival:longbow` |
| 맹그로브나무 기록 보관대 | 0.222222 | `primitive_survival:mangrove_record_shelf` |
| 벌꿀주 | 2 | `primitive_survival:mead` |
| 수은 병 | 2 | `primitive_survival:mercury_bottle` |
| 금속 못 | 0.111111 | `primitive_survival:metal_nail` |
| 운철 | 1600 | `primitive_survival:meteoric_iron` |
| 운철 흉갑 | 800 | `primitive_survival:meteoric_iron_chestplate` |
| 운철 덩어리 | 100 | `primitive_survival:meteoric_iron_chunk` |
| 운철 각반 | 400 | `primitive_survival:meteoric_iron_greaves` |
| 운철 투구 | 500 | `primitive_survival:meteoric_iron_helmet` |
| 운철 단검 | 100 | `primitive_survival:meteoric_iron_knife` |
| 운철 단검 날 | 100 | `primitive_survival:meteoric_iron_knife_blade` |
| 운철 장검 | 200 | `primitive_survival:meteoric_iron_longsword` |
| 운철 장검 날 | 200 | `primitive_survival:meteoric_iron_longsword_blade` |
| 주정 | 3 | `primitive_survival:neutral_spirit` |
| 참나무 기록 보관대 | 0.222222 | `primitive_survival:oak_record_shelf` |
| 흑요석 도끼 | 0.3 | `primitive_survival:obsidian_axe` |
| 흑요석 박편 | 0.075 | `primitive_survival:obsidian_flake` |
| 투창 (흑요석 창) | 0.3 | `primitive_survival:obsidian_javelin` |
| 흑요석 단검 | 0.3 | `primitive_survival:obsidian_knife` |
| 흑요석 돌멩이 | 0.005 | `primitive_survival:obsidian_pebble` |
| 흑요석 창 | 0.3 | `primitive_survival:obsidian_spear` |
| 창백한 참나무 기록 보관대 | 0.222222 | `primitive_survival:pale_oak_record_shelf` |
| 소나무 원목 | 0.1 | `primitive_survival:pine_log` |
| 소나무 판자 | 0.1 | `primitive_survival:pine_planks` |
| 소나무 기록 보관대 | 0.222222 | `primitive_survival:pine_record_shelf` |
| 사금 | 1 | `primitive_survival:placer_gold` |
| 독화살 | 0.7 | `primitive_survival:poison_arrow` |
| 포플러나무 기록 보관대 | 0.222222 | `primitive_survival:poplar_record_shelf` |
| 판자 방패 | 0.222222 | `primitive_survival:primitive_shield` |
| 규암 돌멩이 | 0.005 | `primitive_survival:quartzite_pebble` |
| 붉은 사암 돌멩이 | 0.005 | `primitive_survival:red_sandstone_pebble` |
| 송진 | 0.2 | `primitive_survival:resin` |
| 담금주 (약재 가격 별도) | 3 | `primitive_survival:restorative_liquor` |
| 밧줄 | 0.1 | `primitive_survival:rope` |
| 석류석 원석 | 8 | `primitive_survival:rough_garnet` |
| 오팔 원석 | 12 | `primitive_survival:rough_opal` |
| 루비 원석 | 12 | `primitive_survival:rough_ruby` |
| 사파이어 원석 | 12 | `primitive_survival:rough_sapphire` |
| 사암 돌멩이 | 0.005 | `primitive_survival:sandstone_pebble` |
| 해산물 고기 | 0.2 | `primitive_survival:seafood_meat` |
| 셰일 돌멩이 | 0.005 | `primitive_survival:shale_pebble` |
| 작은 나뭇가지 | 0.005 | `primitive_survival:small_branch` |
| 가문비나무 기록 보관대 | 0.222222 | `primitive_survival:spruce_record_shelf` |
| 담금주 (약재 가격 별도) | 3 | `primitive_survival:stimulant_liquor` |
| 화살 | 0.65 | `primitive_survival:stone_arrow` |
| 돌도끼 | 0.2 | `primitive_survival:stone_axe` |
| 돌 망치 | 0.2 | `primitive_survival:stone_hammer` |
| 투창 (돌 창) | 0.2 | `primitive_survival:stone_javelin` |
| 돌단검 | 0.2 | `primitive_survival:stone_knife` |
| 돌멩이 | 0.005 | `primitive_survival:stone_pebble` |
| 돌 창 | 0.2 | `primitive_survival:stone_spear` |
| 해바라기 씨 | 0.1 | `primitive_survival:sunflower_seeds` |
| 차나무 원목 | 0.1 | `primitive_survival:tea_log` |
| 차나무 판자 | 0.1 | `primitive_survival:tea_planks` |
| 차나무 기록 보관대 | 0.222222 | `primitive_survival:tea_record_shelf` |
| 큰 나뭇가지 | 0.005 | `primitive_survival:thick_branch` |
| 주석 주괴 | 2 | `primitive_survival:tin_ingot` |
| 주석 조각 | 0.222222 | `primitive_survival:tin_nugget` |
| 주석 판 | 0.5 | `primitive_survival:tin_plate` |
| 원시 횃불 | 0.2 | `primitive_survival:torch` |
| 궁극의 물약 (약재 가격 별도) | 3 | `primitive_survival:ultimate_potion` |
| 뒤틀린 기록 보관대 | 0.222222 | `primitive_survival:warped_record_shelf` |
| 숫돌 | 1 | `primitive_survival:whetstone` |
| 버드나무 원목 | 0.1 | `primitive_survival:willow_log` |
| 버드나무 판자 | 0.1 | `primitive_survival:willow_planks` |
| 버드나무 기록 보관대 | 0.222222 | `primitive_survival:willow_record_shelf` |
| 주목나뭇가지 | 1 | `primitive_survival:yew_branch` |
| 주목나무 원목 | 0.1 | `primitive_survival:yew_log` |
| 주목나무 판자 | 0.1 | `primitive_survival:yew_planks` |
| 주목나무 기록 보관대 | 0.222222 | `primitive_survival:yew_record_shelf` |
| 아연 주괴 | 2 | `primitive_survival:zinc_ingot` |
| 아연 조각 | 0.222222 | `primitive_survival:zinc_nugget` |
| 아연 판 | 0.5 | `primitive_survival:zinc_plate` |
