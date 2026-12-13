"""Open the bundled map with production JARs only, verify saved facilities, and stop cleanly."""
from pathlib import Path
from zipfile import ZipFile
import argparse, hashlib, json, os, queue, shutil, socket, subprocess, tempfile, threading, time

ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--java',required=True,type=Path);parser.add_argument('--jar',required=True,type=Path);args=parser.parse_args()
    jar=args.jar.resolve();work=Path(tempfile.mkdtemp(prefix='tutorial2829-production-',dir=ROOT/'.local'))
    mods=work/'mods';mods.mkdir();shutil.copy2(jar,mods/jar.name)
    for name in ('novoatlas-fabric-1.9.1+26.3.x.jar','exotic_worlds-fabric-1.0.0+mc26.3.jar'):shutil.copy2(ROOT/'.local/engines'/name,mods/name)
    api=next((Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/0.162.0+26.3').rglob('*.jar'));shutil.copy2(api,mods/api.name)
    with ZipFile(jar) as runtime:
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in runtime.namelist())
        archive=runtime.read('tutorial/primitive-tutorial-v2.zip')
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
        'HEARTH':'execute if block 57 -60 -3 primitive_survival:small_hearth run say TUTORIAL_PRODUCTION_HEARTH_OK',
        'STILL':'execute if block 133 -59 -3 primitive_survival:copper_still run say TUTORIAL_PRODUCTION_STILL_OK',
        'GATE':'execute if block 62 -60 0 minecraft:oak_fence_gate run say TUTORIAL_PRODUCTION_GATE_OK',
        'MERCHANT':'execute if entity @e[type=primitive_survival:tribesman,limit=1] run say TUTORIAL_PRODUCTION_MERCHANT_OK'}
    for room in range(8):
        checks[f'DOOR{room}']=f'execute if block {room*24+22} -60 0 minecraft:iron_door[open=false] run say TUTORIAL_PRODUCTION_DOOR{room}_OK'
        checks[f'BARREL{room}']=f'execute if block {room*24+19} -60 3 minecraft:barrel run say TUTORIAL_PRODUCTION_BARREL{room}_OK'
        checks[f'ROOF{room}']=f'execute if block {room*24+10} -54 0 minecraft:oak_planks run say TUTORIAL_PRODUCTION_ROOF{room}_OK'
    observed=set();ready=None;sent=False;stopped=False;deadline=time.monotonic()+150;output=[]
    log=ROOT/'reports/tutorial2829-production.log'
    def send(command):process.stdin.write(command+'\n');process.stdin.flush()
    try:
        with log.open('w',encoding='utf-8') as report:
            while process.poll() is None or not lines.empty():
                if time.monotonic()>deadline:raise TimeoutError('Production tutorial world did not finish verification')
                try:line=lines.get(timeout=.2)
                except queue.Empty:line=''
                if line:
                    report.write(line);report.flush();output.append(line)
                    if 'Done (' in line:send('forceload add -16 -16 208 16');ready=time.monotonic()+3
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
        (ROOT/'reports/tutorial2829-production.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8');print('TUTORIAL2829_PRODUCTION_OK',json.dumps(result))
    finally:
        if process.poll() is None:
            send('stop')
            try:process.wait(timeout=15)
            except subprocess.TimeoutExpired:process.kill();process.wait()
if __name__=='__main__':main()
