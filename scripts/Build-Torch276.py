"""Preserve historical ember pixels; active stages use the ordinary torch without a glowing cap."""
from pathlib import Path
import json,sys,hashlib
from PIL import Image
from pixel_art.torch_ember import block_designs,PALETTE
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival';ART=R/'art/pixels/torch-ember-0.27.6'
def write(p,value):
 text=json.dumps(value,ensure_ascii=False,indent=2)+'\n'
 if '--check' in sys.argv:assert json.loads(p.read_text(encoding='utf-8'))==json.loads(text),str(p)
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
def main():
 original=A/'textures/block/torch_block.png';im=block_designs()['torch_ember'].im;palette=PALETTE
 target=A/'textures/block/torch_ember.png'
 if '--check' in sys.argv:assert Image.open(target).convert('RGBA').tobytes()==im.tobytes()
 else:im.save(target);ART.mkdir(parents=True,exist_ok=True);im.resize((256,256),Image.Resampling.NEAREST).save(ART/'preview.png')
 write(ART/'manifest.json',{'original_sha256':hashlib.sha256(original.read_bytes()).hexdigest(),'palette':palette,'size':[16,16],'rows':[[list(im.getpixel((x,y))) for x in range(16)] for y in range(16)]})
 for name,parent in [('torch','minecraft:block/torch'),('wall_torch','minecraft:block/template_torch_wall')]:
  write(A/f'models/block/{name}_ember.json',{'parent':parent,'textures':{'torch':'primitive_survival:block/torch_ember'}})
  variants={}
  for stage in range(12):
   model='primitive_survival:block/'+name
   if name=='torch':variants[f'burn_stage={stage}']={'model':model}
   else:
    for direction,rotation in [('south',90),('west',180),('east',0),('north',270)]:variants[f'burn_stage={stage},facing={direction}']={'model':model,**({'y':rotation} if rotation else {})}
  write(A/f'blockstates/{name}.json',{'variants':variants})
 print('TORCH278_FADE_STAGES_LEGACY_PIXELS_OK')
if __name__=='__main__':main()
