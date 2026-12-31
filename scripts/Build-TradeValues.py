"""Generate and audit the shared trade table without changing recipes or hire costs."""
from collections import Counter
from dataclasses import dataclass
from fractions import Fraction as F
import json
from pathlib import Path
import sys

R = Path(__file__).resolve().parents[1]
D = R / 'src/main/resources/data/primitive_survival'
P, M = 'primitive_survival:', 'minecraft:'
VERSION = next(line.split('=', 1)[1] for line in (R/'gradle.properties').read_text().splitlines() if line.startswith('version='))
DEFAULT = F('0.01')
FREE_DECORATIONS = {
    'pink_petals':'분홍 꽃잎', 'wildflowers':'들꽃', 'dandelion':'민들레', 'poppy':'양귀비',
    'azure_bluet':'선애기별꽃', 'oxeye_daisy':'데이지', 'cornflower':'수레국화',
    'lilac':'라일락', 'rose_bush':'장미 덤불', 'peony':'모란', 'moss_carpet':'이끼 바닥',
}
METALS = {
    M+'copper_ingot': F('0.5'), M+'iron_ingot': F('1.2'), M+'gold_ingot': F(9),
    P+'tin_ingot': F('0.5'), P+'zinc_ingot': F('0.5'), P+'lead_ingot': F('0.5'),
    P+'bronze_ingot': F('0.55'), P+'brass_ingot': F('0.7'), P+'meteoric_iron_chunk': F(100),
}
PEBBLES = 'chert shale granite quartzite stone basalt hornfels limestone sandstone red_sandstone obsidian'.split()
WOODS = 'pine tea coca willow yew'.split()
GEMS = {'rough_garnet':8, 'rough_ruby':12, 'rough_sapphire':12, 'rough_opal':12}
INFUSIONS = ('stimulant_liquor', 'restorative_liquor', 'ultimate_potion')
POT_STAGES = {'prepare_beer_pot':'emmer_beer', 'prepare_mead_pot':'mead', 'prepare_cane_wine_pot':'cane_wine'}
# A filled pot includes its container. The cane wine stage shares the beer/mead price lookup.
POT = P+'fired_pot'
BOWL = P+'fired_bowl'
SPIRIT = P+'neutral_spirit'
GLASS = M+'glass_bottle'
POISON = P+'poison_bowl'
DOSES = 8
# Only fermentation and distillation have a time and facility premium.
ALCOHOL = {P+'emmer_beer': F('0.8'), P+'mead': F('0.8'), SPIRIT: F('0.12')}
NETHERITE = M+'netherite_ingot'

ROOTS=['iron','copper','gold','tin','zinc','lead','bronze','brass']
# Preserve the metal in previously crafted blocks after their recipes are withdrawn.
LEGACY_NAILS={M+'pale_oak_door':4,P+'pale_oak_record_shelf':2}
# No crafting outputs for piglin loot. Use the metal quantities of the matching bronze tools.
PIGLIN_GOLD_INGOTS = {P+'gold_axe':3, P+'gold_longsword':3, P+'gold_spear':1}

def metal_candidate(key):
 # The vanilla lead is a leather leash, not the metal lead.
 return key != M+'lead' and any(root in key.split(':')[-1] for root in ROOTS)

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


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def seed_prices(composition):
    """Set raw goods, explicit targets and metal content before applying recipe ceilings."""
    prices = dict(METALS)

    def set_price(names, value):
        for name in names.split():
            prices[name] = F(value)

    set_price(' '.join(P+n+'_pebble' for n in PEBBLES), '0.002')
    set_price('primitive_survival:small_branch primitive_survival:branch primitive_survival:thick_branch '
              'minecraft:bamboo', '0.002')
    prices[P+'yew_branch'] = F(1)
    prices[M+'arrow'] = F('0.093')
    prices[P+'obsidian'] = prices[M+'obsidian'] = DEFAULT
    set_price('#minecraft:logs', '0.04')
    set_price('#minecraft:planks', '0.01')
    for wood in WOODS:
        prices[P+wood+'_log'] = F('0.04')
        if wood != 'willow':
            prices[P+'stripped_'+wood+'_log'] = F('0.04')
        prices[P+wood+'_planks'] = DEFAULT
    set_price('minecraft:wheat minecraft:carrot primitive_survival:emmer_grain', '0.025')
    set_price('minecraft:leather primitive_survival:game_meat primitive_survival:cooked_game_meat '
              'primitive_survival:seafood_meat primitive_survival:cooked_seafood_meat '
              'primitive_survival:venison primitive_survival:cooked_venison '
              'primitive_survival:cooked_pufferfish primitive_survival:cooked_tropical_fish', '0.05')
    for meat in 'beef porkchop mutton chicken rabbit cod salmon tropical_fish pufferfish'.split():
        prices[M+meat] = F('0.05')
        if meat not in ('tropical_fish', 'pufferfish'):
            prices[M+'cooked_'+meat] = F('0.05')
    set_price('minecraft:feather primitive_survival:sunflower_seeds minecraft:bone primitive_survival:ash', '0.03')
    set_price('minecraft:apple', '0.075')
    set_price('minecraft:bow minecraft:saddle', '0.15')
    set_price('minecraft:fire_charge minecraft:magma_cream', '0.2')
    set_price('minecraft:glowstone_dust', '0.1')
    set_price('minecraft:blaze_rod', 3)
    set_price('minecraft:ghast_tear', 4)
    set_price('primitive_survival:resin', '0.06')
    set_price('primitive_survival:halite', '0.075')
    set_price('primitive_survival:aurochs_horn', '0.6')
    set_price('primitive_survival:honeycomb_piece', '0.02')
    set_price('primitive_survival:fine_sandstone primitive_survival:whetstone', '0.15')
    prices.update(ALCOHOL)
    # A downstream recipe must not inherit the premium on spirits.
    prices[P+'fire_bottle'] = F(91, 1500)
    set_price('primitive_survival:gold_coin primitive_survival:counterfeit_gold_coin primitive_survival:placer_gold', 1)
    set_price('minecraft:diamond_ore minecraft:deepslate_diamond_ore minecraft:diamond', 40)
    set_price('minecraft:emerald minecraft:emerald_ore minecraft:deepslate_emerald_ore', 20)
    set_price('minecraft:amethyst_shard', 4)
    set_price('minecraft:lapis_lazuli minecraft:lapis_ore minecraft:deepslate_lapis_ore', '0.75')
    set_price('minecraft:quartz minecraft:nether_quartz_ore', '0.5')
    set_price('minecraft:gold_ore minecraft:deepslate_gold_ore minecraft:nether_gold_ore minecraft:raw_gold', 9)
    set_price('minecraft:raw_gold_block', 81)
    set_price('minecraft:raw_iron minecraft:iron_ore minecraft:deepslate_iron_ore', '1.2')
    set_price('minecraft:raw_copper minecraft:copper_ore minecraft:deepslate_copper_ore', '0.5')
    prices.update({P+k:F(v) for k,v in GEMS.items()})
    prices[M+'ancient_debris'] = prices[M+'netherite_scrap'] = F(21)
    prices[NETHERITE] = F(120)
    prices[M+'netherite_block'] = prices[NETHERITE] * 9
    prices[P+'netherite_fishing_hook'] = prices[NETHERITE] / 9
    # These legacy IDs have no active custom recipe. The sword shares the
    # longsword's metal weight; boots and hoes retain the one-ingot basis.
    prices[M+'netherite_sword'] = prices[NETHERITE] * 3
    prices[M+'netherite_hoe'] = prices[M+'netherite_boots'] = prices[NETHERITE]
    prices.update({M+n:F(0) for n in FREE_DECORATIONS})
    set_price('minecraft:leaf_litter primitive_survival:ember', 0)
    for name in 'sword shovel pickaxe axe hoe spear'.split():
        prices[M+'stone_'+name] = F('0.03')
    for name in 'knife spear axe hammer javelin'.split():
        prices[P+'stone_'+name] = F('0.03')
    for name in 'knife spear axe javelin'.split():
        prices[P+'obsidian_'+name] = F('0.03')
    for name in 'torch soul_torch'.split():
        prices[M+name] = F('0.06')
    prices[M+'glass'] = DEFAULT
    for name in 'tinted_glass glass_pane glass_bottle'.split():
        prices[M+name] = F('0.03')
    for color in 'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split():
        for suffix in ('_stained_glass', '_stained_glass_pane'):
            prices[M+color+suffix] = F('0.03')

    # Keep the original fragment fractions for equipment. General products also include
    # wood, bindings, bottles and other inputs, so only equipment is capped at metal cost.
    fragments = {part: prices[ingot] / (1 if part == ingot else 9) for ingot, part in FRAGMENTS.items()}
    for item, parts in composition.items():
        metal = sum(fragments[key]*F(amount['numerator'], amount['denominator']) for key,amount in parts.items())
        if item != P+'counterfeit_gold_coin' and not item.endswith(('_door', '_record_shelf', '_lantern', '_shield', '_still')):
            prices[item] = metal
    for item, nails in LEGACY_NAILS.items():
        prices[item] = prices[P+'metal_nail'] * nails
    prices[P+'iron_sand'] = prices[M+'iron_nugget']
    for ore, fragment in [('hematite','iron_piece'), ('cassiterite','tin_nugget'),
                          ('galena','lead_nugget'), ('sphalerite','zinc_nugget')]:
        prices[P+ore] = prices[P+fragment]
    # Native smelting recovers a single fragment from old equipment.
    for metal, fragment in [('golden', M+'gold_nugget'), ('iron', M+'iron_nugget'), ('copper', M+'copper_nugget')]:
        for name in 'pickaxe shovel axe hoe sword spear helmet chestplate leggings boots horse_armor nautilus_armor'.split():
            prices.setdefault(M+metal+'_'+name, prices[M+'gold_ingot'] if metal == 'golden' else prices[fragment])
    for name in 'helmet chestplate leggings boots'.split():
        prices[M+'chainmail_'+name] = prices[M+'iron_nugget']
    for slot, counterpart in [('helmet', 'helmet'), ('chestplate', 'chestplate'), ('leggings', 'greaves')]:
        prices[M+'netherite_'+slot] = prices[P+'meteoric_iron_'+counterpart] * F(6, 5)
    return prices

@dataclass(frozen=True)
class Route:
    name: str
    inputs: list
    output: str
    count: int = 1
    returns: tuple = ()

    def cost(self, values):
        total = sum(count * min(values.get(key, DEFAULT) for key in options)
                    for options, count in self.inputs)
        return total - sum(values.get(key, DEFAULT) * count for key, count in self.returns)


def choices(key):
    if not key.startswith('#'):
        if key.startswith(M) and key.endswith(('_log', '_wood', '_stem', '_hyphae')):
            return ('#minecraft:logs',)
        return (key,)
    tag = key[1:]
    if tag in (M+'logs', M+'planks') or tag.endswith('_logs'):
        return ('#minecraft:planks' if tag == M+'planks' else '#minecraft:logs',)
    if tag in (M+'sand', M+'chicken_eggs', P+'stew_ingredients', P+'bread_ingredients'):
        # Each contains at least one ordinary, unlisted input.
        return (M+'sand', M+'red_sand') if tag == M+'sand' else (key,)
    namespace, name = tag.split(':')
    values = read(D.parent/namespace/'tags/item'/f'{name}.json')['values']
    return tuple(item for choice in values for item in choices(choice))


def ingredients(materials, reusable=()):
    result = []
    for i, material in enumerate(materials):
        if i in reusable:
            continue
        if 'items' in material:
            items = tuple(item for option in material['items'] for item in choices(option))
        else:
            items = choices(material['item'] if 'item' in material else '#'+material['tag'])
        result.append((items, material['count']))
    return result


def hand_routes():
    routes, excluded = [], Counter()
    dynamic = []
    herbs = read(D/'brewing/herbalism.json')['herbs']
    for path in sorted((D/'hand_recipes').rglob('*.json')):
        name = path.relative_to(D/'hand_recipes').as_posix()[:-5]
        row = read(path)
        out = row['result']['item']
        op = row.get('operation')
        if row.get('legacy') or row['station'] == 'retired':
            excluded['구형 호환 전용'] += 1
            continue
        if out == P+'counterfeit_gold_coin':
            excluded['위조 금화 액면가'] += 1
            continue
        if op == 'meteor_etch':
            excluded['운철 에칭 +50'] += 1
            continue
        if op in ('helmet_hide','helmet_horns','sharpen','bracelet_gems','fire_clay_tablet',
                  'lantern_ignite','lantern_refuel','bread_mix','paint_mix'):
            # Decoration preserves the actual helmet, not the representative iron icon.
            # Sharpening, lighting and refuelling preserve the original item's base value.
            if op in ('helmet_hide','helmet_horns'):
                assert row['materials'][0]['tag'] == M+'head_armor'
            else:
                assert row['materials'][0]['item'] == out
            assert row['result']['count'] == 1
            dynamic.append((name, 'preserve', row))
            continue
        if op and op not in ('bread_bake','bread_dough','stew_cook','stew_mix','paint_base',
                              'make_paint_palette','verdigris','attach_fishing_float',
                              'attach_fishing_sinker','attach_fishing_tackle'):
            raise ValueError(f'Unknown dynamic recipe {name}: {op}')
        if op and op.startswith('attach_fishing_'):
            dynamic.append((name, 'tackle', row))
            continue
        if row.get('herbs'):
            assert row['materials'][0]['item'] == SPIRIT
            assert all(x['count'] == 1 for x in row['materials'])
            assert {item['item'] for item in row['materials'][1:]} == {herbs[key]['item'] for key in row['herbs']}
            dynamic.append((name, 'infusion', row))
            continue
        if name == 'brewing/mash_in_pot':
            dynamic.append((name, 'pot', row))
            continue
        if name == 'fishing_rod':
            dynamic.append((name, 'rod', row))
            continue
        if name == 'archery/poison_arrow':
            # Across eight uses, one full bowl returns as an empty fired bowl.
            materials = [((POISON,), 1), (tuple(row['materials'][1]['items']), DOSES)]
            routes.append(Route(name, materials, out, DOSES, ((BOWL, 1),)))
            continue
        if name.startswith('brewing/prepare_'):
            # The same filled-pot item represents water, fermenting and finished states.
            target = POT_STAGES[name.split('/')[-1]]
            out = P+('emmer_beer' if target == 'cane_wine' else target)
        returns = [(item['item'], item['count']) for item in row.get('byproducts', []) if item['chance'] > 0]
        if 'remainder' in row:
            returns.append((row['remainder']['item'], row['remainder']['count']))
        if op == 'bread_dough':
            returns.append((BOWL, 1))
        for index, materials in enumerate([row['materials'], *row.get('material_options', [])]):
            inputs = ingredients(materials, row.get('reusable_materials', []))
            if row.get('distillation') == 'mercury':
                inputs.append(((GLASS,), 1))
            routes.append(Route(f'{name}[{index}]', inputs, out, row['result']['count'], tuple(returns)))
    return routes, dynamic, excluded


def audit_dynamic(prices, dynamic):
    herbs = read(D/'brewing/herbalism.json')['herbs']
    checked = 0
    for name, kind, row in dynamic:
        materials = row['materials']
        result = row['result']['item']
        count = row['result']['count']
        if kind == 'rod':
            body = sum(prices[m['item']] * m['count'] for m in materials[:2])
            for hook in materials[2]['items']:
                # The client and server derive the hook from the rod's max damage.
                value = prices[P+'thick_branch'] + prices[P+'rope'] + prices[hook]
                assert value * count <= body + prices[hook] * materials[2]['count'], name
                checked += 1
            continue
        if kind == 'pot':
            # Heating mash changes the stage, preserving the filled pot.
            assert result == materials[0]['item'] == P+'filled_pot' and count == 1, name
            checked += 1
            continue
        if kind == 'preserve':
            # The real source is retained. A representative icon never replaces its value.
            assert materials[0]['count'] == count == 1, name
            checked += 1
            continue
        cost = sum(prices.get(m['item'], DEFAULT) * m['count'] for m in materials)
        if kind == 'infusion':
            value = prices[result] + sum(prices.get(herbs[key]['item'], DEFAULT) for key in set(row['herbs']))
        elif kind == 'tackle':
            assert materials[0]['item'] == result == M+'fishing_rod'
            parts = {'attach_fishing_float': [P+'fishing_float'], 'attach_fishing_sinker': [P+'lead_nugget'],
                     'attach_fishing_tackle': [P+'fishing_float', P+'lead_nugget']}
            value = prices[result] + sum(prices[part] for part in parts[row['operation']])
        else:
            raise ValueError(name)
        assert value * count <= cost, name
        checked += 1
    return checked


def native_routes():
    # Recipes registered through Minecraft's recipe manager, including campfire variants.
    routes = []
    for path in sorted(D.parent.glob('*/recipe/**/*.json')):
        row = read(path)
        kind = row['type'].split(':')[-1]
        result = row['result']
        if kind == 'crafting_shaped':
            counts = Counter(''.join(row['pattern']).replace(' ', ''))
            inputs = [(choices(row['key'][symbol]), count) for symbol, count in counts.items()]
        elif kind == 'crafting_shapeless':
            inputs = [(choices(item), 1) for item in row['ingredients']]
        elif kind in ('smelting','campfire_cooking','campfire_bread','campfire_stew'):
            inputs = [(choices(row['ingredient']), 1)]
        else:
            raise ValueError(f'Unknown native recipe {path}')
        returns = ((BOWL, 1),) if row.get('ingredient') == P+'sugar_cane_juice_bowl' else ()
        routes.append(Route(path.stem, inputs, result['id'], result.get('count', 1), returns))
    # The still gives back the pot, and consumes an empty glass bottle per unit.
    bottles = read(D/'brewing/herbalism.json')['pot_brewing']['bottles_per_pot']
    for drink in ('emmer_beer','mead','cane_wine'):
        # Cane wine shares the beer lookup on the live filled-pot item.
        source = P+('emmer_beer' if drink == 'cane_wine' else drink)
        routes.append(Route(f'distill/{drink}', [((source,), 1), ((GLASS,), bottles)],
                            SPIRIT, bottles, ((POT, 1),)))
    return routes


def build():
    composition = metal_content()
    prices = seed_prices(composition)
    prices[P+'water_clay_bowl'] = F('0.03')
    prices[P+'filled_pot'] = F('0.05')
    prices[P+'plant_fiber'] = DEFAULT
    prices[M+'hay_block'] = 9*DEFAULT
    prices[M+'charcoal'] = F('0.001')
    prices[P+'beeswax_piece'] = DEFAULT
    prices[P+'refined_beeswax_piece'] = DEFAULT
    # Retired beer inputs are converted to current food and pot states on load.
    for name in ('emmer_malt', 'sprouted_emmer', 'emmer_wort'):
        prices[P+name] = prices[P+'emmer_grain']
    routes, dynamic, excluded = hand_routes()
    routes.extend(native_routes())
    # A product made through several paths must fit the cheapest path. Start from
    # the target where specified and solve the remaining costs to a fixed point.
    ceilings = dict(prices)
    for _ in range(len(routes)):
        limits = {}
        for route in routes:
            if route.output in ALCOHOL:
                continue
            unit = route.cost(prices) / route.count
            if 'netherite' in route.output and route.output not in (NETHERITE, M+'netherite_scrap'):
                # For finished tools count only the netherite head or weapon;
                # handles, shafts and launchers add no metal.
                metal = [(items, count) for items, count in route.inputs if 'netherite' in items[0]]
                assert len(metal) == 1, route.name
                items, count = metal[0]
                unit = prices.get(items[0], DEFAULT) * count / route.count
            limits[route.output] = min(limits.get(route.output, unit), unit)
        updates = {item:min(ceilings.get(item, value), value) for item, value in limits.items()}
        if all(prices.get(item) == value for item,value in updates.items()):
            break
        prices.update(updates)
    else:
        raise ValueError('Non-convergent recipe prices')
    # The default stack stores the bronze hook in its max-damage component.
    prices[M+'fishing_rod'] = prices[P+'thick_branch'] + prices[P+'rope'] + prices[P+'bronze_fishing_hook']
    for name in INFUSIONS:
        prices[P+name] = prices[SPIRIT]
    assert {route.name for route in routes if route.output in ALCOHOL} == {
        'brewing/'+name+'[0]' for name in POT_STAGES
    } | {'distill/'+name for name in POT_STAGES.values()}
    for route in routes:
        cost = route.cost(prices)
        if route.output in ALCOHOL:
            # Audit every return and batch even though the price may exceed inputs.
            if route.output == SPIRIT:
                assert route.returns == ((POT, 1),) and route.inputs[-1] == ((GLASS,), route.count)
                assert cost == ALCOHOL[route.inputs[0][0][0]] + prices[GLASS]*route.count - prices[POT]
            continue
        total = prices[route.output] * route.count
        if not 0 <= total <= cost:
            raise ValueError(f'{route.name}: {total} > {cost} or negative')
    assert prices[SPIRIT] * 8 + prices[POT] - (prices[P+'mead'] + 8*prices[GLASS]) == F(67,1500)
    assert prices[NETHERITE] == 4 * (prices[M+'netherite_scrap'] + prices[M+'gold_ingot'])
    assert prices[P+'netherite_nugget'] * 9 == prices[P+'netherite_plate'] * 4 == prices[NETHERITE]
    assert prices[P+'longbow'] == prices[P+'yew_branch'] + prices[P+'rope'] == F('1.03')
    assert prices[P+'stone_arrow'] == prices[M+'arrow'] == F('0.093')
    assert prices[P+'poison_arrow'] == prices[M+'arrow'] + (prices[POISON] - prices[BOWL]) / DOSES == F('0.09925')
    assert prices[P+'counterfeit_gold_coin'] == prices[P+'gold_coin'] == 1
    assert prices[P+'iron_plate'] == F('0.6')
    assert sum(prices[item] for item in (M+'iron_helmet', M+'iron_chestplate', P+'iron_greaves')) == F('10.2')
    checked = audit_dynamic(prices, dynamic)
    return dict(sorted(prices.items())), composition, len(routes) + checked, excluded


def number(value):
    # Never round a displayed unit price above the exact input cost.
    value = F(value)
    if value.denominator == 1:
        return str(value.numerator)
    decimal = f'{value.numerator * 10**9 // value.denominator:010d}'
    text = (decimal[:-9] + '.' + decimal[-9:]).rstrip('0').rstrip('.')
    return text if (10**9) % value.denominator == 0 else f'{value} (약 {text})'


def labels(values):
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
    native.update({
        'arrow':'구형 바닐라 화살','obsidian':'흑요석','ancient_debris':'고대 잔해','netherite_scrap':'네더라이트 파편','netherite_ingot':'네더라이트 주괴',
        'netherite_block':'네더라이트 블록','blaze_powder':'블레이즈 가루','blaze_rod':'블레이즈 막대',
        'bread':'빵','charcoal':'숯','chest':'상자','decorated_pot':'장식된 도자기','ender_eye':'엔더의 눈',
        'fire_charge':'화염구','fishing_rod':'낚싯대','ghast_tear':'가스트 눈물','glowstone_dust':'발광석 가루',
        'gold_block':'금 블록','hay_block':'건초 더미','lead':'끈','magma_cream':'마그마 크림',
        'raw_gold':'금 원석','raw_gold_block':'금 원석 블록','raw_copper':'구리 원석','raw_iron':'철 원석',
        'sugar':'설탕','wooden_spear':'나무 창','nether_gold_ore':'네더 금 광석','nether_quartz_ore':'네더 석영 광석',
        'crimson_door':'진홍빛 문','warped_door':'뒤틀린 문','netherite_fishing_hook':'구형 네더라이트 바늘',
    })
    for key, name in [('oak','참나무'),('spruce','가문비나무'),('birch','자작나무'),('jungle','정글나무'),
                      ('acacia','아카시아'),('dark_oak','짙은 참나무'),('mangrove','맹그로브'),
                      ('cherry','벚나무'),('poplar','포플러'),('crimson','진홍빛'),('warped','뒤틀린')]:
        native[key+'_planks'] = name+' 판자'
    for key, name in [('gold','금'),('copper','구리'),('iron','철'),('diamond','다이아몬드'),('emerald','에메랄드'),('lapis','청금석')]:
        native[key+'_ore'] = name+' 광석'
        native['deepslate_'+key+'_ore'] = '심층암 '+name+' 광석'
    for key, name in [('golden','금'),('iron','철'),('copper','구리'),('netherite','네더라이트'),('chainmail','사슬')]:
        for slot, part in [('helmet','투구'),('chestplate','흉갑'),('leggings','레깅스'),('boots','부츠'),
                           ('axe','도끼'),('sword','검'),('pickaxe','곡괭이'),('hoe','괭이'),('shovel','삽'),
                           ('spear','창'),('horse_armor','말 갑옷'),('nautilus_armor','앵무조개 갑옷')]:
            native[key+'_'+slot] = name+' '+part
    result = {'#minecraft:planks':'모든 판자', '#minecraft:logs':'모든 원목·목재'}
    for key in values:
        if key in result:
            continue
        ns, name = key.split(':')
        label = lang.get(f'item.{ns}.{name}', lang.get(f'block.{ns}.{name}', native.get(name)))
        if label is None:
            raise ValueError(f'No Korean label for {key}')
        if name in INFUSIONS:
            label += ' (약재 별도)'
        if key == M+'fishing_rod':
            label += ' (기본 청동 바늘)'
        if key == P+'longbow':
            label = '활 (주목 나뭇가지)'
        result[key] = label
    return result


def common_notes(values):
    body = values[P+'thick_branch'] + values[P+'rope']
    rods = [number(body+values[P+hook+'_fishing_hook']) for hook in ('bone','bronze','iron')]
    return [
        '## 물품 상태와 실제 거래', '',
        '- 일반 부족민·창백한 부족민·떠돌이 상인은 아래 공통 단가를 사용한다. 물품명이 없는 경우 기본값은 0.01골드다. 금화와 위조 금화는 개당 1골드다.',
        '- 어금니가 없을 때 개체 성향에 따라 플레이어 판매가는 86~92%, 구매가는 105~117%다. 일반·창백한 부족민은 어금니 128개부터 양쪽 모두 정가다. 금화에는 이 보정을 적용하지 않는다.',
        '- 금화와 위조 금화는 성향 보정이 없다. 일반 시장에서는 거래당 한 번 35% 확률로 위조를 적발한다. 피글린은 위조 금화를 항상 적발한다.',
        '- 장비는 남은 내구도 비율을 곱한다. 최소 2%다. 운철 에칭은 50골드를 더한 뒤 내구도를 적용한다. 수명이 끝난 횃불은 0이다.',
        '- 낚싯대는 큰 나뭇가지·밧줄·바늘 가격의 합이다. 뼈·청동·철 바늘형은 각각 '+', '.join(rods)+'골드다. 부표와 봉돌은 실제 부품 가격을 더한 뒤 내구도를 적용한다.',
        '- 독 그릇은 빈 그릇의 가치와 남은 독의 가치를 합한다. 독 한 회분은 0.05/8골드다. 마지막 사용 후에는 빈 그릇이 돌아온다.',
        '- 담금주와 궁극의 물약은 주정 0.12골드에 실제 약재의 단가를 한 번씩 더한다. 완성된 술은 토기째 0.8골드다. 물·발효 중·식초는 토기 가격이다. 발효와 증류에는 재료비 상한 예외를 적용한다.',
        '- 제작법 점토판은 판매자가 제시하는 가격을 따르며 플레이어 판매와 재고 현금화는 0이다. 일반·창백한 부족민의 재고 금화 상한은 64개다.',
        '- 용병 고용료는 기본 50골드와 흑요석 무기 25골드, 금속 장비 추가금으로 계산한다. 고용 전용 단가는 철·청동 조각 4/9, 구리·주석·아연·납 조각 2/9, 황동 1/3, 금 1, 운철 덩어리 100골드다. 장비별 함량과 내구도, 운철 에칭을 반영해 금속 합계만 올림한다.',
        '',
    ]


def guide(values, names, routes, excluded):
    lines = [
        f'# 거래 가치 기준표 — {VERSION}', '',
        '금화 1개는 1골드다. 아래는 새 물품 1개당 기본가다. 분수가 있는 항목은 분수로 계산하며 옆의 소수는 아래로 잘라 표시했다.',
        '', '## 주요 변경', '', '| 품목 | 개정 전 | 개정 후 |', '|---|---:|---:|',
    ]
    for name, item, before in [
        ('돌멩이·일반 나뭇가지',P+'stone_pebble','0.005'),('주목 나뭇가지',P+'yew_branch','0.002'),('주목 활',P+'longbow','0.032'),
        ('원목', '#minecraft:logs','0.1'),('판자','#minecraft:planks','0.1'),
        ('밀·당근',M+'wheat','0.15'),('생고기·생선',M+'beef','0.2'),('구운 고기·생선',M+'cooked_beef','0.25'),
        ('가죽',M+'leather','0.2'),('깃털',M+'feather','0.15'),('돌 도구',P+'stone_knife','0.2'),
        ('숫돌',P+'whetstone','1'),('맥주·사탕수수주',P+'emmer_beer','0.2'),('벌꿀주',P+'mead','0.13'),
        ('주정',SPIRIT,'23/750'),('바닐라 화살',M+'arrow','0.01'),('일반 화살',P+'stone_arrow','0.093'),
        ('독화살',P+'poison_arrow','0.01625'),('흑요석 블록',P+'obsidian','0.01'),
        ('고대 잔해·네더라이트 파편',M+'ancient_debris','0.05'),('네더라이트 조각',P+'netherite_nugget','0.05'),
        ('네더라이트 판',P+'netherite_plate','0.05'),('네더라이트 주괴',NETHERITE,'0.05'),
        ('네더라이트 블록',M+'netherite_block','0.05'),('네더라이트 단검',P+'netherite_knife','0.05'),
        ('네더라이트 망치',P+'netherite_hammer','0.05'),('네더라이트 도끼·곡괭이·장검',P+'netherite_longsword','0.05'),
        ('네더라이트 투구',M+'netherite_helmet','0.05'),('네더라이트 흉갑',M+'netherite_chestplate','0.05'),
        ('네더라이트 각반',M+'netherite_leggings','0.05'),
        ('구리·주석·아연·납 주괴',M+'copper_ingot','2'),
        ('청동 주괴',P+'bronze_ingot','4'),('황동 주괴',P+'brass_ingot','3'),('철 주괴',M+'iron_ingot','4'),
        ('철판',P+'iron_plate','2'),('철 단검',P+'iron_knife','8'),('철 망치',P+'iron_hammer','8'),
        ('철 도끼·곡괭이',M+'iron_axe','12'),('철 장검',P+'iron_longsword','16'),
        ('철 투구',M+'iron_helmet','10'),('철 흉갑',M+'iron_chestplate','16'),('철 각반',P+'iron_greaves','8'),
        ('금화·금 조각·사금',P+'gold_coin','1'),('금 주괴',M+'gold_ingot','9'),
    ]:
        lines.append(f'| {name} | {before} | {number(values[item])} |')
    lines += [
        '| 철 방어구 세트 | 34 | 10.2 |', '| 미지정 일반 물품 | 0.05 | 0.01 |', '',
        '## 제작비와 예외', '',
        '제작법마다 실제 재료 가격을 더한 뒤 반환품과 부산물 가격을 빼고 완성 수량으로 나눴다. 여러 경로 중 가장 낮은 값을 상한으로 쓴다. 반복 사용되는 거푸집, 연료와 도구 마모는 계산에서 제외했다. 장비는 금속 함량을 기준으로 계산했다.',
        '', '- 원목 1개와 판자 4개는 0.04골드, 돌멩이 1개와 박편 2개는 0.002골드다. 섬유 9개와 건초 1개는 0.09골드다. 금속 주괴 1개와 조각 9개는 같은 값이다.',
        '- 발효와 증류는 시간과 시설 투자를 반영한 의도적인 재료비 상한 예외다. 완성된 맥주·벌꿀주·사탕수주는 토기째 0.8골드다. 토기를 포함한 재료비는 각각 0.25, 0.13, 0.69골드다. 벌꿀주는 반환 밀랍을 뺐다. 발효 차익은 각각 0.55, 0.67, 0.11골드다.',
        '- 주정 한 병은 0.12골드다. 술 한 독 0.8골드와 빈 병 8개 × 31/1500골드를 소비하고 빈 토기 0.05골드를 돌려받는다. 주정 8병과 반환 토기의 합은 1.01골드로, 투입액보다 67/1500골드 높다.',
        '- 주목 활은 주목 나뭇가지 1골드와 밧줄 0.03골드를 합산한다. 두 종류의 일반 화살은 각각 0.093골드이고 독화살은 독 한 회분 0.00625골드를 더한다.',
        '- 위조 금화는 황동 주괴 1개로 9개를 만들지만 액면가 1을 유지한다. 발각 확률도 유지한다. 운철 에칭과 제작법 점토판의 특수 가치도 기존대로다.',
        '- 네더라이트 주괴는 파편 4개 × 21과 금 주괴 4개 × 9를 합친 120골드다. 장비는 사용한 주괴 수량을 따른다. 투구·흉갑·각반은 운철 동급 장비의 1.2배다. 구형 바닐라 검은 장검과 같은 값이며 대응하는 운철 장비가 없는 부츠·괭이는 주괴 한 개분이다.',
        '- 네더라이트 방어구의 바닐라 대장장이 조합은 등록돼 있다. 방어구 단가는 해당 조합의 재료비와 별개로 부위별 지정값을 적용한다.',
        f'- 자동 검사 대상은 재료 대안별 {routes}개 경로다. 이 중 발효 3개와 증류 3개는 투입·반환·산출량을 별도로 확인한다. 손 제작법의 예외 {sum(excluded.values())}개는 '+', '.join(f'{reason} {count}개' for reason,count in excluded.items())+'다. 실제 서버에서는 등록된 바닐라 가열법도 검사한다.',
        '', '## 피글린', '',
        '피글린의 거래 가능 품목과 희귀 자원 가격은 기존 제한을 따르며 양쪽에서 거래 가능한 네더라이트와 흑요석의 기본가를 맞췄다. 표는 성향과 내구도 보정 전 가격이다.',
        '', '| 품목 | 일반 시장 | 피글린 |', '|---|---:|---:|',
    ]
    piglin = read(D/'settlements/piglins.json')
    for key, price in piglin['goods'].items():
        base = values.get(key, DEFAULT)
        assert abs(base - F(str(price))) < F(1, 10**12), f'Regional difference for {key}'
        lines.append(f'| `{key}` | {number(base)} | {price} |')
    for key, price in piglin['payments'].items():
        if 'netherite' not in key:
            continue
        assert abs(values[key] - F(str(price))) < F(1, 10**12), f'Regional difference for {key}'
        lines.append(f'| `{key}` | {number(values[key])} | {number(values[key])} |')
    lines += ['', *common_notes(values), '## 전체 명시 항목', '',
              f'아이템과 태그 {len(values)}개 항목이다. 태그보다 개별 단가가 우선한다.', '',
              '| 물품 | 개당 기본값 | 아이템/태그 ID |', '|---|---:|---|']
    lines.extend(f'| {names[key]} | {number(value)} | `{key}` |' for key,value in values.items())
    return '\n'.join(lines)+'\n'


def grouped_guide(values, names):
    groups = {}
    for key, value in values.items():
        groups.setdefault(value, []).append(names[key])
    groups[DEFAULT].append('미지정 일반 물품')
    lines = [f'# 전체 물건 기본 가격표 — {VERSION}', '',
             f'금화 1개는 1골드다. 명시된 {len(values)}개 물품과 태그를 금액별로 묶었다. 소수는 아래로 잘라 표시한다.',
             '', '| 개당 골드 | 물건 |', '|---:|---|']
    for value, items in sorted(groups.items()):
        lines.append(f'| {number(value)} | '+', '.join(dict.fromkeys(items))+' |')
    lines += ['', *common_notes(values), '제작 경로, 예외와 아이템별 ID는 [상세 가격표](TRADE_VALUES.ko.md)에 있다.', '']
    return '\n'.join(lines)


def main():
    values, composition, routes, excluded = build()
    names = labels(values)
    files = {
        D/'settlements/values.json': json.dumps({key:float(value) for key,value in values.items()}, indent=2)+'\n',
        D/'settlements/metal_content.json': json.dumps(composition, indent=2)+'\n',
        R/'TRADE_VALUES.ko.md': guide(values, names, routes, excluded),
        R/'TRADE_VALUES_GROUPED.ko.md': grouped_guide(values, names),
    }
    for path, text in files.items():
        if '--check' in sys.argv:
            if path.read_text(encoding='utf-8') != text:
                raise ValueError(f'Outdated trade data: {path}')
        else:
            path.write_text(text, encoding='utf-8')
    print(f'TRADE_VALUES_OK {len(values)} prices, {routes} routes, {sum(excluded.values())} exceptions')


if __name__ == '__main__':
    main()
