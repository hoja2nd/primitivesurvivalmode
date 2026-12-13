"""Read only the two F2-referenced rooms' saved block states. Never write to a world."""
from pathlib import Path
import io,struct,zlib,gzip,json,math
ROOT=Path(__file__).resolve().parents[1]
class NBT:
    def __init__(self,raw):self.f=io.BytesIO(raw)
    def number(self,fmt):return struct.unpack('>'+fmt,self.f.read(struct.calcsize(fmt)))[0]
    def string(self):return self.f.read(self.number('H')).decode('utf8',errors='replace')
    def value(self,t):
        if t in [1,2,3,4,5,6]:return self.number({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[t])
        if t==7:return self.f.read(self.number('i'))
        if t==8:return self.string()
        if t==9:
            typ=self.number('b');return [self.value(typ) for _ in range(self.number('i'))]
        if t==10:
            out={}
            while (typ:=self.number('b'))!=0:
                name=self.string();out[name]=self.value(typ)
            return out
        if t in [11,12]:return [self.number('i' if t==11 else 'q') for _ in range(self.number('i'))]
        raise ValueError(t)
    def root(self):typ=self.number('b');self.string();return self.value(typ)
def main():
    region=ROOT/'run/survival/saves/새로운 세계/dimensions/minecraft/overworld/region/r.0.0.mca'
    raw=region.read_bytes();chunks={}
    for cx in range(20,25):
        for cz in range(7,10):
            entry=int.from_bytes(raw[(cx%32+cz%32*32)*4:][:4]);offset=(entry>>8)*4096
            if not offset:continue
            size=int.from_bytes(raw[offset:offset+4]);kind=raw[offset+4];payload=raw[offset+5:offset+4+size];chunk=NBT(zlib.decompress(payload) if kind==2 else gzip.decompress(payload) if kind==1 else payload).root();chunks[cx,cz]={s['Y']:s.get('block_states') for s in chunk['sections'] if s.get('block_states')}
    def block(x,y,z):
        s=chunks[x//16,z//16][y//16];palette=s['palette'];idx=0
        if len(palette)>1:
            bits=max(4,math.ceil(math.log2(len(palette))));n=64//bits;at=((y%16)*16+z%16)*16+x%16;idx=((s['data'][at//n] & ((1<<64)-1))>>((at%n)*bits))&((1<<bits)-1)
        b=palette[idx]
        return {'Name':b} if isinstance(b,str) else {'Name':b.get('Name',b.get('id',b.get(''))),'Properties':b.get('Properties',b.get('properties',{}))}
    from collections import Counter
    for x0,x1,label in [(341,353,'archive'),(368,379,'laboratory')]:
        floors=Counter(y for y in range(110,124) for x in range(x0,x1+1) for z in range(126,139) if block(x,y,z)['Name']=='minecraft:spruce_planks');print(label,'floor-planks',floors)
        special=[]
        for x in range(x0,x1+1):
            for z in range(126,139):
                for y in range(114,126):
                    b=block(x,y,z);name=b['Name']
                    if any(t in name for t in ['shelf','distill','hearth','chest','lantern','research','obsidian','barrel','lamp','still']):special.append({'pos':[x,y,z],'state':b})
        out={'sourceScreenshots':['2026-11-14_15.21.01.png','2026-11-14_15.25.59.png'],'worldReadOnly':True,'blockStatesOnly':True,'room':label,'blocks':special}
        (ROOT/f'art/references/rooms-0.28.39/{label}-blocks.json').write_bytes((json.dumps(out,indent=2)+'\n').encode());print(label,'fixture count',len(special))
if __name__=='__main__':main()
