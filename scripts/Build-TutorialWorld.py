"""Package a native, saved flat tutorial; only generated world data is distributed."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
import argparse, gzip, hashlib, json

ROOT=Path(__file__).resolve().parents[1]
OUTPUT=ROOT/'src/main/resources/tutorial/primitive-tutorial-v3.zip'
def main():
    args=argparse.ArgumentParser()
    args.add_argument('--source',type=Path)
    args.add_argument('--check',action='store_true')
    args=args.parse_args()
    if args.check:
        with ZipFile(OUTPUT) as z:
            names=z.namelist()
            assert 'level.dat' in names and 'primitive-tutorial.json' in names
            assert any(n.startswith('dimensions/minecraft/overworld/region/') and n.endswith('.mca') for n in names)
            assert all(n=='level.dat' or n=='primitive-tutorial.json' or n.startswith('data/') or n.startswith('dimensions/minecraft/overworld/') for n in names)
            assert all('..' not in Path(n).parts and not n.startswith(('/', '\\')) and '\\' not in n for n in names)
            assert json.loads(z.read('primitive-tutorial.json'))['schema']==3
            metadata=gzip.decompress(z.read('level.dat'))
            assert all(key not in metadata for key in (b'primitive-survival-tests',b'fabric-gametest-api-v1',b'singleplayer_uuid',b'\x00\x06Player'))
            assert 'data/fabric/registry_entries.dat' not in names
        print('TUTORIAL_ARCHIVE_OK',OUTPUT.stat().st_size,hashlib.sha256(OUTPUT.read_bytes()).hexdigest())
        return
    source=(args.source or Path((ROOT/'reports/tutorial2834-source.txt').read_text(encoding='utf-8-sig').strip())).resolve()
    allowed=(ROOT/'.local').resolve()
    assert source.is_relative_to(allowed), 'Build only from an isolated native test save'
    assert (source/'level.dat').is_file()
    files=[source/'level.dat']
    for folder in ('data','dimensions/minecraft/overworld'):
        files.extend(sorted(p for p in (source/folder).rglob('*') if p.is_file() and p.suffix in {'.mca','.dat'} and p.relative_to(source).as_posix()!='data/fabric/registry_entries.dat'))
    OUTPUT.parent.mkdir(parents=True,exist_ok=True)
    with ZipFile(OUTPUT,'w',ZIP_DEFLATED,compresslevel=9) as z:
        def write(name,data):
            info=ZipInfo(name,(2026,11,9,0,0,0));info.compress_type=ZIP_DEFLATED;z.writestr(info,data)
        for file in files:write(file.relative_to(source).as_posix(),file.read_bytes())
        write('primitive-tutorial.json',(json.dumps(dict(schema=3,name='원시 생존 자연 튜토리얼 (선택)',minecraft='26.3',base='minecraft:flat',rooms=6,spawn=[3,-60,0],signs=False,playerDataIncluded=False),ensure_ascii=False,indent=2)+'\n').encode())
    print('TUTORIAL_WORLD_PACKAGED',len(files),'native files',OUTPUT.stat().st_size,'bytes')
if __name__=='__main__':main()
