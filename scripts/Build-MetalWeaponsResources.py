"""Direct integer-coordinate leaf swords, bronze dagger, data-defined edge wear and native crafting."""
from pathlib import Path
import argparse, hashlib, json,math
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';A=RES/'assets/primitive_survival';D=RES/'data/primitive_survival';P='primitive_survival:'
PALETTES={
 'bronze':['#302517','#5b4025','#856033','#af8643','#cfaa61','#ead08b','#fff0b5'],
 'iron':['#12171b','#242c30','#3b474b','#64777a','#91a5a5','#c3d0cb','#eff6e9'],
 'meteoric_iron':['#101314','#1d2426','#333c3d','#4e5b5d','#889c9d','#bbcbd0','#edf5ef'],
 'meteoric_iron_etched':['#303d45','#4b626e','#6c8997','#98b4bf','#bfd6db','#e0edf0','#f5fbf6']}

def legacy_weapon(metal,dagger=False,etched=False):
    colors=PALETTES[metal+('_etched' if etched else '')];im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    # Fixed individual pixels and polygons, never resampled, antialiased or derived from a photograph.
    outline=[(10,20),(12,15),(22,5),(30,1),(26,10),(17,20),(12,22)] if not dagger else [(10,20),(12,15),(19,10),(24,7),(22,12),(17,19),(12,22)]
    d.polygon(outline,fill=colors[0]);mask=Image.new('1',(32,32));ImageDraw.Draw(mask).polygon(outline,fill=1)
    for y in range(1,25):
        for x in range(1,31):
            if not mask.getpixel((x,y)):continue
            if not all(0<=xx<32 and 0<=yy<32 and mask.getpixel((xx,yy)) for xx,yy in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]):continue
            across=x+y;index=4 if across<=29 else 3 if across<=31 else 2
            if metal=='iron' or metal=='meteoric_iron' and not etched:index=max(1,index-2)
            if etched:
                # Parallel crossing iron/nickel lamellae on both fully polished faces.
                index=5 if (x+2*y)%6==0 else 1 if (2*x-y)%7==0 else 4 if across<=31 else 3
            d.point((x,y),fill=colors[index])
    d.line([(12,17),(22,7),(29,2)] if not dagger else [(12,17),(20,10),(23,8)],fill=colors[5],width=1)
    d.line([(13,21),(18,18),(25,11),(28,6)] if not dagger else [(13,21),(18,17),(22,12)],fill=colors[4],width=1)
    if not etched:
        d.line([(14,17),(19,12),(25,5)] if not dagger else [(14,17),(19,12)],fill=colors[3],width=1)
    if metal=='meteoric_iron' and not etched:
        for x,y in [(16,15),(20,12),(22,8),(17,18)]:
            if mask.getpixel((x,y)):d.point((x,y),fill='#72533b')
    # Splayed crescent guard, riveted shoulders and a rounded solid pommel from the reference.
    d.polygon([(7,19),(9,19),(13,23),(13,26),(11,25),(10,23),(8,22),(6,22)],fill=colors[0])
    d.line([(7,20),(9,20),(12,23),(12,25)],fill=colors[4],width=1)
    d.point((8,20),fill=colors[6]);d.point((12,24),fill=colors[6])
    d.polygon([(3,26),(7,22),(10,25),(6,29)],fill=colors[0])
    d.line([(4,26),(7,23),(8,24),(5,27)],fill=colors[3],width=1)
    for x,y in [(5,26),(6,25),(7,24)]:d.point((x,y),fill=colors[5])
    d.polygon([(1,26),(3,25),(7,29),(6,31),(4,31),(1,28)],fill=colors[0])
    d.line([(2,26),(6,30)],fill=colors[4],width=1);d.point((2,27),fill=colors[5])
    return im

def recolor_longsword(iron, palette):
    def rgba(c):return tuple(bytes.fromhex(c[1:]+'ff'))
    tones={rgba(k):rgba(v) for k,v in zip(PALETTES['iron'],palette,strict=True)}
    result=iron.copy()
    for y in range(32):
        for x in range(32):
            pixel=iron.getpixel((x,y))
            if pixel[3]:result.putpixel((x,y),tones[pixel])
    return result


def weapon(metal,dagger=False,etched=False):
    if dagger:return legacy_weapon(metal,True,etched)
    if metal=='bronze':
        return recolor_longsword(weapon('iron'),PALETTES['bronze'])
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);meteor=metal=='meteoric_iron'
    # Every contour is authored at final32px. The meteorite blade is a narrow, gently curved katana.
    outline=([(11,21),(16,16),(21,10),(26,3),(30,0),(29,5),(25,12),(19,19),(13,23)] if meteor else
             [(11,21),(12,18),(28,2),(31,0),(29,4),(14,22)])
    dark=['#17191a','#252627','#343536','#494744','#615c54']
    polish=['#30383c','#455055','#606e73','#7d8a8c','#a1aca9','#c4cdc5','#e1e6d6','#f1f2df']
    c=polish if meteor and etched else dark if meteor else PALETTES[metal]
    mask=Image.new('1',(32,32));ImageDraw.Draw(mask).polygon(outline,fill=1)
    for y in range(32):
        for x in range(32):
            if not mask.getpixel((x,y)):continue
            if meteor and etched:
                tone=5 if x+y<31 else 3
                if (x+y)%6==0:tone=2
                elif (x+y)%6==1:tone=6
                if (x-2*y)%11==0:tone=7
            else:tone=2 if x+y<31 else 1
            im.putpixel((x,y),tuple(bytes.fromhex(c[tone][1:]+'ff')))
    if meteor and etched:
        lamellae=Image.new('RGBA',(32,32));ld=ImageDraw.Draw(lamellae)
        for x,y in [(15,19),(18,16),(21,12),(25,7),(28,3)]:
            ld.line([(x-1,y),(x+1,y+1)],fill=polish[2]);ld.line([(x,y-1),(x-1,y+1)],fill=polish[6])
        for y in range(32):
            for x in range(32):
                px=lamellae.getpixel((x,y))
                if px[3] and mask.getpixel((x,y)):im.putpixel((x,y),px)
    edge=[(13,22),(19,18),(25,11),(28,5),(29,2)] if meteor else [(13,21),(20,14),(28,5),(30,1)]
    # The raw oxide faces remain dark; ONLY the actual cutting bevel is exposed polished steel.
    edge_layer=Image.new('RGBA',(32,32));ed=ImageDraw.Draw(edge_layer)
    ed.line(edge,fill=polish[6] if meteor else c[5]);ed.line([(x-1,y) for x,y in edge],fill=polish[7] if meteor else c[6])
    if metal=='iron':ed.line([(12,20),(20,12),(29,2)],fill=c[3]);ed.line([(13,20),(21,12),(29,3)],fill=c[4])
    if meteor and not etched:ed.line([(14,18),(20,11),(25,5)],fill=dark[0]);ed.point((19,14),fill='#503626')
    for y in range(32):
        for x in range(32):
            px=edge_layer.getpixel((x,y))
            if px[3] and mask.getpixel((x,y)):im.putpixel((x,y),px)
    if meteor:
        # Same dark wood, pale wrap and restrained fitting colors as the approved meteoric dagger.
        d.line([(9,20),(14,25)],fill='#302a23',width=3);d.line([(10,20),(14,24)],fill='#a99b78')
        d.polygon([(10,23),(13,25),(7,31),(4,30),(4,28)],fill='#352a20');d.line([(10,25),(6,29)],fill='#846748',width=2)
        for x,y in [(9,26),(7,28)]:d.line([(x-1,y-1),(x+1,y+1)],fill='#b6a17a')
        d.line([(4,29),(6,31)],fill='#302a23');d.point((5,29),fill='#c6b58e')
    else:
        # The guard tapers into a continuous grip with a single diagonal highlight.
        d.line([(11,18),(27,2),(31,0)],fill=c[1])
        d.point([(17,19),(22,13),(27,7)],fill=c[1])
        d.line([(15,22),(20,16),(26,9),(30,4),(31,1)],fill=c[0])
        rows = [
            '.......011111',
            '.......464321',
            '.......012453',
            '........03464310',
            '.......0341240',
            '......03531050',
            '.....035310040',
            '...0035310..10',
            '..0535310',
            '.0364310',
            '.0135410',
            '..012540',
            '...0110',
        ]
        for y,row in enumerate(rows,19):
            for x,tone in enumerate(row):
                if tone!='.':d.point((x,y),fill=c[int(tone)])
    return im

def held_display(meteor=False):
    result={};old_grip=(6.5/32,6.5/32,0);grip=(8.5/32,5.5/32,0) if meteor else old_grip
    for mode,scale,y,z,angle in [('thirdperson',.85,4,.5,55),('firstperson',.68,3.2,1.13,25)]:
        for left in [False,True]:
            rot=[0,90 if left else -90,-angle if left else angle];t=[0 if mode=='thirdperson' else 1.13,y,z];new=scale*1.25
            # Rz then Ry (rotationXYZ, X=0); keep the actual grip fixed as the blade grows.
            dx=scale*(old_grip[0]-.5)-new*(grip[0]-.5);dy=scale*(old_grip[1]-.5)-new*(grip[1]-.5)
            rz=math.radians(-rot[2] if left else rot[2]);ry=math.radians(-rot[1] if left else rot[1]);vx=math.cos(rz)*dx-math.sin(rz)*dy;vy=math.sin(rz)*dx+math.cos(rz)*dy
            delta=[math.cos(ry)*vx,vy,-math.sin(ry)*vx]
            if left:delta[0]=-delta[0]
            result[mode+('_lefthand' if left else '_righthand')]={'rotation':rot,'translation':[round(a+b*16,6) for a,b in zip(t,delta)],'scale':[new]*3}
    # Undo the old end-over-end flip. Roll180 about the diagonal handle/blade axis instead:
    # Q(x,y,z)=(y,x,-z), so the long axis(1,1,0) and the physical grip stay fixed.
    # Ry(+-90) Rz(a) Q = Ry(-+90) Rz(90-a), including native left-hand mirroring.
    for name,display in result.items():
        left=name.endswith('lefthand');r=display['rotation'];rz=math.radians(-r[2] if left else r[2]);ry=math.radians(-r[1] if left else r[1]);scale=display['scale'][0]
        dx=scale*(grip[0]-grip[1]);dy=-dx
        vx=math.cos(rz)*dx-math.sin(rz)*dy;vy=math.sin(rz)*dx+math.cos(rz)*dy
        shift=[math.cos(ry)*vx,vy,-math.sin(ry)*vx]
        if left:shift[0]=-shift[0]
        display['translation']=[round(t+16*v,6) for t,v in zip(display['translation'],shift)]
        r[1]=-r[1];r[2]=(-90 if left else 90)-r[2]
    return result

def images():
    result={metal+'_longsword':weapon(metal) for metal in ['bronze','iron','meteoric_iron']}
    result['meteoric_iron_longsword_etched']=weapon('meteoric_iron',etched=True)
    result['bronze_knife']=weapon('bronze',dagger=True)
    return result

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');check=parser.parse_args().check
    def write(path,value):
        from weapon_283_data import patches
        if path.is_relative_to(D/"hand_recipes"):
            key=str(path.relative_to(D/"hand_recipes")).replace("\\","/").removesuffix(".json")
            value=patches().get(key,value)
        if check:assert json.loads(path.read_text(encoding='utf-8'))==value,path
        else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    def append(path,items,key='values'):
        value=json.loads(path.read_text(encoding='utf-8')) if path.exists() else dict(replace=False,values=[])
        for item in items:
            if item not in value[key]:value[key].append(item)
        write(path,value)
    config=dict(materials={m:dict(damage=5 if m=='bronze' else 9 if m=='meteoric_iron' else 8,durability=n) for m,n in [('bronze',200),('iron',250),('meteoric_iron',375)]},longsword_reach=4.0,longsword_speed=1.6,edge_fraction=.1,edge_damage=1,stone_wear=1)
    config['materials']['bronze']['longsword_damage']=7
    write(D/'equipment/metal_weapons.json',config)
    longs=[P+m+'_longsword' for m in ['bronze','iron','meteoric_iron']]
    sharp=[P+'bronze_knife',P+'iron_knife',P+'meteoric_iron_knife',*longs]
    sharp += ['minecraft:iron_axe','minecraft:iron_spear',P+'bronze_axe',P+'bronze_spear']
    sharp=[v for item in sharp for v in ([item,item.replace(':iron_',':netherite_')] if ':iron_' in item else [item])]
    retired=['minecraft:'+m+suffix for m in ['copper','golden','diamond'] for suffix in ['_axe','_spear']]
    for item in retired:
        path=D/('hand_recipes/sharpening/'+item.replace(':','/')+'.json')
        if check:assert not path.exists(),path
        else:path.unlink(missing_ok=True)
    write(D/'tags/item/sharpenable.json',dict(replace=False,values=sharp))
    append(RES/'data/minecraft/tags/item/swords.json',longs)
    append(D/'tags/item/tools/knife.json',[P+'bronze_knife'])
    manifest={}
    for name,im in images().items():
        path=A/f'textures/item/{name}.png';pixels=[im.getpixel((x,y)) for y in range(32) for x in range(32)];assert im.size==(32,32) and {p[3] for p in pixels}<={0,255}
        assert len(set(pixels))<=16
        if check:assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),name
        else:path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
        write(A/f'items/{name}.json',dict(model=dict(type='minecraft:model',model=P+'item/'+name)))
        model=dict(parent=P+'item/knife_grip' if name=='bronze_knife' else 'minecraft:item/handheld',textures=dict(layer0=P+'item/'+name))
        if name!='bronze_knife':model['display']=held_display(name.startswith('meteoric_iron'))
        write(A/f'models/item/{name}.json',model)
        colors=sorted(set(pixels));manifest[name]=dict(size=[32,32],sha256=hashlib.sha256(path.read_bytes()).hexdigest(),palette=[list(c) for c in colors],grid=[[colors.index(im.getpixel((x,y))) for x in range(32)] for y in range(32)])
    write(ROOT/'art/pixels/metal-weapons-0.30.1/layers.json',manifest)
    def recipe(key,output,materials,tools=None,**extra):
        write(D/f'hand_recipes/{key}.json',dict(category='technology',station='hand',materials=[dict(item=item,count=count) for item,count in materials],tools=[tools or {}],result=dict(item=output,count=1),**extra))
    for metal in ['bronze','iron','meteoric_iron']:
        ingot='minecraft:iron_ingot' if metal=='iron' else P+('meteoric_iron_chunk' if metal=='meteoric_iron' else 'bronze_ingot')
        recipe('weapons/'+metal+'_longsword',P+metal+'_longsword',[(ingot,2),(P+'branch',1)],dict(iron_hammer=1),allow_translation=True,layouts=[[dict(slot=1,ingredient=0,count=1),dict(slot=4,ingredient=0,count=1),dict(slot=7,ingredient=1,count=1)]])
    recipe('weapons/bronze_knife',P+'bronze_knife',[(P+'bronze_ingot',1),(P+'branch',1)],dict(iron_hammer=1),shapeless=True)
    for item in sharp:
        recipe('sharpening/'+item.replace(':','/'),item,[(item,1),(P+'whetstone',1)],shapeless=True,operation='sharpen')
    recipe('meteoric_iron/etch_longsword',P+'meteoric_iron_longsword',[(P+'meteoric_iron_longsword',1),(P+'filled_pot',1),(P+'whetstone',1)],shapeless=True,operation='meteor_etch',pot_slots={'3':'vinegar'})
    path=D/'creative/order.json';value=json.loads(path.read_text(encoding='utf-8'))
    for group,item in [('tools',P+'bronze_knife'),('weapons',longs[0]),('weapons',longs[1])]:
        if item not in value['groups'][group]:value['groups'][group].append(item)
    if longs[2] not in value['groups']['meteoric_iron']:value['groups']['meteoric_iron'].insert(3,longs[2])
    write(path,value)
    path=D/'recipe_book/order.json';value=json.loads(path.read_text(encoding='utf-8'));group=next(g for g in value['groups'] if g['name']=='metalworking_and_iron_equipment')
    group['recipes']=[key for key in group['recipes'] if key not in [P+'sharpening/'+item.replace(':','/') for item in retired]]
    ids=[P+'weapons/bronze_knife',*[P+'weapons/'+m+'_longsword' for m in ['bronze','iron','meteoric_iron']],P+'meteoric_iron/etch_longsword',*[P+'sharpening/'+item.replace(':','/') for item in sharp]]
    for key in ids:
        if key not in group['recipes']:group['recipes'].append(key)
    write(path,value)
    for locale in ['ko_kr','en_us']:
        path=A/f'lang/{locale}.json';value=json.loads(path.read_text(encoding='utf-8'));ko=locale=='ko_kr'
        for key,text in list(value.items()):
            if '_knife' in key or key.endswith('.knife'):value[key]=text.replace('칼','단검') if ko else text.replace('Knife','Dagger').replace('knife','dagger')
        for m,korean,english in [('bronze','청동','Bronze'),('iron','철','Iron'),('meteoric_iron','운철','Meteoric Iron')]:value['item.primitive_survival.'+m+'_longsword']=korean+' 장검' if ko else english+' Longsword'
        value['item.primitive_survival.bronze_knife']='청동 단검' if ko else 'Bronze Dagger'
        value['item.primitive_survival.meteoric_iron_longsword_etched']='무늬 처리 운철 장검' if ko else 'Etched Meteoric Iron Longsword'
        value['primitive.sharpened']='날 갈기: 피해량 +1 (내구도 %s 소모까지)' if ko else 'Sharpened: +1 damage (%s durability wear remaining)'
        write(path,value)
    if not check:
        out=Image.new('RGBA',(32*8*5,32*8),(42,46,49,255))
        for n,im in enumerate(images().values()):
            # Preview only: nearest-neighbor integer magnification of the actual final PNG.
            out.alpha_composite(im.resize((256,256),Image.Resampling.NEAREST),(n*256,0))
        out.save(ROOT/'art/preview-metal-weapons-0.30.1.png')
    print('METAL_WEAPONS_OK direct32 slender swords and meteoric katana;25percent larger, grip-preserving axial half-turn; bronze dagger and all combat/recipe values preserved')
if __name__=='__main__':main()
