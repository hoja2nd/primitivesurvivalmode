"""Verify production-only regressions and cold Normal-world tobacco generation."""
from pathlib import Path
from zipfile import ZipFile
import argparse, hashlib, json, os, queue, shutil, socket, subprocess, tempfile, threading, time

ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--java',required=True,type=Path);parser.add_argument('--jar',required=True,type=Path);parser.add_argument('--natural',action='store_true');args=parser.parse_args()
    jar=args.jar.resolve();work=Path(tempfile.mkdtemp(prefix='revision2848-production-',dir=ROOT/'.local'))
    mods=work/'mods';mods.mkdir();shutil.copy2(jar,mods/jar.name)
    for name in ('novoatlas-fabric-1.9.1+26.3.x.jar','exotic_worlds-fabric-1.0.0+mc26.3.jar'):shutil.copy2(ROOT/'.local/engines'/name,mods/name)
    api=next((Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/0.162.0+26.3').rglob('*.jar'));shutil.copy2(api,mods/api.name)
    with ZipFile(jar) as runtime:
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in runtime.namelist())
        archive=runtime.read('tutorial/primitive-tutorial-v3.zip')
    if not args.natural:
        import io
        with ZipFile(io.BytesIO(archive)) as z:
            for entry in z.infolist():
                target=(work/'tutorial'/entry.filename).resolve();assert target.is_relative_to(work/'tutorial')
                target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(z.read(entry))
    with socket.socket() as port:port.bind(('127.0.0.1',0));number=port.getsockname()[1]
    (work/'eula.txt').write_text('eula=true\n',encoding='utf-8')
    (work/'server.properties').write_text(f'server-ip=127.0.0.1\nserver-port={number}\nonline-mode=false\nenforce-secure-profile=false\nlevel-name={"natural" if args.natural else "tutorial"}\nlevel-seed=6425483103693538133\nlevel-type=minecraft:normal\nview-distance=3\nsimulation-distance=3\nspawn-protection=0\nmax-players=1\n',encoding='utf-8')
    base=ROOT/'.local/production-check'
    launcher=base/'.fabric/server/fabric-loader-server-0.19.5-minecraft-26.3.jar'
    classpath=os.pathsep.join(str(p) for p in [launcher,*sorted((base/'libraries').rglob('*.jar'))])
    command=[str(args.java),'-Xmx2G','-Dfile.encoding=UTF-8',f'-Dfabric.gameJarPath={base / "versions/26.3/server-26.3.jar"}','-cp',classpath,'net.fabricmc.loader.impl.launch.server.FabricServerLauncher','nogui']
    points=json.loads((ROOT/'reports/revision2848-iris-plants.json').read_text())[:16] if args.natural else []
    assert not args.natural or len(points)==16
    process=subprocess.Popen(command,cwd=work,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,encoding='utf-8',errors='replace',creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0))
    lines=queue.Queue()
    def collect():
        for line in process.stdout:lines.put(line)
    reader=threading.Thread(target=collect,daemon=True);reader.start()
    checks={};commands=['difficulty normal','scoreboard objectives add qa2848 dummy', 'summon minecraft:zombie 8 -59 0 {NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b,Tags:["qa2848"]}', 'attribute @e[tag=qa2848,limit=1] minecraft:attack_damage base set 1', 'attribute @e[tag=qa2848,limit=1] minecraft:armor base set 0']
    def expect(name,command):
        checks[name]=command;commands.append(command+' run say COMBAT2848_PRODUCTION_'+name+'_OK')
    for metal,points,tough,kb in [('gold',4,0,0),('brass',12,2,50),('bronze',14,4,50),('iron',18,6,100),('meteoric_iron',19,8,100)]:
        prefix='minecraft:golden_' if metal=='gold' else 'minecraft:iron_' if metal=='iron' else 'primitive_survival:'+metal+'_'
        for slot,piece in [('armor.head','helmet'),('armor.chest','chestplate')]:commands.append('item replace entity @e[tag=qa2848,limit=1] '+slot+' with '+prefix+piece)
        for attr,score,scale,value in [('armor','armor',100,points*100),('armor_toughness','tough',100,tough*100),('knockback_resistance','kb',1000,kb)]:
            commands.append('execute store result score '+score+' qa2848 run attribute @e[tag=qa2848,limit=1] minecraft:'+attr+' get '+str(scale))
            expect(metal+'_'+score,'execute if score '+score+' qa2848 matches '+str(value))
    for metal,damage in [('bronze',7),('iron',8),('meteoric_iron',9)]:
        commands.append('item replace entity @e[tag=qa2848,limit=1] weapon.mainhand with primitive_survival:'+metal+'_longsword')
        commands.append('execute store result score weapon qa2848 run attribute @e[tag=qa2848,limit=1] minecraft:attack_damage get 100')
        expect(metal+'_sword','execute if score weapon qa2848 matches '+str(damage*100))
    commands.append('item replace entity @e[tag=qa2848,limit=1] weapon.mainhand with primitive_survival:rough_opal')
    expect('opal_foil','execute if items entity @e[tag=qa2848,limit=1] weapon.mainhand primitive_survival:rough_opal[minecraft:enchantment_glint_override=true]')
    commands.append('item replace entity @e[tag=qa2848,limit=1] weapon.offhand with primitive_survival:primitive_shield')
    expect('shield','execute if items entity @e[tag=qa2848,limit=1] weapon.offhand primitive_survival:primitive_shield')
    commands.append('summon primitive_survival:pale_tribesman -8 -59 0 {NoAI:1b,PersistenceRequired:1b,Tags:["qa2848pale"]}')
    expect('pale_culture','execute if entity @e[tag=qa2848pale,nbt={PrimitiveCulture:"pale"},limit=1]')
    commands.append('item replace entity @e[tag=qa2848pale,limit=1] armor.head with minecraft:iron_helmet[primitive_survival:helmet_horns="deer"]')
    expect('horn_component','execute if items entity @e[tag=qa2848pale,limit=1] armor.head minecraft:iron_helmet[primitive_survival:helmet_horns="deer"]')
    commands.append('setblock 12 -59 0 primitive_survival:spruce_record_shelf[facing=north]')
    expect('native_shelf_entity','execute if data block 12 -59 0 {id:"minecraft:chiseled_bookshelf"}')
    commands.append('setblock 14 -59 0 primitive_survival:research_table')
    expect('inert_research_base','execute if block 14 -59 0 primitive_survival:research_table')
    for ident in ['minecraft:diamond','minecraft:emerald','minecraft:amethyst_shard','minecraft:quartz','primitive_survival:rough_ruby','primitive_survival:rough_sapphire']:
        commands.append('item replace entity @e[tag=qa2848,limit=1] weapon.mainhand with '+ident)
        expect('gem_'+ident.split(':')[1],'execute if items entity @e[tag=qa2848,limit=1] weapon.mainhand '+ident+'[minecraft:enchantment_glint_override=true]')
    commands+=['time set midnight','fill 90 -60 -4 98 -60 4 stone','fill 90 -59 -4 98 -50 4 air','summon primitive_survival:pale_tribesman 94.5 -59 0.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["qa2848rock"]}','fill 94 -59 0 94 -58 0 mossy_cobblestone']
    expect('rock_escape','execute as @e[tag=qa2848rock,limit=1] at @s if block ~ ~ ~ air')
    expect('rock_full_health','execute if entity @e[tag=qa2848rock,nbt={Health:24.0f},limit=1]')
    for i,kind in enumerate(['primitive_survival:tribesman','primitive_survival:pale_tribesman','primitive_survival:neanderthal','minecraft:wandering_trader']):
        tag='qa2848light'+str(i);commands.append('summon '+kind+' '+str(100+i*2)+' -59 0 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["'+tag+'"]}')
        expect('night_light_'+str(i),'execute if items entity @e[tag='+tag+',limit=1] weapon.offhand primitive_survival:torch')
    if args.natural:
        checks.clear();commands=['time set noon'];xs=[p[0] for p in points];zs=[p[2] for p in points]
        load=f'forceload add {min(xs)} {min(zs)} {max(xs)} {max(zs)}'
        for i,(x,y,z) in enumerate(points):expect(f'natural_tobacco_{i}',f'execute if block {x} {y} {z} primitive_survival:tobacco_crop[age=7]')
        assert not any(c.startswith(('setblock','fill','place','summon','give')) for c in commands)
    else:load='forceload add -16 -16 160 16'
    suffix='-natural' if args.natural else ''
    observed=set();ready=None;sent=False;stopped=False;deadline=time.monotonic()+150;output=[]
    log=ROOT/f'reports/revision2848-production{suffix}.log'
    def send(command):process.stdin.write(command+'\n');process.stdin.flush()
    try:
        with log.open('w',encoding='utf-8') as report:
            while process.poll() is None or not lines.empty():
                if time.monotonic()>deadline:raise TimeoutError('Production equipment checks did not finish verification')
                try:line=lines.get(timeout=.2)
                except queue.Empty:line=''
                if line:
                    assert 'No entity was found' not in line, ('Production fixture despawned before measurement',line)
                    report.write(line);report.flush();output.append(line)
                    if 'Done (' in line:send(load);ready=time.monotonic()+3
                    for key in checks:
                        if f'COMBAT2848_PRODUCTION_{key}_OK' in line:observed.add(key)
                if ready and (not sent or args.natural and len(observed)<len(checks)) and time.monotonic()>=ready:
                    for command in commands:
                        send(command);time.sleep(.15) # Equipment modifiers apply during the next native entity tick.
                    sent=True
                    if args.natural:ready=time.monotonic()+5
                if len(observed)==len(checks) and not stopped:send('save-all flush');send('stop');stopped=True
            process.wait(timeout=15)
        combined=''.join(output)
        assert process.returncode==0 and observed==set(checks),(process.returncode,observed,log)
        assert 'primitive-survival-tests' not in combined and 'Missing data pack' not in combined
        result=dict(productionOnly=True,nativeFlatSaveLoaded=not args.natural,naturalColdGeneration=args.natural,equipmentChecks=[] if args.natural else sorted(observed),naturalCropChecks=sorted(observed) if args.natural else [],cleanSaveAndStop=True,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),workingDirectory=str(work),log=str(log))
        (ROOT/f'reports/revision2848-production{suffix}.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8');print('REVISION2848_PRODUCTION_OK',json.dumps(result))
    finally:
        if process.poll() is None:
            send('stop')
            try:process.wait(timeout=15)
            except subprocess.TimeoutExpired:process.kill();process.wait()
if __name__=='__main__':main()
