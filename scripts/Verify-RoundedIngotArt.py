"""Check the new contour without moving the accepted metal highlights or inner shading."""
from pathlib import Path
import json,sys
from PIL import Image
sys.path.insert(0,str(Path(__file__).resolve().parent))
from pixel_art.distillation_revision import PALETTES
root=Path(__file__).resolve().parents[1]
report={}
for name,colors in PALETTES.items():
 old=Image.open(root/f'art/archive/ingot-0.14.4/item/{name}_ingot.png').convert('RGBA')
 path=root/f'src/main/resources/assets/primitive_survival/textures/item/{name}_ingot.png'
 new=Image.open(path).convert('RGBA')
 assert new.size==(32,32) and {new.getpixel((x,y))[3] for y in range(32) for x in range(32)}=={0,255}
 before={(x,y) for y in range(32) for x in range(32) if old.getpixel((x,y))[3]}
 after={(x,y) for y in range(32) for x in range(32) if new.getpixel((x,y))[3]}
 core={(x,y) for x,y in before&after if all((x+dx,y+dy) in before&after for dx,dy in [(0,1),(0,-1),(1,0),(-1,0)])}
 assert len(core)>=400 and all(old.getpixel(p)==new.getpixel(p) for p in core),name
 bright={tuple(bytes.fromhex(c[1:]+'ff')) for c in colors[6:]}
 highlightsBefore={p for p in before if old.getpixel(p) in bright}
 highlightsAfter={p for p in after if new.getpixel(p) in bright}
 assert highlightsBefore==highlightsAfter and len(highlightsAfter)==65,name
 assert path.read_bytes()==(root/f'art/source/{name}_ingot.png').read_bytes()
 assert before!=after and new.getbbox()==(1,5,31,28),name
 report[name]={'unchangedInnerPixels':len(core),'unchangedBrightPixelPositions':len(highlightsAfter),'newBounds':new.getbbox(),'addedContourPixels':len(after-before),'removedContourPixels':len(before-after)}
out=root/'reports/ingot-rounded-20261022';out.mkdir(parents=True,exist_ok=True)
(out/'art-preservation.json').write_text(json.dumps(report,indent=2)+'\n')
print('ROUNDED_INGOT_ART_OK',json.dumps(report))
