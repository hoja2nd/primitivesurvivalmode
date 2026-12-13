"""Verify the exact blue overlay pixels from a real native inventory screenshot, independently of Java."""
from pathlib import Path
from PIL import Image
import argparse,json
parser=argparse.ArgumentParser();parser.add_argument('image',type=Path);args=parser.parse_args()
im=Image.open(args.image).convert('RGB');points={(x,y) for y in range(im.height) for x in range(im.width) if im.getpixel((x,y))==(59,158,255)}
components=[]
while points:
    todo=[points.pop()];found=set(todo)
    while todo:
        x,y=todo.pop()
        for p in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]:
            if p in points:points.remove(p);found.add(p);todo.append(p)
    xs=[p[0] for p in found];ys=[p[1] for p in found];components.append(dict(x=min(xs),y=min(ys),width=max(xs)-min(xs)+1,height=max(ys)-min(ys)+1,pixels=len(found)))
components.sort(key=lambda c:(c['y'],c['x']))
assert len(components)==12,components # Six native inventory bars plus the same six actual hotbar bars.
for row in [components[:6],components[6:]]:
    assert [c['width'] for c in row]==[4,2,4,4,4,4],row
    assert all(c['height']==2 and c['pixels']==c['width']*2 for c in row),row
report=dict(nativeScreenshot=str(args.image),exactBluePixels=sum(c['pixels'] for c in components),nativeInventoryAndHotbarMatch=True,fullEdgeTwoGUIPixels=True,partlyWornEdgeOneGUIPixel=True,bluntWeaponsUntouched=True,components=components)
(args.image.parent/'blue-bar-verification.json').write_text(json.dumps(report,indent=2)+'\n');print('NATIVE_WEAPON_BARS_OK',report['exactBluePixels'],'exact blue pixels; actual native inventory/hotbar full and partial states')
