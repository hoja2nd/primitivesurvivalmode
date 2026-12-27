"""Data-driven metal processing and helmet/chest armor. Existing item IDs and recipes are retained."""
from pathlib import Path
from greaves_recipe import greaves_recipe
import json,sys
from PIL import Image,ImageDraw
from pixel_art.distillation_revision import PALETTES
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';DATA=RES/'data/primitive_survival';ASSETS=RES/'assets/primitive_survival'
METALS={'copper':'구리','bronze':'청동','brass':'황동','iron':'철','gold':'금','tin':'주석','lead':'납','zinc':'아연','netherite':'네더라이트'}
CHECK='--check' in sys.argv
def write(path,data):
    if CHECK:assert json.loads(path.read_text(encoding='utf-8'))==data,path
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def iid(metal,suffix):return ('minecraft:' if metal in ['copper','iron','gold','netherite'] and suffix=='ingot' or metal in ['copper','iron','gold'] and suffix=='nugget' else 'primitive_survival:')+metal+'_'+suffix
def equipment_texture(metal):
    from pixel_art.greek_armor import atlas
    im=atlas(metal)
    path=ASSETS/f'textures/entity/equipment/humanoid/{metal}.png'
    if CHECK:
        actual=Image.open(path).convert('RGBA');assert actual.size==(64,32) and actual.tobytes()==im.tobytes(),path
        if metal=='iron':
            from pixel_art.user_armor import SOURCE
            assert path.read_bytes()==(SOURCE/'iron_armor.png').read_bytes(), 'User iron PNG bytes changed'
    else:
        path.parent.mkdir(parents=True,exist_ok=True)
        if metal=='iron':
            # Keep the user's embedded original PNG bytes as well as its texels.
            from pixel_art.user_armor import SOURCE
            path.write_bytes((SOURCE/'iron_armor.png').read_bytes())
        else:im.save(path)

def recipe(name,metal,station,count,result,tools,**extra):
    yield_count=9 if result.endswith("nugget") else (2 if metal=="iron" else 4) if result.endswith("_plate") else 1
    write(DATA/f'hand_recipes/{name}.json',{'category':'technology','station':station,'materials':[{'item':iid(metal,'plate' if station=='large_hearth' else 'ingot'),'count':count}],'tools':[tools],'result':{'item':result,'count':yield_count},**extra})
def main():
    write(DATA/'equipment/plate_materials.json',{'metals':{m:dict(ingot=iid(m,'ingot'),nugget=iid(m,'nugget'),**({'new_nugget':True} if m in ['brass','netherite'] else {}),**({'fire_resistant':True} if m=='netherite' else {})) for m in METALS},'armor':{'bronze':{'durability_factor':14,'helmet_defense':4,'chest_defense':10,'enchantability':9,'toughness':2,'knockback_resistance':.025},'brass':{'durability_factor':11,'helmet_defense':3,'chest_defense':9,'enchantability':9,'toughness':1,'knockback_resistance':.025}},'native_upper_armor_defense':{'iron':{'helmet':4,'chestplate':14,'toughness':3,'knockback_resistance':.05},'gold':{'helmet':1,'chestplate':3,'toughness':0,'knockback_resistance':0}}})
    for role,tools in [('iron_axe',['minecraft:iron_axe']),('iron_hammer',['primitive_survival:iron_hammer','primitive_survival:netherite_hammer'])]:
        write(DATA/f'tags/item/tools/{role}.json',{'replace':False,'values':tools})
    custom=[];order=[]
    for m in METALS:
        recipe(m+'_nuggets',m,'hand',1,iid(m,'nugget'),{'iron_axe':1,'hammer':1},shapeless=True);order.append('primitive_survival:'+m+'_nuggets')
        recipe(m+'_plates',m,'hearth',1,iid(m,'plate'),{'iron_hammer':1},auto_process=True,duration=200,completion_sound='minecraft:block.anvil.use');custom.append(m+'_plate')
        if m in ['brass','netherite']:custom.append(m+'_nugget')
    for m in ['bronze','brass','iron','gold']:
        write(DATA/f"hand_recipes/{m}_greaves.json",greaves_recipe(m))
        for kind,slots,duration in [('helmet',[0,1,2,3,5],320),('chestplate',[0,2,3,4,5,6,7,8],480)]:
            if m=='iron':
                slots=[0,1,2] if kind=='helmet' else [0,2,4,7]
            result=('minecraft:' if m in ['iron','gold'] else 'primitive_survival:')+('golden' if m=='gold' else m)+'_'+kind
            recipe(m+'_'+kind,m,'large_hearth',len(slots),result,{'iron_hammer':1},duration=duration,allow_translation=kind=='helmet',completion_sound='minecraft:block.anvil.use',layouts=[[{'slot':s,'ingredient':0,'count':1} for s in slots]])
            if m in ['bronze','brass']:custom.append(m+'_'+kind)
        if m in ['bronze','brass']:
            write(DATA/f'tags/item/repairs_{m}_armor.json',{'replace':False,'values':[iid(m,'plate')]})
        asset=m if m in ['bronze','brass'] else 'greek_'+m
        equip={'layers':{'humanoid':[{'texture':'primitive_survival:'+m}]}}
        if m in ['iron','gold']:equip['trim_overrides']=[{'palette':'minecraft:trim/'+m+'_darker','when':{'material':'minecraft:'+m}}]
        write(ASSETS/f'equipment/{asset}.json',equip)
        equipment_texture(m)
    native=[m+'_'+k for m in ['iron','gold'] for k in ['helmet','chestplate']]
    for name in custom+native:
        write(ASSETS/f'items/{name}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/'+name}})
        write(ASSETS/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/'+name}})
    for name in native:
        write(RES/f'assets/minecraft/items/{name.replace("gold_","golden_")}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/'+name}})
    for kind,suffix in [('head_armor','helmet'),('chest_armor','chestplate')]:
        write(RES/f'data/minecraft/tags/item/{kind}.json',{'replace':False,'values':['primitive_survival:'+m+'_'+suffix for m in ['bronze','brass','meteoric_iron']]})
    write(RES/'data/minecraft/tags/item/trimmable_armor.json',{'replace':False,'values':['primitive_survival:'+m+'_'+k for m in ['bronze','brass','meteoric_iron'] for k in ['helmet','chestplate']]})
    for locale in ['ko_kr','en_us']:
        path=ASSETS/f'lang/{locale}.json';lang=json.loads(path.read_text(encoding='utf-8'))
        for name in custom:
            m,kind=name.split('_',1);lang['item.primitive_survival.'+name]=(METALS[m]+' '+{'plate':'판','nugget':'조각','helmet':'투구','chestplate':'흉갑'}[kind]) if locale=='ko_kr' else m.title()+' '+('Cuirass' if kind=='chestplate' else kind.title())
        for m in ['iron','gold']:
            lang['item.minecraft.'+('golden' if m=='gold' else m)+'_chestplate']=(METALS[m]+' 흉갑') if locale=='ko_kr' else m.title()+' Cuirass'
        for role in ['iron_axe','iron_hammer']:lang['primitive.function.'+role]=('철 도끼' if role=='iron_axe' else '철 망치') if locale=='ko_kr' else role.replace('_',' ').title()
        write(path,lang)
    path=DATA/'creative/order.json';catalog=json.loads(path.read_text(encoding='utf-8'));catalog['groups']['metal_plates_and_armor']=['primitive_survival:'+n for n in custom]+['minecraft:'+m+'_'+k for m in ['iron','golden'] for k in ['helmet','chestplate']]+['primitive_survival:gold_bracelet','primitive_survival:bronze_greaves','primitive_survival:brass_greaves','primitive_survival:iron_greaves','primitive_survival:gold_greaves'];write(path,catalog)
    path=DATA/'recipe_book/order.json';book=json.loads(path.read_text(encoding='utf-8'));group=next(g for g in book['groups'] if g['name']=='metalworking_and_iron_equipment');group['recipes']+= [r for r in order if r not in group['recipes']];write(path,book)
    print('Plate armor resources: 9 ingot fractures, 9 plate forgings, 8 helmet/chest recipes; greaves and bracelet in equipment group')
if __name__=='__main__':main()
