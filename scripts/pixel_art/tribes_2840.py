"""Connected native64px facial planes, leather seams/folds and broad muscle planes."""
from PIL import Image,ImageDraw
from .tribes_2839 import pale_atlas as old_pale,neanderthal_atlas as old_neand,SKIN,LEATHER,HUMAN_SKIN

def pale_atlas(blue=False,leather=LEATHER,uniform_back=False):
    im=old_pale(blue,leather,uniform_back);d=ImageDraw.Draw(im);s=SKIN;l=leather
    # Forehead, temples, ears and jaw: keep the two fixed eye pixels and bald scalp.
    for x in [9,13]:d.line((x,9,x+1,9),fill=s[4])
    for x in [1,17]:d.line((x,10,x,12),fill=s[2]);d.point((x+1,11),fill=s[4])
    for x in [3,19,26]:d.line((x,9,x+2,9),fill=s[4])
    d.line((25,14,28,14),fill=s[2]);d.line((10,15,13,15),fill=s[3])
    d.line((51,3,51,4),fill=s[4]);d.point((52,4),fill=s[1])
    # Collar, shoulder seams, lower back and asymmetric joined folds.
    d.line((21,20,22,21),fill=l[3]);d.line((25,21,26,20),fill=l[1])
    for x in [20,27]:d.line((x,22,x,24),fill=l[1])
    d.line((21,26,22,26),fill=l[3]);d.line((25,27,27,27),fill=l[1])
    d.line((33,21,36,21),fill=l[3]);d.line((35,22,35,24),fill=l[2])
    d.line((32,26,34,27),fill=l[1]);d.line((37,25,38,25),fill=l[3])
    for u,v in [(40,16),(32,48)]:
        d.line((u+4,v+5,u+6,v+5),fill=l[3]);d.line((u+7,v+7,u+7,v+9),fill=l[1])
        d.line((u+4,v+10,u+5,v+11),fill=l[2]);d.point((u+6,v+12),fill=l[3])
        d.line((u+5,v+14,u+6,v+14),fill=s[4])
        d.line((u+12,v+8,u+13,v+8),fill=l[3]);d.line((u+14,v+10,u+14,v+12),fill=l[1])
    for u,v in [(0,16),(16,48)]:
        d.line((u+4,v+5,u+4,v+8),fill=l[1]);d.line((u+6,v+8,u+7,v+8),fill=l[2])
        d.line((u+5,v+10,u+7,v+10),fill=l[1]);d.point((u+6,v+11),fill=l[3])
        d.line((u+12,v+6,u+13,v+8),fill=l[3]);d.line((u+13,v+10,u+13,v+11),fill=l[1])
    return im

def neanderthal_atlas():
    im=old_neand();d=ImageDraw.Draw(im);s=HUMAN_SKIN;l=LEATHER
    d.line((10,10,12,10),fill=s[3]);d.line((14,10,16,10),fill=s[1])
    for x in [2,18]:d.line((x,11,x,13),fill=s[0]);d.point((x+1,12),fill=s[2])
    d.line((26,11,29,11),fill=s[3]);d.line((27,14,30,14),fill=s[0])
    d.line((9,24,9,25),fill=s[1]);d.line((15,24,15,25),fill=s[1]);d.line((12,27,12,28),fill=s[3])
    d.line((19,25,20,27),fill=s[0]);d.line((23,24,25,24),fill=s[2]);d.line((28,28,31,28),fill=s[0])
    for u in [0,20]:
        d.line((u+5,39,u+7,39),fill=s[3]);d.line((u+8,42,u+8,44),fill=s[1])
        d.line((u+6,44,u+7,44),fill=s[0]);d.line((u+15,40,u+16,42),fill=s[2])
        d.line((u+7,48,u+8,48),fill=s[3]);d.point((u+13,46),fill=l[3])
    for u in [0,18]:
        d.line((u+5,59,u+7,59),fill=s[3]);d.line((u+8,61,u+8,62),fill=s[0])
        d.line((u+13,58,u+13,60),fill=s[2]);d.point((u+14,56),fill=l[3])
    return im

def detail_masks():
    skin=Image.new('RGBA',(64,64));cloth=Image.new('RGBA',(64,64));s=ImageDraw.Draw(skin);c=ImageDraw.Draw(cloth)
    tones={i:(i,i,i,255) for i in [48,96,160,224]}
    for x in [8,15]:s.line((x,13,x,14),fill=tones[96])
    for x in [1,17]:s.line((x,10,x,12),fill=tones[96]);s.point((x+1,11),fill=tones[224])
    s.line((25,10,28,10),fill=tones[224]);s.line((26,14,29,14),fill=tones[96])
    s.line((23,20,24,20),fill=tones[224])
    for u,v in [(40,16),(32,48)]:
        s.line((u+5,v+9,u+5,v+11),fill=tones[224]);s.line((u+7,v+10,u+7,v+12),fill=tones[96])
        s.line((u+5,v+14,u+6,v+14),fill=tones[224])
        c.line((u+4,v+5,u+6,v+5),fill=tones[224]);c.line((u+7,v+6,u+7,v+7),fill=tones[96])
    for u,v in [(0,16),(16,48)]:
        s.line((u+5,v+10,u+6,v+10),fill=tones[224]);s.line((u+7,v+11,u+7,v+12),fill=tones[96])
        c.line((u+4,v+5,u+4,v+8),fill=tones[96]);c.line((u+6,v+8,u+7,v+8),fill=tones[224]);c.line((u+12,v+6,u+13,v+7),fill=tones[160])
    for x in [20,27]:c.line((x,22,x,24),fill=tones[96])
    c.line((21,20,22,21),fill=tones[224]);c.line((25,21,26,20),fill=tones[96])
    c.line((21,26,22,26),fill=tones[224]);c.line((25,27,27,27),fill=tones[96])
    c.line((33,21,36,21),fill=tones[224]);c.line((35,22,35,24),fill=tones[96]);c.line((32,26,34,27),fill=tones[96])
    return {'tribal_skin_detail':skin,'tribal_cloth_detail':cloth}
