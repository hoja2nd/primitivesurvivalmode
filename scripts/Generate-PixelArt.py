"""Export/verify pixel-authored resources. Python 3 + Pillow.

No flags: write exact native PNGs, manifests and actual-pixel previews.
--check: read-only full reproducibility check. --preview-only: contact sheets.
Textures use putpixel at final resolution; previews use integer rectangles.
"""
from pathlib import Path
import argparse
import hashlib
import json
from PIL import Image, ImageDraw, ImageFont
from pixel_art.designs import designs

ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'art'
ASSETS=ROOT/'src/main/resources/assets/primitive_survival'
SYMBOLS='.0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz'
VERSION='direct-pixel-realistic-v2'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def write_json(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')


def spec(category,name,design):
    pixels=[design.im.getpixel((x,y)) for y in range(design.im.height) for x in range(design.im.width)]
    colors=sorted(set(pixels),key=lambda c:(c[3],sum(c[:3]),c))
    composition=getattr(design,'composition',None)
    # The stripped pine cap carries the inner pixels of the frozen original end grain.
    assert len(colors)<=24 or composition or (category=="block" and name=="stripped_pine_log_top"),(name,len(colors))
    assert not composition or category=='block' and len(colors)<=256
    multi=len(colors)>len(SYMBOLS)
    symbols={c:f'{i:02X}' if multi else SYMBOLS[i] for i,c in enumerate(colors)}
    palette={symbols[c]:'#'+''.join(f'{v:02x}' for v in c) for c in colors}
    n=design.im.width
    data=dict(id=name,category=category,width=n,height=n,method=VERSION,palette=palette,
                rows=[[symbols[c] for c in pixels[y*n:(y+1)*n]] if multi else ''.join(symbols[c] for c in pixels[y*n:(y+1)*n]) for y in range(n)],
                structure=design.note,seamless_edges=design.tileable)
    if design.metal_policy:data['metal_policy']=design.metal_policy
    if composition:data['composition']=composition
    if getattr(design,'native_recolor',None):
        data['method']='native-color-only-26.3';data['native_recolor']=design.native_recolor
    if getattr(design,'native_geode_recolor',None):
        data['method']='native-geode-color-only-26.3';data['native_geode_recolor']=design.native_geode_recolor
    return data


def render(data):
    im=Image.new('RGBA',(data['width'],data['height']))
    palette={s:tuple(bytes.fromhex(c[1:])) for s,c in data['palette'].items()}
    for y,row in enumerate(data['rows']):
        for x,symbol in enumerate(row):im.putpixel((x,y),palette[symbol])
    return im


def verify_image(im,data):
    native=data.get('native_recolor')
    size=16 if native else 32 if data['category']=='item' else 16
    assert im.size==(size,size),f"Wrong resolution: {data['id']} {im.size}"
    retained=data['method']=='restored-0.7.3'
    if retained:im=im.convert('RGBA')
    else:assert im.mode=='RGBA',f"Expected exact RGBA: {data['id']}"
    pixels=[im.getpixel((x,y)) for y in range(im.height) for x in range(im.width)]
    assert all(c[3] in (0,255) for c in pixels),f"Soft alpha: {data['id']}"
    if not retained and not native:assert all(c[3] or c[:3]==(0,0,0) for c in pixels),f"Hidden RGB: {data['id']}"
    assert im.tobytes()==render(data).tobytes(),f"Pixel/palette mismatch: {data['id']}"
    if data.get('native_geode_recolor'):
        policy=data['native_geode_recolor'];original=Image.open(ROOT/policy['reference']).convert('RGBA');assert original.size==im.size==(16,16)
        assert im.getchannel('A').tobytes()==original.getchannel('A').tobytes(),'Native geode silhouette changed'
        for y in range(16):
            for x in range(16):
                c=original.getpixel((x,y));expected=tuple(bytes.fromhex(policy['colors'][bytes(c[:3]).hex()]))+(c[3],) if c[3] else c
                assert im.getpixel((x,y))==expected,'Geode must remain a colour-only native texture'
    if native:
        from pixel_art.native_cooked import policy
        assert data['category']=='item' and data['method']=='native-color-only-26.3' and native==policy(data['id'])
        original=Image.open(ROOT/native['reference']).convert('RGBA')
        assert im.getchannel('A').tobytes()==original.getchannel('A').tobytes(),'Native silhouette changed'
        for y in range(16):
            for x in range(16):
                c=original.getpixel((x,y));expected=tuple(bytes.fromhex(native['colors'][''.join(f'{v:02x}' for v in c[:3])]))+(c[3],) if c[3] else c
                assert im.getpixel((x,y))==expected,f'Non-color change: {data["id"]} {x},{y}'
    if data.get('composition'):
        policy=data['composition']
        if policy['background']=='diamond_kimberlite_matrix':
            assert data['id']=='vanilla_diamond_ore' and policy.get('native')=='diamond_ore','Only the requested diamond matrix may use this direct design'
            base=policy['matrix'];assert len(base['palette'])<=12 and len(base['rows'])==16 and all(len(row)==16 for row in base['rows'])
        else:
            bases=json.loads((ART/'pixels/restored-blocks.json').read_text(encoding='utf-8'));base=bases[policy['background']]
            assert policy['backgroundSHA256']==base['preserved_sha256']
        marks={(x,y):tuple(bytes.fromhex(color[1:])) for x,y,color in policy['foreground']}
        assert len(set(marks.values()))<=10,'Only the inherited legacy background may exceed the new foreground palette limit'
        if policy.get('native'):
            native=json.loads((ART/'pixels/vanilla-ore-inclusions-26.3.json').read_text())[policy['native']]
            recolor=policy.get('nativeRecolor',{})
            if recolor:
                from pixel_art.ore_revision import COAL_RECOLOR,DIAMOND_RECOLOR
                assert (policy['native']=='coal_ore' and recolor==COAL_RECOLOR) or (policy['native']=='diamond_ore' and recolor==DIAMOND_RECOLOR),'Only the requested coal and diamond colour exceptions are allowed'
                if policy['native']=='coal_ore':assert all(all(a<b for a,b in zip(bytes.fromhex(new[1:7]),bytes.fromhex(old[1:7]))) and new[-2:]==old[-2:] for old,new in recolor.items()),'Coal must become darker without changing alpha'
                else:
                    item_colors=set(Image.open(ASSETS/'textures/item/diamond.png').convert('RGBA').get_flattened_data())
                    assert all(tuple(bytes.fromhex(c[1:])) in item_colors for c in recolor.values()),'Diamond inclusion colours must be existing item colours'
            expected=[[x,y,recolor.get(color,color)] for x,y,color in native['pixels']]
            assert policy['foreground']==expected and policy['nativeSourceSHA256']==native['sourceSHA256'],'Native mineral silhouette or unapproved color changed'
        for y in range(16):
            for x in range(16):
                expected=marks.get((x,y),tuple(bytes.fromhex(base['palette'][base['rows'][y][x]][1:])))
                assert im.getpixel((x,y))==expected,f'Existing host pixel changed outside the authored inclusions: {data["id"]} {x},{y}'
    if data['category']=='item' and not native:
        box=im.getbbox()
        # Copper's native small upright nugget has14px extent on the authored32px grid.
        # Keep its native margin, as explicitly requested, instead of enlarging the fragment.
        native_nugget=data['id'] in {'copper_nugget','iron_nugget','gold_nugget','tin_nugget','lead_nugget','zinc_nugget','bronze_nugget','brass_nugget','netherite_nugget','iron_piece','beeswax_piece','refined_beeswax_piece','animal_fat'}
        # Explicit user request: consumed cigar stages become physically smaller on the same32px canvas.
        cigar_stage=int(data['id'].rsplit('_',1)[1]) if data['id'] in {f'cigar_{kind}_{i}' for kind in ['lit','unlit'] for i in range(8)} else None
        extent=max(5,24-3*cigar_stage) if cigar_stage is not None else 14 if native_nugget else 20
        area=max(8,65-9*cigar_stage) if cigar_stage is not None else 65
        assert box and max(box[2]-box[0],box[3]-box[1])>=extent,f"Small silhouette: {data['id']}"
        assert sum(c[3]==255 for c in pixels)>=area,f"Sparse icon: {data['id']}"
        assert any(c[3]==0 for c in pixels),f"Missing transparency: {data['id']}"
    if data['seamless_edges']:
        assert all(im.getpixel((0,i))==im.getpixel((size-1,i)) and im.getpixel((i,0))==im.getpixel((i,size-1)) for i in range(size)),f"Tile edge mismatch: {data['id']}"
    policy=data.get('metal_policy')
    if policy:
        oxide={tuple(bytes.fromhex(c[1:]+'ff')) for c in policy['oxide']}
        exposed={tuple(bytes.fromhex(c[1:]+'ff')) for c in policy['exposed']}
        dark=sum(c in oxide for c in pixels);bare=sum(c in exposed for c in pixels)
        assert dark and bare/(dark+bare)<=policy['max_exposed_fraction'],f"Insufficient black oxide: {data['id']}"
        if policy['kind']!='hammer':assert bare>0,f"Missing ground edge: {data['id']}"
        if policy['exposed_regions']:
            for a,b,c,d in policy['exposed_regions']:
                assert sum(im.getpixel((x,y)) in exposed for y in range(b,d+1) for x in range(a,c+1))>=2,f"Missing ground terminal tip: {data['id']}"
            for y in range(size):
                for x in range(size):
                    if im.getpixel((x,y)) in exposed:
                        assert any(a<=x<=c and b<=y<=d for a,b,c,d in policy['exposed_regions']),f"Bare metal outside terminal tips: {data['id']} {x},{y}"


def enlarge(im,factor):
    # Pixel replication only. No interpolation/resampling in previews either.
    out=Image.new('RGBA',(im.width*factor,im.height*factor));d=ImageDraw.Draw(out)
    for y in range(im.height):
        for x in range(im.width):d.rectangle((x*factor,y*factor,(x+1)*factor-1,(y+1)*factor-1),fill=im.getpixel((x,y)))
    return out


def sheet(category,names,path,columns=8,factor=3,repeated=False):
    n=32 if category=='item' else 16;span=n*factor*(3 if repeated else 1)
    cw=max(span+24,144);ch=span+44
    out=Image.new('RGB',(columns*cw,((len(names)+columns-1)//columns)*ch),'#343b40')
    d=ImageDraw.Draw(out);font=ImageFont.load_default(size=11)
    for i,name in enumerate(names):
        x=(i%columns)*cw;y=(i//columns)*ch;left=x+(cw-span)//2;top=y+7
        for by in range(0,span,8):
            for bx in range(0,span,8):d.rectangle((left+bx,top+by,left+min(bx+7,span-1),top+min(by+7,span-1)),fill='#566064' if (bx//8+by//8)%2 else '#4a5358')
        with Image.open(ASSETS/f'textures/{category}/{name}.png') as im:big=enlarge(im.convert('RGBA'),factor)
        if repeated:
            for ty in range(3):
                for tx in range(3):out.paste(big,(left+tx*big.width,top+ty*big.height),big)
        else:out.paste(big,(left,top),big)
        label='netherite greaves' if name=='netherite_leggings' else name.replace('_',' ')
        if len(label)>22:
            cut=label.rfind(' ',0,22);label=label[:cut]+'\n'+label[cut+1:]
        d.multiline_text((x+cw//2,y+span+17),label,font=font,fill='#e8e5d6',anchor='ma',align='center',spacing=2)
    path.parent.mkdir(parents=True,exist_ok=True);out.save(path)


def previews(groups):
    sheet('item',sorted(groups['item']),ART/'preview-items-32.png')
    sheet('block',sorted(groups['block']),ART/'preview-blocks-16.png',columns=6,factor=6)
    sheet('block',sorted(groups['block']),ART/'preview-blocks-tiled.png',columns=6,factor=3,repeated=True)
    tools=['iron_knife','iron_hammer','iron_pickaxe','iron_axe','iron_knife_blade','iron_hammer_head','iron_pickaxe_head','iron_axe_head','stone_knife','stone_hammer','stone_axe','stone_spear','obsidian_knife','obsidian_axe','obsidian_spear','fire_hardened_spear']
    sheet('item',tools,ART/'preview-tools-32.png',columns=4,factor=6)
    sheet('item',['stone_shovel','iron_shovel','bronze_shovel','iron_shovel_head','bronze_shovel_head'],
          ART/'preview-shovels-0.28.80.png',columns=5,factor=6)
    revised=['bellows','bow_drill','fiber_bed','fire_hardened_spear','iron_axe','iron_bloom','iron_pickaxe','iron_pickaxe_head','iron_sand','rope','sand_separator','sunflower_seeds','torch','gold_nugget','placer_gold','obsidian_pebble','obsidian_flake','obsidian_knife','obsidian_axe','obsidian_spear']
    if not (ART/'preview-revision-0.7.6.png').exists():
        sheet('item',revised,ART/'preview-revision-0.7.6.png',columns=5,factor=6)
    corrected=['bow_drill','fire_hardened_spear','iron_pickaxe','iron_pickaxe_head','sand_separator','torch','placer_gold','obsidian_pebble','obsidian_flake','obsidian_knife','obsidian_axe','obsidian_spear']
    if not (ART/'preview-revision-0.7.7.png').exists():
        sheet('item',corrected,ART/'preview-revision-0.7.7.png',columns=4,factor=8)
    if not (ART/'preview-revision-0.7.8.png').exists():
        sheet('item',['wooden_spear','fire_hardened_spear','bow_drill'],ART/'preview-revision-0.7.8.png',columns=3,factor=10)
    if not (ART/'preview-revision-0.7.9.png').exists():
        sheet('item',['wooden_spear','fire_hardened_spear','bow_drill'],ART/'preview-revision-0.7.9.png',columns=3,factor=10)
    if not (ART/'preview-revision-0.7.10.png').exists():
        sheet('item',['obsidian_axe','obsidian_spear','wooden_spear','fire_hardened_spear'],ART/'preview-revision-0.7.10.png',columns=4,factor=10)
    if not (ART/'preview-revision-0.7.11.png').exists():
        sheet('item',['obsidian_axe','wooden_spear','fire_hardened_spear'],ART/'preview-revision-0.7.11.png',columns=3,factor=12)
    if not (ART/'preview-atlatl-0.8.0.png').exists():
        sheet('item',['atlatl']+[kind+'_javelin' for kind in ['wooden','fire_hardened','stone','obsidian','copper','iron','golden','diamond','netherite']],ART/'preview-atlatl-0.8.0.png',columns=5,factor=8)
    if not (ART/'preview-hearth-0.8.0.png').exists():
        sheet('block',['large_hearth_side','large_hearth_front','large_hearth_front_on'],ART/'preview-hearth-0.8.0.png',columns=3,factor=16)
    if not (ART/'preview-atlatl-0.8.1.png').exists():
        sheet('item',['atlatl']+[kind+'_javelin' for kind in ['wooden','fire_hardened','stone','obsidian','iron']],ART/'preview-atlatl-0.8.1.png',columns=3,factor=10)
    if not (ART/'preview-atlatl-0.8.2.png').exists():
        sheet('item',['atlatl']+[kind+'_javelin' for kind in ['wooden','fire_hardened','stone','obsidian','iron']],ART/'preview-atlatl-0.8.2.png',columns=3,factor=10)
    if not (ART/'preview-spear-wraps-0.8.2.png').exists():
        sheet('item',['stone_spear','obsidian_spear'],ART/'preview-spear-wraps-0.8.2.png',columns=2,factor=10)
    sheet('item',['atlatl']+[kind+'_javelin' for kind in ['wooden','fire_hardened','stone','obsidian','iron']],ART/'preview-atlatl-0.8.3.png',columns=3,factor=10)
    sheet('item',['stone_spear','obsidian_spear','iron_spear'],ART/'preview-common-spears-0.8.3.png',columns=3,factor=10)
    for name in ['iron_knife','iron_hammer']:
        with Image.open(ASSETS/f'textures/item/{name}.png') as im:big=enlarge(im.convert('RGBA'),10)
        path=ART/f'preview/{name}-32.png';path.parent.mkdir(parents=True,exist_ok=True);big.save(path)


def cross_checks():
    from pixel_art.realistic_items import UNFIRED_CLAY
    raw_clay={tuple(bytes.fromhex(color[1:]+'ff')) for color in UNFIRED_CLAY}|{(0,0,0,0)}
    for path in (ASSETS/'textures/item').glob('*.png'):
        if path.stem.startswith('unfired_') or path.stem in ('clay_pot','clay_bowl'):
            with Image.open(path) as im:assert {im.getpixel((x,y)) for x in range(32) for y in range(32)}<=raw_clay,f'Unfired clay must share the panning-dish palette: {path.stem}'
    from pixel_art.brewing import verify_effect_art
    verify_effect_art(ROOT)
    from pixel_art.scent_masking import verify_effect_art as verify_scent_art
    verify_scent_art(ROOT)
    from pixel_art.spear_contract import verify_contract
    verify_contract(ROOT)
    for path in (ASSETS/'models/block').glob('*.json'):
        model=json.loads(path.read_text(encoding='utf-8-sig'))
        assert all(':item/' not in ref for ref in model.get('textures',{}).values()),f'Block uses item atlas: {path}'
    with Image.open(ASSETS/'textures/block/hardened_resin.png') as im:
        assert all(im.getpixel((x,y))[3]==255 for x in range(7,9) for y in range(7,9)),'Resin side UV not opaque'
    with Image.open(ASSETS/'textures/block/pine_log.png') as base,Image.open(ASSETS/'textures/block/pine_log_resin.png') as resin:
        base=base.convert('RGBA');resin=resin.convert('RGBA')
        same=sum(base.getpixel((x,y))==resin.getpixel((x,y)) for y in range(16) for x in range(16))
        assert 192<=same<=252,f'Flat resin must retain native bark outside its patch: {same}'


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check',action='store_true');parser.add_argument('--preview-only',action='store_true')
    parser.add_argument('--category',choices=['item','block']);parser.add_argument('--items',nargs='+')
    parser.add_argument('--no-previews',action='store_true',help='Preserve all existing preview files during a targeted texture export')
    args=parser.parse_args();groups=designs()
    restored=json.loads((ART/'pixels/restored-blocks.json').read_text(encoding='utf-8'))
    new_blocks=groups.get('block',{})
    overrides={'large_hearth_front','large_hearth_front_on','pine_planks'}  # Explicit user-authorized replacements.
    assert set(new_blocks)&set(restored)==overrides,'Only the two requested hearth fronts may replace restored blocks'
    restored={name:data for name,data in restored.items() if name not in overrides}
    groups['block']={**restored,**new_blocks}
    if args.items:
        selected=set(groups[args.category]) if args.category else set().union(*[set(g) for g in groups.values()])
        assert set(args.items)<=selected,f'Unknown texture IDs: {set(args.items)-selected}'
    catalog={f'item/{name}':spec('item',name,p) for name,p in sorted(groups['item'].items())}
    catalog.update({f'block/{name}':spec('block',name,p) for name,p in sorted(new_blocks.items())})
    catalog.update({f'block/{name}':data for name,data in sorted(restored.items())})
    cp=ART/'pixels/catalog.json'
    if args.check:assert json.loads(cp.read_text(encoding='utf-8'))==catalog,'Pixel catalog differs from coordinate code; regenerate it'
    elif not args.preview_only:write_json(cp,catalog)
    total=0;report=[]
    for cat,group in groups.items():
        if args.category and cat!=args.category:continue
        actual={p.stem for p in (ASSETS/f'textures/{cat}').glob('*.png')}
        assert actual<=set(group) and (not args.check or actual==set(group)),f'{cat} coverage mismatch: missing designs={actual-set(group)}, unexpected designs={set(group)-actual}'
        manifest=[]
        for name in sorted(group):
            data=catalog[f'{cat}/{name}'];path=ASSETS/f'textures/{cat}/{name}.png'
            source=ART/('source' if cat=='item' else 'block-source')/f'{name}.png'
            retained=data['method']=='restored-0.7.3'
            if retained:
                archived=ROOT/data['preserved_png']
                assert sha(archived)==data['preserved_sha256'],f'Historical PNG modified: {name}'
            if not args.check and not args.preview_only and (not args.items or name in args.items):
                if retained:
                    path.write_bytes(archived.read_bytes());source.write_bytes(archived.read_bytes())
                else:
                    im=render(data);verify_image(im,data);im.save(path);im.save(source)
            with Image.open(path) as im:
                verify_image(im,data)
                report.append(dict(id=name,category=cat,width=im.width,height=im.height,colors=len(data['palette']),semiTransparent=0,occupiedBounds=im.getbbox(),seamless_edges=data['seamless_edges'],sha256=sha(path)))
            assert source.read_bytes()==path.read_bytes(),f'Native source/runtime diverged: {name}'
            if retained:assert path.read_bytes()==archived.read_bytes(),f'Restored block bytes diverged: {name}'
            manifest.append(dict(item=name,texture=f'assets/primitive_survival/textures/{cat}/{name}.png',source=source.relative_to(ROOT).as_posix(),pixel_source='art/pixels/restored-blocks.json' if retained else getattr(group[name],'pixel_source','scripts/pixel_art/realistic_items.py'),pixel_grid=f'art/pixels/catalog.json#{cat}/{name}',method=data['method'],width=data['width'],height=data['height'],palette=data['palette'],sha256=sha(path)))
            total+=1
        mp=ART/('manifest.json' if cat=='item' else 'block-manifest.json')
        if args.check:assert json.loads(mp.read_text(encoding='utf-8'))==manifest,f'Stale manifest: {cat}'
        elif not args.preview_only:write_json(mp,manifest)
    cross_checks()
    if not args.check:
        write_json(ART/'validation-pixels.json',report)
        if not args.no_previews:previews(groups)
    native_count=sum(bool(p.get('native_recolor')) for p in catalog.values())
    print(f'PIXEL_ART_OK: {total} textures; direct32px items and {native_count} explicit native16px color-only items / blocks16px ({len(restored)} frozen, {len(new_blocks)} direct); limited palettes; exact grid/source/runtime agreement')


if __name__=='__main__':main()
