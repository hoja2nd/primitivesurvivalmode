"""Scope audit against0.23: freeze all unrelated gameplay, original artwork and external pack files."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.23.0';VERSION='0.24.0';P='dev/primitivesurvival/'
FAMILIES={P+n for n in ['PrimitiveSurvival','world/Yews','world/YewBranchBlock','world/SurfaceResources','combat/Archery','mixin/ArrowDamageAccess','carcass/Carcasses','tribes/Tribes','tribes/CampLife','tribes/TribeNpc','tribes/TribeLoadouts','tribes/TribalBowGoal','client/PrimitiveSurvivalClient','client/TribeRenderer','client/ArcheryClient','client/StoneArrowRenderer']}
ASSET='assets/primitive_survival/';DATA='data/primitive_survival/'
NEW_ITEMS={'longbow','horn_bow','stone_arrow','aurochs_horn','yew_branch'}|{n+'_pulling_'+str(i) for n in ['longbow','horn_bow'] for i in range(3)}
NEW_BLOCKS={'yew_log','yew_log_top','yew_leaves','yew_sapling','yew_planks','willow_planks','yew_branches'}
RECOLORED={ASSET+'textures/block/pine_planks.png',ASSET+'textures/item/small_branch.png'}
OLD_JSON={'fabric.mod.json','primitive_survival.mixins.json',ASSET+'models/block/small_branches.json',ASSET+'models/block/small_branches_diagonal.json',ASSET+'lang/en_us.json',ASSET+'lang/ko_kr.json',DATA+'creative/order.json',DATA+'recipe_book/order.json',DATA+'settlements/values.json'}|{'data/minecraft/tags/'+r+'/'+t+'.json' for r,t in [('block','logs'),('block','logs_that_burn'),('block','leaves'),('block','saplings'),('block','planks'),('item','logs'),('item','logs_that_burn'),('item','leaves'),('item','saplings'),('item','planks'),('item','arrows'),('item','enchantable/bow')]}
def allowed(n):
    if n=='META-INF/MANIFEST.MF':return True
    if n.endswith('.class'):return n[:-6].split('$')[0] in FAMILIES
    if n in OLD_JSON|RECOLORED:return True
    if n.startswith(ASSET) and Path(n).stem in NEW_ITEMS|NEW_BLOCKS:return True
    if n.startswith(DATA+'loot_table/blocks/') and Path(n).stem in NEW_BLOCKS:return True
    if n in {DATA+'hand_recipes/'+n+'_planks.json' for n in ['yew','willow']}|{DATA+'hand_recipes/archery/'+n+'.json' for n in ['longbow','horn_bow','stone_arrow']}|{DATA+'worldgen/'+n+'/yew_tree.json' for n in ['feature','placed_feature']}:return True
    return False
def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert all(n.endswith('.class') and allowed(n) for n in removed),removed
        assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
        pngs={n for n in before if n.endswith('.png')};new_pngs={n for n in added if n.endswith('.png')};assert len(pngs)==379 and pngs&changed==RECOLORED and len(new_pngs)==17
        for lang in ['en_us','ko_kr']:
            x,y=(json.loads(z.read(ASSET+'lang/'+lang+'.json')) for z in [a,b]);assert all(k in y and v==y[k] for k,v in x.items()),lang
        x,y=(json.loads(z.read(DATA+'settlements/values.json')) for z in [a,b]);assert all(k in y and v==y[k] for k,v in x.items())
        x,y=(json.loads(z.read(DATA+'creative/order.json')) for z in [a,b]);extra={'primitive_survival:'+n for n in NEW_ITEMS|NEW_BLOCKS};y['groups']={k:[n for n in values if n not in extra] for k,values in y['groups'].items()};assert x==y,'Old creative grouping/order changed'
        x,y=(json.loads(z.read(DATA+'recipe_book/order.json')) for z in [a,b]);extra={'primitive_survival:'+n for n in ['willow_planks','yew_planks','archery/longbow','archery/horn_bow','archery/stone_arrow']}
        for group in y['groups']:group['recipes']=[n for n in group['recipes'] if n not in extra]
        assert x==y,'Old recipe grouping/order changed'
        x,y=(json.loads(z.read('primitive_survival.mixins.json')) for z in [a,b]);y['mixins'].remove('ArrowDamageAccess');assert x==y
        for n in before:
            if n.startswith(DATA+'worldgen/'):assert a.read(n)==b.read(n),n
        x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        def manifest(z):
            lines=[]
            for line in z.read('META-INF/MANIFEST.MF').decode().splitlines():
                if line.startswith(' '):lines[-1]+=line[1:]
                elif line:lines.append(line)
            return dict(line.split(': ',1) for line in lines)
        x,y=(manifest(z) for z in [a,b]);client_key='Fabric-Loom-Client-Only-Entries';old_clients=x.pop(client_key).split(';');new_clients=y.pop(client_key).split(';');assert x==y and [n for n in new_clients if n in old_clients]==old_clients
        assert set(new_clients)-set(old_clients)=={P+'client/'+n+'.class' for n in ['ArcheryClient','StoneArrowRenderer','StoneArrowRenderer$State']}
        assert not any(n.startswith(P+'test/') for n in after)
        frozen=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        docs={'RESOURCES.ko.md','ENTITIES.md','BETA1.ko.md','ARCHERY.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'};assert before==after and all(a.read(n)==b.read(n) for n in before)
        for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs)-2,newPNGs=len(new_pngs),authorizedOldPNGChanges=sorted(RECOLORED),unchangedOtherClasses=frozen,oldWorldgenRecipesCombatAnimalDataExact=True,oldTranslationsAndHiddenTradeValuesExact=True,externalPackPayloadExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/wood-archery-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('WOOD_ARCHERY_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
