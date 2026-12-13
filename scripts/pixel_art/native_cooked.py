"""User-requested color-only exception: exact native26.3 pixels, resolution and alpha."""
from pathlib import Path
import hashlib
from PIL import Image
from pixel_art.realistic_items import Pixel

ROOT=Path(__file__).resolve().parents[2]
# Each original opaque RGB has one explicit cooked RGB. No resizing or new marks.
RECIPES={
 'cooked_tropical_fish':('tropical_fish','item',{
  '000000':'000000','692e09':'42251a','a44222':'71422a','bb502c':'875332','df590a':'9e6335','ebb08f':'bb8d59','efbda1':'cba370','f46f20':'b17b43','f58a48':'c28b4e','fbd8c2':'dfbf8d'}),
 'cooked_pufferfish':('pufferfish','item',{
  '1d2c26':'895630','358aa8':'66402a','429bba':'805236','7ea8bd':'a67a52','83500e':'52311e','915b15':'633d23','b67826':'895630','bf841b':'986235','d2a44d':'b4844b','d8951a':'a96f36','debd85':'c39b66','eecf9b':'d5b781','fafafa':'c39b66','fba70c':'bd8440','fce5bc':'e2ca99','ffc908':'c99b54'}),
 'roasted_pumpkin':('melon_slice','item',{
  '444f0e':'493820','59180f':'cda668','59661a':'65502b','7a180e':'cda668','848920':'896a35','a39b20':'ad8241','af160b':'b56c27','bf3123':'ce8533','c13c2d':'db9440','c69278':'cda668','ca715d':'e5ae59','d6b69b':'efd28e'}),
 'roasted_cocoa_beans':('cocoa_beans','item',{
  '301a0a':'22150c','4c2b13':'392316','704425':'573821','976746':'815c39'}),
 'cooked_brown_mushroom':('brown_mushroom','block',{
  '4c3d33':'34251c','65554a':'4e3828','6a4e3b':'593923','725643':'6b452a','916d55':'8c5e37','b5947d':'b38b58','cc9978':'ca9b63'}),
 'cooked_red_mushroom':('red_mushroom','block',{
  '96adaf':'8c7656','9accd0':'a88f68','a9121a':'57301f','a9a065':'95804d','c41d26':'74452b','cfc47f':'bca36b','d6d0ac':'c7b58c','e21212':'935a32','ede8ca':'ddd0a8','fe2a2a':'ae7340'}),
 'dried_seagrass':('seagrass','item',{
  '215800':'34351f','297100':'4a4c2b','2f8200':'616437','389306':'797a45','509529':'959258'}),
 'cooked_sea_pickle':('sea_pickle','item',{
  '2e3012':'302319','424618':'493522','4b4f19':'5e4128','575c1d':'754f2f','626824':'8b6038','6c722a':'a37345','b4e3b1':'bd9761','c5f4c2':'d0ae78','d8ffd6':'e2c996'}),
 'cooked_egg':('egg','item',{
  '554e3b':'3b281c','746b51':'583b25','8e825b':'785030','b3a57d':'a06d40','dfce9b':'c99a60','f0e6c6':'e4c38b'}),
}

def policy(name):
 if name=='paint':
  from pixel_art.painting_2856 import paint_policy
  return paint_policy()
 if name=='honeycomb_piece':
  from pixel_art.bees_2822 import honey_policy
  return honey_policy()
 if name=='mouflon_horn':
  from pixel_art.mouflon_horn import icon_policy
  return icon_policy()
 native,kind,mapping=RECIPES[name];path=ROOT/f'art/references/cooked-food-26.3/{native}.png'
 return dict(reference=path.relative_to(ROOT).as_posix(),nativeAsset=f'assets/minecraft/textures/{kind}/{native}.png',nativeSHA256=hashlib.sha256(path.read_bytes()).hexdigest(),colors=mapping)

def item(name):
 data=policy(name);original=Image.open(ROOT/data['reference']).convert('RGBA');p=Pixel('Native26.3 '+data['nativeAsset']+': identical16px silhouette/pixel positions/alpha; explicit cooked colors only.',size=16)
 assert original.size==(16,16)
 mapping={tuple(bytes.fromhex(k)):tuple(bytes.fromhex(v)) for k,v in data['colors'].items()}
 for y in range(16):
  for x in range(16):
   rgb=original.getpixel((x,y));p.im.putpixel((x,y),mapping[rgb[:3]]+(rgb[3],) if rgb[3] else rgb)
 p.native_recolor=data;p.pixel_source='scripts/pixel_art/native_cooked.py';return p
