"""Audit 0.13.7 against 0.13.6: stone-only fracture rules and native-ID kimberlite only."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
from PIL import Image
import hashlib, json, os, subprocess

root=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (root/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old=next(p for p in [root/'dist/previous-mods/primitive-survival-0.13.6.jar',root/'dist/mods/primitive-survival-0.13.6.jar'] if p.exists())
jar=root/f'dist/mods/primitive-survival-{version}.jar'
debug_classes=['world/Geology$HostedOre','world/GeologyPlan$Ore','world/GeologyPlan$Outcrop','world/GeologyPlan$Vein']
with ZipFile(old) as a,ZipFile(jar) as b:
    assert set(a.namelist())==set(b.namelist()),'No new block/item/texture/component IDs or shipping test entries'
    changed={n for n in a.namelist() if a.read(n)!=b.read(n)}
    runtime=['MiningRules','mixin/ToolStackMixin','world/Geology','world/Geology$1','world/Geology$GeologyFeature','world/Geology$Rules','world/GeologyPlan']+debug_classes
    texture='assets/primitive_survival/textures/block/vanilla_diamond_ore.png'
    allowed={f'dev/primitivesurvival/{name}.class' for name in runtime}|{'fabric.mod.json',texture,
        'assets/primitive_survival/lang/en_us.json','assets/primitive_survival/lang/ko_kr.json',
        'data/primitive_survival/geology/default.json','data/primitive_survival/mining/rules.json'}
    assert changed<=allowed,changed-allowed
    javap=Path(os.environ['JAVA_HOME'])/'bin/javap.exe'
    for name in debug_classes:
        if f'dev/primitivesurvival/{name}.class' not in changed:continue
        def disassemble(path):return subprocess.run([str(javap),'-classpath',str(path),'-c','-p','dev.primitivesurvival.'+name.replace('/','.')],capture_output=True,text=True,check=True).stdout
        assert disassemble(old)==disassemble(jar),f'Only source line numbers may change for {name}'
    previous=json.loads(a.read('fabric.mod.json'));previous['version']=version
    assert previous==json.loads(b.read('fabric.mod.json'))
    previous=json.loads(a.read('data/primitive_survival/geology/default.json'))
    next(row for row in previous['veins'] if row['block']=='minecraft:diamond_ore').update(attempts=1,length=32,rarity=2,surface_rarity=0,min_cover=8)
    assert previous==json.loads(b.read('data/primitive_survival/geology/default.json'))
    current=json.loads(b.read('data/primitive_survival/mining/rules.json'))
    assert current.pop('stone_hammer_speeds')==dict(fast=1,normal=.6,slow=.3,very_slow=.15)
    assert set(current.pop('stone_hammer_rocks'))=={'minecraft:stone','primitive_survival:chert','minecraft:obsidian','primitive_survival:obsidian','primitive_survival:limestone','minecraft:sandstone','primitive_survival:sandstone','primitive_survival:shale','primitive_survival:fine_sandstone'}
    ore_groups=current.pop('stone_hammer_ores')
    for name,ores in {
        'fast':['primitive_survival:galena_ore','primitive_survival:halite_ore','minecraft:coal_ore','minecraft:sulfur','minecraft:potent_sulfur'],
        'normal':['minecraft:copper_ore','primitive_survival:copper_vein','primitive_survival:sphalerite_ore','primitive_survival:opal_ore'],
        'slow':['primitive_survival:hematite_ore','minecraft:iron_ore','primitive_survival:cassiterite_ore','minecraft:gold_ore','primitive_survival:quartz_vein','minecraft:nether_quartz_ore','primitive_survival:garnet_ore','minecraft:diamond_ore'],
        'very_slow':['primitive_survival:ruby_ore','primitive_survival:sapphire_ore','minecraft:emerald_ore']}.items():
        assert {k for k,v in ore_groups.items() if v==name}==set(ores)
    assert len(ore_groups)==20
    previous=json.loads(a.read('data/primitive_survival/mining/rules.json'));previous['ores']['minecraft:diamond_ore']['host']='stone'
    assert previous==current,'Other rock restrictions/metal speeds/durability/loot mappings unchanged'
    for lang,label in [('ko_kr','다이아몬드 함유 킴벌라이트'),('en_us','Diamond-bearing Kimberlite')]:
        name=f'assets/primitive_survival/lang/{lang}.json';previous=json.loads(a.read(name));previous['block.minecraft.diamond_ore']=label
        assert previous==json.loads(b.read(name))
    pngs={n for n in a.namelist() if n.endswith('.png')};classes={n for n in a.namelist() if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    assert len(pngs)==284 and len(classes)==308
    assert all(a.read(n)==b.read(n) for n in pngs-{texture})
    art=Image.open(BytesIO(b.read(texture))).convert('RGBA');assert art.size==(16,16) and set(art.getchannel('A').tobytes())=={255}
    marks=json.loads((root/'art/pixels/vanilla-ore-inclusions-26.3.json').read_text())['diamond_ore']['pixels']
    assert all(art.getpixel((x,y))==tuple(bytes.fromhex(color[1:])) for x,y,color in marks)
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in b.namelist())
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(root/'dist/PrimitiveSurvival-0.13.6.mrpack') as p:
    index,prior=json.loads(z.read('modrinth.index.json')),json.loads(p.read('modrinth.index.json'))
    assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (root/'graphics/defaults').rglob('*'):
        if path.is_file():
            name='overrides/'+path.relative_to(root/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
for row in json.loads((root/'graphics/lock.json').read_text())['files']:
    raw=(root/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(root/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),
    modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),
    unchangedPNGs=len(pngs)-1,unchangedRuntimeClasses=len(classes)-len(changed&classes),lineNumberOnlyClasses=debug_classes,
    changed=sorted(changed),nativeDiamondInclusionTexelsPreserved=len(marks),noRegistryOrItemModelChanges=True,
    allOtherOreGenerationAndLootDataMetalToolsAIHungerHearthsTerrainGraphicsUnchanged=True,externalArtifactsVerified=6,defaultClientEntrypoints=10)
(root/f'reports/stone-fracture-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('STONE_FRACTURE_DISTRIBUTION_OK native IDs/inclusions retained; other283 PNGs and unrelated data/metal tools/AI/terrain/settings preserved')
