"""User's seven screenshots, plus matching obsidian tools and five javelin payloads."""
P='primitive_survival:'
PEBBLES=[P+n+'_pebble' for n in ['stone','chert','shale','granite','quartzite','hornfels','basalt','limestone','sandstone','red_sandstone','obsidian']]
SPEARS={'wooden':'minecraft:wooden_spear','fire_hardened':P+'fire_hardened_spear','stone':P+'stone_spear','obsidian':P+'obsidian_spear','iron':'minecraft:iron_spear'}
def cell(slot,ingredient):return dict(slot=slot,ingredient=ingredient,count=1)
def patch(materials,positions):return dict(materials=materials,layouts=[[cell(slot,i) for slot,i in positions]])
def patches():
 rows={
  'sand_separator':patch([dict(item='minecraft:clay_ball',count=3)],[(s,0) for s in [6,7,8]]),
  'clay_pot':patch([dict(item='minecraft:clay_ball',count=5)],[(s,0) for s in [3,5,6,7,8]]),
  'bow_drill':patch([dict(items=PEBBLES,count=1),dict(tag=P+'medium_branch_materials',count=1),dict(item=P+'rope',count=1),dict(tag='minecraft:planks',count=3)],[(1,0),(4,1),(5,2),(6,3),(7,3),(8,3)]),
  'campfire':patch([dict(item=P+'thick_branch',count=5),dict(item=P+'plant_fiber',count=1)],[(s,0) for s in [3,5,6,7,8]]+[(4,1)]),
  'archery/stone_arrow':patch([dict(tag=P+'medium_branch_materials',count=1),dict(item='minecraft:feather',count=3),dict(tag=P+'ordinary_flakes',count=1)],[(4,0),(3,1),(6,1),(7,1),(2,2)]),
  'archery/longbow':patch([dict(item=P+'yew_branch',count=1),dict(item=P+'rope',count=1)],[(4,0),(3,1)]),
  'archery/horn_bow':patch([dict(item=P+'aurochs_horn',count=2),dict(item=P+'resin',count=1),dict(item=P+'rope',count=1)],[(1,0),(7,0),(4,1),(3,2)]),
  'brewing/copper_still':patch([dict(item=P+'copper_plate',count=6)],[(i,0) for i in [1,3,5,6,7,8]]),
  'glass_batch':dict(materials=[dict(tag='minecraft:sand',count=3),dict(item=P+'ash',count=1),dict(item=P+'limestone_powder',count=1)],layouts=[[dict(slot=3,ingredient=0,count=3),cell(4,1),cell(5,2)]],shapeless=True),
 }
 for rock in ['stone','obsidian']:
  flake=dict(tag=P+'ordinary_flakes',count=1) if rock=='stone' else dict(item=P+'obsidian_flake',count=1)
  rows[rock+'_axe']=patch([flake,dict(tag=P+'medium_branch_materials',count=1),dict(item=P+'rope',count=1)],[(3,0),(4,1),(5,2)])
  rows[rock+'_spear']=patch([flake,dict(item=P+'rope',count=1),dict(item=P+'thick_branch',count=1)],[(1,0),(2,1),(4,2)])
 for kind,spear in SPEARS.items():
  rows[kind+'_javelin']=patch([dict(item=P+'atlatl',count=1),dict(item=P+'rope',count=1),dict(item=P+'resin',count=1),dict(item='minecraft:feather',count=3),dict(item=spear,count=1)],[(6,0),(3,1),(7,2),(1,3),(4,3),(5,3),(2,4)])
 return rows
