"""Direct integer 16px meteorite surface /32px equipment /64x32 native armor UV, and isolated data."""
from pathlib import Path
from greaves_recipe import greaves_recipe
from PIL import Image,ImageDraw
import json,hashlib,argparse
from pixel_art.greek_armor import armor,ARMOR_PALETTES
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';A=RES/'assets/primitive_survival';D=RES/'data/primitive_survival';P='primitive_survival:'
DARK=['#17191a','#252627','#343536','#494744','#615c54','#82786a','#a59c8a','#c6c1b2']
POLISHED=['#30383c','#455055','#606e73','#7d8a8c','#a1aca9','#c4cdc5','#e1e6d6','#f1f2df']
RUST=['#503626','#765039','#9b6b45']
def rgba(c):return tuple(bytes.fromhex(c[1:]+'ff'))
def pattern(x,y,tone):
    if tone<2:return tone
    if (x+y)%8==0:return max(1,tone-2)
    if (x+y)%8==1:return min(7,tone+1)
    if (x-y)%13==0:return max(1,tone-1)
    return tone
def surface():
    im=Image.new('RGBA',(16,16),DARK[2]);d=ImageDraw.Draw(im)
    for box,c in [((0,0,15,2),1),((0,10,3,15),1),((12,9,15,15),1),((5,0,8,1),3),((0,5,2,9),3)]:d.rectangle(box,fill=DARK[c])
    for x,y in [(3,4),(11,3),(7,10),(13,12),(1,13)]:
        d.polygon([(x-2,y),(x-1,y-2),(x+1,y-2),(x+2,y),(x+1,y+2),(x-1,y+2)],fill=DARK[1]);d.line([(x-1,y-1),(x,y-1),(x+1,y)],fill=DARK[0]);d.line([(x-1,y+1),(x,y+2),(x+1,y+1)],fill=DARK[4])
    d.polygon([(6,3),(8,2),(9,3),(8,5),(6,5)],fill=RUST[0]);d.point((7,3),fill=RUST[1]);d.point((8,4),fill=RUST[2]);d.line([(10,13),(11,14),(12,14)],fill=RUST[1]);d.point((11,13),fill=RUST[0]);return im
def chunk():
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    d.polygon([(6,9),(11,5),(19,4),(25,9),(28,17),(24,25),(17,28),(8,25),(4,18)],fill=DARK[0])
    d.polygon([(7,10),(12,6),(19,6),(24,10),(22,18),(16,22),(7,20),(5,17)],fill=DARK[4]);d.polygon([(7,20),(16,22),(22,18),(26,16),(23,24),(17,26),(9,24)],fill=DARK[2])
    d.line([(8,10),(13,7),(18,7)],fill=DARK[6]);d.polygon([(10,12),(13,10),(16,12),(15,15),(11,16)],fill=DARK[1]);d.line([(11,15),(14,16),(16,14)],fill=DARK[5]);d.line([(20,9),(23,11),(22,14)],fill=DARK[5]);d.polygon([(18,20),(21,19),(22,21),(20,24),(18,23)],fill=RUST[0]);d.line([(19,20),(20,21)],fill=RUST[1]);return im
def knife(etched):
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);c=POLISHED if etched else DARK
    d.polygon([(23,1),(26,2),(25,9),(20,18),(16,21),(13,18),(17,14),(21,5)],fill=c[0]);d.polygon([(23,3),(24,3),(23,9),(19,17),(16,19),(15,18),(19,13)],fill=c[3]);d.line([(24,3),(24,8),(20,17),(16,20)],fill=POLISHED[6]);d.line([(24,4),(23,9),(19,17)],fill=POLISHED[7]);
    if etched:
        d.line([(22,5),(23,6),(21,7),(22,8)],fill=c[5]);d.line([(20,10),(22,11),(19,12),(20,13)],fill=c[6]);d.line([(17,15),(19,16),(16,17)],fill=c[5])
    else:d.line([(21,7),(21,10),(18,15)],fill=c[1]);d.point((18,14),fill=RUST[0])
    d.line([(12,17),(17,22)],fill='#302a23',width=2);d.line([(13,18),(16,21)],fill='#a99b78');d.polygon([(12,20),(15,23),(9,30),(5,29),(5,26)],fill='#352a20');d.line([(12,22),(7,28)],fill='#846748',width=2);d.line([(10,24),(12,26)],fill='#b6a17a');d.point((7,28),fill='#c6b58e');return im
def equipment(chest,etched):
    original=armor('iron',chest).im;old=[rgba(c) for c in ARMOR_PALETTES['iron']];colors=[rgba(c) for c in (POLISHED if etched else DARK)];im=original.copy()
    for y in range(32):
        for x in range(32):
            p=original.getpixel((x,y))
            if p in old:
                tone=old.index(p);im.putpixel((x,y),colors[tone])
                if etched:im.putpixel((x,y),colors[pattern(x,y,tone)])
    if not etched:
        for x,y in ([(10,12),(11,12),(18,20),(19,21),(8,25)] if chest else [(10,7),(11,7),(22,18),(23,19)]):
            if im.getpixel((x,y))[3]:im.putpixel((x,y),rgba(RUST[0 if x%2 else 1]))
    return im
def atlas(etched):
    source=json.loads((ROOT/'art/blockbench/user-armor-0.15.6/pixels.json').read_text(encoding='utf-8'))['toneGrid'];colors=[rgba(c) for c in (POLISHED if etched else DARK)];im=Image.new('RGBA',(64,32))
    for y,row in enumerate(source):
        for x,s in enumerate(row):
            if s=='.':continue
            tone=int(s)
            if etched:tone=pattern(x,y,tone)
            im.putpixel((x,y),colors[tone])
    if not etched:
        for x,y in [(10,9),(11,9),(18,24),(19,25),(27,28),(2,10),(29,13)]:
            if im.getpixel((x,y))[3]:im.putpixel((x,y),rgba(RUST[x%2]))
    return im
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');check=parser.parse_args().check
    def write(path,value):
        from weapon_283_data import patches
        if path.is_relative_to(D/"hand_recipes"):
            key=str(path.relative_to(D/"hand_recipes")).replace("\\","/").removesuffix(".json")
            value=patches().get(key,value)
        if check:assert json.loads(path.read_text(encoding='utf-8'))==value,path
        else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    config=dict(knife=dict(base_damage=3,speed_delta=-1.2,durability=375),armor=dict(durability_factor=20,helmet_defense=5,chest_defense=14,enchantability=12,toughness=4,knockback_resistance=.05),whetstone_uses=4096)
    write(D/'equipment/meteoric_iron.json',config)
    write(D/'tags/worldgen/biome/has_meteoric_iron.json',dict(replace=False,values=['minecraft:'+v for v in ['desert','badlands','eroded_badlands','wooded_badlands','savanna_plateau']]))
    write(D/'tags/block/meteoric_iron_ground.json',dict(replace=False,values=['#minecraft:sand','#minecraft:terracotta','#minecraft:dirt','#minecraft:base_stone_overworld','minecraft:gravel']+[P+v for v in ['chert','shale','hornfels','obsidian','quartzite','granite','basalt','limestone','sandstone']]))
    write(D/'worldgen/feature/meteoric_iron.json',dict(type=P+'meteoric_iron'))
    write(D/'worldgen/placed_feature/meteoric_iron.json',dict(feature=P+'meteoric_iron',placement=[dict(type='minecraft:rarity_filter',chance=4096),dict(type='minecraft:in_square'),dict(type='minecraft:heightmap',heightmap='WORLD_SURFACE_WG'),dict(type='minecraft:biome')]))
    variants={}
    for burial in range(2,5):
        y=-.8*burial;boxes=[([5,y,5],[11,y+8,11]),([4,y+1,6],[12,y+5,10]),([7,y+2,4],[11,y+7,12])]
        elements=[dict(from_=lo,to=hi,faces={face:dict(texture='#surface',uv=[0,0,16,16]) for face in ['north','east','south','west','up','down']}) for lo,hi in boxes]
        for e in elements:e['from']=e.pop('from_')
        write(A/f'models/block/meteoric_iron_{burial}.json',dict(parent='minecraft:block/block',textures=dict(particle=P+'block/meteoric_iron',surface=P+'block/meteoric_iron'),elements=elements))
        variants[f'burial={burial}']=dict(model=P+f'block/meteoric_iron_{burial}')
    write(A/'blockstates/meteoric_iron.json',dict(variants=variants));write(A/'items/meteoric_iron.json',dict(model=dict(type='minecraft:model',model=P+'block/meteoric_iron_3')))
    write(D/'loot_table/blocks/meteoric_iron.json',dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=P+'meteoric_iron')],conditions=[dict(condition='minecraft:survives_explosion')])]))
    images={'block/meteoric_iron':surface(),'item/meteoric_iron_chunk':chunk()}
    for etched in [False,True]:
        suffix='_etched' if etched else ''
        images['item/meteoric_iron_knife'+suffix]=knife(etched)
        for kind,chest in [('helmet',False),('chestplate',True)]:images['item/meteoric_iron_'+kind+suffix]=equipment(chest,etched)
        images['entity/equipment/humanoid/meteoric_iron'+suffix]=atlas(etched)
        write(A/f'equipment/meteoric_iron{suffix}.json',dict(layers=dict(humanoid=[dict(texture=P+'meteoric_iron'+suffix)],**({'humanoid_leggings':[dict(texture=P+'meteoric_iron_greaves_etched')]} if etched else {}))))
    manifest={}
    for name,im in images.items():
        assert all(p[3] in (0,255) for p in im.get_flattened_data());assert len(set(im.get_flattened_data()))<=24
        path=A/f'textures/{name}.png'
        if check:assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),name
        else:path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
        palette=sorted(set(im.get_flattened_data()));lookup={p:hex(i)[2:] for i,p in enumerate(palette)}
        manifest[name]=dict(size=list(im.size),palette=[list(c) for c in palette],rows=[''.join(lookup[im.getpixel((x,y))] for x in range(im.width)) for y in range(im.height)],sha256=hashlib.sha256(path.read_bytes()).hexdigest())
        if name.startswith('item/'):
            key=name.split('/',1)[1];write(A/f'items/{key}.json',dict(model=dict(type='minecraft:model',model=P+'item/'+key)));write(A/f'models/item/{key}.json',dict(parent=P+'item/knife_grip' if key.startswith('meteoric_iron_knife') else 'minecraft:item/generated',textures=dict(layer0=P+name)))
    write(ROOT/'art/pixels/meteoric-iron-0.17.0/layers.json',manifest)
    def recipe(name,materials,tools,result,count=1,station='large_hearth',**extra):
        write(D/f'hand_recipes/meteoric_iron/{name}.json',dict(category='technology',station=station,materials=[dict(item=item,count=n) for item,n in materials],tools=[tools],result=dict(item=P+result,count=count),**extra))
    recipe('refine',[(P+'meteoric_iron',1)],dict(iron_axe=1,iron_hammer=1),'meteoric_iron_chunk',16,auto_process=True,duration=400,completion_sound='minecraft:block.anvil.use')
    recipe('knife',[(P+'meteoric_iron_chunk',2),(P+'branch',1)],dict(iron_hammer=1),'meteoric_iron_knife',duration=320,layouts=[[dict(slot=1,ingredient=0,count=1),dict(slot=4,ingredient=0,count=1),dict(slot=7,ingredient=1,count=1)]],completion_sound='minecraft:block.anvil.use')
    for kind,slots in [('helmet',[0,1,2,3,5]),('chestplate',[0,2,3,4,5,6,7,8])]:
        recipe(kind,[(P+'meteoric_iron_chunk',len(slots))],dict(iron_hammer=1),'meteoric_iron_'+kind,duration=480,layouts=[[dict(slot=s,ingredient=0,count=1) for s in slots]],completion_sound='minecraft:block.anvil.use')
    write(D/'hand_recipes/meteoric_iron/greaves.json',greaves_recipe('meteoric_iron'))
    for kind in ['knife','helmet','chestplate','greaves']:
        recipe('etch_'+kind,[(P+'meteoric_iron_'+kind,1),(P+'filled_pot',1),(P+'whetstone',1)],{},'meteoric_iron_'+kind,station='hand',shapeless=True,operation='meteor_etch',pot_slots={'3':'vinegar'})
    for tag in ['tools/knife','repairs_meteoric_iron_armor']:
        path=D/f'tags/item/{tag}.json';value=json.loads(path.read_text(encoding='utf-8')) if path.exists() else dict(replace=False,values=[]);item=P+('meteoric_iron_knife' if tag=='tools/knife' else 'meteoric_iron_chunk')
        if item not in value['values']:value['values'].append(item)
        write(path,value)
    for tag,suffix in [('head_armor','helmet'),('chest_armor','chestplate'),('trimmable_armor','helmet'),('trimmable_armor','chestplate')]:
        path=RES/f'data/minecraft/tags/item/{tag}.json';value=json.loads(path.read_text(encoding='utf-8'));item=P+'meteoric_iron_'+suffix
        if item not in value['values']:value['values'].append(item)
        write(path,value)
    path=D/'creative/order.json';value=json.loads(path.read_text(encoding='utf-8'));value['groups']['meteoric_iron']=[P+v for v in ['meteoric_iron','meteoric_iron_chunk','meteoric_iron_knife','meteoric_iron_knife_blade','meteoric_iron_longsword','meteoric_iron_longsword_blade','meteoric_iron_helmet','meteoric_iron_chestplate','meteoric_iron_greaves']];write(path,value)
    path=D/'recipe_book/order.json';value=json.loads(path.read_text(encoding='utf-8'));group=next(g for g in value['groups'] if g['name']=='metalworking_and_iron_equipment')
    for name in ['refine','knife','helmet','chestplate','etch_knife','etch_helmet','etch_chestplate','greaves','etch_greaves']:
        key=P+'meteoric_iron/'+name
        if key not in group['recipes']:group['recipes'].append(key)
    write(path,value)
    for locale in ['ko_kr','en_us']:
        path=A/f'lang/{locale}.json';value=json.loads(path.read_text(encoding='utf-8'));ko=locale=='ko_kr'
        value['block.primitive_survival.meteoric_iron']='운철' if ko else 'Meteoric Iron'
        for kind,korean,english in [('chunk','덩어리','Chunk'),('knife','단검','Dagger'),('helmet','투구','Helmet'),('chestplate','흉갑','Cuirass'),('greaves','각반','Greaves')]:
            value['item.primitive_survival.meteoric_iron_'+kind]=('운철 '+korean) if ko else 'Meteoric Iron '+english
            if kind!='chunk':value['item.primitive_survival.meteoric_iron_'+kind+'_etched']=('무늬 처리 운철 '+korean) if ko else 'Etched Meteoric Iron '+english
        write(path,value)
    print('METEORIC_IRON_RESOURCES_OK',len(images),'direct pixel assets; 9 recipes; surface-only single deposit; 1/4096 eligible chunks')
    if not check:
        sheet=Image.new('RGB',(600,480),'#323b3e');draw=ImageDraw.Draw(sheet)
        keys=['item/meteoric_iron_chunk','item/meteoric_iron_knife','item/meteoric_iron_helmet','item/meteoric_iron_chestplate','item/meteoric_iron_knife_etched','item/meteoric_iron_helmet_etched','item/meteoric_iron_chestplate_etched','block/meteoric_iron']
        for i,key in enumerate(keys):
            x=(i%4)*150;y=(i//4)*240;im=images[key];zoom=im.resize((128,128),Image.Resampling.NEAREST);sheet.paste(zoom,(x+10,y+18),zoom);draw.text((x+5,y+160),key.split('/')[-1].replace('meteoric_iron','Meteor'),fill='#eeeeee')
        sheet.save(ROOT/'art/preview-meteoritic-iron-0.17.0.png')
if __name__=='__main__':main()
