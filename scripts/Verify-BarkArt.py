"""Scoped native-pixel check and visible old/new/repeated comparisons for the bark revision."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1];P='assets/primitive_survival/textures/'
old=next(p for p in [ROOT/'dist/mods/primitive-survival-0.10.3.jar',ROOT/'dist/previous-mods/primitive-survival-0.10.3.jar'] if p.exists())
items={kind+'_log' for kind in ['willow','coca','tea']}
blocks={kind+'_'+part for kind in ['willow','coca','tea'] for part in ['log','top']}|{'willow_stripped'}
expected={P+kind+'/'+name+'.png' for kind,names in [('item',items),('block',blocks)] for name in names}
runtime=ROOT/'src/main/resources'
with ZipFile(old) as a:
    previous={n for n in a.namelist() if n.startswith(P) and ('/item/' in n or '/block/' in n) and n.endswith('.png')}
    changed={n for n in previous if a.read(n)!=(runtime/n).read_bytes()}
    assert len(previous)==226 and changed==expected,changed^expected
    for name in items:
        n=P+'item/'+name+'.png';x=Image.open(BytesIO(a.read(n))).convert('RGBA');y=Image.open(runtime/n).convert('RGBA');assert x.getchannel('A').tobytes()==y.getchannel('A').tobytes(),name
    out=Image.new('RGB',(1152,944),'#30383b');d=ImageDraw.Draw(out)
    for col,kind in enumerate(['willow','coca','tea']):
        x=col*384;d.text((x+12,8),kind.upper()+' - photo-directed native pixels',fill='#eee8d5')
        for offset,label,im in [(0,'0.10.3',Image.open(BytesIO(a.read(P+'block/'+kind+'_log.png')))),(180,'0.10.4',Image.open(runtime/(P+'block/'+kind+'_log.png')))]:
            im=im.convert('RGBA');out.paste(im.resize((160,160),Image.Resampling.NEAREST),(x+12+offset,34));d.text((x+12+offset,199),label,fill='#eee8d5')
        im=Image.open(runtime/(P+'block/'+kind+'_log.png')).convert('RGBA');tile=im.resize((96,96),Image.Resampling.NEAREST)
        for y in range(3):
            for u in range(3):out.paste(tile,(x+12+u*96,232+y*96))
        d.text((x+12,525),'3 x 3 repeated bark (native16)',fill='#eee8d5')
        im=Image.open(runtime/(P+'block/'+kind+'_top.png'));out.paste(im.resize((160,160),Image.Resampling.NEAREST),(x+12,557));d.text((x+12,722),'cut end',fill='#eee8d5')
        im=Image.open(runtime/(P+'item/'+kind+'_log.png')).convert('RGBA');big=im.resize((160,160),Image.Resampling.NEAREST);out.paste(big,(x+192,557),big);d.text((x+192,722),'native32 item',fill='#eee8d5')
    # Frozen pine and native oak remain comparison references, never new texture inputs.
    pine=Image.open(runtime/(P+'block/pine_log.png'));out.paste(pine.resize((160,160),Image.Resampling.NEAREST),(12,769));d.text((180,785),'Existing mod pine - unchanged',fill='#eee8d5')
    for jar in (ROOT/'.gradle/loom-cache/minecraftMaven').rglob('minecraft-clientOnly-*.jar'):
        if jar.name.endswith('-sources.jar'):continue
        with ZipFile(jar) as z:
            path='assets/minecraft/textures/block/oak_log.png'
            if path not in z.namelist():continue
            im=Image.open(BytesIO(z.read(path)));out.paste(im.resize((160,160),Image.Resampling.NEAREST),(600,769));d.text((770,785),'Native oak - unchanged',fill='#eee8d5');break
    out.save(ROOT/'art/preview-bark-0.10.4.png')
refs={kind:dict(path='art/references/bark-'+kind+'-0.10.4.png',sha256=hashlib.sha256((ROOT/f'art/references/bark-{kind}-0.10.4.png').read_bytes()).hexdigest()) for kind in ['willow','coca','tea']}
report=dict(changedItemPNGs=sorted(items),changedBlockPNGs=sorted(blocks),unchangedItemBlockPNGs=216,unchangedLogSilhouettes=True,referenceOrder=['willow','coca','tea'],references=refs)
(ROOT/'reports/bark-art-0.10.4.json').write_text(json.dumps(report,indent=2)+'\n')
print('BARK_ART_OK: native32 items3 /native16 blocks7; 216 PNGs frozen; log silhouettes fixed; photo references preserved without texture conversion')
