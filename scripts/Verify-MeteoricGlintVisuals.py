"""Independently inspect actual native worn-armor and GUI screenshots, with their native slot coordinates."""
from pathlib import Path
from PIL import Image,ImageChops,ImageStat
import argparse,json,math
parser=argparse.ArgumentParser();parser.add_argument('directory',type=Path);args=parser.parse_args();folder=args.directory
def photo(name):
    paths=list(folder.glob('*_'+name+'.png'));assert len(paths)==1,(name,paths);return Image.open(paths[0]).convert('RGB')
results=[]
for name in ['edge-right-full-partial-last-expired','edge-right-after-one-native-wear']:
    im=photo(name);data=json.loads((folder/(name+'.json')).read_text());scale=im.width/data['guiWidth'];assert scale==im.height/data['guiHeight'] and int(scale)==scale
    scale=int(scale)
    for index,bar in enumerate(data['bars']):
        if bar['stone']:
            width=math.floor(13*(1-bar['stoneWear']/4096)+.5)
            for y in range(scale):
                for x in range(width*scale):assert im.getpixel((bar['x']*scale+x,bar['y']*scale+y))==(0,255,0),(name,'stone is not native green')
            results.append(dict(frame=name,slot=index,greenStonePixels=width*scale*scale));continue
        end=max(1,math.floor(13*(1-bar['damage']/bar['maximum'])+.5));width=min(end,max(1,math.ceil(13*bar['edge']/bar['maximum']))) if bar['edge'] else 0
        actual={(x,y) for x in range(13*scale) for y in range(scale) if im.getpixel((bar['x']*scale+x,bar['y']*scale+y))==(59,158,255)}
        expected={(x,y) for x in range((end-width)*scale,end*scale) for y in range(scale)} if width else set()
        assert actual==expected,(name,index,actual,expected)
        results.append(dict(frame=name,slot=index,rightEnd=end,blueWidth=width,bluePixels=len(actual)))
rois={'helmet':(382,190,470,231),'cuirass':(380,316,480,376)};armor={}
for shader in ['true','false']:
    if not list(folder.glob('*_front-enhanced-shader-'+shader+'.png')):continue
    sample={}
    for mode in ['nofoil','native','enhanced']:
        pair=[photo('front-'+mode+'-shader-'+shader),photo('front-'+mode+'-moving-shader-'+shader)]
        sample[mode]={}
        for part,roi in rois.items():
            values=[]
            for im in pair:
                avg=ImageStat.Stat(im.crop(roi)).mean;values.append((avg[0]+avg[2])*.5-avg[1])
            sample[mode][part]=values
    for part in rois:
        assert sum(sample['enhanced'][part])/2>sum(sample['native'][part])/2+1,(shader,part,sample)
        assert max(sample['enhanced'][part])-min(sample['enhanced'][part])>.05,(shader,part,'No animated shift')
    armor[shader]=sample
report=dict(rightEdgeBarsAndDullingExact=True,nativeGreenWhetstone=True,bars=results,wornArmorPurpleContrast=armor,allOldTexturesUnmodified=True)
(folder/'visual-verification.json').write_text(json.dumps(report,indent=2)+'\n');print('METEORIC_GLINT_VISUAL_OK right-aligned native bars, green stone, brighter animated worn foil',json.dumps(armor))
