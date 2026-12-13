"""0.14.1 native-form and unchanged-gameplay distribution contract."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
from PIL import Image
import json,hashlib,os
root=Path(__file__).resolve().parents[1];version='0.14.1'
jar=root/f'dist/mods/primitive-survival-{version}.jar';old=root/'dist/previous-mods/primitive-survival-0.14.0.jar'
metals='copper iron gold bronze tin lead zinc'.split();ingots=metals+['brass','netherite']
native=next((root/'.gradle/loom-cache/minecraftMaven').glob('**/minecraft-clientOnly-2d8a273617-26.3.jar'))
with ZipFile(native) as z:
 for form,kinds in [('ingot',ingots),('nugget',metals)]:
  ref=Image.open(BytesIO(z.read('assets/minecraft/textures/item/copper_'+form+'.png'))).convert('RGBA')
  for kind in kinds:
   im=Image.open(root/f'src/main/resources/assets/primitive_survival/textures/item/{kind}_{form}.png').convert('RGBA')
   assert im.size==(32,32) and all(bool(im.getpixel((x,y))[3])==bool(ref.getpixel((x//2,y//2))[3]) for y in range(32) for x in range(32)),kind
pngs={'assets/primitive_survival/textures/item/'+n+'.png' for n in [*(x+'_ingot' for x in ingots),*(x+'_nugget' for x in metals),'iron_piece','halite']}
pngs|={'assets/primitive_survival/textures/block/'+n+'.png' for n in ['still_copper','still_dark','distiller_clay','distiller_inner','distillation_glass','distillation_liquid']}
families='SurvivalRules world/PebbleBlock metallurgy/Distiller metallurgy/DistillerBlockEntity metallurgy/DistillationView metallurgy/Facilities brewing/Brewing brewing/BrewingBlockEntity client/PrimitiveSurvivalClient client/HeldLightParticles client/DistillationRenderer client/SlotHints client/CopperStillScreen client/DistillerScreen client/FacilityScreen'.split()
with ZipFile(old) as a,ZipFile(jar) as b:
 before,after=set(a.namelist()),set(b.namelist());changed={n for n in before&after if a.read(n)!=b.read(n)}
 removed=before-after;assert removed=={'dev/primitivesurvival/client/HeldLightParticles.class'},removed
 frozen_png={n for n in before if n.endswith('.png') and n not in pngs};assert all(a.read(n)==b.read(n) for n in frozen_png)
 for n in changed:
  if n.startswith('dev/primitivesurvival/') and n.endswith('.class'):assert any(n=='dev/primitivesurvival/'+f+'.class' or n.startswith('dev/primitivesurvival/'+f+'$') for f in families),n
  elif n.startswith('data/'):raise AssertionError('Every existing gameplay data/recipe/loot/tag remains exact: '+n)
 assert all(a.read(n)==b.read(n) for n in before if n.startswith('data/') and not n.endswith('/'))
 assert a.read('assets/primitive_survival/textures/item/torch.png')==b.read('assets/primitive_survival/textures/item/torch.png')
 assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
 state=json.loads(b.read('assets/primitive_survival/items/torch.json'))['model'];assert state['fallback']['model']=='primitive_survival:item/torch' and 'gui' not in state['cases'][0]['when']
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/'dist/PrimitiveSurvival-0.14.0.mrpack') as a,ZipFile(pack) as b:
 x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
 a_names=set(a.namelist())-{'modrinth.index.json','overrides/mods/primitive-survival-0.14.0.jar'};b_names=set(b.namelist())-{'modrinth.index.json','overrides/mods/primitive-survival-0.14.1.jar'}
 assert a_names==b_names and all(a.read(n)==b.read(n) for n in a_names)
 assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,nativeMetalContours=16,unchangedPNGs=len(frozen_png),torchIconExact=True,allGameplayRecipesLootWorldgenEffectsDataExact=True,changedRuntime=sorted(n for n in changed if n.endswith('.class')),removedFloatingParticleLoop=True,externalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/f'reports/distillation-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n');print('DISTILLATION_DISTRIBUTION_OK',json.dumps(report,ensure_ascii=False))
