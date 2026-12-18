package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;

public final class Book318ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void inspect(ClientGameTestContext c,boolean visited){
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen s&&InventoryRecipeBook.get(s).hasCatalog());
        c.runOnClient(mc->{
            var rows=new HashMap<String,JsonObject>();
            for(var value:PlateArmorClientTest.catalog((InventoryScreen)mc.gui.screen())){
                var r=value.getAsJsonObject();
                rows.put(r.get("id").getAsString(),r);
            }
            for(String wood:List.of("crimson","warped")){
                check(rows.containsKey(P+wood+"_door")==visited,"Door "+wood);
                check(rows.containsKey(P+"crimson_stem_trough")==visited,"Trough card");
                for(String main:List.of("oak_planks","records/oak_record_shelf")){
                    var r=rows.get(P+main);
                    check(r.getAsJsonArray("book_requirements").toString().contains(wood+"_")==visited,"Variant "+main);
                }
                for(String id:List.of("bed","bellows","shield","chest","bow_drill")){
                    var r=rows.get(P+id);
                    var recipe=RecipeCatalog.resolve(id,r,true);
                    boolean shown=RecipeLayout.cells(r,0,recipe.materials()).stream()
                        .anyMatch(cell->RecipeBookPresentation.ingredientChoices(r,cell.slot()).contains("minecraft:"+wood+"_planks"));
                    check(shown==visited,"Plank tag "+id+" "+wood);
                }
            }
        });
    }
    private static void search(ClientGameTestContext c,String key){
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElseThrow().setValue(Component.translatable(key).getString()));
    }
    private static void craftWood(net.minecraft.server.level.ServerPlayer p,String wood,String card,
                                  String expected,ItemStack... materials){
        p.getInventory().clearContent();
        p.inventoryMenu.getCraftSlots().clearContent();
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        p.getInventory().add(new ItemStack(Items.IRON_AXE));
        p.getInventory().add(new ItemStack(ModItems.STONE_HAMMER));
        for(var material:materials)p.getInventory().add(material);
        String status=HandCrafting.select(p,P+card);
        check(status.isEmpty(),"Failed to load "+wood+" "+card+" "+status);
        String selected=HandCrafting.selected(p);
        check(selected.contains(wood),"Wrong wood "+selected);
        check(HandCrafting.craft(p,selected,1,Map.of(),false).equals("crafted:1")
            &&p.inventoryMenu.getCarried().is(RecipeCatalog.item(expected)),"Wrong result "+expected);
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
    }
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Nether wood discovery");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
            });
            inspect(c,false);
            search(c,"primitive.recipe.paint");
            c.clickScreenButton(Component.translatable("primitive.recipe.paint").getString());
            c.waitTicks(5);
            for(int i=0;i<11;i++){c.takeScreenshot("pigment-cycle-"+i);c.waitTicks(19);}
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(4);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();var w=p.level();
                var base=p.blockPosition().atY(150);var at=base.offset(1,1,0);
                for(int x=0;x<4;x++)for(int y=0;y<5;y++)w.setBlockAndUpdate(base.offset(x,y,0),
                    x==0||x==3||y==0||y==4?Blocks.OBSIDIAN.defaultBlockState():Blocks.AIR.defaultBlockState());
                PortalShape.findEmptyPortalShape(w,at,Direction.Axis.X).orElseThrow().createPortalBlocks(w);
                p.setPos(Vec3.atBottomCenterOf(at));p.setPortalCooldown();
                p.teleport(((NetherPortalBlock)Blocks.NETHER_PORTAL).getPortalDestination(w,p,at));
                check(p.level().dimension()==Level.NETHER,"Nether entry");
                for(String wood:List.of("crimson","warped")){
                    var row=RecipeKnowledge.bookRow(p,P+"kiln_logs",P+"kiln_logs");
                    check(RecipeBookPresentation.ingredientChoices(row,4).contains("minecraft:"+wood+"_stem"),"Charcoal "+wood);
                }
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.NETHER&&mc.gui.overlay()==null,900);
            inspect(c,true);
            search(c,"primitive.recipe.log_trough");
            c.clickScreenButton(Component.translatable("primitive.recipe.log_trough").getString());
            c.waitTicks(5);c.takeScreenshot("nether-trough");c.waitTicks(20);c.takeScreenshot("nether-trough-other");
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                for(String wood:List.of("crimson","warped")){
                    var stem=RecipeCatalog.item("minecraft:"+wood+"_stem");
                    var planks=RecipeCatalog.item("minecraft:"+wood+"_planks");
                    craftWood(p,wood,"oak_planks","minecraft:"+wood+"_planks",new ItemStack(stem));
                    craftWood(p,wood,"crimson_stem_trough",P+wood+"_stem_trough",new ItemStack(stem));
                    craftWood(p,wood,wood+"_door","minecraft:"+wood+"_door",new ItemStack(stem,2),new ItemStack(ModItems.METAL_NAIL,4));
                    craftWood(p,wood,wood+"_door","minecraft:"+wood+"_door",new ItemStack(planks,6),new ItemStack(ModItems.METAL_NAIL,4));
                    craftWood(p,wood,"records/oak_record_shelf",P+wood+"_record_shelf",new ItemStack(planks,6),new ItemStack(ModItems.METAL_NAIL,2));
                }
                p.teleportTo(s.overworld(),.5,151,.5,Set.of(),0,0,true);
                p.level().setBlockAndUpdate(p.blockPosition().below(),Blocks.STONE.defaultBlockState());
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.OVERWORLD&&mc.gui.overlay()==null,900);
            inspect(c,true);
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            save=world.getWorldSave();
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            inspect(c,true);
            c.runOnClient(mc->mc.player.closeContainer());
        }
        PrimitiveSurvival.LOGGER.info("BOOK318_NETHER_OK pre-entry, arrival, return, reopen");
    }
}
