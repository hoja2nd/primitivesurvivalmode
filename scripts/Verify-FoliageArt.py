"""Verify 0.10.3 authored detail/identity while freezing all unrelated art."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import json
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1];P='assets/primitive_survival/textures/'
old=next(p for p in [ROOT/'dist/mods/primitive-survival-0.10.2.jar',ROOT/'dist/previous-mods/primitive-survival-0.10.2.jar'] if p.exists())
items=set('tea_log coca_log willow_log tea_leaf_block coca_leaf_block willow_leaves tea_leaves coca_leaves'.split())
blocks=set('tea_log tea_top tea_leaf_block coca_log coca_top coca_leaf_block willow_log willow_top willow_leaves willow_stripped'.split())
expected={P+kind+'/'+name+'.png' for kind,names in [('item',items),('block',blocks)] for name in names}
with ZipFile(old) as baseline:
    previous={n for n in baseline.namelist() if (n.startswith(P+'item/') or n.startswith(P+'block/')) and n.endswith('.png')}
    changed={n for n in previous if baseline.read(n)!=(ROOT/'src/main/resources'/n).read_bytes()}
    assert changed==expected,(changed-expected,expected-changed)
    for kind,names in [('item',{'tea_log','coca_log','willow_log','tea_leaves','coca_leaves'}),('block',{'tea_leaf_block','coca_leaf_block','willow_leaves'})]:
        for name in names:
            path=P+kind+'/'+name+'.png';a=Image.open(BytesIO(baseline.read(path))).convert('RGBA');b=Image.open(ROOT/'src/main/resources'/path).convert('RGBA');assert a.getchannel('A').tobytes()==b.getchannel('A').tobytes(),name
    for kind in ['tea','coca','willow']:
        foliage=kind+'_leaf_block' if kind!='willow' else 'willow_leaves';sapling=kind+'_bush' if kind!='willow' else 'willow_sapling'
        assert (ROOT/f'src/main/resources/{P}item/{foliage}.png').read_bytes()!=(ROOT/f'src/main/resources/{P}item/{sapling}.png').read_bytes()
    # Integer nearest-neighbor enlargements are previews only, never runtime assets or generation inputs.
    canvas=Image.new('RGB',(960,690),'#252c30');draw=ImageDraw.Draw(canvas)
    for col,kind in enumerate(['tea','coca','willow']):
        names=[kind+'_bush' if kind!='willow' else 'willow_sapling',kind+'_leaf_block' if kind!='willow' else 'willow_leaves',kind+'_log']
        draw.text((col*320+12,10),kind+' sapling / foliage / log',fill='#e5e5d7')
        for row,name in enumerate(names):
            for j,(label,im) in enumerate([('0.10.2',Image.open(BytesIO(baseline.read(P+'item/'+name+'.png')))),('0.10.3',Image.open(ROOT/f'src/main/resources/{P}item/{name}.png'))]):
                x=col*320+j*154+10;y=40+row*170;canvas.paste(im.resize((128,128),Image.Resampling.NEAREST),(x,y),im.resize((128,128),Image.Resampling.NEAREST));draw.text((x,y+134),label,fill='#d5d6c8')
        for i,part in enumerate(['log','top','leaf_block' if kind!='willow' else 'leaves']):
            im=Image.open(ROOT/f'src/main/resources/{P}block/{kind}_{part}.png');canvas.paste(im.resize((80,80),Image.Resampling.NEAREST),(col*320+10+i*100,596),im.resize((80,80),Image.Resampling.NEAREST))
    canvas.save(ROOT/'art/preview-foliage-0.10.3.png')
report=dict(changedItems=sorted(items),changedBlocks=sorted(blocks),unchangedItemBlockPNGs=len(previous-changed),fixedLogAndHerbSilhouettes=True,fixedWorldLeafAlpha=True,threeDistinctSaplingFoliageIcons=True)
(ROOT/'reports/foliage-art-0.10.3.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'FOLIAGE_ART_OK: {len(previous-changed)} PNGs frozen; 8 item +10 block detail changes; fixed silhouettes/leaf gaps; three distinct saplings/foliage icons')
