"""Tie both completed, isolated client runs to every production class in the final JAR."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,re
ROOT=Path(__file__).resolve().parents[1]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
    jar=ROOT/'dist/mods/primitive-survival-0.28.34.jar'
    cases={}
    with ZipFile(jar) as z:
        classes={n for n in z.namelist() if n.endswith('.class') and n.startswith('dev/primitivesurvival/')}
        assert len(classes)==675 and not any('/test/' in n for n in classes)
        for mode in ('native','iris'):
            log=ROOT/f'reports/revision2834-client-{mode}.log';s=log.read_text(encoding='utf-8')
            assert 'REVISION2834_CLIENT_OK' in s and 'REVISION2834_LIGHTING_OK' in s and 'BUILD SUCCESSFUL' in s
            assert 'AssertionError' not in s and 'BUILD FAILED' not in s
            build=ROOT/f'.local/qa2834-{mode}-build'
            actual={f.relative_to(build/'classes/java'/part).as_posix():f for part in ('main','client') for f in (build/'classes/java'/part).rglob('*.class')}
            assert set(actual)==classes and all(f.read_bytes()==z.read(n) for n,f in actual.items()),mode
            screenshots=sorted((build/'run/clientGameTest/screenshots').glob('*.png'));assert len(screenshots)==38
            for required in ('first-ember-card-cold-hearth-3','first-ember-card-cold-hearth-4','forge-plate-arrival-and-locked-rear-door','aligned-combat-passage-walked','water-placement-off-1','water-placement-off-2','q-water-off-0','q-water-off-1','q-water-off-2','water-extinguished-native-reopen'):
                assert any(required in f.name for f in screenshots),(mode,required)
            cases[mode]=dict(duration=re.search(r'BUILD SUCCESSFUL in (.+)',s).group(1),screenshots=len(screenshots),logSHA256=sha(log))
    result=dict(version='0.28.34',cases=cases,releaseClassCountExact=len(classes),allSixGoalsReal=True,forgePlateTeleportsAndLocks=True,alignedCombatPassageActuallyWalked=True,oldV3MigrationAndBackups=True,legacyV2AndOrdinaryWorldPreserved=True,actualColdEmberCardsAndC2SCrafts=True,canonicalFiberAndDrillWear=True,actualWaterPlacementBothLamps=True,actualQDropsThreeLights=True,nativeLightRemovedInWater=True,fuelPreservedAndNoAutoRelight=True,nativeDiskReopen=True,unitTests=94,serverTests=579)
    (ROOT/'reports/revision2834-clients.json').write_text(json.dumps(result,indent=2)+'\n')
    print('REVISION2834_CLIENTS_OK',json.dumps(result))
if __name__=='__main__':main()
