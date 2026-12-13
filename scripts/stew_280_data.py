"""Authoritative culinary matrix. Nutrition is fallback only when no native FOOD exists."""
P='primitive_survival:';M='minecraft:'
ROASTS=[
 ('cooked_tropical_fish',['tropical_fish'],'구운 열대어','Cooked Tropical Fish',5,6.0),
 ('cooked_pufferfish',['pufferfish'],'구운 복어','Cooked Pufferfish',3,1.2),
 ('roasted_emmer',[P+'emmer_grain'],'구운 에머밀','Roasted Emmer',4,2.4),
 ('roasted_sunflower_seeds',[P+'sunflower_seeds'],'구운 해바라기 씨','Roasted Sunflower Seeds',2,.4),
 ('roasted_pumpkin',['pumpkin'],'구운 호박','Roasted Pumpkin',4,2.4),
 ('roasted_cocoa_beans',['cocoa_beans'],'구운 코코아 콩','Roasted Cocoa Beans',2,.4),
 ('cooked_brown_mushroom',['brown_mushroom'],'구운 갈색 버섯','Cooked Brown Mushroom',4,2.4),
 ('cooked_red_mushroom',['red_mushroom'],'구운 빨간 버섯','Cooked Red Mushroom',4,2.4),
 ('dried_seagrass',['seagrass'],'말린 해초','Dried Seagrass',2,.4),
 ('cooked_sea_pickle',['sea_pickle'],'구운 해삼','Cooked Sea Cucumber',3,1.2),
 ('cooked_egg',['egg','blue_egg','brown_egg'],'구운 달걀','Cooked Egg',4,2.4),
 ('roasted_chili',[P+'chili'],'구운 고추','Roasted Chili',2,.4),
]
def full(n):return n if ':' in n else M+n
def profiles():
 result={}
 def add(key,nutrition=1,saturation=.2,**extra):result[full(key)]=dict(stew=True,nutrition=nutrition,saturation=saturation,**extra)
 for n in ['beef','porkchop','mutton','chicken','rabbit','cod','salmon','tropical_fish','pufferfish','apple','melon_slice','sweet_berries','glow_berries','honey_bottle','kelp','dried_kelp']:add(n)
 for n in ['venison','cooked_venison','game_meat','cooked_game_meat','seafood_meat','cooked_seafood_meat','sunflower_seeds']:add(P+n)
 add(P+'honeycomb_piece',2,.4)
 add(P+'emmer_grain',2,.6);add(P+'emmer_malt',2,.6);add('pumpkin',2,.4);add('sea_pickle',1,.2)
 for n in ['egg','blue_egg','brown_egg']:add(n,2,.4,add_raw_food=True)
 add('seagrass',1,.2,add_raw_food=True)
 add('brown_mushroom',2,1.2,add_raw_food=True,poison=.2);add('red_mushroom',2,1.2,add_raw_food=True,poison=.8)
 add('sugar_cane',1,.2,add_raw_food=True);result[M+'sugar_cane']['stew']=False
 add('sugar',1,.2);result[M+'sugar']['stew']=False
 add('cocoa_beans',1,.2);result[M+'cocoa_beans']['stew']=False
 add('potion',0,0);result[M+'potion']['stew']=False
 add(P+'animal_fat',2,4)
 add(P+'halite',0,2);add(P+'vinegar',0,0,item=P+'filled_pot')
 for n,key in [('chili','chili'),('tea_leaves','tea'),('coca_leaves','coca'),('ginseng','ginseng'),('willow_bark','willow'),(M+'shelf_mushroom','reishi')]:add(n if ':' in n else P+n,1,.2,herb=key)
 for name,raw,ko,en,n,s in ROASTS:
  key=full(raw[0]);source=result[key];add(P+name,n,s,cooked=True,raw=key)
  for field in ['herb','poison']: 
   if field in source:result[P+name][field]=source[field]
  result[P+name]['stew']=source['stew']
 return dict(sorted(result.items()))

NATIVE_FOODS='apple baked_potato beef beetroot beetroot_soup bread carrot chicken chorus_fruit cod cooked_beef cooked_chicken cooked_cod cooked_mutton cooked_porkchop cooked_rabbit cooked_salmon cookie dried_kelp enchanted_golden_apple golden_apple golden_carrot honey_bottle melon_slice mushroom_stew mutton poisonous_potato porkchop potato pufferfish pumpkin_pie rabbit rabbit_stew rotten_flesh salmon spider_eye suspicious_stew sweet_berries glow_berries tropical_fish'.split()
