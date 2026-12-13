"""Strict 0.28.35 -> 0.28.36 scope and actual rendered-runtime parity audit."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json

ROOT=Path(__file__).resolve().parents[1]
OLD,NEW='0.28.35','0.28.36'
RUNTIME=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def digest(raw): return hashlib.sha256(raw).hexdigest()
def sha(path): return digest(path.read_bytes())
def jar(version): return next(p for folder in ('mods','previous-mods') if (p:=ROOT/f'dist/{folder}/primitive-survival-{version}.jar').exists())
def obj(z,name): return json.loads(z.read(name))
def classes(names): return {'dev/primitivesurvival/'+n+'.class' for n in names.split()}
def restore(old,new,key):
    if key in old:new[key]=old[key]
    else:new.pop(key)

def main():
    changed_classes=classes('CombatRules ModItems StoneItem client/appearance/AppearanceScreen combat/JavelinEntity combat/JavelinItem combat/MetalWeapons equipment/GreekArmor metallurgy/MeteoricIron metallurgy/Minerals tribes/TribeLoadouts tribes/TribeNpc tribes/TribeNpc$1 tribes/TribeNpc$2 tribes/TribeNpc$3')
    added_classes=classes('combat/CombatBalance combat/CombatBalance$Contact equipment/UpperArmorBalance mixin/CombatArmorMixin mixin/CombatWearMixin mixin/KineticEdgeMixin mixin/LongswordSweepMixin mixin/NpcKineticWearMixin mixin/NpcMeleeWearMixin')
    removed_classes=classes('client/ArmShieldLayer client/ShieldVisualState client/mixin/ShieldAvatarMixin client/mixin/ShieldFirstPersonMixin client/mixin/ShieldStateMixin')
    additions=added_classes|{'assets/primitive_survival/models/item/primitive_shield_blocking_in_hand.json'}|{'data/primitive_survival/tags/item/combat_'+n+'.json' for n in ('hard_upper_armor','longswords','obsidian_axes','obsidian_blades','stone_blades')}
    allowed=changed_classes|{'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json','assets/primitive_survival/items/primitive_shield.json','assets/primitive_survival/models/item/primitive_shield_in_hand.json','assets/primitive_survival/textures/item/rough_opal.png'}|{'data/primitive_survival/equipment/'+n+'.json' for n in ('metal_weapons','meteoric_iron','plate_materials')}
    out=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b))
        assert x-y==removed_classes and y-x==additions,(x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)};assert changed==allowed,changed^allowed
        old,new=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        old,new=obj(a,'primitive_survival.mixins.json'),obj(b,'primitive_survival.mixins.json');assert set(new['mixins'])-set(old['mixins'])=={'CombatArmorMixin','CombatWearMixin','KineticEdgeMixin','LongswordSweepMixin','NpcMeleeWearMixin','NpcKineticWearMixin'};new['mixins']=[n for n in new['mixins'] if n in old['mixins']];assert old==new
        old,new=obj(a,'primitive_survival.client.mixins.json'),obj(b,'primitive_survival.client.mixins.json');old['client']=[n for n in old['client'] if n not in ('ShieldFirstPersonMixin','ShieldAvatarMixin','ShieldStateMixin')];assert old==new
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        ma,mb=manifest(a),manifest(b);ca=set(ma.pop('Fabric-Loom-Client-Only-Entries').split(';'));cb=set(mb.pop('Fabric-Loom-Client-Only-Entries').split(';'));assert ma==mb and ca-cb==removed_classes and not cb-ca
        # Exact JSON deltas: no recipe, metal cost, durability, or unrelated parameter changes.
        path='data/primitive_survival/equipment/metal_weapons.json';old,new=obj(a,path),obj(b,path);assert new['materials']['bronze'].pop('longsword_damage')==7 and old==new
        path='data/primitive_survival/equipment/meteoric_iron.json';old,new=obj(a,path),obj(b,path)
        for key,value in {'chest_defense':14,'toughness':4,'knockback_resistance':.05}.items():
            assert new['armor'][key]==value;restore(old['armor'],new['armor'],key)
        assert old==new
        path='data/primitive_survival/equipment/plate_materials.json';old,new=obj(a,path),obj(b,path)
        for metal,values in {'brass':(3,9,1,.025),'bronze':(4,10,2,.025)}.items():
            for key,value in zip(('helmet_defense','chest_defense','toughness','knockback_resistance'),values):
                assert new['armor'][metal][key]==value;new['armor'][metal][key]=old['armor'][metal][key]
        for key,value in {'helmet':4,'chestplate':14,'toughness':3,'knockback_resistance':.05}.items():
            assert new['native_upper_armor_defense']['iron'][key]==value;restore(old['native_upper_armor_defense']['iron'],new['native_upper_armor_defense']['iron'],key)
        for key in ('toughness','knockback_resistance'):
            assert new['native_upper_armor_defense']['gold'][key]==0;restore(old['native_upper_armor_defense']['gold'],new['native_upper_armor_defense']['gold'],key)
        assert old==new
        for model in ('primitive_shield_in_hand','primitive_shield_blocking_in_hand'):
            new=obj(b,'assets/primitive_survival/models/item/'+model+'.json');old=obj(a,'assets/primitive_survival/models/item/primitive_shield_in_hand.json')
            assert new['elements']==old['elements'] and new['textures']==old['textures']
        pn={n for n in y if n.endswith('.png')};assert len(pn)==485 and {n for n in pn if a.read(n)!=b.read(n)}=={'assets/primitive_survival/textures/item/rough_opal.png'}
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        proof_counts={}
        for mode in ('native','iris'):
            proof=json.loads((ROOT/f'reports/revision2836-client-{mode}-proof.json').read_text())
            assert set(proof['classes'])=={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
            for n,h in (proof['classes']|proof['resources']).items():assert digest(b.read(n))==h,(mode,n)
            proof_counts[mode]=len(proof['classes'])
        for n in allowed|additions:
            if not n.endswith('.class') and n not in ('META-INF/MANIFEST.MF','fabric.mod.json'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        unchanged=len({n for n in x&y if n.endswith('.class')}-changed_classes)
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'README.md','CHANGELOG.md','METAL_ARMOR.ko.md','METAL_WEAPONS.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};newdocs={'COMBAT_BALANCE.ko.md'}
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        y=set(b.namelist())-skip-{'overrides/'+n for n in newdocs}-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'Unexpected external pack payload changes'
        assert all(b.read('overrides/'+n)==(ROOT/n).read_bytes() for n in docs|newdocs)
        for name in ('TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'):assert a.read('overrides/'+name).replace(OLD.encode(),NEW.encode())==b.read('overrides/'+name)
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((ROOT/'reports/runtime2836-before.json').read_text())
    after={p.relative_to(ROOT).as_posix():sha(p) for root in RUNTIME for p in (ROOT/root).rglob('*') if p.is_file()};assert before==after,'Original user runtime was modified'
    (ROOT/'reports/runtime2836-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production=json.loads((ROOT/'reports/revision2836-production.json').read_text())
    expected={metal+'_'+stat for metal in ('gold','brass','bronze','iron','meteoric_iron') for stat in ('armor','tough','kb')}|{metal+'_sword' for metal in ('bronze','iron','meteoric_iron')}|{'opal_foil','shield'}
    assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(out) and set(production['equipmentChecks'])==expected
    result=dict(version=NEW,changed=sorted(changed),added=sorted(additions),removed=sorted(removed_classes),unchangedClasses=unchanged,runtimeClassParity=proof_counts,productionJarOnlyChecks=len(expected),unchangedPNG=484,totalPNG=485,shieldGeometryExact=True,unrelatedModelsRecipesPricesMetalCostsMiningWorldgenTutorialExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (ROOT/'reports/revision2836-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2836_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
