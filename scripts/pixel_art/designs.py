"""Current item design entry point. Existing block PNGs are frozen restorations.

The previous 0.7.4 drawing code is kept in art/archive/pixel-0.7.4/designs.py.
"""
from pixel_art.realistic_items import item_designs
from pixel_art.atlatl import item_designs as atlatl_items,block_designs
from pixel_art.minerals import item_designs as mineral_items,block_designs as mineral_blocks
from pixel_art.ore_revision import block_designs as revised_ores
from pixel_art.brewing import item_designs as brewing_items,block_designs as brewing_blocks
from pixel_art.coinage import item_designs as coinage_items
from pixel_art.scent_masking import item_designs as scent_items
from pixel_art.wildlife_items import item_designs as wildlife_items
from pixel_art.lighting_revision import item_designs as lighting_items,block_designs as lighting_blocks
from pixel_art.distillation_revision import item_designs as distillation_items,block_designs as distillation_blocks
from pixel_art.equipment_revision import item_designs as equipment_items,block_designs as equipment_blocks
from pixel_art.plate_armor import item_designs as armor_items
from pixel_art.meteoric_iron import item_designs as meteor_items,block_designs as meteor_blocks
from pixel_art.metal_weapons import item_designs as metal_weapon_items
from pixel_art.beta1 import designs as beta1_designs
from pixel_art.wood_archery import item_designs as archery_items,block_designs as archery_blocks
from pixel_art.stone_lamp import block_designs as lamp_blocks
from pixel_art.unfired_large_pot import block_designs as raw_pot_blocks
from pixel_art.black_sand import item_designs as sand_items,block_designs as sand_blocks
from pixel_art.hearth_bread import item_designs as hearth_bread_items
from pixel_art.bread import item_designs as bread_items
from pixel_art.seafood import item_designs as seafood_items
from pixel_art.torch_ember import block_designs as torch_ember_blocks
from pixel_art.stew import item_designs as stew_items
from pixel_art.crafting_282 import item_designs as crafting_items
from pixel_art.weapons_283 import item_designs as weapon283_items
from pixel_art.gems_2814 import item_designs as gem2814_items
from pixel_art.opal_2836 import opal as opal2836
from pixel_art.records_2838 import item_designs as record_items, block_designs as record_blocks
from pixel_art.tobacco import designs as tobacco_designs
from pixel_art.cigars_2820 import designs as cigar_designs
from pixel_art.stripped_2818 import block_designs as stripped_blocks
from pixel_art.red_pebble_2818 import item_designs as red_pebble_items
from pixel_art.bees_2822 import item_designs as honey_items


from pixel_art.trough_ends_2840 import block_designs as trough_end_blocks
from pixel_art.quartz_geodes_2855 import block_designs as quartz_geode_blocks

from pixel_art.painting_2856 import item_designs as painting_items,block_designs as painting_blocks

from pixel_art.wet_tobacco_2856 import item_designs as wet_tobacco_items
from pixel_art.wood_detail_2867 import refine_faces
from pixel_art.shovels import item_designs as shovel_items
from pixel_art.fishing import item_designs as fishing_items
from pixel_art.trophy_furs import item_designs as trophy_fur_items
from pixel_art.native_cooked import item as native_recolor

def designs():
    added=atlatl_items();blocks=block_designs()
    for design in [*added.values(),*blocks.values()]:
        if not hasattr(design,'pixel_source'):design.pixel_source='scripts/pixel_art/atlatl.py'
    minerals=mineral_items();deposits=mineral_blocks()
    for design in [*minerals.values(),*deposits.values()]:design.pixel_source='scripts/pixel_art/minerals.py'
    beta=beta1_designs();blocks.update(raw_pot_blocks());blocks.update(sand_blocks());blocks.update(torch_ember_blocks());minerals.update(sand_items());minerals.update(seafood_items());minerals.update(stew_items());minerals.update(bread_items());minerals.update(hearth_bread_items());minerals.update(crafting_items())
    tobacco=tobacco_designs();cigars=cigar_designs();tobacco['item'].update(cigars['item']);tobacco['block'].update(cigars['block']);blocks.update(stripped_blocks());blocks.update(trough_end_blocks());blocks.update(quartz_geode_blocks());minerals.update(red_pebble_items());minerals.update(honey_items());minerals.update(painting_items());minerals.update(wet_tobacco_items());blocks.update(painting_blocks())
    result = {'item':{**item_designs(),**added,**minerals,**brewing_items(),**coinage_items(),**wildlife_items(),**lighting_items(),**distillation_items(),**scent_items(),**equipment_items(),**armor_items(),**meteor_items(),**metal_weapon_items(),**weapon283_items(),**beta['item'],**archery_items(),**gem2814_items(),**tobacco['item'],**record_items(),'rough_opal':opal2836()},'block':{**blocks,**deposits,**revised_ores(),**brewing_blocks(),**lighting_blocks(),**distillation_blocks(),**equipment_blocks(),**meteor_blocks(),**beta['block'],**archery_blocks(),**lamp_blocks(),**tobacco['block'],**record_blocks()}}
    result['item'].update(shovel_items())
    result['item'].update(fishing_items())
    result['item'].update(trophy_fur_items())
    from pixel_art.nether_flask import flasks
    result['item'].update(flasks())
    from pixel_art.greaves import greaves
    result["item"].update(greaves())
    from pixel_art.records_2838 import gold_tablet
    result["item"]["netherite_casting_tablet"] = gold_tablet()
    from pixel_art.gold_bracelet import bracelet
    result["item"]["gold_bracelet"] = bracelet()
    from pixel_art.fire_bottle import bottles
    result['item'].update(bottles())
    from pixel_art.piglin_gold import gold_drops
    result['item'].update(gold_drops(result['item']))
    horn = native_recolor('mouflon_horn')
    horn.note = 'Original 16px horn silhouette and shading positions with the mouflon palette.'
    horn.pixel_source = 'scripts/pixel_art/mouflon_horn.py'
    result['item']['mouflon_horn'] = horn
    from pixel_art.netherite import item_designs as netherite_items
    result['item'].update(netherite_items(result['item']))
    refine_faces(result['block'])
    return result
