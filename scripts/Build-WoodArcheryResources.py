"""Reproducible native models, finite-ammunition recipe data and yew world resources."""
from pathlib import Path
from surface_fire import with_fire
import json,sys,copy
ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';A=R/'assets/primitive_survival';D=R/'data/primitive_survival';CHECK='--check' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,data):
    if CHECK:assert read(p)==data,str(p)
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def ident(n):return 'primitive_survival:'+n
def model(n,block=False):return {'type':'minecraft:model','model':ident(('block/' if block else 'item/')+n)}
def item(n,block=False):write(A/f'items/{n}.json',{'model':model(n,block)})
def loot(n):write(D/f'loot_table/blocks/{n}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':ident(n)}],'condition':{'type':'minecraft:survives_explosion'}}]})
for n in ['yew_planks','willow_planks','yew_leaves','yew_sapling','yew_log']:
    if not n.endswith('sapling'):item(n,True)
    if n=='yew_log':
        write(A/f'models/block/{n}.json',{'parent':'minecraft:block/cube_column','textures':{'end':ident('block/yew_log_top'),'side':ident('block/yew_log')}})
        write(A/f'blockstates/{n}.json',{'variants':{'axis=y':{'model':ident('block/yew_log')},'axis=z':{'model':ident('block/yew_log'),'x':90},'axis=x':{'model':ident('block/yew_log'),'x':90,'y':90}}})
    else:
        parent='cross' if n.endswith('sapling') else 'leaves' if n.endswith('leaves') else 'cube_all'
        write(A/f'models/block/{n}.json',{'parent':'minecraft:block/'+parent,'textures':{'cross' if parent=='cross' else 'all':ident('block/'+n)}})
        write(A/f'blockstates/{n}.json',{'variants':{'':{'model':ident('block/'+n)}}})
    if n.endswith('sapling'):write(A/f'items/{n}.json',{'model':model(n)});write(A/f'models/item/{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':ident('block/'+n)}})
    if n!='yew_leaves':loot(n)
write(D/'loot_table/blocks/yew_leaves.json',json.loads(json.dumps(read(D/'loot_table/blocks/pine_leaves.json')).replace('pine_','yew_')))
faces={'up':{'texture':'#wood','uv':[3,0,6,16]},'down':{'texture':'#wood','uv':[10,0,13,16]},'east':{'texture':'#wood','uv':[6,0,8,16],'rotation':90},'west':{'texture':'#wood','uv':[11,0,13,16],'rotation':90},**{f:{'texture':'#end','uv':[4,4,12,12]} for f in ['north','south']}}
write(A/'models/block/yew_branches.json',{'textures':{'wood':ident('block/yew_log'),'end':ident('block/yew_log_top'),'particle':ident('block/yew_log')},'elements':[{'from':[6.5,0,0],'to':[9.5,2,16],'faces':faces}]})
write(A/'blockstates/yew_branches.json',with_fire({f'facing={face},part={part}':{'model':ident('block/yew_branches'),'y':i*90} for i,face in enumerate(['south','west','north','east']) for part in ['head','foot']}))
write(D/'loot_table/blocks/yew_branches.json',{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:all_of','terms':[{'type':'minecraft:match_block','blocks':ident('yew_branches'),'state':{'part':'foot'}},{'type':'minecraft:survives_explosion'}]},'entries':[{'type':'minecraft:item','name':ident('yew_branch')}]}]})
# Extend existing tags, preserving every older entry and order.
for registry,tag,values in [('block','logs',['yew_log']),('block','logs_that_burn',['yew_log']),('item','logs',['yew_log']),('item','logs_that_burn',['yew_log']),('block','leaves',['yew_leaves']),('item','leaves',['yew_leaves']),('block','saplings',['yew_sapling']),('item','saplings',['yew_sapling']),('block','planks',['willow_planks','yew_planks']),('item','planks',['willow_planks','yew_planks']),('item','arrows',['stone_arrow']),('item','enchantable/bow',['longbow','horn_bow'])]:
    path=R/f'data/minecraft/tags/{registry}/{tag}.json';data=read(path) if path.exists() else {'values':[]}
    for n in values:
        if ident(n) not in data['values']:data['values'].append(ident(n))
    write(path,data)
write(D/'worldgen/feature/yew_tree.json',{'type':ident('yew_tree')})
write(D/'worldgen/placed_feature/yew_tree.json',{'feature':ident('yew_tree'),'placement':[{'type':'minecraft:rarity_filter','chance':48},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING_NO_LEAVES'},{'type':'minecraft:biome'}]})
for n in ['yew','willow']:
    data=read(D/'hand_recipes/pine_planks.json')
    if n=='willow':data['materials'][0]={'item':'primitive_survival:pine_log','count':1}
    data=json.loads(json.dumps(data).replace('pine_',n+'_'));write(D/f'hand_recipes/{n}_planks.json',data)
def recipe(n,materials,tools):
    data={'category':'tools','station':'hand','duration':200,'materials':materials,'tools':[tools],'result':{'item':ident(n),'count':1},'shapeless':True,'allow_translation':True,'layouts':[[{'slot':i,'ingredient':i,'count':m['count']} for i,m in enumerate(materials)]]}
    if n in ['stone_arrow','longbow','horn_bow']:
        data.pop('shapeless');data.pop('allow_translation')
        from recipe_282_data import patches
        data.update(patches()['archery/'+n])
    write(D/f'hand_recipes/archery/{n}.json',data)
recipe('longbow',[{'item':ident('yew_branch'),'count':1},{'item':ident('rope'),'count':1}],{'knife':1})
recipe('stone_arrow',[{'item':ident('small_branch'),'count':1},{'item':'minecraft:feather','count':3},{'tag':ident('ordinary_flakes'),'count':1}],{})
recipe('horn_bow',[{'item':ident('aurochs_horn'),'count':2},{'item':ident('resin'),'count':1},{'item':ident('rope'),'count':1}],{})
for n in ['longbow','horn_bow']:
    data={'model':{'type':'minecraft:condition','property':'minecraft:using_item','on_false':model(n),'on_true':{'type':'minecraft:range_dispatch','property':'minecraft:use_duration','scale':.05,'fallback':model(n+'_pulling_0'),'entries':[{'threshold':.65,'model':model(n+'_pulling_1')},{'threshold':.9,'model':model(n+'_pulling_2')}]}}}
    if n=='horn_bow':data['model']['on_true']['fallback']=model(n);data['model']['on_true']['entries'].insert(0,{'threshold':.1,'model':model(n+'_pulling_0')})
    write(A/f'items/{n}.json',data)
    scale=1.25 if n=='horn_bow' else 1.5
    display={'firstperson_righthand':{'rotation':[0,90,0],'translation':[1.13,3.2,-2],'scale':[.68]*3},'firstperson_lefthand':{'rotation':[0,-90,0],'translation':[1.13,3.2,-2],'scale':[.68]*3},'thirdperson_righthand':{'rotation':[0,90,0],'translation':[-1,-2,4*scale],'scale':[scale]*3},'thirdperson_lefthand':{'rotation':[0,-90,0],'translation':[-1,-2,4*scale],'scale':[scale]*3}}
    for variant in [n]+[n+'_pulling_'+str(i) for i in range(3)]:write(A/f'models/item/{variant}.json',{'parent':'minecraft:item/bow','textures':{'layer0':ident('item/'+variant)},'display':display})
for n in ['stone_arrow','aurochs_horn','yew_branch']:
    item(n);write(A/f'models/item/{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':ident('item/'+n)}})
names={'yew_log':('주목나무 원목','Yew Log'),'yew_leaves':('주목나무 잎','Yew Leaves'),'yew_sapling':('주목나무 묘목','Yew Sapling'),'yew_planks':('주목나무 판자','Yew Planks'),'willow_planks':('버드나무 판자','Willow Planks'),'yew_branches':('주목나뭇가지','Fallen Yew Branch'),'yew_branch':('주목나뭇가지','Yew Branch'),'longbow':('활','Yew Longbow'),'horn_bow':('각궁','Horn Recurve Bow'),'stone_arrow':('화살','Stone Arrow'),'aurochs_horn':('오록스 뿔','Aurochs Horn')}
for lang,idx in [('ko_kr',0),('en_us',1)]:
    path=A/f'lang/{lang}.json';data=read(path)
    for n,pair in names.items():data[('block.' if n in ['yew_log','yew_leaves','yew_sapling','yew_planks','willow_planks','yew_branches'] else 'item.')+'primitive_survival.'+n]=pair[idx]
    data['entity.primitive_survival.stone_arrow']='화살' if idx==0 else 'Stone Arrow';write(path,data)
path=D/'creative/order.json';data=read(path)
for group in data['groups'].values():
    for after,values in [('primitive_survival:branch',['yew_branch']),('primitive_survival:antler',['aurochs_horn']),('primitive_survival:pine_planks',['willow_planks','yew_planks','yew_log','yew_leaves','yew_sapling']),('primitive_survival:stone_spear',['longbow','horn_bow','stone_arrow'])]:
        if after in group:
            for value in reversed(values):
                if ident(value) not in group:group.insert(group.index(after)+1,ident(value))
write(path,data)
path=D/'recipe_book/order.json';data=read(path)
for g in data['groups']:
    if ident('pine_planks') in g['recipes']:
        for n in ['willow_planks','yew_planks']:
            if ident(n) not in g['recipes']:g['recipes'].insert(g['recipes'].index(ident('pine_planks'))+1,ident(n))
    if ident('stone_spear') in g['recipes']:
        for n in ['longbow','horn_bow','stone_arrow']:
            if ident('archery/'+n) not in g['recipes']:g['recipes'].append(ident('archery/'+n))
write(path,data)
# The sole authorized old ground mesh change: longer, same1×2px cross-section.
path=A/'models/block/small_branches.json';data=read(path);data['elements'][0]['from']=[0,0,7];data['elements'][0]['to']=[16,1,9];write(path,data)
print('WOOD_ARCHERY_RESOURCES_OK native models and bow states, exact recipes, two-block branch, yew worldgen, tags and translations')
