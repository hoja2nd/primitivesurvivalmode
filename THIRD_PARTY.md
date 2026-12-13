# External engines and Earth data

## Optional optimization dependencies — 0.8.14, 2026-10-17

[Lithium0.26.2 for26.3 Fabric](https://modrinth.com/mod/lithium/version/xS0Q8LSi), by the CaffeineMC contributors, is LGPL-3.0-only; [source and license](https://github.com/CaffeineMC/lithium). [FerriteCore9.0.0 Fabric](https://modrinth.com/mod/ferrite-core/version/d5ddUdiB), by malte0811, is MIT; [source and license](https://github.com/malte0811/FerriteCore). Their unmodified official binaries are locked download references, not embedded/re-uploaded. License texts are included in third_party/licenses/Lithium-LGPL-3.0.txt and FerriteCore-MIT.txt. The launcher downloads and verifies them alongside the graphics dependencies; basic fallback omits both. Our clipped-skin cube rendering is original integration code and changes no upstream binary.

## Default graphics — 0.8.13, 2026-10-16

The default shader is **[Complementary Reimagined](https://www.complementary.dev/) by EminGT / Complementary Development**. The Primitive Survival pack author accepts responsibility for integration issues. Complementary r5.9.3 is unchanged, including its internal License1.7; LOW settings are an external user-options file. Its ZIP is obtained from its official [Modrinth version](https://modrinth.com/shader/complementary-reimagined/version/Bqen1mJX) through the Modrinth pack index. No shader binary is directly re-uploaded or embedded in our JAR or modpack overrides. License1.7 is included in third_party/licenses/Complementary-License-1.7.txt.

[Iris1.11.7](https://modrinth.com/mod/iris/version/vTN4NRGW) / [source](https://github.com/IrisShaders/Iris/tree/26.3) and [Distant Horizons3.3.4](https://modrinth.com/mod/distanthorizons/version/TGgEbP9A) / [source](https://gitlab.com/distant-horizons-team/distant-horizons) are LGPL3.0-only. [Sodium0.9.2](https://modrinth.com/mod/sodium/version/bAZQdGpg) / [source](https://github.com/CaffeineMC/sodium) is PolyForm Shield1.0.0. These unmodified binaries and Fabric API0.162.0 are official Modrinth download references rather than bundled graphic implementations. Their notices/terms and the existing GPL3 text are included. Version IDs, URLs, sizes and SHA512/SHA1 hashes are locked in graphics/lock.json. The local installer verifies exact hashes, and the .mrpack uses the same references. The survival overhaul does not compete with Sodium as a renderer.

Our optional DH chat mixin is original integration code. DH3.3.4 queues chat callbacks inside terrain rendering; a first glyph upload there violates26.3's command-encoder pass rules. We defer the same translated native message to Minecraft's pending-task queue and drop stale messages after disconnect. No upstream JAR, shader source, texture, world generator or gameplay code is modified.

## Current texture authorship — 0.8.3, 2026-10-16

The native iron spear now uses an original directly authored 32x32 point on the same wooden shaft and single binding as stone and obsidian spears. Iron darts/javelins share their approved common bodies. Both cutting edges expose bare steel; the center retains dark oxide scale. The standalone atlatl keeps all previous opaque pixels and fills its spoon interior with sixteen hand-placed wood-tone pixels. `art/pixels/spear-body-contract.json` freezes all non-point coordinates for future attached-head variants. No image generation, scaling, interpolation, filtering, dithering or noise conversion is used. The previous 0.8.2 artwork/code/grids/previews are archived; all 34 block PNGs and unrelated item art are unchanged.

## Current texture authorship — 0.8.2, 2026-10-15

Version 0.8.2 follows the user's annotated curves with an open crescent spoon, slim parallel atlatl, smaller separated feather planes and a continuous dart shaft. Only the eleven atlatl assets and lower bindings on the ordinary stone/obsidian spears were revised. All are original 32x32 integer-coordinate drawings with declared palettes; no generated images, resampling, filtering or dithering. The annotated reference and the previous assets/code are preserved under `art/archive/pixel-0.8.1/`. All 34 block PNGs and the other 62 approved item PNGs remain unchanged.

## Current texture authorship — 0.8.1, 2026-10-15

Version 0.8.1 contains 11 original coordinate-authored atlatl assets: a very slim lever with an emphasized recessed spoon, five loaded javelins and five fletched dart sprites. The user-supplied atlatl photograph is a visual structural reference only, preserved with the 0.8.0 source/art under `art/archive/pixel-0.8.0`. It is not converted or sampled into textures. Transparent gaps separate the rear feathers from the lower atlatl in loaded icons. Copper, gold, diamond and netherite javelins and their related resources are removed. The other artwork and previous gameplay corrections are unchanged. No external art asset, AI image generation or new dependency is used.

### Previous 0.8.0 item artwork

Version 0.8.0 adds 19 original coordinate-authored 32×32 assets: an atlatl, nine loaded javelin icons and nine fletched projectile sprites. The user explicitly requested a new brick size on the large hearth front; only its unlit/lit fronts are replaced by original 16×16 coordinate-authored artwork. All 64 previous item PNGs and the other 32 restored block PNGs are unchanged. Source code, palettes and grids are retained, without image generation, source-image conversion or resampling. Vanilla handheld model definitions are extended with hand-context rotations while retaining native inventory textures; the project requires the user's normal Minecraft installation and bundles no Minecraft implementation. No new external assets or runtime dependencies are added. The 0.7.11 native art is preserved under `art/archive/pixel-0.7.11`.

### Previous 0.7.11 item artwork

Version 0.7.11 revises only the original obsidian axe binding and five pixels across the two wooden-spear sprites. The supplied annotation is a visual placement reference for an upright and shallow diagonal cord crossing and two empty tip cells. It is preserved with the 0.7.10 native PNGs, coordinate source, grid, preview and verification scripts in `art/archive/pixel-0.7.10`; it is not converted into an asset. The ordinary spear's terminal pixel now uses its existing wood shade, and the two marked cells on each spear are filled with their existing wood/charcoal palettes. All other 61 item PNGs, 34 frozen block PNGs, models and gameplay code are unchanged. No image generation, resampling, external art assets or new dependencies are used.

### Previous 0.7.10 item artwork

Version 0.7.10 changes only four original coordinate-authored 32×32 sprites. The obsidian axe has a crossed cord binding; the obsidian spear's existing knife-style knot is translated two pixels toward the shaft with its shape and colors preserved. Both wooden spears are slimmer with stronger wood-plane contrast; the charred tip is nearly black above the same annotated boundary. All other 60 item PNGs (including the bow drill and obsidian knife), 34 frozen block PNGs, models and gameplay code are unchanged. The 0.7.9 native PNGs, coordinate source, grid, preview and verification scripts are preserved in `art/archive/pixel-0.7.9`. No image generation, image conversion, resampling, external assets or new dependencies are used.

### Previous 0.7.9 item artwork

Version 0.7.9 changes three directly authored 32×32 sprites: both wooden spears are thinner, the fire-darkened area follows the user's annotated boundary, and only the bow drill's bottom board receives darker shading. The supplied annotation is a visual reference, preserved with the 0.7.8 originals under `art/archive/pixel-0.7.8`; it is not sampled or converted into pixel art. All 61 other item PNGs, 34 frozen block PNGs, models and gameplay code are unchanged. No image generation, resampling, external assets or new dependencies are used.

### Previous 0.7.8 item artwork

Version 0.7.8 contains 64 coordinate-authored 32×32 item PNGs. The newly drawn ordinary wooden spear is an original straight shaft with a whittled point; the fire-hardened version differs only at its terminal charcoal pixels. The native wooden-spear ID and swap-animation setting are preserved, with item-model references to our original artwork and the existing mod spear hand transforms. Only shading on the bow drill's stone and board was adjusted; all other approved 61 item PNGs are unchanged. The previous 0.7.7 designs, native PNGs and validation scripts are preserved in `art/archive/pixel-0.7.7`. No new external assets, image generation, image conversion or runtime dependencies were introduced.

### Previous 0.7.7 item artwork

The 63 item PNGs in 0.7.7 were native 32×32 coordinate-authored pixel art in `scripts/pixel_art/realistic_items.py`, retaining the earlier naturalistic appearance. Version 0.7.7 corrected 12 existing icons. The supplied torch screenshot is a visual placement reference only; it is preserved under `art/archive/pixel-0.7.6` and never sampled as a generation input. The wooden-spear profile was referenced visually from native Minecraft, then drawn directly with authored coordinates; no native PNG was copied into the mod. Version 0.7.6 revised 18 sprites, retired the wedge, and added original placer-gold/gold-nugget sprites. The native gold-nugget ID references our original texture. Previous PNGs and coordinate code are preserved in the pixel archives. Carbon-steel tool bodies depict black oxide scale, with exposed cutting bevels and terminal pickaxe tips. No source image is converted, sampled or resized; no image generation, filters, automatic dithering or random noise are used. Palette/grids and steel-region contracts are exported to `art/pixels/catalog.json`.

At the user's explicit request, all 34 block PNGs are restored byte-for-byte from release 0.7.3, preserved in `art/archive/pre-pixel-0.7.3/runtime-block`. Their historical image-generation provenance below remains applicable. These existing assets are not redrawn, recolored, resampled, re-encoded or relabeled as new direct-pixel art. Their original native grids and hashes are recorded in `art/pixels/restored-blocks.json`; the build-time art tool only restores their preserved bytes. The 0.7.4 drawing code and previews are archived under `art/archive/pixel-0.7.4`. Entity atlases and geographic data are unchanged.

## Previous texture migration — 0.7.4, 2026-10-14

All 62 mod item PNGs (32×32) and 34 block PNGs (16×16) have been replaced by original coordinate-authored pixel art in `scripts/pixel_art/designs.py`. Palettes and every output color grid are recorded in `art/pixels/catalog.json`; PNGs are written pixel by pixel with Pillow. No image-generation service, source-image conversion, resampling, antialiasing, blur, automatic dithering, random noise or external art pack is used. The source designs are part of this project's MIT-licensed source. Pillow is a development-time dependency only, under its HPND license, and is not bundled in the mod. Historical AI generation records below describe releases through 0.7.3 only; preserved originals are in `art/archive/pre-pixel-0.7.3`. Entity atlases and geographic datasets remain in their existing formats and licensing scopes.

Research and downloads: 2026-10-12. Minecraft remains **26.3 / Fabric / Java 25**.
The MIT license of Primitive Survival does not replace any external license below.
External engine source remains in separate repositories; no restricted engine implementation is copied into this mod.

## Engine comparison

| Project | Examined version | License | Compatibility and decision |
|---|---|---|---|
| [NovoAtlas](https://github.com/TheDeathlyCow/novoatlas) | `55fe7aaa5dc42c5b4d704d7a89732e5717309cc8`, 1.9.1+26.3.x | LGPL-3.0 | Current source supports 26.3/Fabric/Java25. Selected image terrain/biome generator. Reuses vanilla noise caves, carvers, aquifers and surface rules. Current published 1.8.2 binaries target 26.2 and are unsuitable; compile the pinned source. |
| [TerraScale Earth map](https://github.com/WangJrrr/minecraft-earth-map-novoatlas) | `a9499a03381fcf631dee1a7e9e28b92bfde71321` | LGPL-3.0 | 1.21.1 NeoForge fork. Examined offline raster pipeline, geographic coordinates, tiled maps and LRU cache. Do not load its old mod, Create dependency, modern structures or rich-ore biome replacements. Its source datasets require their own licenses. |
| [Terrarium (Gegy)](https://github.com/Gegy/Terrarium) | branch 1.12-dev | LGPL-3.0 | Forge 1.12 architecture reference; not a compatible runtime dependency. |
| [Terrarium (ly-nxs)](https://github.com/ly-nxs/terrarium) | crossplatform, 0.0.7 | MIT | Minecraft1.21.10 / Architectury / Fabric. Reference only; porting the entire engine adds unnecessary compatibility work. |
| [Iris](https://github.com/VolmitSoftware/Iris) | current 26.3 Fabric source | GPL-3.0 | Compatible version exists, but its generator does not run vanilla carvers. Its independent terrain engine is unsuitable for the requirement to preserve vanilla caves. |
| [Terra](https://github.com/PolyhedralDev/Terra) | current master | MIT | General configurable world generation; no ready-made offline Earth preset. Not selected over the purpose-built image engine. Exact current Fabric binary compatibility has not yet been verified. |
| [Exotic Worlds](https://github.com/anyttng/exotic_worlds) | `35c900b2ad31cd1fc1ddc03c47bf58f35991bd41`, 1.0.0 / 26.3 source | **PolyForm Shield 1.0.0** | Source available, not unrestricted open source. Separate, unmodified dependency through its documented `com.exoticworlds.api.v1` API for complementary Earth gameplay. Its implementation is not copied or represented as MIT. Pinned source builds and three-seed Earth runtime/save/reload/seam tests passed. |
| [toroidal_world](https://github.com/anyttng/toroidal_world) | redirects to Exotic Worlds | same | Same project, not a second permissively licensed implementation. |
| [Atlas](https://github.com/itsmiir/atlas) | original project | CC0-1.0 | Ancestor of NovoAtlas; no need to reimplement or port the older generator. |

Exotic Worlds required notice: Copyright 2026 Vitalik Yarina (anyttng), https://github.com/anyttng/exotic_worlds . Full terms: https://polyformproject.org/licenses/shield/1.0.0/ . A separate dependency keeps its source and licensing distinct; distribution still requires its notices and compliance with those terms.

## Data selection

| Dataset | License / source | Application |
|---|---|---|
| NOAA NCEI ETOPO2022, ice surface, 60 arcseconds | US Government public data; [product and citation](https://www.ncei.noaa.gov/products/etopo-global-relief-model), DOI10.25921/fd45-gt74 | Actual terrain, coast and bathymetry; offline resampling and documented vertical compression. |
| Natural Earth 1:10m land, lakes, rivers | [Public domain](https://www.naturalearthdata.com/about/terms-of-use/); [upstream mirror](https://github.com/nvkelso/natural-earth-vector) | Offline major river/lake rasterization and coastline masks. |
| Beck et al.2023 Köppen–Geiger, historical1991–2020 | [CC BY4.0](https://www.gloh2o.org/koppen/), DOI10.1038/s41597-023-02549-6, [data](https://doi.org/10.6084/m9.figshare.21789074) | Actual climate classes translated to vanilla natural biomes; class translation is a gameplay approximation. |
| Smithsonian GVP Volcanoes of the World | [data terms](https://volcano.si.edu/gvp_termsofuse.cfm), [official WFS](https://volcano.si.edu/database/webservices.cfm); v5.4.0, 7Aug2026, DOI10.5479/si.GVP.VOTW5-2026.5.4 | Geographic volcano points only; no photographs or copyrighted third-party imagery. Game activity labels do not predict volcanic hazards. |
| Macrostrat | [CC BY4.0 documentation](https://dev.macrostrat.org/docs/using-macrostrat), underlying map references also required | Investigate offline lithology sampling. Do not claim global geological coverage from procedural rock placement. |
| WorldClim2.1 | [Noncommercial use, redistribution requires permission](https://www.worldclim.org/about.html) | **Rejected for bundled map data.** TerraScale's use does not grant permission to redistribute it. Use the redistributable Köppen–Geiger classification instead. |

Downloads and processed files must have checksums, acquisition URLs and transformation settings in the generated Earth data manifest. Raw downloads stay in ignored `.local/earth/raw`; runtime reads local packaged maps only. Offline processing tools (NumPy, Pillow, Rasterio/GDAL, Shapely and SciPy) are build tools, not game network dependencies.

## Exact selected artifacts and modifications

- NovoAtlas: `.local/engines/novoatlas-fabric-1.9.1+26.3.x.jar`, SHA256 `DECBB0D368679CAC06E54A07726F5CCBFE966FB4E919086EB7E4173E4B40C91F`.
  **Modified build**, not an official upstream release. `third_party/patches/novoatlas-26.3-deferred-settings.patch` adds deferred registry binding to `ImageMapChunkGenerator` for 26.3 parallel preset loading. Patched corresponding source, original build scripts, LGPL3/GPL3 license texts and patch are supplied in `dist/sources`/`dist/licenses` by `scripts/Release.ps1`. The library is a separate replaceable JAR; modified LGPL library builds may replace it. Engine metadata retains upstream version; this notice identifies the modification.
- Exotic Worlds: `.local/engines/exotic_worlds-fabric-1.0.0+mc26.3.jar`, SHA256 `381895EE17B86EE6CE46FEB7E0141F72A467257D1C767CEFD04594B06EA8C881`. Unmodified pinned source build. Full required notice/PolyForm Shield terms accompany the separate dependency in `dist/licenses`. This is not a competing standalone wrapping engine.
- Primitive Survival writes its own small integration: preset selection/stamping, polar limit, Earth-only latitude sampler clamp, geography-to-existing-geology/volcano adapters and offline dataset import. No terrain/cave engine or wrapping implementation is forked into the MIT mod. The LGPL patch remains clearly separate.
- Upstream cache reuse: NovoAtlas decodes 16-bit heights into primitive arrays and RGB biomes into an O(1) local sampler. Exotic Worlds supplies canonical chunk storage, periodic vanilla noise/carvers, client seam rendering, entities/vehicles/projectiles, serialization and portal dimension scaling. It derives matching Nether/End loop spans for Earth saves; original random saves remain unwrapped.
- Build tool versions are pinned in `scripts/earth/requirements.txt`. GDAL is used through Rasterio; NumPy/SciPy perform offline resampling, masks and shoreline analysis. These Python tools are not bundled runtime libraries. No code was copied from TerraScale/Terrarium/Iris/Terra/Atlas.

## Dataset attribution and transformations

Version0.6.1 additionally derives a1024×512 shaded client atlas from the same attributed terrain/climate rasters. No additional data service or cartography dependency is used. Land elevation compression changes from exponent0.62 to0.85, with normalized land-only SciPy Gaussian rounding (sigma1.25 final raster pixels, periodic east/west, clamped north/south) before lake/river processing. Coast masks and flat lake levels remain unchanged in meaning. Original source hashes/licenses and external engine binaries are unchanged; regenerated output hashes are recorded in the packaged manifest.

NOAA NCEI ETOPO2022 v1 60s ice-surface relief (DOI10.25921/fd45-gt74) supplies elevations and bathymetry. Natural Earth 1:10m vectors are pinned to `ca96624a56bd078437bca8184e78163e5039ad19`; natural lakes and scalerank≤6 rivers are rasterized, reservoirs/canals are excluded. Lake water levels use the low shoreline (10th percentile), not submerged lake-floor elevations. River/lake channels are four blocks deep before vanilla aquifer/carver generation.

Climate source: **Beck et al., “High-resolution (1 km) Köppen-Geiger maps for 1901–2099 based on constrained CMIP6 projections,” Scientific Data 10,724 (2023)**, DOI10.1038/s41597-023-02549-6. Dataset figshare21789074 **version2/file61012822**, historical1991–2020 `koppen_geiger_0p1.tif`, [CC BY4.0](https://creativecommons.org/licenses/by/4.0/). Modified by resampling, nearest measured coastal gap fill and translation into vanilla biomes; no endorsement is implied. Full license is supplied. This pinned input is not claimed to be the latest publication revision.

Smithsonian GVP Volcanoes of the World5.4.0 (7Aug2026), DOI10.5479/si.GVP.VOTW5-2026.5.4: extracted only 1,214 geographic/name/elevation/eruption-year facts from the official WFS. No photographs, descriptions or third-party map artwork are redistributed. On-land positive-elevation sites drive existing volcanic decoration; last known eruption≥1900 is a **game rule** for active/dormant classification. Rocky vanilla mountain biomes are exposed in a small highland neighborhood at these sites. This is not a geological hazard assessment.

Coordinate projection is equirectangular, EPSG:4326; longitude east is +X, latitude south is +Z. Heights are compressed into Minecraft's build range; small islands/rivers can disappear at this resolution. Source URLs, SHA256 hashes, raster dimensions, transformations and output hashes are packaged in `data/primitive_survival/earth/manifest.json`. Import and regeneration verify the pinned input hashes. The live GVP endpoint can change: a changed response is rejected until its version/license/checksum is deliberately reviewed, rather than silently labeling newer data5.4.0. Final terrain images are8192×4096 sampled at4 blocks/pixel; the2048×1024 prototype is test-only. PNG compression and local array caches avoid world-wide block pre-generation or any map-server request during gameplay.

Macrostrat was reviewed but **not imported**. Global lithology map coverage/source attribution needs separate preparation; current Earth strata and ore bodies remain the existing seed-based procedural geology, with periodic seam handling and GVP volcanic zones. True spherical polar passage is also deferred; this release connects east/west and bounds the polar caps.


## Version0.7.0 compact Earth and art

The new `earth_small` preset uses an8192×4096 block cylinder with4096×2048 rasters (2blocks/pixel, biome-map quart scale0.5). The previous `earth` generator, rasters and32768×16384 projection remain byte-identical for saved worlds; six resource hashes (PNG bytes, JSON normalized line endings) are locked by regression tests. Source datasets and the external engine commits/licenses are unchanged.

New offline transformations: land range64+128*(elevation/9000)^0.8, land-only Gaussian rounding, local ridge retention, graded coast/lake banks, a periodic eight-unit raster slope envelope, major-river minimum width, merging climate components smaller than9pixels, and selective GVP highland minimum terraces (16block core radius,48block outer grading, preserving coast/lake masks). Compact-world volcanic zones retain a minimum48block radius and prefer the nearest actual site where overlapping cores tie. The existing volcanic decoration engine still places only surface ornaments; its rock/height/cave/water/closed-lava constraints remain. Small Earth and legacy Earth are separate outputs, never silently regenerated together. Array storage for the three packaged map modes is approximately336MiB, in addition to engine/Minecraft and client atlas memory.

New inventory sprites12 and block textures10 were generated with the image-generation tool, then mechanically exported to strict native 16×16 pixels. Original images and prompts are preserved in `art/source`, `art/block-source`, `art/redesign-0.7.json`, and `art/block-redesign-0.7.json`. Native item/bed/block geometry and APIs remain Minecraft resources; no additional external art pack or copied third-party mod code was introduced.

## Version0.7.2 summit and carcass fixes

The offline compact-Earth preprocessing now reuses the already downloaded GVP `Primary_Volcano_Type` factual field to select six mod-authored local summit profiles (stratocone, shield, caldera, complex, field, dome). Source dataset/version/checksums and engine versions/licenses are unchanged. No descriptive summaries, photographs, captions, or external source code were added. The native falling-block gravity/drag constants and Minecraft movement/collision APIs are reused for carcasses; no vanilla source file is copied into the mod. Existing random-mountain decorations and the legacy Earth terrain resources remain in place. No new dependency or runtime web request was introduced.

## Version0.7.1 generation fixes

Pole traversal is a mod-authored server-tick adapter over Minecraft's native TeleportTransition. It reflects latitude/yaw/Z velocity and shifts longitude by180 degrees for live registered entities only, leaving world-generation spawn candidates untouched. Exotic Worlds still owns east/west chunk storage and wrapping; its source/version/license are unchanged. This is an entity transition, not a seamless polar chunk renderer. Map opening now centers the existing offline map on the player; no map service or dependency was added.

The compact Earth crater replaces the former flat16-block core with a rounded6-block rim and5-block depression. A mod-authored density JSON composes the existing NovoAtlas heightmap and caves with vanilla noodle/spaghetti functions, limiting broad cheese voids in the upper32blocks while preserving deeper cave signs and native carvers. No additional external source was copied or dependency version changed. Pine placement and ore frequency remain in our Fabric features/JSON. Animal carcass appearances reuse native data-component codecs and vanilla renderers; no vanilla texture assets are copied. Generated resin is a separate transparent source mechanically exported over the unmodified original bark; provenance is art/pine-resin-0.7.1.json.

The latest compact transform protects measured lowlands and limits volcanic relief augmentation to20world blocks, with native cherry_grove patches in temperate Japanese foothills. Native cherry trees, climate animal variant data components, and the spear attack animation are reused. No additional external assets, library downloads or license changes were introduced.

## Version0.7.2 iron item art

Six new sprites (iron pickaxe/axe and four detached heads/blade) were generated with the built-in imagegen tool and exported mechanically to native 16×16/binary alpha. The last correction retains the v2 knife blade and regenerates the other five sprites as v3. All17 generation originals, prompts, selected revisions and runtime checksums are preserved in art/iron-tools-0.7.2.json, art/archive/0.7.2-drafts and art/manifest.json. Existing native iron pickaxe/axe IDs and behavior are retained through item-model references to the mod textures; no external art pack or copied native texture was added.

## Version0.7.3 iron sprite clarity

Five existing sprites (finished iron pickaxe/axe and their detached heads plus the hammer head) were regenerated using the built-in imagegen tool for clearer silhouettes and brighter steel interiors. No external asset pack, native texture, dependency or mod code was added. The existing knife-blade source/texture/model/item definition remain byte-identical. Full prompts and source hashes are in art/iron-tools-0.7.3.json; selected generation originals are in art/source and art/archive/0.7.3-generated. Previous selected originals and native textures are preserved in art/archive/0.7.2-final. Runtime exports remain exactly16×16 with binary alpha.


## Beltborne Lanterns — belt placement and sway adaptation

Belt attachment transform defaults and spring/damper motion are adapted from Shadscure / 0xCoDSnet, [Beltborne Lanterns](https://github.com/Shadscure/Beltborne-Lanterns), commit `2fc03138baba245fe241f6f3d6b8f1fde818185d`, Apache License 2.0. The complete license is bundled in `third_party/licenses/Beltborne-Lanterns-Apache-2.0.txt`. Changes for Primitive Survival: native Minecraft26.3 render states, existing bronze lamp body/handle, automatic inventory-derived synchronized display, frame interpolation, initialized yaw/teleport reset, bounded motion and per-world cleanup. No Beltborne binary is required.
