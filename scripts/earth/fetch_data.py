"""Acquire build-time data. The game never executes this script or performs these requests."""
import argparse
import concurrent.futures
import hashlib
import json
from pathlib import Path
import requests

ROOT = Path(__file__).resolve().parents[2]
RAW = ROOT / '.local/earth/raw'
NE_REV = 'ca96624a56bd078437bca8184e78163e5039ad19'
NE = f'https://raw.githubusercontent.com/nvkelso/natural-earth-vector/{NE_REV}/geojson/'
SOURCES = {
    'etopo-2022-60s.tif': (
        'https://www.ngdc.noaa.gov/mgg/global/relief/ETOPO2022/data/60s/60s_surface_elev_gtif/ETOPO_2022_v1_60s_N90W180_surface.tif',
        'NOAA NCEI ETOPO2022 v1, 60s ice surface', 'US Government public data', 465969062),
    'koppen-geiger-v2.zip': (
        'https://ndownloader.figshare.com/files/61012822',
        'Beck et al.2023, figshare21789074 version2, file61012822', 'CC-BY-4.0', 130618411),
    'land.geojson': (NE + 'ne_10m_land.geojson', 'Natural Earth10m land @' + NE_REV, 'Public domain', None),
    'lakes.geojson': (NE + 'ne_10m_lakes.geojson', 'Natural Earth10m lakes @' + NE_REV, 'Public domain', None),
    'rivers.geojson': (NE + 'ne_10m_rivers_lake_centerlines.geojson', 'Natural Earth10m rivers @' + NE_REV, 'Public domain', None),
    'volcanoes.geojson': (
        'https://webservices.volcano.si.edu/geoserver/GVP-VOTW/ows?service=WFS&version=1.0.0&request=GetFeature&typeName=GVP-VOTW%3ASmithsonian_VOTW_Holocene_Volcanoes&outputFormat=application%2Fjson',
        'Smithsonian GVP VOTW5.4.0, DOI10.5479/si.GVP.VOTW5-2026.5.4',
        'US Government employee database; GVP attribution and terms apply', None),
}
EXPECTED_SHA256 = {
    'etopo-2022-60s.tif': '9d27d4b8ea8e76977e2988bca667d7c8fa68b927355feffcddd6b4875a7fd08e',
    'koppen-geiger-v2.zip': 'bb84453d4541f1a0bc5a804ead83f483c19ce70f16a5197f6d3a7b6a63e65562',
    'land.geojson': '1ac90796408bc6ad6911d69448485d3c4dbf2190370080368a09976e1c9f7416',
    'lakes.geojson': '2d036f53dedec578001c5c30c2959ee7d4eebc1306900fa4367c49929ec8f2d9',
    'rivers.geojson': 'bb854a900ecbd3b408df46d5e16e3e0f974ba55993f9d8b5c26e855273c0905a',
    'volcanoes.geojson': '066e796905bdeed32009f0d58b1709850fbe68ab40ce328a7d5cbb5c3b7695f7',
}


def acquire(entry):
    name, (url, title, license_name, expected_size) = entry
    path = RAW / name
    if not path.exists() or (expected_size and path.stat().st_size != expected_size):
        temporary = path.with_suffix(path.suffix + '.part')
        with requests.get(url, stream=True, timeout=(30, 120), headers={'User-Agent': 'PrimitiveSurvival-EarthData/0.6'}) as response:
            response.raise_for_status()
            with temporary.open('wb') as stream:
                for chunk in response.iter_content(1024 * 1024):
                    stream.write(chunk)
        if expected_size and temporary.stat().st_size != expected_size:
            raise ValueError(f'{name}: unexpected download size')
        temporary.replace(path)
    if name.endswith('.geojson'):
        data = json.loads(path.read_text(encoding='utf-8'))
        if data.get('type') != 'FeatureCollection' or not data.get('features'):
            raise ValueError(f'{name}: missing geographic features')
    with path.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    if digest != EXPECTED_SHA256[name]:
        raise ValueError(f'{name}: source changed/corrupt; review its version and license before updating the pinned checksum (especially the live GVP WFS)')
    print(f'{name}: {path.stat().st_size} bytes, SHA256 {digest}', flush=True)
    return name, dict(url=url, title=title, license=license_name, bytes=path.stat().st_size, sha256=digest)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--vectors-only', action='store_true', help='Use while large raster downloads are running separately')
    args = parser.parse_args()
    RAW.mkdir(parents=True, exist_ok=True)
    sources = {k: v for k, v in SOURCES.items() if not args.vectors_only or k.endswith('.geojson')}
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        manifest = dict(pool.map(acquire, sources.items()))
    (RAW.parent / ('vectors-manifest.json' if args.vectors_only else 'sources-manifest.json')).write_text(
        json.dumps(manifest, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
