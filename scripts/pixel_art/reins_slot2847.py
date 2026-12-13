"""Direct 16px GUI slot art: a coiled rope with a loose lower-right tail.

Native slot icons use a grey inset silhouette; no item resampling is used.
"""
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[2]
GRID=(
    '................',
    '.....sssss......',
    '...sshhhhhss....',
    '..shhsssshhs....',
    '.shssh hhshhs...'.replace(' ', 's'),
    '.shshssshshs....',
    '.shshshshshs....',
    '.shshssshshs....',
    '.shhshhhshhs....',
    '..shhssshhs.....',
    '...sshhhsshs....',
    '.....sssss.hs...',
    '..........shhs..',
    '...........shhs.',
    '............ss..',
    '................',
)
PALETTE={'.':(0,0,0,0),'s':(0,0,0,0),'h':(124,124,124,255)}
def main():
    assert len(GRID)==16 and all(len(row)==16 for row in GRID)
    image=Image.new('RGBA',(16,16));image.putdata([PALETTE[c] for row in GRID for c in row])
    target=ROOT/'src/main/resources/assets/primitive_survival/textures/gui/sprites/container/slot/reins.png';image.save(target)
    assert set(image.getdata())<=set(PALETTE.values())
    preview=Image.new('RGBA',(256,256));preview.putdata([image.getpixel((x//16,y//16)) for y in range(256) for x in range(256)])
    out=ROOT/'art/previews/reins-slot-0.28.47.png';out.parent.mkdir(parents=True,exist_ok=True);preview.save(out)
    print('REINS_SLOT2847_OK direct16px nativeSaddleGrey=124 alpha=binary noScaling=true')
if __name__=='__main__':main()
