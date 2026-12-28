"""User's 0.26.1 price schedule and actual consumed-metal costs; no crafting or equipment-stat edits."""
from pathlib import Path
from fractions import Fraction as F
import json,sys
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/data/primitive_survival';P='primitive_survival:';M='minecraft:'
VERSION=next(line.split('=',1)[1] for line in (R/'gradle.properties').read_text().splitlines() if line.startswith('version='))
POT_ALCOHOL_NOTE='토기에 담긴 완성 에머밀 맥주·벌꿀주·사탕수수주는 각각 2골드다. 물·발효 중·식초 단계는 이 가격을 적용하지 않는다.'
FREE_DECORATIONS={
 'pink_petals':'분홍 꽃잎', 'wildflowers':'들꽃', 'dandelion':'민들레', 'poppy':'양귀비',
 'azure_bluet':'선애기별꽃', 'oxeye_daisy':'데이지', 'cornflower':'수레국화',
 'lilac':'라일락', 'rose_bush':'장미 덤불', 'peony':'모란', 'moss_carpet':'이끼 바닥',
}
# Previously listed prices stay fixed unless the user explicitly replaced their category.
FIXED={P+'gold_coin':1,P+'counterfeit_gold_coin':1,P+'rope':.1,P+'resin':.2,P+'fired_pot':.2,P+'fired_bowl':.2,P+'halite':.25,P+'ash':.1,
 P+'stone_knife':.2,P+'stone_spear':.2,P+'stone_axe':.2,P+'stone_hammer':.2,P+'stone_javelin':.2,P+'iron_knife':8,P+'torch':.2,
 P+'sunflower_seeds':.1,P+'game_meat':.2,P+'cooked_game_meat':.25,P+'seafood_meat':.2,P+'cooked_seafood_meat':.25,
 M+'wheat':.15,M+'carrot':.15,M+'apple':.25,M+'leather':.2,M+'bone':.1,M+'feather':.15,
 M+'saddle':.5,P+'longbow':1.2,P+'horn_bow':4.5,M+'bow':.5,P+'stone_arrow':.65,P+'poison_arrow':.7,P+'aurochs_horn':2,P+'yew_branch':1,
 P+'bone_fishing_hook':.1,P+'fishing_float':.15,
 P+'willow_planks':.1,P+'yew_planks':.1,P+'yew_log':.1,P+'bronze_longsword':10,P+'iron_longsword':16,
 '#minecraft:planks':.1,'#minecraft:logs':.1}
for name in ['beef','porkchop','mutton','chicken','rabbit','cod','salmon','tropical_fish','pufferfish']:FIXED[M+name]=.2
for name in ['beef','porkchop','mutton','chicken','rabbit','cod','salmon']:FIXED[M+'cooked_'+name]=.25
for name in ['sword','shovel','pickaxe','axe','hoe','spear']:FIXED[M+'stone_'+name]=.2
for name in ['torch','soul_torch']:FIXED[M+name]=.2
for name in ['pine_log','tea_log','coca_log','willow_log','yew_log','pine_planks','willow_planks','yew_planks','tea_planks','coca_planks']:FIXED[P+name]=.1
for name in ['glass','tinted_glass','glass_pane','glass_bottle']:FIXED[M+name]=.1
for color in ['white','orange','magenta','light_blue','yellow','lime','pink','gray','light_gray','cyan','purple','blue','brown','green','red','black']:
 for suffix in ['_stained_glass','_stained_glass_pane']:FIXED[M+color+suffix]=.1
# Same geological profile -> same price. Diamond has very few deep attempts/no surface exposure.
for name,rough in [('garnet',8),('ruby',12),('sapphire',12),('opal',12)]:
 FIXED[P+'rough_'+name]=rough
FIXED.update({M+'quartz':.5,M+'lapis_lazuli':.75,M+'amethyst_shard':4,M+'emerald':20,M+'diamond':40})
PEBBLES=['chert','shale','granite','quartzite','stone','basalt','hornfels','limestone','sandstone','red_sandstone','obsidian']
for name in PEBBLES:FIXED[P+name+'_pebble']=.005
for name in ['small_branch','branch','thick_branch']:FIXED[P+name]=.005
FIXED[M+'bamboo']=FIXED[P+'branch']
FIXED.update({M+name:0 for name in FREE_DECORATIONS})
FIXED.update({M+'leaf_litter':0,P+'ember':0,P+'mead':2,P+'emmer_beer':2,P+'neutral_spirit':3,P+'mercury_bottle':2,P+'whetstone':1,P+'stimulant_liquor':3,P+'restorative_liquor':3,P+'ultimate_potion':3})
OBSIDIAN={'obsidian_knife':'stone_knife','obsidian_axe':'stone_axe','obsidian_spear':'stone_spear','obsidian_javelin':'stone_javelin','obsidian_flake':'chert_flake'}
METALS={M+'copper_ingot':2,M+'iron_ingot':4,M+'gold_ingot':9,P+'tin_ingot':2,P+'zinc_ingot':2,P+'lead_ingot':2,P+'bronze_ingot':4,P+'brass_ingot':3,P+'meteoric_iron_chunk':100}
ROOTS=['iron','copper','gold','tin','zinc','lead','bronze','brass']
# Preserve the metal in previously crafted blocks after their recipes are withdrawn.
LEGACY_NAILS={M+'pale_oak_door':4,P+'pale_oak_record_shelf':2}
# No crafting outputs for piglin loot. Use the metal quantities of the matching bronze tools.
PIGLIN_GOLD_INGOTS = {P+'gold_axe':3, P+'gold_longsword':3, P+'gold_spear':1}

def metal_candidate(key):
 # The vanilla lead is a leather leash, not the metal lead.
 return key != M+'lead' and any(root in key.split(':')[-1] for root in ROOTS)

def build():
 units={k:F(v) for k,v in METALS.items()};basis={k:'금속 기준 단가' for k in units}
 # Native26.3 spear consumes one ingot (VanillaRecipeProvider), and remains obtainable in trader equipment.
 units[M+'iron_spear']=F(4);basis[M+'iron_spear']='철 주괴1'
 rows=[]
 for path in sorted((D/'hand_recipes').rglob('*.json')):
  row=json.loads(path.read_text(encoding='utf8'));out=row['result']['item'];mats=row.get('materials',[])
  if row.get('operation') or 'netherite' in out or any(m.get('item')==out for m in mats):continue
  if any('item' not in m and 'tag' not in m for m in mats):continue
  # Wood tags still contribute no metal cost; do not discard a whole nail recipe because its wood is tagged.
  mats=[{'item':m.get('item','#'+m.get('tag','')),'count':m['count']} for m in mats]
  rows.append((path.relative_to(D).as_posix(),row,out,mats))
 for _ in range(30):
  changed=False
  for name,row,out,mats in rows:
   count=row['result'].get('count',1)
   # Reverse one-material metal refining, e.g. one bloom -> one iron ingot.
   if len(mats)==1 and out in units:
    m=mats[0];key=m['item']
    if not key.startswith('#') and key not in units and metal_candidate(key):
     units[key]=units[out]*count/m['count'];basis[key]=name+' (역산)';changed=True
   known=[m for m in mats if m['item'] in units]
   unresolved=[m for m in mats if m['item'] not in units and metal_candidate(m['item'])]
   if known and not unresolved and out not in units:
    units[out]=sum((units[m['item']]*m['count'] for m in known),F())/count;basis[out]=name;changed=True
  if not changed:break
 for item,nails in LEGACY_NAILS.items():
  units[item]=units[P+'metal_nail']*nails;basis[item]='기존 물건의 금속 성분'
 for item,ingots in PIGLIN_GOLD_INGOTS.items():
  units[item]=units[M+'gold_ingot']*ingots;basis[item]='피글린 노획품 금 함량'
 values={**{k:float(v) for k,v in units.items()},**FIXED}
 values[P+'placer_gold']=values[M+'gold_nugget'];values[P+'iron_sand']=values[M+'iron_nugget']
 for name in ['stimulant_liquor','restorative_liquor','ultimate_potion']:values[P+name]=values[P+'neutral_spirit']
 for obsidian,stone in OBSIDIAN.items():values[P+obsidian]=float(F(str(values.get(P+stone,.05)))*F(3,2))
 return dict(sorted(values.items())),units,basis
# Exact recipe composition in fragment units; this is separate from barter markup/legacy prices.
FRAGMENTS={M+'copper_ingot':M+'copper_nugget',M+'iron_ingot':M+'iron_nugget',M+'gold_ingot':M+'gold_nugget',**{P+n+'_ingot':P+n+'_nugget' for n in ['tin','zinc','lead','bronze','brass']},P+'meteoric_iron_chunk':P+'meteoric_iron_chunk'}
def metal_content():
 contents={root:{fragment:F(1 if root==fragment else 9)} for root,fragment in FRAGMENTS.items()}
 contents.update({fragment:{fragment:F(1)} for fragment in FRAGMENTS.values()})
 contents[M+'iron_spear']={M+'iron_nugget':F(9)}
 for item,ingots in PIGLIN_GOLD_INGOTS.items():
  contents[item]={M+'gold_nugget':F(9*ingots)}
 rows=[]
 for path in sorted((D/'hand_recipes').rglob('*.json')):
  row=json.loads(path.read_text(encoding='utf8'));out=row['result']['item'];mats=row.get('materials',[])
  if row.get('operation') or 'netherite' in out or any(m.get('item')==out for m in mats):continue
  if any('item' not in m and 'tag' not in m for m in mats):continue
  rows.append((out,row['result'].get('count',1),mats))
 for _ in range(30):
  changed=False
  for out,count,mats in rows:
   if len(mats)==1 and out in contents and (key:=mats[0].get('item')) and key not in contents and metal_candidate(key):
    contents[key]={f:v*count/mats[0]['count'] for f,v in contents[out].items()};changed=True
   known=[m for m in mats if m.get('item') in contents]
   unresolved=[m for m in mats if m.get('item') not in contents and metal_candidate(m.get('item',''))]
   if known and not unresolved and out not in contents:
    total={}
    for m in known:
     for fragment,v in contents[m['item']].items():total[fragment]=total.get(fragment,F())+v*m['count']/count
    contents[out]=total;changed=True
  if not changed:break
 for item,nails in LEGACY_NAILS.items():
  contents[item]={fragment:amount*nails for fragment,amount in contents[P+'metal_nail'].items()}
 return {item:{fragment:{'numerator':amount.numerator,'denominator':amount.denominator} for fragment,amount in sorted(parts.items())} for item,parts in sorted(contents.items())}

def main():
 values,units,basis=build();p=D/'settlements/values.json';check='--check' in sys.argv
 if check:assert json.loads(p.read_text(encoding='utf8'))==values,'Trade values differ from declared prices / actual metal recipes'
 else:p.write_text(json.dumps(values,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
 composition=metal_content();p=D/'settlements/metal_content.json'
 if check:assert json.loads(p.read_text(encoding='utf8'))==composition,'Metal composition is stale'
 else:p.write_text(json.dumps(composition,indent=2)+'\n',encoding='utf8')
 doc=guide(values,units,basis);p=R/'TRADE_VALUES.ko.md'
 if check:assert p.read_text(encoding='utf8')==doc,'Trade guide is stale'
 else:p.write_text(doc,encoding='utf8')
 grouped=grouped_guide(values,doc);p=R/'TRADE_VALUES_GROUPED.ko.md'
 if check:assert p.read_text(encoding='utf8')==grouped,'Grouped trade guide is stale'
 else:p.write_text(grouped,encoding='utf8')
 print('TRADE_VALUES_OK',len(values),'explicit item/tag prices; metal costs account for actual result count; etched gear adds50 at runtime')
def number(v):
 f=F(v).limit_denominator(1000000)
 return str(f.numerator) if f.denominator==1 else f'{float(f):.6f}'.rstrip('0').rstrip('.')
def fishing_prices(values):
 body=values[P+'thick_branch']+values[P+'rope']
 bone=number(body+values[P+'bone_fishing_hook'])
 bronze=number(body+values[P+'bronze_fishing_hook'])
 iron=number(body+values[P+'iron_fishing_hook']+.05)
 float_price=number(values[P+'fishing_float'])
 sinker=number(values[P+'lead_nugget'])
 return ['## 낚싯대','',
  f'새 낚싯대의 기본값은 뼈 바늘(내구도 32) {bone}, 청동 바늘(64) {bronze}, 철 바늘(96) {iron}골드다. 큰 나뭇가지·밧줄·바늘의 값을 합하며 내구도가 더 높은 철 바늘형에는 0.05골드를 더한다. 개정 전 낚싯대도 저장된 최대 내구도로 판정한다.',
  f'장착한 부표는 {float_price}, 봉돌은 {sinker}골드를 더한다. 두 부착물을 달면 두 값을 합한다. 마지막에 기존 남은 내구도 비율을 적용한다.','']
def guide(values,units,basis):
 lines=[f'# 거래 가치 기준표 — {VERSION}','', '금화1개=가치1. 아래는 개당 기본값이며 부족민·창백한 부족민·떠돌이 상인이 함께 사용한다. 게임 화면에는 물품별 가격을 표시하지 않는다. 일반 부족민과 창백한 부족민의 가격은 귀속 어금니 수에 비례해 정가에 가까워지며 128개부터 매입·판매 모두 100%다.','',
 '## 현재 채집물·술·흑요석 가격','', '| 개당 값 | 물품 |','|---:|---|',
 '| 0 | 대량 채집되는 장식용 꽃과 이끼 바닥, 낙엽, 불씨 |',
 '| 0.005 | 모든 돌멩이11종, 작은/중간/큰 나뭇가지, 대나무 |',
 '| 1 | 사금(금 조각과 동일), 숫돌 |',
 f'| {number(values[P+"iron_sand"])} | 사철(철 조각과 동일) |',
 '| 2 | 에머밀 맥주, 벌꿀주, 수은 병 |', '| 3 | 주정 |',
 '| 3 + 함유 약재 값 합계 | 각성주·회복주·궁극의 물약 |',
 '| 0.3 | 흑요석 단검·도끼·창·투창(같은 돌 도구의1.5배) |',
 '| 0.075 | 흑요석 박편(일반 박편0.05의1.5배) |','',
 POT_ALCOHOL_NOTE,'주목 나뭇가지는 기존1골드를 유지한다. 담금주는 실제 HERBAL_DOSE의 함유 약재마다 현재 약재 단가를 한 번씩 더한다. 약재당 0.05골드를 더해 궁극의 물약은 원시에서 3.30골드(6종), 고대에서 3.35골드(7종)다. 약재 없는 병은 주정 기본값3이다. 미지정 물건의 기본값0.05와 기존 매입/판매·명성 보정은 유지한다.','',
 '## 지정한 기본 가격','', '| 개당 값 | 물품 |','|---:|---|',
 '| 0.1 | 모든 판자·모든 원목(벗긴 원목/목재 포함), 유리·색유리·유리판, 유리병, 밧줄 |',
 '| 0.2 | 송진, 돌 단검·도끼·창·망치·돌 투창과 바닐라 돌 도구, 횃불, 가죽, 구운 토기, 모든 생고기·생선 |',
 '| 0.25 | 모든 구운 고기·구운 생선 |',
 '| 0.5 | 바닐라 활, 안장 |',
 f'| {number(values[P+"longbow"])} | 주목 나뭇가지로 만든 활 |',
 f'| {number(values[P+"horn_bow"])} | 각궁 |',
 f'| {number(values[P+"poison_arrow"])} | 독화살 |',
 f'| {number(values[P+"bone_fishing_hook"])} | 뼈 낚시바늘 |',
 f'| {number(values[P+"fishing_float"])} | 부표 |','',
 '원목·판자는 실제 아이템 태그로 종류 전체에 적용한다. 구운 토기는 `primitive_survival:fired_pot`이다. 생고기에는 사냥고기·소·돼지·양·닭·토끼, 생선에는 대구·연어·열대어·복어를 포함한다. 썩은 살점은 생고기로 분류하지 않는다.','',
 *fishing_prices(values),
 '## 보석 — 생성 희귀도를 반영한 책정','',
 '광맥 시도 수·노출 빈도·지하 제한을 기준으로 정한 게임 내 가격이다. 동일한 생성 규칙의 루비·사파이어·오팔은 같은 값이다. 루비·사파이어·석류석·오팔은 원석만 남기고 세공본은 제거했다. 기존 세공본은 같은 종류의 원석으로 전환된다.','',
 '| 종류 | 현재 기본값 | 근거 |','|---|---:|---|',
 '| 석영 | 0.5 | 비교적 흔한 광맥 |',f'| 청금석 | {number(values[M+"lapis_lazuli"])} | 비교적 흔한 광맥 |','| 자수정 조각 | 4 | 정동에서 얻는 보석 조각 |',
 '| 석류석 원석 | 8 | 추가 보석 중 노출이 상대적으로 흔함 |',
 '| 루비·사파이어·오팔 원석 | 12 | 석류석보다 드문 표면 노출 |',
 '| 에메랄드 | 20 | 더 적은 광맥 시도 |','| 다이아몬드 | 40 | 적은 지하 시도·표면 노출 없음·피복 제한 |','',
 '## 운철','', '| 물품 | 필요한 운철 덩어리 | 일반 | 무늬 처리 후 |','|---|---:|---:|---:|',
 '| 운철 덩어리 | 1 | 100 | — |',f'| 운철 단검 | 1 | {number(values[P+"meteoric_iron_knife"])} | {number(values[P+"meteoric_iron_knife"]+50)} |','| 운철 장검 | 2 | 200 | 250 |','| 운철 투구 | 5 | 500 | 550 |','| 운철 흉갑 | 8 | 800 | 850 |','',
 '무늬 처리는 실제 `METEORIC_ETCHED` 컴포넌트가 있는 운철 장비에만 +50이다. 이름·광택만 바꾼 물품에는 가산하지 않는다. 정제 전 운철1개는 덩어리16개가 나오므로1600이다.','',
 '## 금속 재료와 새로 책정한 제품','',
 '목록에 없던 금속 제품은 실제 소비한 금속값의 합÷완성 수량으로 계산했다. 도구 마모·연료·비금속 부재료·별도 공임은 가산하지 않는다. 기존에 가격이 있던 철 단검8·청동 장검10·철 장검16은 이번에 따로 변경하지 않았다.','',
 '| 금속 | 주괴 | 조각/너깃(1/9) | 판 | 투구 | 흉갑 |','|---|---:|---:|---:|---:|---:|']
 for n,ident in [('구리',M+'copper_ingot'),('주석',P+'tin_ingot'),('아연',P+'zinc_ingot'),('납',P+'lead_ingot'),('황동',P+'brass_ingot'),('청동',P+'bronze_ingot'),('철',M+'iron_ingot'),('금',M+'gold_ingot')]:
  v=METALS[ident];armor=n in ['황동','청동','철','금']
  metal=ident.split(':')[1].split('_')[0]
  gear=(M+('golden' if metal=='gold' else metal)) if metal in ('iron','gold') else P+metal
  lines.append('| '+n+' | '+number(v)+' | '+number(F(v,9))+' | '+number(units[P+metal+'_plate'])+' | '+(number(units[gear+'_helmet']) if armor else '—')+' | '+(number(units[gear+'_chestplate']) if armor else '—')+' |')
 lines+=['','| 제품 | 새 기본값 | 금속 계산 |','|---|---:|---|',
 f'| 청동 단검 | {number(values[P+"bronze_knife"])} | 청동 주괴2 |','| 청동 랜턴 | 2.666667 | 청동 너깃6=주괴2/3 |',f'| 술 증류기 | {number(values[P+"copper_still"])} | 구리 판6 |',
 '| 철 도끼·곡괭이/각 머리 | 12 | 철 주괴3 |','| 철 망치/망치 머리 | 8 | 철 주괴2 |','| 철 단검 날 | 4 | 철 주괴1 |',
 '| 철 창·철 투창 | 4 | 철 주괴1 |',f'| 금속 못 | {number(values[P+"metal_nail"])} | 철조각1에서4개·망치1마모 |',f'| 나무 문10종 | {number(values[M+"oak_door"])} | 금속 못4 |',f'| 나무 방패 | {number(values[P+"primitive_shield"])} | 금속 못2 |',
 f'| 괴련철 | {number(values[P+"iron_bloom"])} | 괴련철 1개에서 철 주괴 1개 |',f'| 작은 철 조각 | {number(values[P+"iron_piece"])} | 조각 9개에서 괴련철 1개 |','',
 '주석·아연·납 주괴는 구리와 같은2로 새 책정했다. 분수값은 표에서 소수6자리로 표시하지만 실제 판정은 반올림하지 않은 값으로 계산한다.','',
 '## 거래 판정','',
 '- 개체 성향 `t=floorMod(UUID.hashCode,13)/100`: 0~0.12, 같은 개체는 재접속해도 동일.',
 '- 플레이어 물품: `기본값 × 수량 × 내구도비율 × (0.92−t/2)` → 기본값의86~92%.',
 '- 상대 물품: `기본값 × 수량 × 내구도비율 × (1.05+t)` → 기본값의105~117%.',
 '- 고대 세계의 성체 피글린이 네더라이트 주조법 금판을 별도로 보유할 확률은 5%이며 기준가는 30골드다. 보루 상자에서는 10% 확률로 발견된다.', '- 창백한 부족민 중 약 5%가 네더 화염병 제작법 점토판을 판다. 기준가는 30골드다.', '- 제작법 점토판의 플레이어 재판매 가치와 재고 현금화 가치는 0골드다.',
 '- 일반 부족민과 창백한 부족민은 금화를 최대 64개 보유한다. 재고를 현금화할 때 기존 금화의 25%를 올림해 소비한다.',
 '- 금화·위조 금화는 개당1, 성향 보정 없음. 위조가 든 거래는 몇 개든 거래당35%로 한 번만 발각 판정.',
 '- 내구도 비율은 `max(0.02,1−손상/최대내구도)`. 무늬 처리 +50을 더한 장비 기본값 전체에 이 비율을 적용한다. 수명이 끝난 횃불은0.',
 '- 플레이어 제안값>0이면서 상대 요구값 이상이고 공간·거리·거래 상태가 유효하면 실제 물품을 동시에 교환한다. 제안하지 않은 금화 자동 사용/차액 자동 반환은 없다.',
 '- 마법부여·연마 강화·남은 조명 연료에는 추가 값이 없다. 위 규칙/목록에 없는 비금속 물품은 기존 기본값0.05.','',
 '## 용병 금속 장비 추가금','', '고용료는 기본50골드+흑요석 무기25골드+장착 금속 장비 함량 값이다. `metal_content.json`은 실제 제작법의 금속 조각 함량을 유리수로 보존한다. 주괴1=조각9이다. 철판1장은 조각9/2개분이며 철 투구5판은 조각45/2개분, 철 흉갑8판은 조각36개분, 철 각반4판은 조각18개분이다. 청동·황동·금은 판1장에 조각9/4개분, 투구5판에 조각45/4개분, 흉갑8판에 조각18개분이다. 운철은 운철 조각 자체를 기준으로 투구5/흉갑8개다. 각 조각의 위 기본 가격을 곱하고 기존 내구 비율/에칭+50을 반영한 금속 합계만 올림한다. 거래 성향·옛 완성품 고정 가격을 고용 금속 함량 값에 사용하지 않는다.','', '## 전체 명시 항목','',f'아이템/태그 {len(values)}항목. 태그 두 항목은 해당 종류 전체를 포함하며, 무늬 처리 +50은 별도 컴포넌트 판정이다.','', '| 물품/범위 | 개당 기본값 | 아이템/태그 ID |','|---|---:|---|']
 lang=json.loads((R/'src/main/resources/assets/primitive_survival/lang/ko_kr.json').read_text(encoding='utf8'))
 native={'gold_coin':'금화','counterfeit_gold_coin':'위조 금화','golden_helmet':'금 투구','golden_chestplate':'금 흉갑','iron_helmet':'철 투구','iron_chestplate':'철 흉갑',
 'glass':'유리','tinted_glass':'차광 유리','glass_pane':'유리판','glass_bottle':'유리병','leather':'가죽','bow':'활','saddle':'안장','torch':'횃불','soul_torch':'영혼 횃불',
 'bone':'뼈','feather':'깃털','wheat':'밀','carrot':'당근','apple':'사과','diamond':'다이아몬드','emerald':'에메랄드','quartz':'석영','amethyst_shard':'자수정 조각','lapis_lazuli':'청금석','leaf_litter':'낙엽',
 'beef':'소고기','porkchop':'돼지고기','mutton':'양고기','chicken':'닭고기','rabbit':'토끼고기','cod':'대구','salmon':'연어','tropical_fish':'열대어','pufferfish':'복어'}
 native.update(FREE_DECORATIONS)
 native['bamboo']='대나무'
 for name in ['beef','porkchop','mutton','chicken','rabbit','cod','salmon']:native['cooked_'+name]='구운 '+native[name]
 for material,ko in [('stone','돌'),('iron','철')]:
  for name,k in [('sword','검'),('shovel','삽'),('pickaxe','곡괭이'),('axe','도끼'),('hoe','괭이'),('spear','창')]:native[material+'_'+name]=ko+' '+k
 for color,ko in zip(['white','orange','magenta','light_blue','yellow','lime','pink','gray','light_gray','cyan','purple','blue','brown','green','red','black'],['흰색','주황색','자홍색','하늘색','노란색','연두색','분홍색','회색','연회색','청록색','보라색','파란색','갈색','초록색','빨간색','검은색']):
  native[color+'_stained_glass']=ko+' 색유리';native[color+'_stained_glass_pane']=ko+' 색유리판'
 for name,ko in [('gold','금'),('iron','철'),('copper','구리')]:
  native[name+'_ingot']=ko+' 주괴';native[name+'_nugget']=ko+' 조각'
 for name,ko in [('oak','참나무'),('spruce','가문비나무'),('birch','자작나무'),('jungle','정글나무'),('acacia','아카시아'),('dark_oak','짙은 참나무'),('mangrove','맹그로브'),('cherry','벚나무'),('pale_oak','창백한 참나무'),('poplar','포플러')]:native[name+'_door']=ko+' 문'
 for k,v in values.items():
  ns,name=k.lstrip('#').split(':');label='모든 판자' if k=='#minecraft:planks' else '모든 원목·목재' if k=='#minecraft:logs' else lang.get('item.'+ns+'.'+name,lang.get('block.'+ns+'.'+name,native.get(name,name)));label+= ' (약재 가격 별도)' if name in ['stimulant_liquor','restorative_liquor','ultimate_potion'] else ''
  if k==P+'longbow':label='활 (주목 나뭇가지로 제작)'
  lines.append(f'| {label} | {number(v)} | `{k}` |')
 return '\n'.join(lines)+'\n'
def grouped_guide(values,doc):
 labels={}
 for line in doc.splitlines():
  if line.startswith('| ') and ' | `' in line:
   parts=line.split(' | ')
   if len(parts)==3 and parts[-1].endswith('` |'):labels[parts[-1][1:-3]]=parts[0][2:]
 assert set(labels)==set(values), 'Every explicit item/tag must be labeled'
 groups={}
 for item,value in values.items():groups.setdefault(F(value).limit_denominator(1000000),[]).append((item,labels[item]))
 groups.setdefault(F(1,20),[]).append(('*','별도 가격 규칙이 없는 나머지 물건'))
 lines=[f'# 전체 물건 기본 가격표 — {VERSION}', '', f'금화1개=1골드. 새 물건1개당 기본값이며 같은 가격끼리 묶었다. 명시된 아이템/태그{len(values)}항목과 나머지 모든 물건의 기본값을 포함한다. 소수는6자리까지 표시하며 실제 계산은 원래 정밀도를 유지한다.', '', '| 기본값(골드) | 물건 |','|---:|---|']
 for value,items in sorted(groups.items()):
  names=[];seen=set()
  for ident,label in items:
   label={'돌도끼':'돌 도끼','돌단검':'돌 단검','철단검':'철 단검','철망치':'철 망치','위조금화':'위조 금화','주목나뭇가지':'주목 나뭇가지','철조각':'작은 철 조각(괴련철 재료)'}.get(label,label)
   name=ident.split(':')[-1]
   if ident.startswith('minecraft:') and ('_stained_glass' in name):label='모든 색유리·색유리판(16색)'
   elif ident.startswith('minecraft:') and name.endswith('_door'):label='나무 문10종'
   elif ident.startswith('primitive_survival:') and (name.endswith('_log') or name.endswith('_planks')):continue
   if label not in seen:names.append(label);seen.add(label)
  lines.append('| '+number(value)+' | '+', '.join(names)+' |')
 lines+=['','담금주3골드는 주정 기본값이다. 실제 담금주·궁극의 물약은 함유 약재의 단가 합계를 더하므로 1종 3.05골드부터 원시 궁극의 물약 3.30골드(6종), 고대 궁극의 물약 3.35골드(7종)까지 적용한다.',
 POT_ALCOHOL_NOTE, '', *fishing_prices(values), '## 실제 거래와 장비 보정','', '- 고대 세계의 성체 피글린이 네더라이트 주조법 금판을 별도로 보유할 확률은 5%이며 기준가는 30골드다. 보루 상자에서는 10% 확률로 발견된다.', '- 창백한 부족민 중 약 5%가 네더 화염병 제작법 점토판을 판다. 기준가는 30골드다.', '- 제작법 점토판의 플레이어 재판매 가치와 재고 현금화 가치는 0골드다.', '- 일반 부족민과 창백한 부족민은 금화를 최대 64개 보유한다. 재고를 현금화할 때 기존 금화의 25%를 올림해 소비한다.', '- 어금니0개: 플레이어 판매86~92%/구매105~117%. 일반 부족민·창백한 부족민과 거래할 때 어금니 128개까지 양쪽 가격이 정가에 가까워지고, 이후 정가를 유지한다. 떠돌이 상인·금화와 기존 부족 관계는 유지한다.', '- 금화와 위조 금화는 개당1골드이며 성향 보정이 없다. 위조 금화 거래는35% 확률로 발각된다.', '- 손상된 장비는 남은 내구 비율을 곱한다(최소2%). 운철 에칭은 기본값에50골드를 더한 뒤 내구 비율을 적용한다.', '- 수명이 끝난 횃불은0. 연마/인챈트에 따른 추가 값은 없다.', '- 용병의 금속 추가금은 위 완성품 가격과 구분하여 실제 제작에 들어간 금속 조각 단가×함량으로 계산한다. 기본50골드와 흑요석 무기 장착 시25골드를 더하며 금속 합계를 올림한다.', '', '아이템별ID와 금속 함량·세부 계산: [상세 가격표](TRADE_VALUES.ko.md).','']
 return '\n'.join(lines)

if __name__=='__main__':main()
