# Editable model sources

`blocks/*.json` are Minecraft Java Block/Item models, directly importable in Blockbench. Their texture names resolve to `src/main/resources/assets/primitive_survival/textures`. The kiln has clay shoulders, the bloomery has a chimney, and the forge has an open stone hearth. Lit models replace only the opening texture.

`entities/*.geo.json` are Blockbench-compatible Bedrock geometry reference exports for four cuboid animals and three humanoid tribe roles, with their 64×64 native-density UV atlases alongside. Animal references include eyes, snout, ears, antler tips, tusks and tails. Runtime animation and rendering use `WildAnimalRenderer.java` and the native humanoid model in `TribeRenderer.java`; editing an exported reference does not automatically replace those Java models. Regenerate the reference files with `scripts/Export-EntityModels.ps1`.

Item icons and each block tile are exactly **16×16** pixels. Entity atlases combine multiple native-density faces and therefore retain their 64×64 UV layout. No high-resolution replacement is used. `Compile-ItemArt.ps1` and `Compile-BlockArt.ps1` export without smoothing and with binary alpha. `Test-Art.ps1` rejects inconsistent runtime tiles.
