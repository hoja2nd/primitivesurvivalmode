"""Verify native bread baking, halite loot and existing equipment with the production JAR only."""
from pathlib import Path
from zipfile import ZipFile
import argparse, hashlib, json, os, queue, shutil, socket, subprocess, tempfile, threading, time

ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--java',required=True,type=Path);parser.add_argument('--jar',required=True,type=Path);args=parser.parse_args()
    jar=args.jar.resolve();work=Path(tempfile.mkdtemp(prefix='revision2860-production-',dir=ROOT/'.local'))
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
    checks={};commands=['difficulty normal','scoreboard objectives add qa2860 dummy', 'summon minecraft:zombie 8 -59 0 {NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b,Tags:["qa2860"]}', 'attribute @e[tag=qa2860,limit=1] minecraft:attack_damage base set 1', 'attribute @e[tag=qa2860,limit=1] minecraft:armor base set 0']
    def expect(name,command):
        checks[name]=command;commands.append(command+' run say COMBAT2860_PRODUCTION_'+name+'_OK')
    for x,filled in [(40,False),(44,True)]:
        commands.append(f'fill {x-1} -60 7 {x+1} -60 9 stone')
        commands.append(f'setblock {x} -59 8 primitive_survival:small_hearth')
        component='[primitive_survival:bread_contents={ingredients:[{item:"primitive_survival:halite",count:1}],nutrition:5,saturation:8,herbs:{herbs:[],effects:[]}}]' if filled else ''
        commands.append(f'item replace block {x} -59 8 container.4 with primitive_survival:bread_dough'+component)
        commands.append(f'item replace block {x} -59 8 container.10 with primitive_survival:ember')
        commands.append(f'item replace block {x} -59 8 container.11 with minecraft:charcoal 4')
    for x,ingot,metal,mold in [(50,'minecraft:gold_ingot',8,0),(54,'primitive_survival:brass_ingot',2,6)]:
        commands.extend([f'setblock {x} -59 8 primitive_survival:large_hearth',f'item replace block {x} -59 8 container.{metal} with {ingot}',f'item replace block {x} -59 8 container.{mold} with primitive_survival:coin_mold',f'item replace block {x} -59 8 container.10 with primitive_survival:ember',f'item replace block {x} -59 8 container.11 with minecraft:charcoal 4'])
    for metal,points,tough,kb in [('gold',4,0,0),('brass',12,2,50),('bronze',14,4,50),('iron',18,6,100),('meteoric_iron',19,8,100)]:
        prefix='minecraft:golden_' if metal=='gold' else 'minecraft:iron_' if metal=='iron' else 'primitive_survival:'+metal+'_'
        for slot,piece in [('armor.head','helmet'),('armor.chest','chestplate')]:commands.append('item replace entity @e[tag=qa2860,limit=1] '+slot+' with '+prefix+piece)
        for attr,score,scale,value in [('armor','armor',100,points*100),('armor_toughness','tough',100,tough*100),('knockback_resistance','kb',1000,kb)]:
            commands.append('execute store result score '+score+' qa2860 run attribute @e[tag=qa2860,limit=1] minecraft:'+attr+' get '+str(scale))
            expect(metal+'_'+score,'execute if score '+score+' qa2860 matches '+str(value))
    for metal,damage in [('bronze',7),('iron',8),('meteoric_iron',9)]:
        commands.append('item replace entity @e[tag=qa2860,limit=1] weapon.mainhand with primitive_survival:'+metal+'_longsword')
        commands.append('execute store result score weapon qa2860 run attribute @e[tag=qa2860,limit=1] minecraft:attack_damage get 100')
        expect(metal+'_sword','execute if score weapon qa2860 matches '+str(damage*100))
    commands.append('item replace entity @e[tag=qa2860,limit=1] weapon.mainhand with primitive_survival:rough_opal')
    expect('opal_foil','execute if items entity @e[tag=qa2860,limit=1] weapon.mainhand primitive_survival:rough_opal[minecraft:enchantment_glint_override=true]')
    commands.append('item replace entity @e[tag=qa2860,limit=1] weapon.offhand with primitive_survival:primitive_shield')
    expect('shield','execute if items entity @e[tag=qa2860,limit=1] weapon.offhand primitive_survival:primitive_shield')
    commands.append('summon primitive_survival:pale_tribesman -8 -59 0 {NoAI:1b,PersistenceRequired:1b,Tags:["qa2860pale"]}')
    expect('pale_culture','execute if entity @e[tag=qa2860pale,nbt={PrimitiveCulture:"pale"},limit=1]')
    commands.append('item replace entity @e[tag=qa2860pale,limit=1] armor.head with minecraft:iron_helmet[primitive_survival:helmet_horns="deer"]')
    expect('horn_component','execute if items entity @e[tag=qa2860pale,limit=1] armor.head minecraft:iron_helmet[primitive_survival:helmet_horns="deer"]')
    commands.append('setblock 12 -59 0 primitive_survival:spruce_record_shelf[facing=north]')
    expect('native_shelf_entity','execute if data block 12 -59 0 {id:"minecraft:chiseled_bookshelf"}')
    commands.append('setblock 14 -59 0 primitive_survival:research_table')
    expect('inert_research_base','execute if block 14 -59 0 primitive_survival:research_table')
    for ident in ['minecraft:diamond','minecraft:emerald','minecraft:amethyst_shard','minecraft:quartz','primitive_survival:rough_ruby','primitive_survival:rough_sapphire']:
        commands.append('item replace entity @e[tag=qa2860,limit=1] weapon.mainhand with '+ident)
        expect('gem_'+ident.split(':')[1],'execute if items entity @e[tag=qa2860,limit=1] weapon.mainhand '+ident+'[minecraft:enchantment_glint_override=true]')
    commands+=['time set midnight','fill 90 -60 -4 98 -60 4 stone','fill 90 -59 -4 98 -50 4 air','summon primitive_survival:pale_tribesman 94.5 -59 0.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["qa2860rock"]}','fill 94 -59 0 94 -58 0 mossy_cobblestone']
    expect('rock_escape','execute as @e[tag=qa2860rock,limit=1] at @s if block ~ ~ ~ air')
    expect('rock_full_health','execute if entity @e[tag=qa2860rock,nbt={Health:24.0f},limit=1]')
    for i,kind in enumerate(['primitive_survival:tribesman','primitive_survival:pale_tribesman','primitive_survival:neanderthal','minecraft:wandering_trader']):
        tag='qa2860light'+str(i);commands.append('summon '+kind+' '+str(100+i*2)+' -59 0 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["'+tag+'"]}')
        expect('night_light_'+str(i),'execute if items entity @e[tag='+tag+',limit=1] weapon.offhand primitive_survival:torch')
    for index,tool in enumerate(['primitive_survival:stone_hammer','minecraft:iron_pickaxe']):
        x=20+index*10
        target=f'@e[type=minecraft:item,x={x},y=-59,z=0,distance=..2]'
        commands.append(f'fill {x-1} -60 -1 {x+3} -60 1 stone')
        commands.append(f'fill {x-1} -59 -1 {x+3} -57 1 air')
        commands.append(f'setblock {x+2} -59 0 primitive_survival:halite_ore')
        commands.append(f'loot spawn {x} -59 0 mine {x+2} -59 0 {tool}')
        commands.append(f'execute store result score halitecount qa2860 run data get entity {target[:-1]},limit=1] Item.count')
        expect('halite_count_'+str(index),'execute if score halitecount qa2860 matches 4..9')
        commands.append(f'execute store result score haliteentities qa2860 if entity {target}')
        expect('halite_one_stack_'+str(index),'execute if score haliteentities qa2860 matches 1')
        expect('halite_powder_'+str(index),f'execute if entity {target[:-1]},nbt={{Item:{{id:"primitive_survival:halite"}}}}]')
    for item in ['emmer_flour','bread_dough']:
        commands.append('item replace entity @e[tag=qa2860,limit=1] weapon.mainhand with primitive_survival:'+item)
        expect('registered_'+item,'execute if items entity @e[tag=qa2860,limit=1] weapon.mainhand primitive_survival:'+item)
    expect('plain_bread_baked','execute if items block 40 -59 8 container.9 minecraft:bread')
    expect('filled_bread_baked','execute if items block 44 -59 8 container.9 minecraft:bread')
    expect('filled_bread_contents','execute if items block 44 -59 8 container.9 minecraft:bread[primitive_survival:bread_contents={ingredients:[{item:"primitive_survival:halite",count:1}],nutrition:5,saturation:8,herbs:{herbs:[],effects:[]}}]')
    for x,coin,metal,mold in [(50,'gold_coin',8,0),(54,'counterfeit_gold_coin',2,6)]:
        expect(coin+'_free_cells',f'execute if items block {x} -59 8 container.9 primitive_survival:{coin} if data block {x} -59 8 Items[{{Slot:9b,count:9}}]')
        expect(coin+'_mold_retained',f'execute if items block {x} -59 8 container.{mold} primitive_survival:coin_mold')
        expect(coin+'_ingot_consumed',f'execute unless items block {x} -59 8 container.{metal} *')
    observed=set();ready=None;sent=False;stopped=False;deadline=time.monotonic()+150;output=[]
    log=ROOT/'reports/revision2860-production.log'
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
                    if 'Done (' in line:send('forceload add -16 -16 160 16');ready=time.monotonic()+3
                    for key in checks:
                        if f'COMBAT2860_PRODUCTION_{key}_OK' in line:observed.add(key)
                if ready and not sent and time.monotonic()>=ready:
                    for command in commands:
                        send(command);time.sleep(.15) # Equipment modifiers apply during the next native entity tick.
                    sent=True
                if len(observed)==len(checks) and not stopped:send('save-all flush');send('stop');stopped=True
            process.wait(timeout=15)
        combined=''.join(output)
        assert process.returncode==0 and observed==set(checks),(process.returncode,observed,log)
        assert 'primitive-survival-tests' not in combined and 'Missing data pack' not in combined
        result=dict(productionOnly=True,nativeFlatSaveLoaded=True,equipmentChecks=sorted(observed),cleanSaveAndStop=True,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),workingDirectory=str(work),log=str(log))
        (ROOT/'reports/revision2860-production.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8');print('REVISION2860_PRODUCTION_OK',json.dumps(result))
    finally:
        if process.poll() is None:
            send('stop')
            try:process.wait(timeout=15)
            except subprocess.TimeoutExpired:process.kill();process.wait()
if __name__=='__main__':main()
