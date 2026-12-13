"""Strict scope: trough face UVs and one additional official shader download."""
from pathlib import Path
from zipfile import ZipFile
import copy,hashlib,json,shutil,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
OLD,NEW='0.28.53','0.28.54'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def obj(z,n):return json.loads(z.read(n))
def jar(v):return next(p for f in ['mods','previous-mods'] if (p:=ROOT/f'dist/{f}/primitive-survival-{v}.jar').exists())
def without_uv(model):
    model=copy.deepcopy(model)
    for e in model['elements']:
        for f in e['faces'].values():
            if f['texture']!='#end':f.pop('uv',None);f.pop('rotation',None)
    return model
def main():
    for name in ['validation.log','release.log']:
        log=(ROOT/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 663 required tests passed' in log and 'BUILD SUCCESSFUL' in log
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2854-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    lock=json.loads((ROOT/'graphics/lock.json').read_text());bliss=next(r for r in lock['files'] if r['project']=='ZvMtQlho')
    assert bliss['versionId']=='kC2Y8q1P' and bliss['version']=='2.1.2' and bliss['env']=={'client':'required','server':'unsupported'}
    shader=ROOT/'.local/graphics/artifacts'/Path(bliss['path']).name
    assert shader.stat().st_size==bliss['fileSize'] and hashlib.sha512(shader.read_bytes()).hexdigest()==bliss['hashes']['sha512']
    assert (ROOT/'run/survival'/bliss['path']).read_bytes()==shader.read_bytes()
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x==y
        changed={n for n in x if a.read(n)!=b.read(n)}
        rows=obj(b,'data/primitive_survival/world/log_troughs.json')
        models={f"assets/primitive_survival/models/block/{r['id'].split(':')[1]}_{suffix}.json" for r in rows for suffix in ['single','left','middle','right','left_2','right_2']}
        assert len(models)==342 and changed==models|{'fabric.mod.json'},changed^models
        for n in models:assert without_uv(obj(a,n))==without_uv(obj(b,n)),n
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        classes={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==735 and all(a.read(n)==b.read(n) for n in classes)
        png={n for n in y if n.endswith('.png')};assert len(png)==517 and all(a.read(n)==b.read(n) for n in png)
        for n in models:assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2854-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and set(proof['resources'])==models|{'data/primitive_survival/world/log_troughs.json'}
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            log=(ROOT/f'reports/revision2854-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'TROUGH2854_CLIENT_OK' in log and 'BUILD SUCCESSFUL' in log
            if mode=='iris':assert 'complementary=true bliss=true' in log and 'Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip' in log
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW
        before.pop('summary');assert 'Bliss by X0nk' in after.pop('summary')
        oldfiles=before.pop('files');newfiles=after.pop('files');assert before==after
        assert len(oldfiles)==7 and len(newfiles)==8 and all(row in newfiles for row in oldfiles)
        extra=[row for row in newfiles if row not in oldfiles];assert extra==[{k:bliss[k] for k in ['path','hashes','downloads','fileSize','env']}]
        docs={'README.md','CHANGELOG.md','BETA1.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','GRAPHICS.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert a.read(n)==b.read(n),n
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
        assert not any(n.startswith('overrides/shaderpacks/') and n.endswith('.zip') for n in b.namelist())
        # Reconstruct the standard import layout offline with the same locked upstream files.
        imported=ROOT/'.local/revision2854-import';imported.mkdir(parents=True,exist_ok=True)
        for n in b.namelist():
            if n.startswith('overrides/') and not n.endswith('/'):
                out=(imported/n.removeprefix('overrides/')).resolve();assert out.is_relative_to(imported.resolve());out.parent.mkdir(parents=True,exist_ok=True);out.write_bytes(b.read(n))
        for row in newfiles:
            src=ROOT/'.local/graphics/artifacts'/Path(row['path']).name
            if not src.exists():src=next((Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api').rglob(Path(row['path']).name))
            raw=src.read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
            out=(imported/row['path']).resolve();assert out.is_relative_to(imported.resolve());out.parent.mkdir(parents=True,exist_ok=True);out.write_bytes(raw)
        assert len(list((imported/'mods').glob('*.jar')))==9 and len(list((imported/'shaderpacks').glob('*.zip')))==2
    runtime=json.loads((ROOT/'reports/runtime2854-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Existing preferences or shaders changed';(ROOT/'reports/runtime2854-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production=json.loads((ROOT/'reports/revision2854-production.json').read_text());assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(target.read_bytes()) and len(production['equipmentChecks'])==47
    visual={}
    for mode,count in [('native',6),('iris',11)]:
        shots=sorted((ROOT/f'.local/revision2854-{mode}-build/run/clientGameTest/screenshots').glob('*2854*.png'));assert len(shots)==count,(mode,len(shots));visual[mode]={str(p.relative_to(ROOT)):sha(p.read_bytes()) for p in shots}
    (ROOT/'reports/revision2854-visual.json').write_text(json.dumps(visual,indent=2)+'\n')
    result=dict(version=NEW,changedModels=342,grainFaces=5472,unchangedClasses=735,unchangedPNG=517,allUnrelatedJarPayloadExact=True,shaderDownloadCount=2,existingDependenciesExact=True,standardImportJarCount=9,standardImportShaderCount=2,existingPreferencesAndShadersExact=len(runtime),screenshots=17,actualNativeComplementaryBliss=True,productionOnlyChecks=47,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2854-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2854_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
