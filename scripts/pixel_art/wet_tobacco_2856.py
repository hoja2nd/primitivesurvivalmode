"""Extinguished cigar stages retain the accepted consumed contour and every non-ember pixel."""
from pixel_art.cigars_2820 import designs as cigars
def item_designs():
 source=cigars()['item'];out={}
 mapping={'a54626':'514b42','e28d3d':'827a6a','f3ba69':'afa48c'}
 for stage in range(8):
  p=source[f'cigar_lit_{stage}']
  for y in range(32):
   for x in range(32):
    c=p.im.getpixel((x,y));key=bytes(c[:3]).hex()
    if c[3] and key in mapping:p.im.putpixel((x,y),tuple(bytes.fromhex(mapping[key]))+(255,))
  p.note=f'Extinguished cigar stage{stage}: exact accepted cigar_lit contour and tobacco marks; three hot ember colours become the existing cold ash palette.'
  p.pixel_source='scripts/pixel_art/wet_tobacco_2856.py';out[f'cigar_unlit_{stage}']=p
 return out
