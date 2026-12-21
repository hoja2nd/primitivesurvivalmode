"""Direct integer Beta 1 pixel art and data. --check never writes files."""
from pathlib import Path
import json, sys
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'; A=RES/'assets/primitive_survival'; D=RES/'data/primitive_survival'

def outputs():
    files={}; pictures={}
    def write(path,value): files[path]=value
    def image(path,size):
        im=Image.new('RGBA',size,(0,0,0,0)); return im,ImageDraw.Draw(im)
    def save(path,im): pictures[path]=im.copy()
    wood=['stone_knife','obsidian_knife','iron_knife','netherite_knife','bronze_knife','meteoric_iron_knife','bronze_longsword','gold_longsword','iron_longsword','netherite_longsword','meteoric_iron_longsword','stone_axe','obsidian_axe','stone_hammer','iron_hammer','netherite_hammer','stone_spear','obsidian_spear','fire_hardened_spear','bow_drill','bellows','primitive_shield']
    native=['bow','crossbow','fishing_rod','carrot_on_a_stick','warped_fungus_on_a_stick','brush','shield']+[m+'_'+tool for m in ['wooden','stone','copper','iron','golden','diamond','netherite'] for tool in ['axe','pickaxe','shovel','hoe','sword','spear']]
    write(D/'tags/item/wooden_tool_remains.json',{'replace':False,'values':['primitive_survival:'+x for x in wood]+[{'id':'minecraft:'+x,'required':False} for x in native]+['primitive_survival:bronze_axe','primitive_survival:gold_axe','primitive_survival:bronze_spear','primitive_survival:gold_spear','primitive_survival:bronze_shovel']})
    
    # Bola: three rounded, individually shaded stone weights joined by woven rope.
    im,p=image(A/'textures/item/bola.png',(32,32))
    for points in [[(6,8),(10,12),(16,15),(24,8)],[(16,15),(15,23)]]:
        p.line(points,fill='#59412b',width=3);p.line(points,fill='#bc9860',width=1)
    for x,y in [(4,5),(23,5),(13,23)]:
        p.polygon([(x+1,y),(x+5,y),(x+7,y+3),(x+6,y+7),(x+2,y+8),(x,y+5)],fill='#3c3934')
        p.polygon([(x+2,y+1),(x+5,y+1),(x+6,y+3),(x+4,y+5),(x+1,y+4)],fill='#858379')
        p.line([(x+1,y+5),(x+5,y+6)],fill='#58594f',width=1)
        p.line([(x+3,y),(x+4,y+7)],fill='#b59661',width=1)
    save(A/'textures/item/bola.png',im)
    write(A/'models/item/bola.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/bola'}})
    write(A/'items/bola.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/bola'}})
    pebbles=['stone','chert','shale','granite','quartzite','hornfels','basalt','limestone','sandstone','red_sandstone','obsidian']
    write(D/'hand_recipes/bola.json',{'category':'technology','station':'hand','materials':[{'item':'primitive_survival:rope','count':1},{'items':['primitive_survival:'+p+'_pebble' for p in pebbles],'count':3}], 'tools':[{}], 'result':{'item':'primitive_survival:bola','count':1},'shapeless':True,'layouts':[[{'slot':4,'ingredient':0,'count':1}]+[{'slot':s,'ingredient':1,'count':1} for s in [6,7,8]]],'separate_material_cells':[1]})
    
    order=json.loads((D/'creative/order.json').read_text(encoding='utf8'))
    if 'minecraft:saddle' not in order['groups']['tools']:order['groups']['tools'].append('minecraft:saddle')
    if 'primitive_survival:bola' not in order['groups']['tools']:order['groups']['tools'].append('primitive_survival:bola')
    write(D/'creative/order.json',order)
    book=json.loads((D/'recipe_book/order.json').read_text(encoding='utf8'))
    for group in book['groups']:
        if group['name']=='hunting_and_obsidian_tools' and 'primitive_survival:bola' not in group['recipes']:group['recipes'].insert(2,'primitive_survival:bola')
    write(D/'recipe_book/order.json',book)

    # The in-hand body is the unlit torch, while its inventory artwork stays untouched.
    torch=json.loads((A/'items/torch.json').read_text(encoding='utf8'))
    def held_torch(first):
        body='primitive_survival:item/torch_first_person' if first else 'primitive_survival:item/torch_held'
        base='primitive_survival:item/torch_flame' if first else body
        return {'when':['firstperson_righthand','firstperson_lefthand'] if first else ['thirdperson_righthand','thirdperson_lefthand'],
                'model':{'type':'minecraft:composite','models':[{'type':'minecraft:model','model':body},
                {'type':'minecraft:special','base':base,'model':{'type':'primitive_survival:torch_flame','first_person':first}}]}}
    torch['model']['cases']=[held_torch(True),held_torch(False)]
    torch['model']['fallback']={'type':'minecraft:model','model':'primitive_survival:item/torch'}
    write(A/'items/torch.json',torch)
    write(A/'models/item/torch_burnt.json',{'parent':'primitive_survival:item/unlit_torch','textures':{'layer0':'primitive_survival:item/torch_held_burnt'}})
    # Hand-only charred wrapping, authored with an explicit final-resolution charcoal palette.
    # Inventory torch and the unlit source PNG remain byte-exact.
    burnt=Image.open(A/'textures/item/unlit_torch.png').convert('RGBA')
    charcoal={(35,27,22):(17,16,15),(145,121,79):(30,28,26),(216,195,149):(73,69,63),(185,160,113):(48,45,41),(165,106,35):(55,43,29)}
    for y in range(16):
        for x in range(32):
            pixel=burnt.getpixel((x,y))
            if x-y>=7 and pixel[3] and pixel[:3] in charcoal:burnt.putpixel((x,y),charcoal[pixel[:3]]+(pixel[3],))
    save(A/'textures/item/torch_held_burnt.png',burnt)
    write(A/'models/item/torch_held.json',{'parent':'primitive_survival:item/torch_burnt','display':{
        'thirdperson_righthand':{'rotation':[0,0,45],'translation':[0,1.2,0],'scale':[.55,.55,.55]},
        'thirdperson_lefthand':{'rotation':[0,0,-45],'translation':[0,1.2,0],'scale':[.55,.55,.55]}}})
    flame=json.loads((A/'models/item/torch_flame.json').read_text(encoding='utf8'))
    flame['textures']={'particle':'minecraft:block/torch'}
    flame['elements']=[]
    write(A/'models/item/torch_flame.json',flame)
    
    im,p=image(A/'textures/gui/sprites/container/slot/reins.png',(16,16))
    from pixel_art.reins_slot2847 import GRID,PALETTE
    im.putdata([PALETTE[c] for row in GRID for c in row])
    save(A/'textures/gui/sprites/container/slot/reins.png',im)
    
    write(D/'mounts/default.json',{'capture_ticks':200,'throw_range':20.0,'throw_speed':1.2,'tame_min_ticks':400,'tame_max_ticks':800,'path_ticks':12,'buck_speed':2.4,'horse_speed_multiplier':1.18,'donkey_speed_multiplier':1.2,'mule_speed_multiplier':1.12,'donkey_cargo_columns':6,'impact_speed':.35,'impact_scale':10,'impact_max_damage':8,'impact_cooldown_ticks':20})
    
    def offer(id,item,count,price):return dict(id=id,item=item,count=count,price=price)
    cultures={
     'woodland':dict(color='50633c',accent='d4b578',timber='minecraft:spruce_log',wall='minecraft:spruce_planks',roof='minecraft:brown_wool',offers=[offer('rope','primitive_survival:rope',8,1),offer('resin','primitive_survival:resin',4,1),offer('leather','minecraft:leather',4,2),offer('meat','primitive_survival:cooked_game_meat',4,2)]),
     'river':dict(color='a87e4b',accent='4f9291',timber='minecraft:oak_log',wall='minecraft:mud_bricks',roof='minecraft:hay_block',offers=[offer('fish','minecraft:cooked_salmon',4,1),offer('clay','minecraft:clay_ball',8,1),offer('bottles','minecraft:glass_bottle',4,2),offer('pot','primitive_survival:fired_pot',1,2)]),
     'steppe':dict(color='8d4a36',accent='ddbb63',timber='minecraft:acacia_log',wall='minecraft:acacia_planks',roof='minecraft:orange_wool',offers=[offer('bronze','primitive_survival:bronze_ingot',1,3),offer('seeds','primitive_survival:sunflower_seeds',16,1),offer('rope','primitive_survival:rope',8,1),offer('saddle','minecraft:saddle',1,8)]),
     'arid':dict(color='466779',accent='dccda5',timber='minecraft:spruce_log',wall='minecraft:cobblestone',roof='minecraft:spruce_planks',offers=[offer('salt','primitive_survival:halite',8,1),offer('glass','minecraft:glass',4,2),offer('ash','primitive_survival:ash',8,1),offer('copper','minecraft:copper_ingot',1,3)]),
     'neanderthal':dict(color='6c5442',accent='b19a75',timber='minecraft:oak_log',wall='minecraft:cobblestone',roof='minecraft:brown_wool',offers=[])}
    write(D/'tribal_beta1/default.json',dict(cultures=cultures,human=dict(health=24,speed=.25,damage=2,resistance=.05),neanderthal=dict(health=30,speed=.27,damage=3,resistance=.35),rules=dict(scan_ticks=20,path_ticks=20,sleep_distance=96,detect_distance=32,chase_distance=60,combat_chase_distance=96,camp_spacing_chunks=32,counterfeit_detection=.35)))
    write(D/'worldgen/feature/beta_camp.json',{'type':'primitive_survival:beta_camp'})
    write(D/'worldgen/placed_feature/beta_camp.json',{'feature':'primitive_survival:beta_camp','placement':[{'type':'minecraft:biome'}]})
    variants={}
    for i,(name,culture) in enumerate(cultures.items()):
     # Preserve every old flag PNG. New river/mountain plans select the matching old golden/blue flag.
     flag_color,flag_accent={'river':('466779','dccda5'),'arid':('a87e4b','4f9291')}.get(name,(culture['color'],culture['accent']))
     im,p=image(A/f'textures/block/camp_standard_{name}.png',(16,16))
     p.rectangle((0,0,15,15),fill='#'+flag_color);p.rectangle((0,0,0,15),fill='#493829');p.rectangle((1,0,1,15),fill='#8e7050')
     for y in [2,7,12]:p.line([(3,y),(5,y-1),(8,y+2),(11,y-1),(14,y)],fill='#'+flag_accent,width=1)
     save(A/f'textures/block/camp_standard_{name}.png',im)
     def cube(a,b):return {'from':a,'to':b,'faces':{d:{'texture':'#cloth','uv':[0,0,16,16]} for d in ['up','down','north','south','east','west']}}
     write(A/f'models/block/camp_standard_{name}.json',{'parent':'minecraft:block/block','textures':{'cloth':f'primitive_survival:block/camp_standard_{name}','particle':f'primitive_survival:block/camp_standard_{name}'},'elements':[cube([6,0,6],[8,16,8]),cube([8,8,6],[15,16,7])]})
     variants[f'culture={i}']={'model':f'primitive_survival:block/camp_standard_{name}'}
    write(A/'blockstates/camp_standard.json',{'variants':variants})
    write(A/'models/item/camp_standard.json',{'parent':'primitive_survival:block/camp_standard_woodland'})
    write(A/'items/camp_standard.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/camp_standard'}})
    write(D/'loot_table/blocks/camp_standard.json',{'type':'minecraft:block','pools':[]})
    
    im,p=image(A/'textures/entity/bola_binding.png',(16,16))
    p.rectangle((0,0,15,7),fill='#947344')
    for y in range(0,8,2):
        p.line((0,y,15,y),fill='#d0af70')
        for x in range(0,16,4):p.line((x,y,x+1,y+1),fill='#5f492e')
    p.rectangle((0,8,15,15),fill='#55554d');p.rectangle((0,9,15,10),fill='#8b897c');p.line((0,12,15,12),fill='#6d6b61')
    save(A/'textures/entity/bola_binding.png',im)

    from pixel_art.tribes_2844 import neanderthal_atlas
    save(A/'textures/entity/neanderthal.png',neanderthal_atlas())
    
    # Native seat palette, a recognisable saddle plus chest and unified leather UVs.
    from pixel_art.saddle_2859 import saddle,bags
    save(RES/'assets/minecraft/textures/item/saddle.png',saddle())
    save(A/'textures/entity/saddle_bags.png',bags())
    
    ko={'item.primitive_survival.bola':'볼라','block.primitive_survival.camp_standard':'부족 깃대','entity.primitive_survival.tribesman':'부족민','entity.primitive_survival.neanderthal':'네안데르탈인','primitive.trade.title':'%s 교역','primitive.trade.offer':'%s ×%s · 금화 %s','primitive.trade.caught':'위조 금화가 발각되었습니다. 이 캠프가 적대적으로 변했습니다.','primitive.trade.status.0':'금화 우선 결제 · 재료 주머니도 사용','primitive.trade.status.1':'금화가 부족합니다','primitive.trade.status.2':'수납공간이 부족합니다','primitive.trade.status.3':'위조 금화 발각','primitive.trade.status.4':'거래할 수 없습니다','primitive.culture.woodland':'산림 부족','primitive.culture.river':'강가 부족','primitive.culture.steppe':'초원 부족','primitive.culture.arid':'건조지 부족','primitive.culture.neanderthal':'네안데르탈인','tag.item.primitive_survival.wooden_tool_remains':'나무를 포함한 도구'}
    en={'item.primitive_survival.bola':'Bola','block.primitive_survival.camp_standard':'Tribal Standard','entity.primitive_survival.tribesman':'Tribesperson','entity.primitive_survival.neanderthal':'Neanderthal','primitive.trade.title':'%s Trade','primitive.trade.offer':'%s ×%s · %s gold coins','primitive.trade.caught':'Counterfeit detected. This camp is now hostile.','primitive.trade.status.0':'Gold first · also uses material pouch','primitive.trade.status.1':'Not enough coins','primitive.trade.status.2':'Not enough inventory space','primitive.trade.status.3':'Counterfeit detected','primitive.trade.status.4':'Trade unavailable','primitive.culture.woodland':'Woodland tribe','primitive.culture.river':'River tribe','primitive.culture.steppe':'Steppe tribe','primitive.culture.arid':'Arid tribe','primitive.culture.neanderthal':'Neanderthals','tag.item.primitive_survival.wooden_tool_remains':'Tools with wooden remains'}
    ko.update({'primitive.culture.arid':'산악 부족','primitive.culture.river':'강변 부족','primitive.trade.accept':'제안 수락','primitive.trade.own_stock':'내 소지품','primitive.trade.pouch':'재료 주머니 %s','primitive.trade.their_stock':'상대 소지품','primitive.trade.you_receive':'내가 받을 물품','primitive.trade.they_receive':'상대가 받을 물품','primitive.trade.controls':'우클릭: 1개 · Shift+우클릭: 전부 · 집은 뒤 우클릭: 1개','primitive.trade.judgement.0':'양쪽 거래 칸에 물품을 제안하세요','primitive.trade.judgement.1':'상대가 이 조건에 동의합니다','primitive.trade.judgement.2':'상대는 제안이 턱없이 부족하다고 생각합니다','primitive.trade.judgement.8':'상대는 제안이 조금 부족하다고 생각합니다','primitive.trade.judgement.3':'위조 금화가 발각되었습니다','primitive.trade.judgement.4':'현재 거래할 수 없습니다','primitive.trade.judgement.5':'물품을 받을 공간이 부족합니다','primitive.trade.judgement.6':'물품을 교환했습니다','primitive.trade.judgement.7':'상대가 다른 사람과 거래 중입니다'})
    en.update({'primitive.culture.arid':'Mountain tribe','primitive.culture.river':'Riverside tribe','primitive.trade.accept':'Accept offer','primitive.trade.own_stock':'Your possessions','primitive.trade.pouch':'Material pouch %s','primitive.trade.their_stock':'Their possessions','primitive.trade.you_receive':'You receive','primitive.trade.they_receive':'They receive','primitive.trade.controls':'Right: one · Shift+right: all · Hold then right: one','primitive.trade.judgement.0':'Propose items in the exchange trays','primitive.trade.judgement.1':'They agree to these terms','primitive.trade.judgement.2':'Your offer is far too low','primitive.trade.judgement.8':'Your offer is slightly short','primitive.trade.judgement.3':'Counterfeit detected','primitive.trade.judgement.4':'Trade unavailable','primitive.trade.judgement.5':'Not enough room for the exchange','primitive.trade.judgement.6':'Items exchanged','primitive.trade.judgement.7':'They are trading with someone else'})
    for lang,extra in [('ko_kr',ko),('en_us',en)]:
     path=A/f'lang/{lang}.json';data=json.loads(path.read_text(encoding='utf8'));data.update(extra);write(path,data)

    from pale_2838_data import PALE_CULTURE
    files[D/'tribal_beta1/default.json']['cultures']['pale']=PALE_CULTURE
    files[A/'blockstates/camp_standard.json']['variants']['culture=5']={'model':'primitive_survival:block/camp_standard_pale'}
    return files,pictures

def main():
    check='--check' in sys.argv
    files,pictures=outputs()
    for path,value in files.items():
        if check: assert json.loads(path.read_text(encoding='utf8'))==value,str(path)
        else:
            path.parent.mkdir(parents=True,exist_ok=True)
            path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    for path,im in pictures.items():
        expected=(64,64) if path.name=='neanderthal.png' else (32,32) if '/item/' in path.as_posix() or path.name=='saddle_bags.png' else (16,16)
        assert im.size==expected
        colors={im.getpixel((x,y)) for y in range(im.height) for x in range(im.width)};assert len(colors)<=24 and all(c[3] in (0,255) for c in colors)
        if check:
            with Image.open(path) as actual: assert actual.convert('RGBA').tobytes()==im.tobytes(),str(path)
        else:
            path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
    print(f'BETA1_RESOURCES_OK pixels={len(pictures)} data={len(files)} readonly={check}')
if __name__=='__main__': main()
