"""Open the bundled map with production JARs only, verify saved facilities, and stop cleanly."""
from pathlib import Path
from zipfile import ZipFile
import argparse, hashlib, json, os, queue, shutil, socket, subprocess, tempfile, threading, time

ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--java',required=True,type=Path);parser.add_argument('--jar',required=True,type=Path);args=parser.parse_args()
    jar=args.jar.resolve();work=Path(tempfile.mkdtemp(prefix='tutorial2834-production-',dir=ROOT/'.local'))
    mods=work/'mods';mods.mkdir();shutil.copy2(jar,mods/jar.name)
    for name in ('novoatlas-fabric-1.9.1+26.3.x.jar','exotic_worlds-fabric-1.0.0+mc26.3.jar'):shutil.copy2(ROOT/'.local/engines'/name,mods/name)
    api=next((Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/0.162.0+26.3').rglob('*.jar'));shutil.copy2(api,mods/api.name)
    with ZipFile(jar) as runtime:
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in runtime.namelist())
        archive=runtime.read('tutorial/primitive-tutorial-v3.zip')
    import io
    with ZipFile(io.BytesIO(archive)) as z:
        for entry in z.infolist():
            target=(work/'tutorial'/entry.filename).resolve();assert target.is_relative_to(work/'tutorial')
            target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(z.read(entry))
    with socket.socket() as port:port.bind(('127.0.0.1',0));number=port.getsockname()[1]
    (work/'eula.txt').write_text('eula=true\n',encoding='utf-8')
    (work/'server.properties').write_text(f'server-ip=127.0.0.1\nserver-port={number}\nonline-mode=false\nenforce-secure-profile=false\nlevel-name=tutorial\nview-distance=3\nsimulation-distance=3\nspawn-protection=0\nmax-players=1\n',encoding='utf-8')
    base=ROOT/'.local/production-check'
    launcher=base/'.fabric/server/fabric-loader-server-0.19.5-minecraft-26.3.jar'
    classpath=os.pathsep.join(str(p) for p in [launcher,*sorted((base/'libraries').rglob('*.jar'))])
    command=[str(args.java),'-Xmx2G','-Dfile.encoding=UTF-8',f'-Dfabric.gameJarPath={base / "versions/26.3/server-26.3.jar"}','-cp',classpath,'net.fabricmc.loader.impl.launch.server.FabricServerLauncher','nogui']
    process=subprocess.Popen(command,cwd=work,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,encoding='utf-8',errors='replace',creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0))
    lines=queue.Queue()
    def collect():
        for line in process.stdout:lines.put(line)
    reader=threading.Thread(target=collect,daemon=True);reader.start()
    checks={
        'LOG_EXIT':'execute if block 22 -59 0 minecraft:oak_log run say TUTORIAL_PRODUCTION_LOG_EXIT_OK',
        'STONE_EXIT':'execute if block 22 -60 0 minecraft:stone run say TUTORIAL_PRODUCTION_STONE_EXIT_OK',
        'FIRST_NO_PLATE':'execute if block 20 -60 0 minecraft:air run say TUTORIAL_PRODUCTION_FIRST_NO_PLATE_OK',
        'LAST_NO_PLATE':'execute unless block 140 -60 0 minecraft:stone_pressure_plate run say TUTORIAL_PRODUCTION_LAST_NO_PLATE_OK',
        'HEMATITE':'execute if block 75 -60 -1 primitive_survival:hematite_ore run say TUTORIAL_PRODUCTION_HEMATITE_OK',
        'WHETSTONE':'execute if data block 91 -60 2 Items[{Slot:0b,id:"primitive_survival:whetstone",count:1}] run say TUTORIAL_PRODUCTION_WHETSTONE_OK',
        'CHICKEN':'execute if entity @e[type=minecraft:chicken,tag=primitive_tutorial_room_chicken] run say TUTORIAL_PRODUCTION_CHICKEN_OK',
        'BARBARIAN':'execute if entity @e[type=primitive_survival:neanderthal,tag=primitive_tutorial_barbarian] run say TUTORIAL_PRODUCTION_BARBARIAN_OK',
        'RESIDENT':'execute if entity @e[type=primitive_survival:tribesman,tag=primitive_tutorial_resident,nbt={NoAI:1b,Invulnerable:1b}] run say TUTORIAL_PRODUCTION_RESIDENT_OK',
        'TRADER':'execute if entity @e[type=minecraft:wandering_trader,tag=primitive_tutorial_merchant,nbt={NoAI:1b,Invulnerable:1b}] run say TUTORIAL_PRODUCTION_TRADER_OK'}
    for room in range(1,6):checks[f'DOOR{room}']=f'execute if block {room*24+22} -60 {5 if room in (4,5) else 0} minecraft:iron_door[open=false] run say TUTORIAL_PRODUCTION_DOOR{room}_OK'
    for index,x in enumerate((77,81,85,89)):
        checks[f'HOT_HEARTH{index}']=f'execute if block {x} -60 -4 primitive_survival:large_hearth[lit=true,facing=south] run say TUTORIAL_PRODUCTION_HOT_HEARTH{index}_OK'
        checks[f'EMBER{index}']=f'execute if data block {x} -60 -4 Items[{{id:"primitive_survival:ember",count:1}}] run say TUTORIAL_PRODUCTION_EMBER{index}_OK'
        checks[f'COAL{index}']=f'execute if data block {x} -60 -4 Items[{{Slot:11b,id:"minecraft:coal",count:64}}] run say TUTORIAL_PRODUCTION_COAL{index}_OK'
        checks[f'BELLOWS{index}']=f'execute if data block {x} -60 -4 Items[{{Slot:20b,id:"primitive_survival:bellows",count:1}}] run say TUTORIAL_PRODUCTION_BELLOWS{index}_OK'
    blocks={'ENTRY_LIGHT':'27 -54 0 minecraft:glowstone','RESIN':'29 -60 -2 primitive_survival:pine_log[resin_level=3]',
        'BARB_TENT_WALL':'106 -60 -3 minecraft:brown_wool','BARB_TENT_RIDGE':'108 -56 -3 minecraft:brown_wool',
        'VILLAGE_FRAME':'124 -60 -5 minecraft:spruce_log','VILLAGE_RIDGE':'127 -54 -2 minecraft:spruce_planks',
        'VILLAGE_DOOR_LEFT':'127 -60 1 minecraft:oak_door[half=lower,hinge=right]',
        'VILLAGE_DOOR_RIGHT':'128 -60 1 minecraft:oak_door[half=lower,hinge=left]'}
    for i,(x,z,kind) in enumerate(((27,1,'medium_branches'),(29,1,'medium_branches'),(27,-1,'dry_plant'),(28,2,'dry_plant'),(30,1,'dry_plant'),(30,-1,'dry_plant'))):blocks[f'NEARBY_MATERIAL{i}']=f'{x} -60 {z} primitive_survival:{kind}'
    blocks.update({'BARB_ROOM_FLOOR':'108 -61 -3 primitive_survival:sandstone','VILLAGE_ROOM_FLOOR':'127 -61 -2 minecraft:bricks','BASE_DIRT1':'108 -62 -3 minecraft:dirt','BASE_DIRT2':'108 -63 -3 minecraft:dirt','BASE_BEDROCK':'108 -64 -3 minecraft:bedrock','OLD_EXIT_SEALED':'142 -60 0 minecraft:terracotta','EXIT_BRIDGE':'143 -61 5 minecraft:bricks','EXIT_PASSAGE':'143 -60 5 minecraft:air'})
    blocks.update({'BARB_OLD_EXIT':'118 -60 0 minecraft:smooth_sandstone','BARB_PLATE':'116 -60 5 minecraft:stone_pressure_plate','OLD_BARB_PLATE':'116 -60 0 minecraft:air','VILLAGE_ENTRY':'120 -60 5 minecraft:air','OLD_VILLAGE_ENTRY':'120 -60 0 minecraft:terracotta','COMBAT_BRIDGE':'119 -61 5 minecraft:stone_bricks','COMBAT_WALK':'119 -60 5 minecraft:air'})
    for name,block in blocks.items():checks[name]=f'execute if block {block} run say TUTORIAL_PRODUCTION_{name}_OK'
    observed=set();ready=None;sent=False;stopped=False;deadline=time.monotonic()+150;output=[]
    log=ROOT/'reports/tutorial2834-production.log'
    def send(command):process.stdin.write(command+'\n');process.stdin.flush()
    try:
        with log.open('w',encoding='utf-8') as report:
            while process.poll() is None or not lines.empty():
                if time.monotonic()>deadline:raise TimeoutError('Production tutorial world did not finish verification')
                try:line=lines.get(timeout=.2)
                except queue.Empty:line=''
                if line:
                    report.write(line);report.flush();output.append(line)
                    if 'Done (' in line:send('forceload add -16 -16 160 16');ready=time.monotonic()+3
                    for key in checks:
                        if f'TUTORIAL_PRODUCTION_{key}_OK' in line:observed.add(key)
                if ready and not sent and time.monotonic()>=ready:
                    for value in checks.values():send(value)
                    sent=True
                if len(observed)==len(checks) and not stopped:send('save-all flush');send('stop');stopped=True
            process.wait(timeout=15)
        combined=''.join(output)
        assert process.returncode==0 and observed==set(checks),(process.returncode,observed,log)
        assert 'primitive-survival-tests' not in combined and 'Missing data pack' not in combined
        result=dict(productionOnly=True,nativeFlatSaveLoaded=True,savedFacilities=sorted(observed),cleanSaveAndStop=True,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),workingDirectory=str(work),log=str(log))
        (ROOT/'reports/tutorial2834-production.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8');print('TUTORIAL2834_PRODUCTION_OK',json.dumps(result))
    finally:
        if process.poll() is None:
            send('stop')
            try:process.wait(timeout=15)
            except subprocess.TimeoutExpired:process.kill();process.wait()
if __name__=='__main__':main()
