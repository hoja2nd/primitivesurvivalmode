package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.equipment.BraceletGems;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.metallurgy.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;

public final class Book318ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void checkBraceletRows() {
        var model=dev.primitivesurvival.client.GreekUpperArmorModels.create(EquipmentSlot.FEET);
        var heights=new TreeSet<Integer>();
        model.leftArm.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
            for(var face:cube.polygons)for(var v:face.vertices()){
                heights.add(Math.round(v.y()*2));
            }
        });
        check(heights.equals(Set.of(-3,1,3)),"Three rows centered on wrist");
        PrimitiveSurvival.LOGGER.info("BAND324_OK three rows centered on wrist");
    }

    private static void checkGreaveTies() {
        var model=dev.primitivesurvival.client.GreekUpperArmorModels.create(EquipmentSlot.LEGS);
        var ends=new ArrayList<org.joml.Vector3f>();
        var tabs=new ArrayList<net.minecraft.world.phys.AABB>();
        model.root().visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
            if(!path.contains("greave"))return;
            var lo=new org.joml.Vector3f(Float.POSITIVE_INFINITY);
            var hi=new org.joml.Vector3f(Float.NEGATIVE_INFINITY);
            boolean tie=path.endsWith("_tie");
            for(var face:cube.polygons)for(var v:face.vertices()){
                var xyz=pose.pose().transformPosition(new org.joml.Vector3f(v.worldX(),v.worldY(),v.worldZ())).mul(16);
                lo.min(xyz);hi.max(xyz);
                if(tie)ends.add(xyz);
            }
            if(!tie && hi.z>2.7f)tabs.add(new net.minecraft.world.phys.AABB(lo.x,lo.y,lo.z,hi.x,hi.y,hi.z));
            if(tie || hi.z>2.7f)check(lo.x>.03f || hi.x<-.03f,"Fastener crosses leg centerline");
            if(tie)check(path.endsWith("inner_tie") ? hi.z<2.46f : lo.z>2.50f,"Tie depth separation");
        });
        check(tabs.size()==8 && ends.size()==96,"Four ties and eight fasteners");
        for(var v:ends)check(tabs.stream().anyMatch(tab->tab.deflate(.04).contains(v.x,v.y,v.z)),
            "Strap end must be buried inside a fastener "+v);
    }

    private static void inspect(ClientGameTestContext c,int stage){
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen s&&InventoryRecipeBook.get(s).hasCatalog());
        c.runOnClient(mc->{
            var rows=new HashMap<String,JsonObject>();
            for(var value:PlateArmorClientTest.catalog((InventoryScreen)mc.gui.screen())){
                var r=value.getAsJsonObject();
                rows.put(r.get("id").getAsString(),r);
            }
            var bottle = rows.get(P+"fire_bottle");
            check(!rows.containsKey(P+"fire_bottle_fat") && !rows.containsKey(P+"nether_flask")
                && bottle.getAsJsonArray("book_requirements").size()==(stage>=2?3:2), "One bottle card");
            check(rows.containsKey(P+"blaze_powder")==(stage>=1), "Blaze rod discovery");
            check(rows.containsKey(P+"ender_eye")==(stage>=2), "Both eye materials");
            var brews = rows.get(P+"brewing/infuse_chili").getAsJsonArray("book_requirements");
            check(brews.toString().contains("nether_wart")==(stage>=2), "Wart infusion");
            check(rows.containsKey(P+"brewing/ultimate")==(stage==3 || stage==-1), "Ultimate has its own discovery gate "+stage);
            if (stage>=2) check(brews.get(1).getAsJsonObject().get("book_id").getAsString().equals(P+"brewing/nether_wart"),"Wart shown second");
            for(String wood:List.of("crimson","warped")){
                boolean stem = stage>=2 || stage==1 && wood.equals("warped");
                boolean plank = stage>=2;
                check(rows.containsKey(P+wood+"_door")==stem,"Door "+wood);
                check(rows.containsKey(P+"crimson_stem_trough")==(stage>=1),"Trough card");
                if (stage==1) check(!rows.get(P+"crimson_stem_trough").getAsJsonArray("book_requirements")
                    .toString().contains("crimson_stem"), "Warped first");
                for(String main:List.of("oak_planks","records/oak_record_shelf")){
                    var r=rows.get(P+main);
                    check(r.getAsJsonArray("book_requirements").toString().contains(wood+"_")==(main.equals("oak_planks")?stem:plank),"Variant "+main);
                }
                for(String id:List.of("bed","bellows","shield","chest","bow_drill")){
                    var r=rows.get(P+id);
                    var recipe=RecipeCatalog.resolve(id,r,true);
                    boolean shown=RecipeLayout.cells(r,0,recipe.materials()).stream()
                        .anyMatch(cell->RecipeBookPresentation.ingredientChoices(r,cell.slot()).contains("minecraft:"+wood+"_planks"));
                    check(shown==plank,"Plank tag "+id+" "+wood);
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
        var reload = new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc -> {
            mc.options.languageCode = "ko_kr";
            mc.getLanguageManager().setSelected("ko_kr");
            reload.set(mc.reloadResourcePacks());
        });
        c.waitFor(mc -> reload.get().isDone() && mc.gui.overlay()==null);
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Nether wood discovery");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
            });
            inspect(c,0);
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
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.NETHER&&mc.gui.overlay()==null,900);
            inspect(c,0);
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.getInventory().add(new ItemStack(Items.WARPED_STEM));
                p.getInventory().add(new ItemStack(Items.BLAZE_ROD));
                p.getInventory().add(new ItemStack(Items.BLAZE_POWDER));
            });
            inspect(c,1);
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.getInventory().clearContent();
                for (var item : List.of(Items.ENDER_PEARL,Items.NETHER_WART,Items.CRIMSON_STEM,Items.CRIMSON_PLANKS,Items.WARPED_PLANKS))
                    p.getInventory().add(new ItemStack(item));
                RecipeKnowledge.learn(p, RecipeLessons.NETHER_FLASK);
                RecipeKnowledge.discover(p);
                for(String wood:List.of("crimson","warped")){
                    var row=RecipeKnowledge.bookRow(p,P+"kiln_logs",P+"kiln_logs");
                    check(RecipeBookPresentation.ingredientChoices(row,4).contains("minecraft:"+wood+"_stem"),"Charcoal "+wood);
                }
            });
            inspect(c,2);
            search(c,"primitive.recipe.infusion");
            c.clickScreenButton(Component.translatable("primitive.recipe.infusion").getString());
            c.waitTicks(4);
            c.takeScreenshot("bracelet-slot-empty");
            c.waitTicks(20);c.takeScreenshot("wart-infusion");
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                var row=RecipeCatalog.all().get(P+"brewing/ultimate");
                for(var mat:row.getAsJsonArray("materials"))
                    p.getInventory().add(new ItemStack(RecipeCatalog.item(mat.getAsJsonObject().get("item").getAsString())));
                RecipeKnowledge.discover(p);
            });
            inspect(c,3);
            search(c,"item.primitive_survival.ultimate_potion");
            c.clickScreenButton(Component.translatable("item.primitive_survival.ultimate_potion").getString());
            c.waitTicks(5);c.takeScreenshot("ultimate-seven");
            search(c,"item.primitive_survival.fire_bottle");
            c.clickScreenButton(Component.translatable("item.primitive_survival.fire_bottle").getString());
            c.waitTicks(5);
            for(int i=0;i<3;i++){c.takeScreenshot("bottles-"+i);c.waitTicks(20);}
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
                var grid=p.inventoryMenu.getCraftSlots();
                grid.setItem(0,new ItemStack(Items.DIAMOND));
                grid.setItem(3,new ItemStack(Items.EMERALD,2));
                grid.setItem(4,new ItemStack(ModItems.GOLD_BRACELET));
                grid.setItem(5,new ItemStack(Items.LAPIS_LAZULI,4));
                grid.setItem(6,new ItemStack(Items.DIAMOND,4));
                grid.setItem(7,new ItemStack(Items.EMERALD,4));
                grid.setItem(8,new ItemStack(Items.AMETHYST_SHARD));
                RecipeKnowledge.discover(p);
                HandCrafting.refresh(p);
                check(BraceletGems.stones(p.inventoryMenu.getResultSlot().getItem()).size()==16,"Multi-gem preview");
                check(HandCrafting.craft(p,P+"bracelet_gems",1,Map.of(),false).equals("crafted:1"),"Inlay");
                p.getInventory().setItem(0,p.inventoryMenu.getCarried());
                p.inventoryMenu.setCarried(ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(RecipeCatalog.item(P+"bronze_greaves")));
                p.inventoryMenu.quickMoveStack(p,36);
                check(p.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GOLD_BRACELET), "Equipped bracelet");
                p.teleportTo(s.overworld(),.5,301,.5,Set.of(),0,0,true);
                p.level().setBlockAndUpdate(p.blockPosition().below(),Blocks.STONE.defaultBlockState());
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.OVERWORLD&&mc.gui.overlay()==null,900);
            inspect(c,3);
            c.waitFor(mc->mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GOLD_BRACELET));
            c.takeScreenshot("bracelet-equipped");
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            save=world.getWorldSave();
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            inspect(c,3);
            c.waitFor(mc->mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GOLD_BRACELET));
            c.runOnClient(mc->{
                check(BraceletGems.stones(mc.player.getItemBySlot(EquipmentSlot.FEET)).equals(
                    List.of("minecraft:diamond","minecraft:emerald","minecraft:emerald",
                        "minecraft:lapis_lazuli","minecraft:lapis_lazuli","minecraft:lapis_lazuli","minecraft:lapis_lazuli",
                        "minecraft:diamond","minecraft:diamond","minecraft:diamond","minecraft:diamond",
                        "minecraft:emerald","minecraft:emerald","minecraft:emerald","minecraft:emerald",
                        "minecraft:amethyst_shard")),"Saved gem order");
                check(mc.player.getItemBySlot(EquipmentSlot.LEGS).is(RecipeCatalog.item(P+"bronze_greaves")),"Saved bronze greaves");
            });
            c.takeScreenshot("bracelet-equipped");
            for(String metal:List.of("brass","iron","gold","meteoric_iron","meteoric_iron_etched")){
                world.getServer().runOnServer(s->{
                    var p=world.getConnection().getServerPlayer();
                    var pair=new ItemStack(RecipeCatalog.item(P+metal.replace("_etched","")+"_greaves"));
                    p.setItemSlot(EquipmentSlot.LEGS,metal.endsWith("_etched")?MeteoricFinish.finish(pair):pair);
                    p.inventoryMenu.broadcastChanges();
                });
                c.waitTicks(8);
                c.takeScreenshot("greaves-"+metal);
            }
            System.out.println("GEMS321_OK ordered gem setting and greaves reloaded");
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(5);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(RecipeCatalog.item(P+"bronze_greaves")));
                p.inventoryMenu.broadcastChanges();
            });
            c.runOnClient(mc->{
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.options.fov().set(54);
            });
            c.getInput().lookAt(0,2);
            c.waitTicks(8);
            c.takeScreenshot("laced-greaves-back");
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            c.getInput().lookAt(0,-2);
            c.waitTicks(8);
            c.takeScreenshot("laced-greaves-front");
            c.runOnClient(mc->{
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(30);
                var model=new net.minecraft.client.player.RemotePlayer(mc.level,
                    new com.mojang.authlib.GameProfile(UUID.randomUUID(),"LaceTest"));
                model.setId(900322);
                model.setPos(mc.player.position().add(0,1.2,2));
                model.setNoGravity(true);
                model.setItemSlot(EquipmentSlot.LEGS,mc.player.getItemBySlot(EquipmentSlot.LEGS).copy());
                mc.level.addEntity(model);
            });
            c.getInput().lookAt(0,0);
            c.waitTicks(6);
            c.takeScreenshot("laced-greaves-detail");
            c.runOnClient(mc->{checkGreaveTies();checkBraceletRows();});
            for(int angle:new int[]{-45,30,60}){
                c.runOnClient(mc->{
                    var model=(net.minecraft.client.player.RemotePlayer)mc.level.getEntity(900322);
                    model.setYRot(angle);model.setYBodyRot(angle);model.setYHeadRot(angle);
                });
                c.waitTicks(5);
                c.takeScreenshot("greave-knots-"+angle);
            }
            for(int frame=0;frame<8;frame++){
                c.runOnClient(mc->{
                    var model=mc.level.getEntity(900322);
                    model.setPos(model.position().add(.055,0,.03));
                });
                c.waitTicks(1);
                if(frame==3||frame==7)c.takeScreenshot("greave-motion-"+frame);
            }
            PrimitiveSurvival.LOGGER.info("KNOTS323_OK buried endpoints and separated crossings");
            for(int count:new int[]{0,1,4,5,8,12,16}){
                c.runOnClient(mc->{
                    var model=(net.minecraft.client.player.RemotePlayer)mc.level.getEntity(900322);
                    double offset=switch(count){case 5,8->-.38;case 12,16->0;default->.38;};
                    model.setPos(mc.player.position().add(offset,.90,1.55));
                    int yaw=switch(count){case 5,8->0;case 12->-90;case 16->90;default->180;};
                    model.setYRot(yaw);model.setYBodyRot(yaw);model.setYHeadRot(yaw);
                    var band=mc.player.getItemBySlot(EquipmentSlot.FEET).copy();
                    if(count==0)band.remove(ModComponents.BRACELET_GEMS);
                    else band.set(ModComponents.BRACELET_GEMS,List.copyOf(BraceletGems.stones(band).subList(0,count)));
                    check(!band.hasFoil(),"The gold band itself must not have glint");
                    model.setItemSlot(EquipmentSlot.FEET,band);
                });
                c.waitTicks(10);
                if(count==16){
                    // Swing the left wrist out from behind the torso to see the inner face.
                    c.runOnClient(mc->{
                        var model=(net.minecraft.client.player.RemotePlayer)mc.level.getEntity(900322);
                        model.setPos(mc.player.position().add(-.48,.42,2.1));
                        model.swing(InteractionHand.OFF_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
                    });
                    c.waitTicks(2);
                    c.takeScreenshot("bracelet-inner");
                    c.waitTicks(1);
                }
                c.takeScreenshot("bracelet-pixels-"+count);
                if(count==4){
                    c.waitTicks(8);
                    c.takeScreenshot("bracelet-glint");
                    c.runOnClient(mc->{
                        var model=(net.minecraft.client.player.RemotePlayer)mc.level.getEntity(900322);
                        var band=mc.player.getItemBySlot(EquipmentSlot.FEET).copy();
                        band.set(ModComponents.BRACELET_GEMS,List.of(P+"rough_ruby",P+"rough_garnet",P+"rough_ruby",P+"rough_garnet"));
                        model.setItemSlot(EquipmentSlot.FEET,band);
                    });
                    c.waitTicks(6);
                    c.takeScreenshot("bracelet-ruby-garnet");
                    c.waitTicks(8);
                    c.takeScreenshot("bracelet-ruby-garnet-glint");
                    for(String gem:List.of("quartz","diamond")){
                        c.runOnClient(mc->{
                            var model=(net.minecraft.client.player.RemotePlayer)mc.level.getEntity(900322);
                            var band=mc.player.getItemBySlot(EquipmentSlot.FEET).copy();
                            band.set(ModComponents.BRACELET_GEMS,Collections.nCopies(4,"minecraft:"+gem));
                            model.setItemSlot(EquipmentSlot.FEET,band);
                        });
                        c.waitTicks(6);
                        c.takeScreenshot("bracelet-"+gem);
                        c.waitTicks(8);
                        c.takeScreenshot("bracelet-"+gem+"-glint");
                    }
                }
            }
            c.runOnClient(mc->{
                mc.level.removeEntity(900322,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                mc.options.fov().set(70);
            });
            c.waitTicks(4);
            for (int type : new int[]{Facilities.SMALL, Facilities.LARGE}) {
                var at = new BlockPos(0,301,2);
                world.getServer().runOnServer(s -> {
                    var p = world.getConnection().getServerPlayer();
                    var w = p.level();
                    w.setBlockAndUpdate(at, Facilities.BLOCKS[type].defaultBlockState());
                    var f = (FacilityBlockEntity)w.getBlockEntity(at);
                    f.setItem(FacilityBlockEntity.FUEL, new ItemStack(ModItems.KINDLING,3));
                    var torch = new ItemStack(Torches.ITEM);
                    Torches.start(torch);
                    p.setItemInHand(InteractionHand.MAIN_HAND, type==Facilities.SMALL ? ItemStack.EMPTY : new ItemStack(Items.STICK));
                    p.setItemInHand(InteractionHand.OFF_HAND,torch);
                    p.inventoryMenu.broadcastChanges();
                });
                c.waitFor(mc -> mc.level.getBlockState(at).is(Facilities.BLOCKS[type]) && Torches.is(mc.player.getOffhandItem()));
                c.runOnClient(mc -> mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at).add(0,0,-.5),Direction.NORTH,at,false)));
                c.waitTicks(7);
                world.getServer().runOnServer(s -> {
                    var p = world.getConnection().getServerPlayer();
                    var f = (FacilityBlockEntity)p.level().getBlockEntity(at);
                    check(f.burn>0 && f.getItem(FacilityBlockEntity.FUEL).getCount()==2
                        && p.containerMenu==p.inventoryMenu && Torches.is(p.getOffhandItem()),"Offhand torch "+type);
                    p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));
                    p.getInventory().setItem(2,new ItemStack(Items.GOLD_NUGGET,8));
                    p.inventoryMenu.broadcastChanges();
                    p.openMenu(f);
                });
                c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen && InventoryRecipeBook.get(screen).hasCatalog());
                search(c,"item.primitive_survival.gold_bracelet");
                c.clickScreenButton(Component.translatable("item.primitive_survival.gold_bracelet").getString());
                c.waitTicks(8);
                c.takeScreenshot("bracelet-hearth-"+type);
                world.getServer().runOnServer(s -> {
                    var p=world.getConnection().getServerPlayer();
                    var f=(FacilityBlockEntity)p.level().getBlockEntity(at);
                    check(f.selected.equals(P+"gold_bracelet") && f.progress>0, "Real bracelet selection "+type);
                    for(int i=0;i<9;i++) check(f.getItem(i).getCount()==(f.large()?(i==4?0:1):(i==4?8:0)), "Hearth placement "+i);
                });
                if(type==Facilities.LARGE){
                    world.getServer().runOnServer(s->{
                        var p=world.getConnection().getServerPlayer();
                        p.getInventory().setItem(3,new ItemStack(RecipeCatalog.item(P+"bronze_plate"),4));
                        p.getInventory().setItem(4,new ItemStack(Items.LEAD,2));
                        p.inventoryMenu.broadcastChanges();
                    });
                    c.waitTicks(5);
                    search(c,"primitive.recipe.greaves");
                    c.clickScreenButton(Component.translatable("primitive.recipe.greaves").getString());
                    c.waitTicks(8);
                    c.takeScreenshot("laced-greaves-recipe");
                    world.getServer().runOnServer(s->{
                        var p=world.getConnection().getServerPlayer();
                        var f=(FacilityBlockEntity)p.level().getBlockEntity(at);
                        check(f.selected.equals(P+"bronze_greaves") && f.progress>0,"Heating greaves");
                        for(int i=0;i<9;i++)check(i>=6 ? f.getItem(i).isEmpty() :
                            f.getItem(i).getCount()==1 && f.getItem(i).is(i%3==1?Items.LEAD:RecipeCatalog.item(P+"bronze_plate")),
                            "Greaves placement "+i);
                    });
                    PrimitiveSurvival.LOGGER.info("LACES322_OK rear and front views, large hearth autofill");
                }
                c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            }
            PrimitiveSurvival.LOGGER.info("BOOK319_OFFHAND_OK both hearths");
        }
        try (var world = c.worldBuilder().adjustSettings(ui ->
                PrimitiveDifficultyClient.select(ui,PrimitiveDifficulty.Choice.PRIMITIVE)).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                check(PrimitiveDifficulty.realistic(p.level()), "Fresh Primitive world");
                check(RecipeKnowledge.bookVisible(p,P+"brewing/ultimate"), "Six herbs require no Nether discovery");
                check(!RecipeKnowledge.hasLesson(p,RecipeLessons.NETHER_FLASK), "No lesson from the previous world");
            });
            inspect(c,-1);
            c.runOnClient(mc->mc.player.closeContainer());
            PrimitiveSurvival.LOGGER.info("BRACELET320_OK bracelet save and discovery");
            PrimitiveSurvival.LOGGER.info("BOOK319_PRIMITIVE_OK six herbs, two bottle layouts, no leaked knowledge");
        }
        PrimitiveSurvival.LOGGER.info("BOOK319_NETHER_OK arrival hidden, warped first, ingredients, bottles, return, reopen");
    }
}
