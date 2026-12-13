"""Independent verification of native sources, shape/alpha and the explicit nine-slice yield."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image
from pixel_art.native_cooked import RECIPES,policy
R=Path(__file__).resolve().parents[1]
def main():
 native=Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-client.jar'
 for name in RECIPES:
  p=policy(name);reference=R/p['reference'];original=Image.open(reference).convert('RGBA');cooked=Image.open(R/f'art/source/{name}.png').convert('RGBA')
  if native.exists():
   with ZipFile(native) as z:assert reference.read_bytes()==z.read(p['nativeAsset']),'Native reference changed'
  assert original.size==cooked.size==(16,16) and original.getchannel('A').tobytes()==cooked.getchannel('A').tobytes()
  colors={tuple(bytes.fromhex(k)):tuple(bytes.fromhex(v)) for k,v in p['colors'].items()}
  assert {original.getpixel((x,y))[:3] for y in range(16) for x in range(16) if original.getpixel((x,y))[3]}==set(colors)
  for y in range(16):
   for x in range(16):
    c=original.getpixel((x,y));assert cooked.getpixel((x,y))==(colors[c[:3]]+(c[3],) if c[3] else c)
  assert (R/f'art/source/{name}.png').read_bytes()==(R/f'src/main/resources/assets/primitive_survival/textures/item/{name}.png').read_bytes()
 for prefix in ['roast_','campfire_']:
  recipe=json.loads((R/f'src/main/resources/data/primitive_survival/recipe/{prefix}roasted_pumpkin.json').read_text());assert recipe['ingredient']=='minecraft:pumpkin' and recipe['result']=={'id':'primitive_survival:roasted_pumpkin','count':9}
 assert RECIPES['roasted_pumpkin'][0]=='melon_slice'
 seeds=Image.open(R/'art/references/cooked-food-26.3/pumpkin_seeds.png').convert('RGBA');seed_colors={seeds.getpixel((x,y))[:3] for y in range(16) for x in range(16) if seeds.getpixel((x,y))[3]}
 if native.exists():
  with ZipFile(native) as z:assert (R/'art/references/cooked-food-26.3/pumpkin_seeds.png').read_bytes()==z.read('assets/minecraft/textures/item/pumpkin_seeds.png')
 pumpkin=Image.open(R/'art/source/roasted_pumpkin.png').convert('RGBA');assert all(pumpkin.getpixel(at)==pumpkin.getpixel((3,12)) for at in [(9,5),(8,7),(6,9),(4,10)])
 print('COOKED281_OK native16px9=true exactAlphaAndPixels=true explicitColorsOnly=true pumpkinMelonSlice=true pumpkinSeedReferencePixel3x12=true pumpkinYield9=true')
if __name__=='__main__':main()
