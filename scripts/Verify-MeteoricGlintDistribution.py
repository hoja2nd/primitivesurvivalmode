"""Strict 0.18.0 preservation audit: only processed worn glint, right edge bars and green whetstone."""
from pathlib import Path
from zipfile import ZipFile
import argparse,hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.18.0';VERSION='0.18.1'
def manifest(raw):
    rows=[]
    for line in raw.decode().splitlines():
        if line.startswith(' '):rows[-1]+=line[1:]
        elif line:rows.append(line)
    return dict(row.split(': ',1) for row in rows)
def main():
    p=argparse.ArgumentParser();p.add_argument('--jar',type=Path);p.add_argument('--jar-only',action='store_true');args=p.parse_args()
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=args.jar or ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    allowed={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.client.mixins.json','dev/primitivesurvival/metallurgy/MeteoricFinish$WhetstoneItem.class','dev/primitivesurvival/client/mixin/SharpenedBarMixin.class'}
    extra={'dev/primitivesurvival/client/'+n+'.class' for n in ['MeteoricArmorGlint','mixin/MeteoricArmorGlintMixin','mixin/MeteoricGlintDrawMixin','mixin/MeteoricIrisGlintMixin']}
    with ZipFile(old) as a,ZipFile(jar) as b:
        before=set(a.namelist());after=set(b.namelist());assert not before-after
        changed={n for n in before if a.read(n)!=b.read(n)};added={n for n in after-before if not n.endswith('/')}
        assert changed==allowed,sorted(changed^allowed);assert added==extra,sorted(added^extra)
        x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        x,y=json.loads(a.read('primitive_survival.client.mixins.json')),json.loads(b.read('primitive_survival.client.mixins.json'));assert y['client'][-3:]==['MeteoricArmorGlintMixin','MeteoricGlintDrawMixin','MeteoricIrisGlintMixin'];del y['client'][-3:];assert x==y
        x,y=manifest(a.read('META-INF/MANIFEST.MF')),manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries';assert set(y[key].split(';'))-set(x[key].split(';'))==extra;assert set(x[key].split(';'))<=set(y[key].split(';'));x.pop(key);y.pop(key);assert x==y
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        pngs=sum(n.endswith('.png') for n in before);classes=sum(n.endswith('.class') and n not in changed for n in before)
    report=dict(version=VERSION,unchangedPreviousPNGs=pngs,unchangedOtherClasses=classes,allDataRecipesStatsWorldgenAndOldArtworkExact=True,changed=sorted(changed),added=sorted(added),jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest())
    if not args.jar_only:
        pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
        with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
            x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
            aa=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{OLD}.jar'};bb=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'};assert aa==bb and all(a.read(n)==b.read(n) for n in aa);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
        report.update(externalPackPayloadsExact=True,packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/meteoric-glint-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n');print('METEORIC_GLINT_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
