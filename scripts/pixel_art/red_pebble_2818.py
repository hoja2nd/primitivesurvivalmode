"""Exact sandstone-pebble coordinate design, with a bijective seven-colour red palette."""
from pixel_art.realistic_items import rock,ROCK
RED=['#5a3024','#844731','#aa5e3d','#c47e51','#dc9b6c','#ebb88a','#f4cd9f']
def item_designs():
    p=rock('sandstone');mapping={tuple(bytes.fromhex(a[1:])):tuple(bytes.fromhex(b[1:])) for a,b in zip(ROCK['sandstone'],RED)}
    for y in range(32):
        for x in range(32):
            c=p.im.getpixel((x,y))
            if c[3]:p.im.putpixel((x,y),mapping[c[:3]]+(c[3],))
    p.note='Exact sandstone pebble silhouette and every grain/crease; only its seven colours become red sandstone.';p.pixel_source='scripts/pixel_art/red_pebble_2818.py';return {'red_sandstone_pebble':p}
