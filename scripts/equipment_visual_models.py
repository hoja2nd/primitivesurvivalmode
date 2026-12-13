"""Block-model coordinates, with the existing receiving bottle/outlet fixed at x13.5,z8."""
def cube(a,b,texture,uv=None):
    return {'from':a,'to':b,'faces':{d:{'texture':'#'+texture,'uv':uv or [0,0,16,16]} for d in ['up','down','north','south','east','west']}}

def legacy_metal_retort():
    pieces=[cube([.5,0,2],[10.5,6.5,14],'copper'),cube([.25,.75,1.75],[10.75,1.25,14.25],'dark'),cube([.25,6,1.75],[10.75,6.75,14.25],'dark'),
        cube([1.5,6.5,3],[9.5,8,13],'copper'),cube([2.5,8,4],[8.5,9.5,12],'copper'),cube([3.5,9.5,5],[7.5,10.5,11],'dark'),
        cube([4.5,10.5,7],[6.5,14,9],'copper'),cube([4.25,13.5,6.75],[6.75,14,9.25],'dark'),
        cube([6,12,7],[13.5,13.5,9],'copper'),cube([12.75,10,7.25],[14.25,13.5,8.75],'copper'),cube([12.6,9.5,7.1],[14.4,10.2,8.9],'copper'),cube([13,9.45,7.5],[14,9.5,8.5],'dark')]
    for x in [8,9.5,11]:pieces.append(cube([x,11.6,6.6],[x+.4,14,9.4],'dark'))
    # A broad front ore access panel and compact fasteners, distinct from the round liquor helmet.
    pieces += [cube([2,2,1.65],[9,5.5,2],'dark'),cube([2.5,2.5,1.5],[8.5,5,1.7],'copper'),cube([5,3.2,1.25],[6,3.8,1.5],'dark')]
    for x in [1,9.5]:
        for y in [1.5,5.5]:pieces.append(cube([x,y,1.8],[x+.4,y+.4,2.1],'copper'))
    return pieces

def metal_retort():
    # Bottom three tiers are one continuous vessel at the old widest tier's footprint.
    pieces=[cube([1,0,2],[10,8.5,14],'copper'),cube([2,8.5,3],[9,10.5,13],'copper'),
        cube([3,10.5,4],[8,12,12],'copper'),cube([4,12,6],[7,14,10],'copper'),
        cube([4,14,6],[4.5,16,10],'copper'),cube([6.5,14,6],[7,16,10],'copper'),
        cube([4.5,14,6],[6.5,16,6.5],'copper'),cube([4.5,14,9.5],[6.5,16,10],'copper'),
        cube([4.5,14,6.5],[6.5,14.05,9.5],'dark')]
    # Preserve the original open nozzle/air gap and receiver alignment exactly.
    pieces += [cube([6,12,7],[13.5,13.5,9],'copper'),cube([12.75,10,7.25],[14.25,13.5,8.75],'copper'),
        cube([12.6,9.5,7.1],[14.4,10.2,8.9],'copper'),cube([13,9.45,7.5],[14,9.5,8.5],'dark')]
    # Exact fired large-pot side pixels, excluding the atlas seam columns.
    for piece in pieces:
        for face in piece['faces'].values():face['uv']=[1,0,15,16]
    return pieces

def shield_model(blocking=False):
    plate=cube([2,0,7.5],[14,16,8.5],'wood')
    plate['faces']['south']['texture']='#back'
    for face in ['east','west','up','down']:plate['faces'][face]['uv']=[0,0,1,16]
    display=__import__('json').loads((__import__('pathlib').Path(__file__).resolve().parents[1]/'art/pixels/equipment-0.15.2/native-shield-display.json').read_text())
    if blocking:
        block=__import__('json').loads((__import__('pathlib').Path(__file__).resolve().parents[1]/'art/pixels/shield-0.28.36/native-blocking-display.json').read_text())
        for hand in ['righthand','lefthand']:display['firstperson_'+hand]=block['firstperson_'+hand]
    # Align the unchanged board geometry to the native hand/forearm bone.
    # Vanilla's special-renderer display offsets target its different built-in mesh.
    for hand in ['righthand','lefthand']:
        display['thirdperson_'+hand]={'rotation':[-90,-90,0],'translation':[3.5,-2,4],'scale':[1,1,1]}
    for hand,left in [('righthand',False),('lefthand',True)]:
        view=display['firstperson_'+hand]
        # This board's grip is on +Z; the native special-renderer mesh faces the opposite way.
        view['rotation'][1]-=180
        view['rotation'][1]+= -20 if left else 20
        view['translation'][0]=(5 if blocking else 10)+(2.5 if left else -2.5)
        view['translation'][1]-=3
    return {'parent':'minecraft:block/block','textures':{'particle':'primitive_survival:block/shield_planks','wood':'primitive_survival:block/shield_planks','back':'primitive_survival:block/shield_back'},
        'display':display,
        'elements':[plate,cube([3,3,8.5],[13,4,9.25],'back'),cube([3,12,8.5],[13,13,9.25],'back')]}
