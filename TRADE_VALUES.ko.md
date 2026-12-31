# 거래 가치 기준표 — 0.31.32

금화 1개는 1골드다. 아래는 새 물품 1개당 기본가다. 분수가 있는 항목은 분수로 계산하며 옆의 소수는 아래로 잘라 표시했다.

## 주요 변경

| 품목 | 개정 전 | 개정 후 |
|---|---:|---:|
| 돌멩이·일반 나뭇가지 | 0.005 | 0.002 |
| 주목 나뭇가지 | 0.002 | 1 |
| 주목 활 | 0.032 | 1.03 |
| 원목 | 0.1 | 0.04 |
| 판자 | 0.1 | 0.01 |
| 밀·당근 | 0.15 | 0.025 |
| 생고기·생선 | 0.2 | 0.05 |
| 구운 고기·생선 | 0.25 | 0.05 |
| 가죽 | 0.2 | 0.05 |
| 깃털 | 0.15 | 0.03 |
| 돌 도구 | 0.2 | 0.03 |
| 숫돌 | 1 | 0.15 |
| 맥주·사탕수수주 | 0.2 | 0.8 |
| 벌꿀주 | 0.13 | 0.8 |
| 주정 | 23/750 | 0.12 |
| 바닐라 화살 | 0.01 | 0.093 |
| 일반 화살 | 0.093 | 0.093 |
| 독화살 | 0.01625 | 0.09925 |
| 흑요석 블록 | 0.01 | 0.01 |
| 고대 잔해·네더라이트 파편 | 0.05 | 21 |
| 네더라이트 조각 | 0.05 | 40/3 (약 13.333333333) |
| 네더라이트 판 | 0.05 | 30 |
| 네더라이트 주괴 | 0.05 | 120 |
| 네더라이트 블록 | 0.05 | 1080 |
| 네더라이트 단검 | 0.05 | 120 |
| 네더라이트 망치 | 0.05 | 240 |
| 네더라이트 도끼·곡괭이·장검 | 0.05 | 360 |
| 네더라이트 투구 | 0.05 | 600 |
| 네더라이트 흉갑 | 0.05 | 960 |
| 네더라이트 각반 | 0.05 | 480 |
| 구리·주석·아연·납 주괴 | 2 | 0.5 |
| 청동 주괴 | 4 | 0.55 |
| 황동 주괴 | 3 | 0.7 |
| 철 주괴 | 4 | 1.2 |
| 철판 | 2 | 0.6 |
| 철 단검 | 8 | 1.2 |
| 철 망치 | 8 | 2.4 |
| 철 도끼·곡괭이 | 12 | 3.6 |
| 철 장검 | 16 | 3.6 |
| 철 투구 | 10 | 3 |
| 철 흉갑 | 16 | 4.8 |
| 철 각반 | 8 | 2.4 |
| 금화·금 조각·사금 | 1 | 1 |
| 금 주괴 | 9 | 9 |
| 철 방어구 세트 | 34 | 10.2 |
| 미지정 일반 물품 | 0.05 | 0.01 |

## 제작비와 예외

제작법마다 실제 재료 가격을 더한 뒤 반환품과 부산물 가격을 빼고 완성 수량으로 나눴다. 여러 경로 중 가장 낮은 값을 상한으로 쓴다. 반복 사용되는 거푸집, 연료와 도구 마모는 계산에서 제외했다. 장비는 금속 함량을 기준으로 계산했다.

- 원목 1개와 판자 4개는 0.04골드, 돌멩이 1개와 박편 2개는 0.002골드다. 섬유 9개와 건초 1개는 0.09골드다. 금속 주괴 1개와 조각 9개는 같은 값이다.
- 발효와 증류는 시간과 시설 투자를 반영한 의도적인 재료비 상한 예외다. 완성된 맥주·벌꿀주·사탕수주는 토기째 0.8골드다. 토기를 포함한 재료비는 각각 0.25, 0.13, 0.69골드다. 벌꿀주는 반환 밀랍을 뺐다. 발효 차익은 각각 0.55, 0.67, 0.11골드다.
- 주정 한 병은 0.12골드다. 술 한 독 0.8골드와 빈 병 8개 × 31/1500골드를 소비하고 빈 토기 0.05골드를 돌려받는다. 주정 8병과 반환 토기의 합은 1.01골드로, 투입액보다 67/1500골드 높다.
- 주목 활은 주목 나뭇가지 1골드와 밧줄 0.03골드를 합산한다. 두 종류의 일반 화살은 각각 0.093골드이고 독화살은 독 한 회분 0.00625골드를 더한다.
- 위조 금화는 황동 주괴 1개로 9개를 만들지만 액면가 1을 유지한다. 발각 확률도 유지한다. 운철 에칭과 제작법 점토판의 특수 가치도 기존대로다.
- 네더라이트 주괴는 파편 4개 × 21과 금 주괴 4개 × 9를 합친 120골드다. 장비는 사용한 주괴 수량을 따른다. 투구·흉갑·각반은 운철 동급 장비의 1.2배다. 구형 바닐라 검은 장검과 같은 값이며 대응하는 운철 장비가 없는 부츠·괭이는 주괴 한 개분이다.
- 네더라이트 방어구의 바닐라 대장장이 조합은 등록돼 있다. 방어구 단가는 해당 조합의 재료비와 별개로 부위별 지정값을 적용한다.
- 자동 검사 대상은 재료 대안별 420개 경로다. 이 중 발효 3개와 증류 3개는 투입·반환·산출량을 별도로 확인한다. 손 제작법의 예외 13개는 구형 호환 전용 7개, 위조 금화 액면가 1개, 운철 에칭 +50 5개다. 실제 서버에서는 등록된 바닐라 가열법도 검사한다.

## 피글린

피글린의 거래 가능 품목과 희귀 자원 가격은 기존 제한을 따르며 양쪽에서 거래 가능한 네더라이트와 흑요석의 기본가를 맞췄다. 표는 성향과 내구도 보정 전 가격이다.

| 품목 | 일반 시장 | 피글린 |
|---|---:|---:|
| `primitive_survival:obsidian` | 0.01 | 0.01 |
| `minecraft:fire_charge` | 0.2 | 0.2 |
| `minecraft:leather` | 0.05 | 0.05 |
| `minecraft:soul_sand` | 0.01 | 0.01 |
| `minecraft:nether_brick` | 0.01 | 0.01 |
| `minecraft:gravel` | 0.01 | 0.01 |
| `minecraft:blackstone` | 0.01 | 0.01 |
| `minecraft:quartz` | 0.5 | 0.5 |
| `minecraft:ancient_debris` | 21 | 21 |
| `minecraft:netherite_scrap` | 21 | 21 |
| `minecraft:porkchop` | 0.05 | 0.05 |
| `minecraft:crimson_fungus` | 0.01 | 0.01 |
| `minecraft:warped_fungus` | 0.01 | 0.01 |
| `minecraft:glowstone_dust` | 0.1 | 0.1 |
| `minecraft:magma_cream` | 0.2 | 0.2 |
| `minecraft:blaze_rod` | 3 | 3 |
| `minecraft:ghast_tear` | 4 | 4 |
| `minecraft:nether_wart` | 0.01 | 0.01 |
| `primitive_survival:netherite_nugget` | 40/3 (약 13.333333333) | 40/3 (약 13.333333333) |
| `primitive_survival:netherite_plate` | 30 | 30 |
| `minecraft:netherite_ingot` | 120 | 120 |
| `minecraft:netherite_block` | 1080 | 1080 |
| `minecraft:netherite_helmet` | 600 | 600 |
| `minecraft:netherite_chestplate` | 960 | 960 |
| `minecraft:netherite_leggings` | 480 | 480 |
| `minecraft:netherite_boots` | 120 | 120 |
| `minecraft:netherite_axe` | 360 | 360 |
| `minecraft:netherite_pickaxe` | 360 | 360 |
| `minecraft:netherite_hoe` | 120 | 120 |
| `minecraft:netherite_shovel` | 240 | 240 |
| `minecraft:netherite_sword` | 360 | 360 |
| `minecraft:netherite_spear` | 120 | 120 |

## 물품 상태와 실제 거래

- 일반 부족민·창백한 부족민·떠돌이 상인은 아래 공통 단가를 사용한다. 물품명이 없는 경우 기본값은 0.01골드다. 금화와 위조 금화는 개당 1골드다.
- 어금니가 없을 때 개체 성향에 따라 플레이어 판매가는 86~92%, 구매가는 105~117%다. 일반·창백한 부족민은 어금니 128개부터 양쪽 모두 정가다. 금화에는 이 보정을 적용하지 않는다.
- 금화와 위조 금화는 성향 보정이 없다. 일반 시장에서는 거래당 한 번 35% 확률로 위조를 적발한다. 피글린은 위조 금화를 항상 적발한다.
- 장비는 남은 내구도 비율을 곱한다. 최소 2%다. 운철 에칭은 50골드를 더한 뒤 내구도를 적용한다. 수명이 끝난 횃불은 0이다.
- 낚싯대는 큰 나뭇가지·밧줄·바늘 가격의 합이다. 뼈·청동·철 바늘형은 각각 0.062, 419/4500 (약 0.093111111), 62/375 (약 0.165333333)골드다. 부표와 봉돌은 실제 부품 가격을 더한 뒤 내구도를 적용한다.
- 독 그릇은 빈 그릇의 가치와 남은 독의 가치를 합한다. 독 한 회분은 0.05/8골드다. 마지막 사용 후에는 빈 그릇이 돌아온다.
- 담금주와 궁극의 물약은 주정 0.12골드에 실제 약재의 단가를 한 번씩 더한다. 완성된 술은 토기째 0.8골드다. 물·발효 중·식초는 토기 가격이다. 발효와 증류에는 재료비 상한 예외를 적용한다.
- 제작법 점토판은 판매자가 제시하는 가격을 따르며 플레이어 판매와 재고 현금화는 0이다. 일반·창백한 부족민의 재고 금화 상한은 64개다.
- 용병 고용료는 기본 50골드와 흑요석 무기 25골드, 금속 장비 추가금으로 계산한다. 고용 전용 단가는 철·청동 조각 4/9, 구리·주석·아연·납 조각 2/9, 황동 1/3, 금 1, 운철 덩어리 100골드다. 장비별 함량과 내구도, 운철 에칭을 반영해 금속 합계만 올림한다.

## 전체 명시 항목

아이템과 태그 467개 항목이다. 태그보다 개별 단가가 우선한다.

| 물품 | 개당 기본값 | 아이템/태그 ID |
|---|---:|---|
| 모든 원목·목재 | 0.04 | `#minecraft:logs` |
| 모든 판자 | 0.01 | `#minecraft:planks` |
| 아카시아 문 | 29/150 (약 0.193333333) | `minecraft:acacia_door` |
| 아카시아 판자 | 0.01 | `minecraft:acacia_planks` |
| 자수정 조각 | 4 | `minecraft:amethyst_shard` |
| 고대 잔해 | 21 | `minecraft:ancient_debris` |
| 사과 | 0.075 | `minecraft:apple` |
| 구형 바닐라 화살 | 0.093 | `minecraft:arrow` |
| 선애기별꽃 | 0 | `minecraft:azure_bluet` |
| 대나무 | 0.002 | `minecraft:bamboo` |
| 소고기 | 0.05 | `minecraft:beef` |
| 자작나무 문 | 29/150 (약 0.193333333) | `minecraft:birch_door` |
| 자작나무 판자 | 0.01 | `minecraft:birch_planks` |
| 검은색 색유리 | 0.03 | `minecraft:black_stained_glass` |
| 검은색 색유리판 | 0.03 | `minecraft:black_stained_glass_pane` |
| 블레이즈 가루 | 1.5 | `minecraft:blaze_powder` |
| 블레이즈 막대 | 3 | `minecraft:blaze_rod` |
| 파란색 색유리 | 0.03 | `minecraft:blue_stained_glass` |
| 파란색 색유리판 | 0.03 | `minecraft:blue_stained_glass_pane` |
| 뼈 | 0.03 | `minecraft:bone` |
| 활 | 0.15 | `minecraft:bow` |
| 빵 | 0.025 | `minecraft:bread` |
| 갈색 색유리 | 0.03 | `minecraft:brown_stained_glass` |
| 갈색 색유리판 | 0.03 | `minecraft:brown_stained_glass_pane` |
| 당근 | 0.025 | `minecraft:carrot` |
| 사슬 부츠 | 2/15 (약 0.133333333) | `minecraft:chainmail_boots` |
| 사슬 흉갑 | 2/15 (약 0.133333333) | `minecraft:chainmail_chestplate` |
| 사슬 투구 | 2/15 (약 0.133333333) | `minecraft:chainmail_helmet` |
| 사슬 레깅스 | 2/15 (약 0.133333333) | `minecraft:chainmail_leggings` |
| 숯 | 0.001 | `minecraft:charcoal` |
| 벚나무 문 | 29/150 (약 0.193333333) | `minecraft:cherry_door` |
| 벚나무 판자 | 0.01 | `minecraft:cherry_planks` |
| 상자 | 0.08 | `minecraft:chest` |
| 닭고기 | 0.05 | `minecraft:chicken` |
| 대구 | 0.05 | `minecraft:cod` |
| 구운 소고기 | 0.05 | `minecraft:cooked_beef` |
| 구운 닭고기 | 0.05 | `minecraft:cooked_chicken` |
| 구운 대구 | 0.05 | `minecraft:cooked_cod` |
| 구운 양고기 | 0.05 | `minecraft:cooked_mutton` |
| 구운 돼지고기 | 0.05 | `minecraft:cooked_porkchop` |
| 구운 토끼고기 | 0.05 | `minecraft:cooked_rabbit` |
| 구운 연어 | 0.05 | `minecraft:cooked_salmon` |
| 구리 도끼 | 1/18 (약 0.055555555) | `minecraft:copper_axe` |
| 구리 부츠 | 1/18 (약 0.055555555) | `minecraft:copper_boots` |
| 구리 흉갑 | 1/18 (약 0.055555555) | `minecraft:copper_chestplate` |
| 구리 투구 | 1/18 (약 0.055555555) | `minecraft:copper_helmet` |
| 구리 괭이 | 1/18 (약 0.055555555) | `minecraft:copper_hoe` |
| 구리 말 갑옷 | 1/18 (약 0.055555555) | `minecraft:copper_horse_armor` |
| 구리 주괴 | 0.5 | `minecraft:copper_ingot` |
| 구리 레깅스 | 1/18 (약 0.055555555) | `minecraft:copper_leggings` |
| 구리 앵무조개 갑옷 | 1/18 (약 0.055555555) | `minecraft:copper_nautilus_armor` |
| 구리 조각 | 1/18 (약 0.055555555) | `minecraft:copper_nugget` |
| 구리 광석 | 0.5 | `minecraft:copper_ore` |
| 구리 곡괭이 | 1/18 (약 0.055555555) | `minecraft:copper_pickaxe` |
| 구리 삽 | 1/18 (약 0.055555555) | `minecraft:copper_shovel` |
| 구리 창 | 1/18 (약 0.055555555) | `minecraft:copper_spear` |
| 구리 검 | 1/18 (약 0.055555555) | `minecraft:copper_sword` |
| 수레국화 | 0 | `minecraft:cornflower` |
| 진홍빛 문 | 29/150 (약 0.193333333) | `minecraft:crimson_door` |
| 진홍빛 판자 | 0.01 | `minecraft:crimson_planks` |
| 청록색 색유리 | 0.03 | `minecraft:cyan_stained_glass` |
| 청록색 색유리판 | 0.03 | `minecraft:cyan_stained_glass_pane` |
| 민들레 | 0 | `minecraft:dandelion` |
| 짙은 참나무 문 | 29/150 (약 0.193333333) | `minecraft:dark_oak_door` |
| 짙은 참나무 판자 | 0.01 | `minecraft:dark_oak_planks` |
| 큰 토기 | 0.07 | `minecraft:decorated_pot` |
| 심층암 구리 광석 | 0.5 | `minecraft:deepslate_copper_ore` |
| 심층암 다이아몬드 광석 | 40 | `minecraft:deepslate_diamond_ore` |
| 심층암 에메랄드 광석 | 20 | `minecraft:deepslate_emerald_ore` |
| 심층암 금 광석 | 9 | `minecraft:deepslate_gold_ore` |
| 심층암 철 광석 | 1.2 | `minecraft:deepslate_iron_ore` |
| 심층암 청금석 광석 | 0.75 | `minecraft:deepslate_lapis_ore` |
| 다이아몬드 | 40 | `minecraft:diamond` |
| 다이아몬드 함유 킴벌라이트 | 40 | `minecraft:diamond_ore` |
| 에메랄드 | 20 | `minecraft:emerald` |
| 에메랄드 광석 | 20 | `minecraft:emerald_ore` |
| 엔더의 눈 | 1.51 | `minecraft:ender_eye` |
| 깃털 | 0.03 | `minecraft:feather` |
| 화염구 | 0.2 | `minecraft:fire_charge` |
| 낚싯대 (기본 청동 바늘) | 419/4500 (약 0.093111111) | `minecraft:fishing_rod` |
| 가스트 눈물 | 4 | `minecraft:ghast_tear` |
| 유리 | 0.01 | `minecraft:glass` |
| 유리병 | 31/1500 (약 0.020666666) | `minecraft:glass_bottle` |
| 유리판 | 0.03 | `minecraft:glass_pane` |
| 발광석 가루 | 0.1 | `minecraft:glowstone_dust` |
| 금 블록 | 81 | `minecraft:gold_block` |
| 금 주괴 | 9 | `minecraft:gold_ingot` |
| 금 조각 | 1 | `minecraft:gold_nugget` |
| 금 광석 | 9 | `minecraft:gold_ore` |
| 금 도끼 | 9 | `minecraft:golden_axe` |
| 금 부츠 | 9 | `minecraft:golden_boots` |
| 금 흉갑 | 18 | `minecraft:golden_chestplate` |
| 금 투구 | 11.25 | `minecraft:golden_helmet` |
| 금 괭이 | 9 | `minecraft:golden_hoe` |
| 금 말 갑옷 | 9 | `minecraft:golden_horse_armor` |
| 금 레깅스 | 9 | `minecraft:golden_leggings` |
| 금 앵무조개 갑옷 | 9 | `minecraft:golden_nautilus_armor` |
| 금 곡괭이 | 9 | `minecraft:golden_pickaxe` |
| 금 삽 | 9 | `minecraft:golden_shovel` |
| 금 창 | 9 | `minecraft:golden_spear` |
| 금 검 | 9 | `minecraft:golden_sword` |
| 회색 색유리 | 0.03 | `minecraft:gray_stained_glass` |
| 회색 색유리판 | 0.03 | `minecraft:gray_stained_glass_pane` |
| 초록색 색유리 | 0.03 | `minecraft:green_stained_glass` |
| 초록색 색유리판 | 0.03 | `minecraft:green_stained_glass_pane` |
| 건초 더미 | 0.09 | `minecraft:hay_block` |
| 철 도끼 | 3.6 | `minecraft:iron_axe` |
| 철 부츠 | 2/15 (약 0.133333333) | `minecraft:iron_boots` |
| 철 흉갑 | 4.8 | `minecraft:iron_chestplate` |
| 철 투구 | 3 | `minecraft:iron_helmet` |
| 철 괭이 | 2/15 (약 0.133333333) | `minecraft:iron_hoe` |
| 철 말 갑옷 | 2/15 (약 0.133333333) | `minecraft:iron_horse_armor` |
| 철 주괴 | 1.2 | `minecraft:iron_ingot` |
| 철 레깅스 | 2/15 (약 0.133333333) | `minecraft:iron_leggings` |
| 철 앵무조개 갑옷 | 2/15 (약 0.133333333) | `minecraft:iron_nautilus_armor` |
| 철 조각 | 2/15 (약 0.133333333) | `minecraft:iron_nugget` |
| 철 광석 | 1.2 | `minecraft:iron_ore` |
| 철 곡괭이 | 3.6 | `minecraft:iron_pickaxe` |
| 철 삽 | 2.4 | `minecraft:iron_shovel` |
| 철 창 | 1.2 | `minecraft:iron_spear` |
| 철 검 | 2/15 (약 0.133333333) | `minecraft:iron_sword` |
| 정글나무 문 | 29/150 (약 0.193333333) | `minecraft:jungle_door` |
| 정글나무 판자 | 0.01 | `minecraft:jungle_planks` |
| 청금석 | 0.75 | `minecraft:lapis_lazuli` |
| 청금석 광석 | 0.75 | `minecraft:lapis_ore` |
| 끈 | 0.05 | `minecraft:lead` |
| 낙엽 | 0 | `minecraft:leaf_litter` |
| 가죽 | 0.05 | `minecraft:leather` |
| 하늘색 색유리 | 0.03 | `minecraft:light_blue_stained_glass` |
| 하늘색 색유리판 | 0.03 | `minecraft:light_blue_stained_glass_pane` |
| 연회색 색유리 | 0.03 | `minecraft:light_gray_stained_glass` |
| 연회색 색유리판 | 0.03 | `minecraft:light_gray_stained_glass_pane` |
| 라일락 | 0 | `minecraft:lilac` |
| 연두색 색유리 | 0.03 | `minecraft:lime_stained_glass` |
| 연두색 색유리판 | 0.03 | `minecraft:lime_stained_glass_pane` |
| 자홍색 색유리 | 0.03 | `minecraft:magenta_stained_glass` |
| 자홍색 색유리판 | 0.03 | `minecraft:magenta_stained_glass_pane` |
| 마그마 크림 | 0.2 | `minecraft:magma_cream` |
| 맹그로브 문 | 29/150 (약 0.193333333) | `minecraft:mangrove_door` |
| 맹그로브 판자 | 0.01 | `minecraft:mangrove_planks` |
| 이끼 바닥 | 0 | `minecraft:moss_carpet` |
| 양고기 | 0.05 | `minecraft:mutton` |
| 네더 금 광석 | 9 | `minecraft:nether_gold_ore` |
| 네더 석영 광석 | 0.5 | `minecraft:nether_quartz_ore` |
| 네더라이트 도끼 | 360 | `minecraft:netherite_axe` |
| 네더라이트 블록 | 1080 | `minecraft:netherite_block` |
| 네더라이트 부츠 | 120 | `minecraft:netherite_boots` |
| 네더라이트 흉갑 | 960 | `minecraft:netherite_chestplate` |
| 네더라이트 투구 | 600 | `minecraft:netherite_helmet` |
| 네더라이트 괭이 | 120 | `minecraft:netherite_hoe` |
| 네더라이트 주괴 | 120 | `minecraft:netherite_ingot` |
| 네더라이트 각반 | 480 | `minecraft:netherite_leggings` |
| 네더라이트 곡괭이 | 360 | `minecraft:netherite_pickaxe` |
| 네더라이트 파편 | 21 | `minecraft:netherite_scrap` |
| 네더라이트 삽 | 240 | `minecraft:netherite_shovel` |
| 네더라이트 창 | 120 | `minecraft:netherite_spear` |
| 네더라이트 검 | 360 | `minecraft:netherite_sword` |
| 참나무 문 | 29/150 (약 0.193333333) | `minecraft:oak_door` |
| 참나무 판자 | 0.01 | `minecraft:oak_planks` |
| 흑요석 | 0.01 | `minecraft:obsidian` |
| 주황색 색유리 | 0.03 | `minecraft:orange_stained_glass` |
| 주황색 색유리판 | 0.03 | `minecraft:orange_stained_glass_pane` |
| 데이지 | 0 | `minecraft:oxeye_daisy` |
| 창백한 참나무 문 | 2/15 (약 0.133333333) | `minecraft:pale_oak_door` |
| 모란 | 0 | `minecraft:peony` |
| 분홍 꽃잎 | 0 | `minecraft:pink_petals` |
| 분홍색 색유리 | 0.03 | `minecraft:pink_stained_glass` |
| 분홍색 색유리판 | 0.03 | `minecraft:pink_stained_glass_pane` |
| 포플러 문 | 29/150 (약 0.193333333) | `minecraft:poplar_door` |
| 포플러 판자 | 0.01 | `minecraft:poplar_planks` |
| 양귀비 | 0 | `minecraft:poppy` |
| 돼지고기 | 0.05 | `minecraft:porkchop` |
| 복어 | 0.05 | `minecraft:pufferfish` |
| 보라색 색유리 | 0.03 | `minecraft:purple_stained_glass` |
| 보라색 색유리판 | 0.03 | `minecraft:purple_stained_glass_pane` |
| 석영 | 0.5 | `minecraft:quartz` |
| 토끼고기 | 0.05 | `minecraft:rabbit` |
| 구리 원석 | 0.5 | `minecraft:raw_copper` |
| 금 원석 | 9 | `minecraft:raw_gold` |
| 금 원석 블록 | 81 | `minecraft:raw_gold_block` |
| 철 원석 | 1.2 | `minecraft:raw_iron` |
| 빨간색 색유리 | 0.03 | `minecraft:red_stained_glass` |
| 빨간색 색유리판 | 0.03 | `minecraft:red_stained_glass_pane` |
| 장미 덤불 | 0 | `minecraft:rose_bush` |
| 안장 | 0.15 | `minecraft:saddle` |
| 연어 | 0.05 | `minecraft:salmon` |
| 영혼 횃불 | 0.06 | `minecraft:soul_torch` |
| 가문비나무 문 | 29/150 (약 0.193333333) | `minecraft:spruce_door` |
| 가문비나무 판자 | 0.01 | `minecraft:spruce_planks` |
| 돌 도끼 | 0.03 | `minecraft:stone_axe` |
| 돌 괭이 | 0.03 | `minecraft:stone_hoe` |
| 돌 곡괭이 | 0.03 | `minecraft:stone_pickaxe` |
| 돌 삽 | 0.03 | `minecraft:stone_shovel` |
| 돌 창 | 0.03 | `minecraft:stone_spear` |
| 돌 검 | 0.03 | `minecraft:stone_sword` |
| 설탕 | 0.08 | `minecraft:sugar` |
| 차광 유리 | 0.03 | `minecraft:tinted_glass` |
| 횃불 | 0.06 | `minecraft:torch` |
| 열대어 | 0.05 | `minecraft:tropical_fish` |
| 뒤틀린 문 | 29/150 (약 0.193333333) | `minecraft:warped_door` |
| 뒤틀린 판자 | 0.01 | `minecraft:warped_planks` |
| 밀 | 0.025 | `minecraft:wheat` |
| 흰색 색유리 | 0.03 | `minecraft:white_stained_glass` |
| 흰색 색유리판 | 0.03 | `minecraft:white_stained_glass_pane` |
| 들꽃 | 0 | `minecraft:wildflowers` |
| 나무 창 | 0.002 | `minecraft:wooden_spear` |
| 노란색 색유리 | 0.03 | `minecraft:yellow_stained_glass` |
| 노란색 색유리판 | 0.03 | `minecraft:yellow_stained_glass_pane` |
| 아카시아나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:acacia_record_shelf` |
| 잿가루 | 0.03 | `primitive_survival:ash` |
| 아틀라틀 | 0.002 | `primitive_survival:atlatl` |
| 오록스 뿔 | 0.6 | `primitive_survival:aurochs_horn` |
| 대나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:bamboo_record_shelf` |
| 현무암 돌멩이 | 0.002 | `primitive_survival:basalt_pebble` |
| 밀랍 조각 | 0.01 | `primitive_survival:beeswax_piece` |
| 풀무 | 0.3 | `primitive_survival:bellows` |
| 자작나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:birch_record_shelf` |
| 볼라 | 0.036 | `primitive_survival:bola` |
| 뼈 낚시바늘 | 0.03 | `primitive_survival:bone_fishing_hook` |
| 보우드릴 | 0.064 | `primitive_survival:bow_drill` |
| 중간 나뭇가지 | 0.002 | `primitive_survival:branch` |
| 황동 흉갑 | 1.4 | `primitive_survival:brass_chestplate` |
| 황동 각반 | 0.7 | `primitive_survival:brass_greaves` |
| 황동 투구 | 0.875 | `primitive_survival:brass_helmet` |
| 황동 주괴 | 0.7 | `primitive_survival:brass_ingot` |
| 황동 조각 | 7/90 (약 0.077777777) | `primitive_survival:brass_nugget` |
| 황동 판 | 0.175 | `primitive_survival:brass_plate` |
| 빵 반죽 | 0.025 | `primitive_survival:bread_dough` |
| 청동 도끼 | 1.65 | `primitive_survival:bronze_axe` |
| 청동 도끼 머리 | 1.65 | `primitive_survival:bronze_axe_head` |
| 청동 흉갑 | 1.1 | `primitive_survival:bronze_chestplate` |
| 청동 낚시바늘 | 11/180 (약 0.061111111) | `primitive_survival:bronze_fishing_hook` |
| 청동 각반 | 0.55 | `primitive_survival:bronze_greaves` |
| 청동 투구 | 0.6875 | `primitive_survival:bronze_helmet` |
| 청동 주괴 | 0.55 | `primitive_survival:bronze_ingot` |
| 투창 (청동 창) | 0.55 | `primitive_survival:bronze_javelin` |
| 청동 단검 | 1.1 | `primitive_survival:bronze_knife` |
| 청동 랜턴 | 313/750 (약 0.417333333) | `primitive_survival:bronze_lantern` |
| 청동 장검 | 1.65 | `primitive_survival:bronze_longsword` |
| 청동 조각 | 11/180 (약 0.061111111) | `primitive_survival:bronze_nugget` |
| 청동 판 | 0.1375 | `primitive_survival:bronze_plate` |
| 청동 삽 | 1.1 | `primitive_survival:bronze_shovel` |
| 청동 삽 머리 | 1.1 | `primitive_survival:bronze_shovel_head` |
| 청동 창 | 0.55 | `primitive_survival:bronze_spear` |
| 청동 창촉 | 0.55 | `primitive_survival:bronze_spear_head` |
| 모닥불 | 0.016 | `primitive_survival:campfire` |
| 주석석 | 1/18 (약 0.055555555) | `primitive_survival:cassiterite` |
| 벚나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:cherry_record_shelf` |
| 처트 박편 | 0.001 | `primitive_survival:chert_flake` |
| 처트 돌멩이 | 0.002 | `primitive_survival:chert_pebble` |
| 시가 | 0.06 | `primitive_survival:cigar` |
| 굽지 않은 점토그릇 | 0.03 | `primitive_survival:clay_bowl` |
| 점토 파이프 | 0.04 | `primitive_survival:clay_pipe` |
| 굽지 않은 토기 | 0.05 | `primitive_survival:clay_pot` |
| 점토판 | 0.04 | `primitive_survival:clay_tablet` |
| 코카나무 원목 | 0.04 | `primitive_survival:coca_log` |
| 코카나무 판자 | 0.01 | `primitive_survival:coca_planks` |
| 코카나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:coca_record_shelf` |
| 동전 주조틀 | 0.04 | `primitive_survival:coin_mold` |
| 구운 갈색 버섯 | 0.01 | `primitive_survival:cooked_brown_mushroom` |
| 구운 달걀 | 0.01 | `primitive_survival:cooked_egg` |
| 구운 야생 고기 | 0.05 | `primitive_survival:cooked_game_meat` |
| 구운 복어 | 0.05 | `primitive_survival:cooked_pufferfish` |
| 구운 빨간 버섯 | 0.01 | `primitive_survival:cooked_red_mushroom` |
| 구운 해삼 | 0.01 | `primitive_survival:cooked_sea_pickle` |
| 구운 해산물 고기 | 0.05 | `primitive_survival:cooked_seafood_meat` |
| 구운 열대어 | 0.05 | `primitive_survival:cooked_tropical_fish` |
| 구운 사슴고기 | 0.05 | `primitive_survival:cooked_venison` |
| 구리 판 | 0.125 | `primitive_survival:copper_plate` |
| 술 증류기 | 0.75 | `primitive_survival:copper_still` |
| 위조금화 | 1 | `primitive_survival:counterfeit_gold_coin` |
| 진홍빛 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:crimson_record_shelf` |
| 통나무 급수통 | 0.04 | `primitive_survival:crimson_stem_trough` |
| 짙은 참나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:dark_oak_record_shelf` |
| 말린 해초 | 0.01 | `primitive_survival:dried_seagrass` |
| 말린 담뱃잎 | 0.01 | `primitive_survival:dried_tobacco_leaf` |
| 불씨 | 0 | `primitive_survival:ember` |
| 에머밀 맥주 | 0.8 | `primitive_survival:emmer_beer` |
| 에머밀 가루 | 0.025 | `primitive_survival:emmer_flour` |
| 에머밀 | 0.025 | `primitive_survival:emmer_grain` |
| 에머밀 맥아 | 0.025 | `primitive_survival:emmer_malt` |
| 에머밀 맥즙 | 0.025 | `primitive_survival:emmer_wort` |
| 식물 섬유 침대 | 0.11 | `primitive_survival:fiber_bed` |
| 물을 담은 토기 | 0.05 | `primitive_survival:filled_pot` |
| 고운 사암 | 0.15 | `primitive_survival:fine_sandstone` |
| 화염병 | 91/1500 (약 0.060666666) | `primitive_survival:fire_bottle` |
| 투창 (끝을 태운 나무 창) | 0.184 | `primitive_survival:fire_hardened_javelin` |
| 끝을 태운 나무 창 | 0.002 | `primitive_survival:fire_hardened_spear` |
| 점토그릇 | 0.03 | `primitive_survival:fired_bowl` |
| 구운 토기 | 0.05 | `primitive_survival:fired_pot` |
| 부표 | 0.023 | `primitive_survival:fishing_float` |
| 방연석 | 1/18 (약 0.055555555) | `primitive_survival:galena` |
| 야생 고기 | 0.05 | `primitive_survival:game_meat` |
| 유리 원료 | 31/1500 (약 0.020666666) | `primitive_survival:glass_batch` |
| 금 도끼 | 27 | `primitive_survival:gold_axe` |
| 금 팔찌 | 8 | `primitive_survival:gold_bracelet` |
| 금화 | 1 | `primitive_survival:gold_coin` |
| 금 각반 | 9 | `primitive_survival:gold_greaves` |
| 금 장검 | 27 | `primitive_survival:gold_longsword` |
| 금 판 | 2.25 | `primitive_survival:gold_plate` |
| 금 창 | 9 | `primitive_survival:gold_spear` |
| 화강암 돌멩이 | 0.002 | `primitive_survival:granite_pebble` |
| 그리즐리 모자 | 0.07 | `primitive_survival:grizzly_hat` |
| 암염 가루 | 0.075 | `primitive_survival:halite` |
| 적철석 | 2/15 (약 0.133333333) | `primitive_survival:hematite` |
| 적철석 가루 | 2/15 (약 0.133333333) | `primitive_survival:hematite_powder` |
| 꿀이 든 벌집 조각 | 0.02 | `primitive_survival:honeycomb_piece` |
| 각궁 | 1.29 | `primitive_survival:horn_bow` |
| 혼펠스 박편 | 0.001 | `primitive_survival:hornfels_flake` |
| 혼펠스 돌멩이 | 0.002 | `primitive_survival:hornfels_pebble` |
| 철 도끼 머리 | 3.6 | `primitive_survival:iron_axe_head` |
| 괴련철 | 1.2 | `primitive_survival:iron_bloom` |
| 철 낚시바늘 | 2/15 (약 0.133333333) | `primitive_survival:iron_fishing_hook` |
| 철 각반 | 2.4 | `primitive_survival:iron_greaves` |
| 철망치 | 2.4 | `primitive_survival:iron_hammer` |
| 철 망치 머리 | 2.4 | `primitive_survival:iron_hammer_head` |
| 투창 (철 창) | 1.2 | `primitive_survival:iron_javelin` |
| 철단검 | 1.2 | `primitive_survival:iron_knife` |
| 철 단검날 | 1.2 | `primitive_survival:iron_knife_blade` |
| 철 장검 | 3.6 | `primitive_survival:iron_longsword` |
| 철 곡괭이 머리 | 3.6 | `primitive_survival:iron_pickaxe_head` |
| 철조각 | 2/15 (약 0.133333333) | `primitive_survival:iron_piece` |
| 철 판 | 0.6 | `primitive_survival:iron_plate` |
| 사철 | 2/15 (약 0.133333333) | `primitive_survival:iron_sand` |
| 철 삽 머리 | 2.4 | `primitive_survival:iron_shovel_head` |
| 철 창촉 | 1.2 | `primitive_survival:iron_spear_head` |
| 정글나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:jungle_record_shelf` |
| 큰 화덕 | 0.08 | `primitive_survival:large_hearth` |
| 납 주괴 | 0.5 | `primitive_survival:lead_ingot` |
| 납 조각 | 1/18 (약 0.055555555) | `primitive_survival:lead_nugget` |
| 납 판 | 0.125 | `primitive_survival:lead_plate` |
| 석회암 돌멩이 | 0.002 | `primitive_survival:limestone_pebble` |
| 석회 가루 | 0.002 | `primitive_survival:limestone_powder` |
| 활 (주목 나뭇가지) | 1.03 | `primitive_survival:longbow` |
| 맹그로브나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:mangrove_record_shelf` |
| 벌꿀주 | 0.8 | `primitive_survival:mead` |
| 수은 병 | 23/750 (약 0.030666666) | `primitive_survival:mercury_bottle` |
| 금속 증류기 | 0.11 | `primitive_survival:metal_distiller` |
| 금속 못 | 1/30 (약 0.033333333) | `primitive_survival:metal_nail` |
| 운철 | 1600 | `primitive_survival:meteoric_iron` |
| 운철 흉갑 | 800 | `primitive_survival:meteoric_iron_chestplate` |
| 운철 덩어리 | 100 | `primitive_survival:meteoric_iron_chunk` |
| 운철 각반 | 400 | `primitive_survival:meteoric_iron_greaves` |
| 운철 투구 | 500 | `primitive_survival:meteoric_iron_helmet` |
| 운철 단검 | 100 | `primitive_survival:meteoric_iron_knife` |
| 운철 단검 날 | 100 | `primitive_survival:meteoric_iron_knife_blade` |
| 운철 장검 | 200 | `primitive_survival:meteoric_iron_longsword` |
| 운철 장검 날 | 200 | `primitive_survival:meteoric_iron_longsword_blade` |
| 네더 화염병 | 60061/1500 (약 40.040666666) | `primitive_survival:nether_flask` |
| 네더라이트 도끼 머리 | 360 | `primitive_survival:netherite_axe_head` |
| 구형 네더라이트 바늘 | 40/3 (약 13.333333333) | `primitive_survival:netherite_fishing_hook` |
| 네더라이트 망치 | 240 | `primitive_survival:netherite_hammer` |
| 네더라이트 망치 머리 | 240 | `primitive_survival:netherite_hammer_head` |
| 투창 (네더라이트 창) | 120 | `primitive_survival:netherite_javelin` |
| 네더라이트 단검 | 120 | `primitive_survival:netherite_knife` |
| 네더라이트 단검날 | 120 | `primitive_survival:netherite_knife_blade` |
| 네더라이트 장검 | 360 | `primitive_survival:netherite_longsword` |
| 네더라이트 조각 | 40/3 (약 13.333333333) | `primitive_survival:netherite_nugget` |
| 네더라이트 곡괭이 머리 | 360 | `primitive_survival:netherite_pickaxe_head` |
| 네더라이트 판 | 30 | `primitive_survival:netherite_plate` |
| 네더라이트 삽 머리 | 240 | `primitive_survival:netherite_shovel_head` |
| 네더라이트 창촉 | 120 | `primitive_survival:netherite_spear_head` |
| 주정 | 0.12 | `primitive_survival:neutral_spirit` |
| 참나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:oak_record_shelf` |
| 흑요석 | 0.01 | `primitive_survival:obsidian` |
| 흑요석 도끼 | 0.03 | `primitive_survival:obsidian_axe` |
| 흑요석 박편 | 0.001 | `primitive_survival:obsidian_flake` |
| 투창 (흑요석 창) | 0.03 | `primitive_survival:obsidian_javelin` |
| 흑요석 단검 | 0.03 | `primitive_survival:obsidian_knife` |
| 흑요석 돌멩이 | 0.002 | `primitive_survival:obsidian_pebble` |
| 흑요석 창 | 0.03 | `primitive_survival:obsidian_spear` |
| 물감 | 0.011 | `primitive_survival:paint` |
| 물감판 | 0.08 | `primitive_survival:paint_box` |
| 붓 | 0.072 | `primitive_survival:paintbrush` |
| 창백한 참나무 기록 보관대 | 1/15 (약 0.066666666) | `primitive_survival:pale_oak_record_shelf` |
| 판다 모자 | 0.07 | `primitive_survival:panda_hat` |
| 소나무 원목 | 0.04 | `primitive_survival:pine_log` |
| 소나무 판자 | 0.01 | `primitive_survival:pine_planks` |
| 소나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:pine_record_shelf` |
| 사금 | 1 | `primitive_survival:placer_gold` |
| 식물 섬유 | 0.01 | `primitive_survival:plant_fiber` |
| 독화살 | 0.09925 | `primitive_survival:poison_arrow` |
| 독이 담긴 점토 그릇 | 0.08 | `primitive_survival:poison_bowl` |
| 북극곰 모자 | 0.07 | `primitive_survival:polar_bear_hat` |
| 포플러나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:poplar_record_shelf` |
| 판자 방패 | 29/300 (약 0.096666666) | `primitive_survival:primitive_shield` |
| 규암 박편 | 0.001 | `primitive_survival:quartzite_flake` |
| 규암 돌멩이 | 0.002 | `primitive_survival:quartzite_pebble` |
| 붉은여우 모피 모자 | 0.07 | `primitive_survival:red_fox_hat` |
| 붉은 사암 돌멩이 | 0.002 | `primitive_survival:red_sandstone_pebble` |
| 정제 밀랍 조각 | 0.01 | `primitive_survival:refined_beeswax_piece` |
| 송진 | 0.06 | `primitive_survival:resin` |
| 담금주 (약재 별도) | 0.12 | `primitive_survival:restorative_liquor` |
| 구운 고추 | 0.01 | `primitive_survival:roasted_chili` |
| 구운 코코아 콩 | 0.01 | `primitive_survival:roasted_cocoa_beans` |
| 구운 에머밀 | 0.025 | `primitive_survival:roasted_emmer` |
| 구운 호박 | 1/900 (약 0.001111111) | `primitive_survival:roasted_pumpkin` |
| 구운 해바라기 씨 | 0.03 | `primitive_survival:roasted_sunflower_seeds` |
| 밧줄 | 0.03 | `primitive_survival:rope` |
| 석류석 원석 | 8 | `primitive_survival:rough_garnet` |
| 오팔 원석 | 12 | `primitive_survival:rough_opal` |
| 루비 원석 | 12 | `primitive_survival:rough_ruby` |
| 사파이어 원석 | 12 | `primitive_survival:rough_sapphire` |
| 사철 분리기 | 0.03 | `primitive_survival:sand_separator` |
| 사암 돌멩이 | 0.002 | `primitive_survival:sandstone_pebble` |
| 냄새 차단제 | 0.0055 | `primitive_survival:scent_masking` |
| 해산물 고기 | 0.05 | `primitive_survival:seafood_meat` |
| 셰일 돌멩이 | 0.002 | `primitive_survival:shale_pebble` |
| 은여우 모피 모자 | 0.07 | `primitive_survival:silver_fox_hat` |
| 작은 나뭇가지 | 0.002 | `primitive_survival:small_branch` |
| 작은 화덕 | 0.08 | `primitive_survival:small_hearth` |
| 북극여우 모피 모자 | 0.07 | `primitive_survival:snow_fox_hat` |
| 섬아연석 | 1/18 (약 0.055555555) | `primitive_survival:sphalerite` |
| 발아 에머밀 | 0.025 | `primitive_survival:sprouted_emmer` |
| 가문비나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:spruce_record_shelf` |
| 스튜 | 0.01 | `primitive_survival:stew` |
| 담금주 (약재 별도) | 0.12 | `primitive_survival:stimulant_liquor` |
| 화살 | 0.093 | `primitive_survival:stone_arrow` |
| 돌도끼 | 0.03 | `primitive_survival:stone_axe` |
| 돌 망치 | 0.03 | `primitive_survival:stone_hammer` |
| 투창 (돌 창) | 0.03 | `primitive_survival:stone_javelin` |
| 돌단검 | 0.03 | `primitive_survival:stone_knife` |
| 등잔 | 0.032 | `primitive_survival:stone_lamp` |
| 돌멩이 | 0.002 | `primitive_survival:stone_pebble` |
| 돌 창 | 0.03 | `primitive_survival:stone_spear` |
| 껍질 벗긴 코카나무 원목 | 0.04 | `primitive_survival:stripped_coca_log` |
| 껍질 벗긴 소나무 원목 | 0.04 | `primitive_survival:stripped_pine_log` |
| 껍질 벗긴 차나무 원목 | 0.04 | `primitive_survival:stripped_tea_log` |
| 껍질 벗긴 주목나무 원목 | 0.04 | `primitive_survival:stripped_yew_log` |
| 사탕수수즙이 담긴 점토 그릇 | 0.11 | `primitive_survival:sugar_cane_juice_bowl` |
| 유황 | 0.0025 | `primitive_survival:sulfur` |
| 해바라기 씨 | 0.03 | `primitive_survival:sunflower_seeds` |
| 차나무 원목 | 0.04 | `primitive_survival:tea_log` |
| 차나무 판자 | 0.01 | `primitive_survival:tea_planks` |
| 차나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:tea_record_shelf` |
| 큰 나뭇가지 | 0.002 | `primitive_survival:thick_branch` |
| 호랑이 모자 | 0.07 | `primitive_survival:tiger_hat` |
| 주석 주괴 | 0.5 | `primitive_survival:tin_ingot` |
| 주석 조각 | 1/18 (약 0.055555555) | `primitive_survival:tin_nugget` |
| 주석 판 | 0.125 | `primitive_survival:tin_plate` |
| 담뱃잎 가루 | 0.01 | `primitive_survival:tobacco_powder` |
| 원시 횃불 | 0.042 | `primitive_survival:torch` |
| 궁극의 물약 (약재 별도) | 0.12 | `primitive_survival:ultimate_potion` |
| 굽지 않은 점토 파이프 | 0.04 | `primitive_survival:unfired_clay_pipe` |
| 굽지 않은 동전 주조틀 | 0.04 | `primitive_survival:unfired_coin_mold` |
| 굽지 않은 큰 토기 | 0.07 | `primitive_survival:unfired_large_pot` |
| 굽지 않은 물감판 | 0.08 | `primitive_survival:unfired_paint_palette` |
| 굽지 않은 사철 분리기 | 0.03 | `primitive_survival:unfired_sand_separator` |
| 불 붙이지 않은 횃불 | 0.042 | `primitive_survival:unlit_torch` |
| 사슴고기 | 0.05 | `primitive_survival:venison` |
| 구리 녹청 | 0.25 | `primitive_survival:verdigris` |
| 뒤틀린 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:warped_record_shelf` |
| 통나무 급수통 | 0.04 | `primitive_survival:warped_stem_trough` |
| 물이 담긴 점토그릇 | 0.03 | `primitive_survival:water_clay_bowl` |
| 숫돌 | 0.15 | `primitive_survival:whetstone` |
| 백호 모자 | 0.07 | `primitive_survival:white_tiger_hat` |
| 버드나무 원목 | 0.04 | `primitive_survival:willow_log` |
| 버드나무 판자 | 0.01 | `primitive_survival:willow_planks` |
| 버드나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:willow_record_shelf` |
| 투창 (나무 창) | 0.184 | `primitive_survival:wooden_javelin` |
| 주목나뭇가지 | 1 | `primitive_survival:yew_branch` |
| 주목나무 원목 | 0.04 | `primitive_survival:yew_log` |
| 주목나무 판자 | 0.01 | `primitive_survival:yew_planks` |
| 주목나무 기록 보관대 | 19/150 (약 0.126666666) | `primitive_survival:yew_record_shelf` |
| 아연 주괴 | 0.5 | `primitive_survival:zinc_ingot` |
| 아연 조각 | 1/18 (약 0.055555555) | `primitive_survival:zinc_nugget` |
| 아연 판 | 0.125 | `primitive_survival:zinc_plate` |
