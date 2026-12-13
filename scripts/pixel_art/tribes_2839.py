"""Native64 UVs, a small authored palette and connected planes; no generated noise."""
from PIL import Image, ImageDraw

SKIN=['#686e6e','#737979','#848989','#8e9393','#959b9b','#95a0a0']
LEATHER=['#35281d','#57412c','#7e5e3e','#a58053','#c4a774']
HUMAN_SKIN=['#926b4d','#ac8260','#bd9570','#c69b74','#e1d2a9','#69513f','#493a30','#252522']

def cube(draw,u,v,w,h,depth,colors,back_tone=1):
    faces=[((u+depth,v,u+depth+w-1,v+depth-1),3),((u+depth+w,v,u+depth+2*w-1,v+depth-1),0),((u,v+depth,u+depth-1,v+depth+h-1),1),((u+depth,v+depth,u+depth+w-1,v+depth+h-1),2),((u+depth+w,v+depth,u+2*depth+w-1,v+depth+h-1),1),((u+2*depth+w,v+depth,u+2*depth+2*w-1,v+depth+h-1),back_tone)]
    for box,tone in faces:draw.rectangle(box,fill=colors[tone])

def pale_atlas(blue=False,leather=LEATHER,uniform_back=False):
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    cube(d,0,0,8,8,8,[SKIN[1],SKIN[3],SKIN[4],SKIN[5]])
    d.line((8,8,15,8),fill=SKIN[5]);d.line((8,10,15,10),fill=SKIN[3])
    for x0,x1 in [(8,10),(13,15)]:d.line((x0,11,x1,11),fill='#393939')
    for x in [9,14]:d.point((x,12),fill='#ffffff')
    for x in [10,13]:d.point((x,12),fill='#325566' if blue else '#386741')
    d.line((8,14,9,14),fill=SKIN[1]);d.line((14,14,15,14),fill=SKIN[1]);d.line((11,14,12,14),fill='#525858');d.line((9,15,14,15),fill=SKIN[2])
    # Two cheek transitions, one scalp plane: the ordinary tribesman's level of detail.
    for x in [8,15]:d.point((x,13),fill=SKIN[3])
    d.line((18,10,18,13),fill=SKIN[3]);d.line((30,10,30,13),fill=SKIN[3]);cube(d,48,0,2,3,2,SKIN[:4])
    for u,v,w,h,dep in [(16,16,8,12,4),(40,16,4,12,4),(32,48,4,12,4),(0,16,4,12,4),(16,48,4,12,4)]:cube(d,u,v,w,h,dep,leather[:4],back_tone=2 if uniform_back else 1)
    # The same warm leather as normal tribes, over the entire arms and legs.
    d.rectangle((23,20,24,21),fill=SKIN[3]);d.line((23,22,23,26),fill=leather[1]);d.line((24,22,24,26),fill=leather[3])
    for u,v in [(40,16),(32,48)]:
        for x in range(u,u+16):
            d.point((x,v+13),fill=leather[1])
            for y in range(v+14,v+16):d.point((x,y),fill=SKIN[3] if x<u+8 else SKIN[2])
        d.rectangle((u+8,v,u+11,v+3),fill=SKIN[2])
        d.line((u+5,v+7,u+5,v+8),fill=leather[3])
    for u,v in [(0,16),(16,48)]:
        d.rectangle((u,v+13,u+15,v+15),fill=leather[0]);d.rectangle((u+4,v+12,u+7,v+12),fill=leather[1]);d.line((u+5,v+7,u+5,v+9),fill=leather[3])
    d.rectangle((16,28,39,29),fill=leather[0]);d.rectangle((23,28,24,29),fill=leather[3])
    for x in [21,26]:d.line((x,23,x,25),fill=leather[1]);d.point((x,22),fill=leather[3])
    for x in [33,38]:d.line((x,23,x,25),fill=leather[2])
    return im

def neanderthal_atlas():
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    s=HUMAN_SKIN;l=LEATHER
    cube(d,0,0,8,7,9,[s[0],s[1],s[2],s[3]])
    for x in [10,14]:d.point((x,12),fill=s[4]);d.point((x+1,12),fill=s[7])
    d.line((9,13,10,13),fill=s[0]);d.line((15,13,16,13),fill=s[0]);d.rectangle((11,14,14,14),fill=s[5]);d.line((11,15,14,15),fill=s[6])
    # Dedicated, non-overlapping brow/nose UV islands, keeping the original mesh sizes.
    d.rectangle((34,0,53,4),fill=s[0]);d.line((35,1,51,1),fill=s[1]);d.rectangle((54,0,63,7),fill=s[1]);d.line((57,4,59,4),fill=s[0])
    cube(d,0,17,11,10,6,[s[0],s[1],s[2],s[3]])
    # Simple chest and shoulder planes, without added body-hair noise or large outlines.
    for x in [7,13]:d.line((x,24,x+2,24),fill=s[3]);d.line((x,26,x+2,26),fill=s[1])
    d.line((11,25,11,27),fill=s[1]);d.line((30,24,30,27),fill=s[2])
    d.rectangle((0,29,33,32),fill=l[1]);d.line((6,29,16,29),fill=l[2])
    for x in [7,10,14]:d.point((x,30),fill=l[3])
    for u in [0,20]:
        cube(d,u,33,5,12,5,[s[0],s[1],s[2],s[3]])
        d.line((u+6,40,u+6,42),fill=s[1]);d.line((u+8,38,u+8,39),fill=s[3]);d.rectangle((u,46,u+19,47),fill=l[1]);d.line((u+5,46,u+9,46),fill=l[2])
    for u in [0,18]:
        cube(d,u,50,4,9,5,[s[0],s[1],s[2],s[3]])
        d.rectangle((u,55,u+17,57),fill=l[1]);d.line((u+5,55,u+8,55),fill=l[2]);d.point((u+6,56),fill=l[3]);d.line((u+6,60,u+7,60),fill=s[1])
    return im
