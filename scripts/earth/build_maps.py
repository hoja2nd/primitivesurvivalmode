"""Offline Earth rasters for NovoAtlas; uses Rasterio/GDAL instead of a new GIS engine.

Image terrain/sampling at runtime is supplied by the separate LGPL NovoAtlas mod.
Data licenses and acquisition checksums are recorded beside the generated assets.
"""
import argparse
import copy
import hashlib
import json
import time
import zipfile
from pathlib import Path
import numpy as np
from PIL import Image
import rasterio
from rasterio.enums import Resampling
from rasterio.features import rasterize
from rasterio.transform import from_bounds
from scipy.ndimage import distance_transform_edt, binary_dilation, grey_dilation, gaussian_filter, maximum_filter, label
from fetch_data import EXPECTED_SHA256
from volcanic_landforms import decorate as volcanic_landforms

ROOT = Path(__file__).resolve().parents[2]
RAW = ROOT / '.local/earth/raw'
DATA = ROOT / 'src/main/resources/data/primitive_survival'
LANDFORMS = {}

# The numeric climate classification is Beck et al.2023; this biome mapping is ours.
PALETTE = {
    'ocean': 0x24578A, 'deep_ocean': 0x14304F, 'warm_ocean': 0x278DA8,
    'cold_ocean': 0x477491, 'frozen_ocean': 0xA4C7D6,
    'river': 0x43A8C8, 'frozen_river': 0xB6D9DF, 'beach': 0xD9CFA0,
    'jungle': 0x31852C, 'sparse_jungle': 0x4D9A38, 'savanna': 0xB2AD52,
    'desert': 0xD9C785, 'plains': 0x789B44, 'forest': 0x3F742F,
    'birch_forest': 0x79A25C, 'taiga': 0x35654C, 'snowy_taiga': 0x718A7D,
    'snowy_plains': 0xD9E1E2, 'frozen_peaks': 0xEBF0F3,
    'stony_peaks': 0x9A9384, 'windswept_hills': 0x7E8478,
    'cherry_grove': 0xE7ACC7,
}
NAMES = list(PALETTE)
INDEX = {name: i for i, name in enumerate(NAMES)}
CLIMATE_BIOMES = [
    'plains', 'jungle', 'sparse_jungle', 'savanna', 'desert', 'desert',
    'savanna', 'plains', 'plains', 'forest', 'taiga', 'forest', 'forest',
    'taiga', 'forest', 'birch_forest', 'taiga', 'forest', 'taiga',
    'snowy_taiga', 'snowy_taiga', 'forest', 'taiga', 'snowy_taiga',
    'snowy_taiga', 'forest', 'taiga', 'snowy_taiga', 'snowy_taiga',
    'snowy_plains', 'frozen_peaks',
]


def features(name):
    return json.loads((RAW / f'{name}.geojson').read_text(encoding='utf-8'))['features']


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')


def make_maps(width, mode):
    start = time.perf_counter()
    height = width // 2
    size = (height, width)
    transform = from_bounds(-180, -90, 180, 90, width, height)
    compact = mode == 'earth_small'
    print(f'Building {mode}: {width}x{height}', flush=True)
    with rasterio.open(RAW / 'etopo-2022-60s.tif') as source:
        relief = source.read(1, out_shape=size, resampling=Resampling.average).astype(np.float32)
    land = rasterize(((f['geometry'], 1) for f in features('land')), out_shape=size,
                     transform=transform, fill=0, dtype='uint8').astype(bool)
    # Keep Natural Earth islands/coasts; relief supplies mountains and the actual ocean floor.
    relief[land] = np.maximum(relief[land], 0)
    relief[~land] = np.minimum(relief[~land], -1)
    mountain_relief = relief
    if compact:
        # Widen real DEM crests locally instead of letting one image pixel become a needle.
        mountain_relief = np.maximum(relief, maximum_filter(relief, size=3, mode=('nearest','wrap'))*.85)
    terrain = np.where(land,
        64 + (128 if compact else 224) * np.power(np.clip(mountain_relief, 0, 9000) / 9000, .8 if compact else .85),
        62 - 104 * np.sqrt(np.clip(-relief, 0, 11000) / 11000)).astype(np.float32)
    # Round very narrow DEM peaks without moving coastlines or blending ocean depths into land.
    # Same physical radius in prototype and final maps; world generation itself stays upstream.
    sigma = 1.6 if compact else max(.5, width / 8192 * 1.25)
    weight = gaussian_filter(land.astype(np.float32), sigma, mode=('nearest', 'wrap'))
    rounded = gaussian_filter(np.where(land, terrain, 0), sigma, mode=('nearest', 'wrap')) / np.maximum(weight, .0001)
    original_slope = np.abs(np.diff(terrain, axis=1))[land[:, 1:] & land[:, :-1]]
    terrain[land] = rounded[land]
    if compact:
        # Retain measured coastal/alluvial lowlands instead of spreading nearby DEM peaks across them.
        lowland=land&(relief<250)
        ceiling=68+128*np.power(np.clip(relief,0,9000)/9000,.8)
        terrain[lowland]=np.minimum(terrain[lowland],ceiling[lowland])
        del lowland,ceiling
        # Coastline mask stays fixed; a narrow fjord must not create a sheer DEM wall.
        inland_distance=distance_transform_edt(land)
        offshore_distance=distance_transform_edt(~land)
        terrain[land]=np.minimum(terrain[land],64+inland_distance[land]*5)
        terrain[~land]=np.maximum(terrain[~land],62-offshore_distance[~land]*5)
    rounded_slope = np.abs(np.diff(terrain, axis=1))[land[:, 1:] & land[:, :-1]]
    slope_before = float(np.percentile(original_slope, 99))
    slope_after = float(np.percentile(rounded_slope, 99))
    terrain = np.rint(terrain).astype(np.int16)
    del weight, rounded, original_slope, rounded_slope
    fluid = np.full(size, 63, dtype=np.int16)

    with zipfile.ZipFile(RAW / 'koppen-geiger-v2.zip') as archive:
        member = '1991_2020/koppen_geiger_0p1.tif'
        climate_file = Path(archive.extract(member, RAW / 'climate'))
    with rasterio.open(climate_file) as source:
        climate = source.read(1, out_shape=size, resampling=Resampling.nearest)
    # Fill tiny coastal/no-data gaps from the closest measured climate cell.
    missing = (climate == 0) & land
    if missing.any():
        nearest = distance_transform_edt(climate == 0, return_distances=False, return_indices=True)
        climate[missing] = climate[tuple(nearest[:, missing])]
        del nearest
    climate = np.clip(climate, 0, 30)
    lut = np.array([INDEX[n] for n in CLIMATE_BIOMES], dtype=np.uint8)
    biomes = lut[climate]
    merged_pixels=0
    if compact:
        # Merge only tiny isolated climate islands into their closest substantial land climate.
        tiny=np.zeros(size,dtype=bool)
        for value in np.unique(biomes[land]):
            components,count=label((biomes==value)&land)
            counts=np.bincount(components.ravel());small=counts<9;small[0]=False
            tiny |= small[components]
        merged_pixels=int(tiny.sum())
        if merged_pixels:
            nearest=distance_transform_edt(tiny|~land,return_distances=False,return_indices=True)
            biomes[tiny]=biomes[tuple(nearest[:,tiny])]
            del nearest
        del components,tiny
    latitude = np.linspace(90, -90, height, endpoint=False)[:, None]
    biomes[~land] = INDEX['ocean']
    biomes[(~land) & (relief < -1800)] = INDEX['deep_ocean']
    biomes[(~land) & (np.abs(latitude) < 23.5) & (relief > -1200)] = INDEX['warm_ocean']
    biomes[(~land) & (np.abs(latitude) > 55)] = INDEX['cold_ocean']
    biomes[(~land) & (np.abs(latitude) > 70)] = INDEX['frozen_ocean']
    coast = land & binary_dilation(~land) & (terrain < 74) & (climate < 29)
    biomes[coast] = INDEX['beach']
    biomes[land & (terrain > (110 if compact else 145))] = INDEX['windswept_hills']
    biomes[land & (terrain > (130 if compact else 195))] = INDEX['stony_peaks']
    biomes[land & (terrain > (147 if compact else 215))] = INDEX['frozen_peaks']

    # Natural Earth includes artificial reservoirs and canals: filter those out.
    lake_features = [f for f in features('lakes') if f['geometry'] and
                     f['properties'].get('featurecla') not in ('Reservoir',) and
                     not f['properties'].get('dam_name')]
    lake_ids = rasterize(((f['geometry'], i + 1) for i, f in enumerate(lake_features)),
                         out_shape=size, transform=transform, dtype='uint16')
    # ETOPO includes lake-bottom relief, and the land polygon excludes lake interiors.
    # Infer a flat water surface from the low shoreline, never from those underwater pixels.
    expanded = grey_dilation(lake_ids, size=(3, 3))
    shoreline = (lake_ids == 0) & land & (expanded > 0)
    packed = np.sort(expanded[shoreline].astype(np.int32) * 1024 + terrain[shoreline] + 64)
    ids, starts, counts = np.unique(packed // 1024, return_index=True, return_counts=True)
    levels = np.full(len(lake_features) + 1, 64, dtype=np.int16)
    levels[ids] = packed[starts + np.floor((counts-1)*.1).astype(int)] % 1024 - 64
    del expanded, shoreline, packed
    lakes = lake_ids > 0
    if compact:
        LANDFORMS.update(volcanic_landforms(terrain,relief,land,lakes,inland_distance,features('volcanoes')))
    water_levels = levels[lake_ids]
    terrain[lakes] = water_levels[lakes] - 4
    fluid[lakes] = water_levels[lakes]
    biomes[lakes] = INDEX['river']
    biomes[lakes & (climate >= 29)] = INDEX['frozen_river']
    del lake_ids, water_levels
    if compact:
        # A flat high-altitude lake must meet a graded bank, not a vertical cut in the DEM.
        distance,nearest=distance_transform_edt(~lakes,return_indices=True)
        near=land&~lakes&(distance<12)
        shore=fluid[tuple(nearest)]
        terrain[near]=np.minimum(terrain[near],shore[near]+distance[near]*5)
        del distance,nearest,shore

    river_features = [f for f in features('rivers') if f['geometry'] and f['geometry'].get('coordinates') and
                     f['properties'].get('featurecla') in ('River', 'Lake Centerline') and
                     float(f['properties'].get('scalerank', 99)) <= 6]
    rivers = rasterize(((f['geometry'], 1) for f in river_features), out_shape=size,
                        transform=transform, dtype='uint8').astype(bool) & land & ~lakes
    if compact:
        major=rasterize(((f['geometry'],1) for f in river_features if float(f['properties'].get('scalerank',99))<=3),out_shape=size,transform=transform,dtype='uint8').astype(bool)
        rivers |= binary_dilation(major)&land&~lakes
    fluid[rivers] = terrain[rivers] - 1
    terrain[rivers] -= 4
    biomes[rivers] = INDEX['river']
    biomes[rivers & (climate >= 23)] = INDEX['frozen_river']

    # Expose existing rocky mountain biomes at real GVP sites so the existing
    # surface-only volcano feature has suitable hosts; no new biome or simulation.
    volcanic_pixels = 0
    for feature in features('volcanoes'):
        p = feature['properties']; elevation = p.get('Elevation')
        if elevation is None or elevation <= 0: continue
        cx = int((p['Longitude'] + 180) / 360 * width)
        cy = int((90 - p['Latitude']) / 180 * height)
        radius = max(24 if compact else 1, int((28 + min(32, elevation/180)) * width/32768))
        active = isinstance(p.get('Last_Eruption_Year'), (float, int)) and p['Last_Eruption_Year'] >= 1900
        for yy in range(max(0,cy-radius), min(height,cy+radius+1)):
            for xx in range(cx-radius,cx+radius+1):
                x = xx % width
                distance = (xx-cx)**2 + (yy-cy)**2
                core=LANDFORMS.get(int(p['Volcano_Number']),{}).get('crater_radius_blocks',0)/2
                threshold=90 if compact and distance<=(core+2)**2 else 110
                if distance > radius**2 or not land[yy,x] or terrain[yy,x] < threshold or lakes[yy,x] or rivers[yy,x]: continue
                if active or distance < radius**2*.25:
                    biomes[yy,x] = INDEX['stony_peaks']; volcanic_pixels += 1

    if compact:
        # Bound residual banks/cliffs in BOTH axes. X wraps; polar rows never blend together.
        # This is an offline height envelope, not runtime terrain replacement or cave filling.
        for _ in range(48):
            lower=np.minimum(np.roll(terrain,1,axis=1),np.roll(terrain,-1,axis=1))
            lower[1:]=np.minimum(lower[1:],terrain[:-1]);lower[:-1]=np.minimum(lower[:-1],terrain[1:])
            next_terrain=np.minimum(terrain,lower+8)
            if np.array_equal(next_terrain,terrain):break
            terrain=next_terrain
        fluid[rivers]=terrain[rivers]+3
        longitude=np.linspace(-180,180,width,endpoint=False)[None,:]
        japan=(longitude>=129)&(longitude<=143)&(latitude>=31)&(latitude<=42)
        foothills=land&~lakes&~rivers&(terrain>=74)&(terrain<=118)&(climate>=6)&(climate<23)
        woodland=np.isin(biomes,[INDEX[n] for n in ('forest','birch_forest','plains','windswept_hills')])
        groves=japan&foothills&woodland&((np.sin(longitude*3.1)+np.cos(latitude*4.3))>.4)
        biomes[groves]=INDEX['cherry_grove']
        del longitude,japan,foothills,woodland,groves
    # Repeat X is smooth at the Pacific seam. The last/first row is an ice cap;
    # repeat in Z is only a sampler safeguard, never a gameplay polar connection.
    for array in (terrain, fluid):
        edge = np.minimum(array[:,0],array[:,-1]) if compact else np.rint((array[:, 0].astype(float) + array[:, -1]) * .5).astype(np.int16)
        array[:, 0] = edge
        array[:, -1] = edge
    if compact:
        for _ in range(8):
            lower=np.minimum(np.roll(terrain,1,axis=1),np.roll(terrain,-1,axis=1))
            lower[1:]=np.minimum(lower[1:],terrain[:-1]);lower[:-1]=np.minimum(lower[:-1],terrain[1:])
            terrain=np.minimum(terrain,lower+8)
        edge=np.minimum(terrain[:,0],terrain[:,-1]);terrain[:,0]=edge;terrain[:,-1]=edge
        fluid[rivers]=terrain[rivers]+3
    biomes[:, -1] = biomes[:, 0]
    for name, array in [('terrain', terrain), ('water', fluid)]:
        path = DATA / 'novoatlas/heightmap' / f'{mode}_{name}.png'
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray((array + 64).astype(np.uint16)).save(path, optimize=True)
    rgb = np.array([[(c >> 16) & 255, (c >> 8) & 255, c & 255] for c in PALETTE.values()], dtype=np.uint8)
    path = DATA / 'novoatlas/biome_map' / f'{mode}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(rgb[biomes]).save(path, optimize=True)

    # Client atlas reuses the exact offline terrain/climate inputs. No map-server requests.
    atlas = Image.fromarray(rgb[biomes]).resize((1024, 512), Image.Resampling.BOX)
    overview = np.array(Image.fromarray(terrain.astype(np.float32)).resize((1024, 512), Image.Resampling.BILINEAR))
    dz, dx = np.gradient(overview)
    shade = np.clip(1 + (dz-dx)*.06, .65, 1.25)
    colors = np.clip(np.asarray(atlas, dtype=np.float32)*shade[:, :, None], 0, 255).astype(np.uint8)
    atlas_path = ROOT / 'src/main/resources/assets/primitive_survival/textures/gui' / f'{mode}_map.png'
    atlas_path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(colors).save(atlas_path, optimize=True)

    target_width = 8192 if compact else 32768 if mode == 'earth' else 2048
    info = dict(height_map=f'primitive_survival:{mode}_terrain',
        fluid_height_map=f'primitive_survival:{mode}_water', starting_y=-64,
        scaling=dict(horizontal_scale=dict(value=target_width / width, interpolation='bilinear'), vertical_scale=1),
        center_offset=[0, 0], image_wrapping='repeat',
        surface_biomes=dict(map=f'primitive_survival:{mode}', strict=True,
            biomes=[dict(biome='minecraft:' + name, color=f'#{color:06X}') for name, color in PALETTE.items()]))
    write_json(DATA / 'novoatlas/map_info' / f'{mode}.json', info)
    # Modern NovoAtlas biome maps use quart coordinates (one cell = four blocks).
    # Keep the full-resolution raster and give the biome source its own map scale.
    biome_info = copy.deepcopy(info)
    biome_info['scaling']['horizontal_scale']['value'] /= 4
    write_json(DATA / 'novoatlas/map_info' / f'{mode}_biomes.json', biome_info)
    # Three vanilla stems remain available. Only the overworld terrain is selected by this preset.
    preset = dict(dimensions={
        'minecraft:overworld': dict(type='minecraft:overworld', generator=dict(
            type='novoatlas:image_map', map_info=f'primitive_survival:{mode}',
            settings='minecraft:overworld', underground_density_function='primitive_survival:earth_small_caves' if compact else 'novoatlas:caves',
            enable_carvers=True, biome_source=dict(type='novoatlas:biome_cell_color_map',
                map_info=f'primitive_survival:{mode}_biomes', default_biome='minecraft:plains'))),
        'minecraft:the_nether': dict(type='minecraft:the_nether', generator=dict(type='minecraft:noise',
            settings='minecraft:nether', biome_source=dict(type='minecraft:multi_noise', preset='minecraft:nether'))),
        'minecraft:the_end': dict(type='minecraft:the_end', generator=dict(type='minecraft:noise',
            settings='minecraft:end', biome_source=dict(type='minecraft:the_end'))),
    })
    write_json(DATA / 'worldgen/world_preset' / f'{mode}.json', preset)
    stats = dict(image_width=width, image_height=height, world_width=target_width,
        world_height=target_width // 2, height_min=int(terrain.min()), height_max=int(terrain.max()),
        land_fraction=float(land.mean()), lake_pixels=int(lakes.sum()), river_pixels=int(rivers.sum()), volcanic_pixels=volcanic_pixels,
        climate_no_data_land=int((land & (climate == 0)).sum()),
        land_neighbor_slope_p99_before=slope_before, land_neighbor_slope_p99_after=slope_after,
        merged_tiny_climate_pixels=merged_pixels,
        maximum_neighbor_height_difference=int(max(np.max(np.abs(np.diff(terrain,axis=0))),np.max(np.abs(np.diff(terrain,axis=1))))),
        seconds=round(time.perf_counter()-start, 3), biomes={n: int((biomes == i).sum()) for i, n in enumerate(NAMES)})
    print(json.dumps(stats), flush=True)
    return stats


def volcano_catalog():
    # Geographic facts only. Do not carry descriptive text, photographs or their captions into the game.
    if not LANDFORMS:
        previous=DATA/'earth/volcanoes.json'
        if previous.exists():
            LANDFORMS.update({p['id']:p['compact_landform'] for p in json.loads(previous.read_text(encoding='utf-8')) if p.get('compact_landform')})
    points = []
    for f in features('volcanoes'):
        p = f['properties']
        year = p.get('Last_Eruption_Year')
        points.append(dict(id=int(p['Volcano_Number']), name=p['Volcano_Name'],
            longitude=float(p['Longitude']), latitude=float(p['Latitude']), elevation=p.get('Elevation'),
            last_eruption_year=year, active=isinstance(year, (float, int)) and year >= 1900,
            primary_type=p.get('Primary_Volcano_Type'),compact_landform=LANDFORMS.get(int(p['Volcano_Number']))))
    write_json(DATA / 'earth/volcanoes.json', points)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--mode', choices=['earth_test','earth_small','both'], default='earth_small')
    args = parser.parse_args()
    for name, expected in EXPECTED_SHA256.items():
        with (RAW / name).open('rb') as source:
            if hashlib.file_digest(source, 'sha256').hexdigest() != expected:
                raise ValueError(f'Input checksum mismatch: {name}')
    previous=json.loads((DATA/'earth/manifest.json').read_text(encoding='utf-8'))
    stats = previous.get('validation',{})
    if args.mode in ('earth_test','both'): stats['earth_test'] = make_maps(2048, 'earth_test')
    if args.mode in ('earth_small','both'): stats['earth_small'] = make_maps(4096, 'earth_small')
    volcano_catalog()
    source_manifest = json.loads((RAW.parent / 'sources-manifest.json').read_text(encoding='utf-8'))
    generated = {str(p.relative_to(ROOT)).replace('\\','/'): hashlib.sha256(p.read_bytes()).hexdigest()
                 for folder in ['novoatlas','earth','worldgen/world_preset'] for p in (DATA / folder).rglob('*')
                 if p.is_file() and p.name != 'manifest.json'}
    client_atlases = {str(p.relative_to(ROOT / 'src/main/resources')).replace('\\','/'): hashlib.sha256(p.read_bytes()).hexdigest()
                      for p in (ROOT / 'src/main/resources/assets/primitive_survival/textures/gui').glob('earth*_map.png')}
    write_json(DATA / 'earth/manifest.json', dict(schema=1, projection='EPSG:4326 equirectangular, X east / Z south',
        sources=source_manifest, transforms=dict(land_height='64+224*(clamp(metres,0,9000)/9000)^0.85; normalized land-only Gaussian rounding sigma=1.25 final pixels, X periodic',
        ocean_height='62-104*sqrt(clamp(-metres,0,11000)/11000)', rivers='Natural Earth scalerank<=6;4 blocks deep',
        lakes='Natural Earth natural lakes; flat 10th-percentile land shoreline water level;4 blocks deep',
        climate='Beck1991-2020 classes to vanilla biomes; nearest measured fill at coastal no-data',
        volcano_activity='game classification: last known eruption>=1900; no hazard prediction',
        volcano_surface='existing stony_peaks at GVP highland sites; active rocky radius, dormant rocky core',
        compact_earth='8192x4096 world,4096x2048 raster;128-block relief span;measured lowland retention;GVP primary-type stratocone/shield/caldera/complex/field/dome,28-67-block asymmetric footprints with10-20-block craters,measured local relief and flat depressed crater floors;48-block decoration search radius;temperate Japanese cherry foothill groves;major rivers minimum6 blocks;tiny climate patches<9 pixels merged;graded coasts/lake banks and8-pixel-step envelope;remote ranges and legacy earth resources unchanged'),
        validation=stats, output_sha256=generated, client_atlas_sha256=client_atlases))
