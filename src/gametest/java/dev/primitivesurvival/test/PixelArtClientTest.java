package dev.primitivesurvival.test;

import com.mojang.blaze3d.platform.NativeImage;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Resource-atlas and real rendering check; only selected by -PpixelArtClientTest. */
public final class PixelArtClientTest implements FabricClientGameTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context){
        context.runOnClient(c->{
            for(var source:net.minecraft.sounds.SoundSource.values())check(c.options.getFinalSoundSourceVolume(source)==0,"Test game audio must be muted");
            for(String category:new String[]{"item","block"}){
                var resources=c.getResourceManager().listResources("textures/"+category,id->id.getNamespace().equals("primitive_survival")&&id.getPath().endsWith(".png"));
                check(resources.size()==(category.equals("item")?161:99),"Complete native texture coverage: "+category);
                int size=category.equals("item")?32:16;
                for(var entry:resources.entrySet())try(var in=entry.getValue().open();var image=NativeImage.read(in)){
                    check(image.getWidth()==size&&image.getHeight()==size,"Actual client resource resolution: "+entry.getKey());
                }catch(java.io.IOException e){throw new AssertionError(entry.getKey().toString(),e);}
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_PIXEL_ART_CLIENT {} textures={} native={}x{}",category,resources.size(),size,size);
            }
        });
        var icons=new ArrayList<Item>();
        // Include native-ID replacements in the first real inventory page as well.
        icons.addAll(java.util.List.of(Items.COPPER_INGOT,Items.IRON_INGOT,Items.GOLD_INGOT,
            dev.primitivesurvival.metallurgy.Minerals.BRONZE_INGOT,dev.primitivesurvival.metallurgy.Minerals.BRASS_INGOT,
            dev.primitivesurvival.metallurgy.Minerals.TIN_INGOT,dev.primitivesurvival.metallurgy.Minerals.LEAD_INGOT,
            dev.primitivesurvival.metallurgy.Minerals.ZINC_INGOT,Items.NETHERITE_INGOT));
        BuiltInRegistries.ITEM.stream().filter(i->BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("primitive_survival")&&!dev.primitivesurvival.world.VanillaReplacements.removed(i)).sorted(Comparator.comparing(i->BuiltInRegistries.ITEM.getKey(i).getPath())).forEach(icons::add);
        icons.add(Items.IRON_PICKAXE);icons.add(Items.IRON_AXE);icons.add(Items.GOLD_NUGGET);icons.add(Items.WOODEN_SPEAR);icons.add(Items.IRON_SPEAR);
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Native pixel art visual check");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            for(int page=0;page*27<icons.size();page++){
                int offset=page*27;
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                    for(int i=0;i<27&&offset+i<icons.size();i++)p.getInventory().setItem(9+i,new ItemStack(icons.get(offset+i)));p.inventoryMenu.broadcastChanges();});
                context.waitTicks(8);context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(5);
                context.takeScreenshot("native32-all-mod-items-page-"+(page+1));context.setScreen(()->null);
            }
            var center=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=p.blockPosition().above(25);center.set(at);
                for(int x=-13;x<=13;x++)for(int z=-4;z<=8;z++){p.level().setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);for(int y=1;y<10;y++)p.level().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                String[] names={"chert","shale","hornfels","obsidian","quartzite","granite","basalt","limestone","sandstone","hematite_ore","copper_vein","pine_planks"};
                for(int index=0;index<names.length;index++)for(int x=0;x<3;x++)for(int y=0;y<3;y++){
                    var block=BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:"+names[index]));
                    p.level().setBlock(at.offset(-12+(index%6)*4+x,1+(index/6)*4+y,0),block.defaultBlockState(),3);
                }
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(at.getX()+.5,at.getY()+4,at.getZ()+18.5);
                p.getInventory().setItem(0,new ItemStack(ModItems.IRON_KNIFE));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(20);context.getInput().lookAt(center.get().offset(0,4,0));context.waitTicks(3);context.takeScreenshot("native16-rock-masonry-repeating-wall-iron-knife-hand");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));p.inventoryMenu.broadcastChanges();});
            context.waitTicks(12);context.takeScreenshot("native32-iron-hammer-in-hand");
            Item[] corrected={ModItems.CHERT_PEBBLE,ModItems.CHERT_FLAKE,ModItems.BOW_DRILL,Items.WOODEN_SPEAR,ModItems.FIRE_HARDENED_SPEAR,Items.IRON_PICKAXE,ModItems.IRON_PICKAXE_HEAD,
                ModItems.SAND_SEPARATOR,dev.primitivesurvival.fire.Torches.ITEM,ModItems.UNLIT_TORCH,ModItems.IRON_SAND,ModItems.PLACER_GOLD,
                ModItems.OBSIDIAN_PEBBLE,ModItems.OBSIDIAN_FLAKE,ModItems.OBSIDIAN_KNIFE,ModItems.OBSIDIAN_AXE,ModItems.OBSIDIAN_SPEAR,ModItems.STONE_SPEAR,Items.IRON_SPEAR};
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=p.blockPosition();
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)p.level().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);
                p.setGameMode(GameType.SURVIVAL);p.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);p.getInventory().clearContent();
                for(int i=0;i<corrected.length;i++)p.getInventory().setItem(9+i,new ItemStack(corrected[i]));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->!c.player.hasInfiniteMaterials());context.waitTicks(8);context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(4);
            context.runOnClient(c->check(c.gui.screen() instanceof InventoryScreen,"Comparison must use the ordinary inventory, not the creative catalog"));
            context.takeScreenshot("corrected-art-wooden-and-charred-spears-powders-torch-comparison");context.setScreen(()->null);
            Item[] held={ModItems.OBSIDIAN_AXE,ModItems.OBSIDIAN_SPEAR,Items.WOODEN_SPEAR,ModItems.FIRE_HARDENED_SPEAR,ModItems.STONE_SPEAR,Items.IRON_SPEAR};
            String[] labels={"obsidian-axe-cross-lashing","obsidian-spear-aligned-knot","slender-contrasting-wooden-spear","near-black-charred-wooden-spear","stone-spear-shared-shaft","iron-spear-shared-shaft"};
            for(int index=0;index<held.length;index++){
                Item item=held[index];world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(0,new ItemStack(item));p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getMainHandItem().is(item));context.waitTicks(20);context.takeScreenshot("corrected-art-in-hand-"+labels[index]);
            }
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_PIXEL_ART_CLIENT inventory icons={} pages={}; both iron tools rendered in hand",icons.size(),(icons.size()+26)/27);
        }
    }
}
