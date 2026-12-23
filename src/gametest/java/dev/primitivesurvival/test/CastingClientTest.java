package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.tribes.Tribes;
import dev.primitivesurvival.tribes.TribalMeleeGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.Facilities;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;

/** Stop the brain except for its real attack behavior, so the two sides can be sampled independently. */
public final class CastingClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static void checkBarbarianReach(ServerPlayer player, Item weapon, double limit){
        var level=player.level();
        var at=player.position();
        var npc=Tribes.TYPES.get("neanderthal").create(level,EntitySpawnReason.COMMAND);
        npc.configure(java.util.UUID.randomUUID(),"neanderthal",player.blockPosition(),false);
        npc.setNoAi(true);
        npc.setPos(at.add(0,0,limit+.01));
        npc.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));
        level.addFreshEntity(npc);
        npc.setTarget(player);
        var goal=new TribalMeleeGoal(npc);
        player.setHealth(player.getMaxHealth());
        float before=player.getHealth();
        goal.start();
        goal.tick();
        check(!npc.isWithinMeleeAttackRange(player)&&player.getHealth()==before,"Outside "+weapon);
        npc.setPos(at.add(0,0,limit-.01));
        check(npc.isWithinMeleeAttackRange(player),"Inside reach "+weapon+" at "+player.distanceTo(npc));
        goal.tick();
        check(player.getHealth()<before,"Inside damage "+weapon+" sight="+npc.hasLineOfSight(player)+" at "+player.distanceTo(npc));
        System.out.println("BARBARIAN "+weapon+" miss="+(limit+.01)+" hit="+(limit-.01)+" damage="+(before-player.getHealth()));
        goal.stop();
        npc.discard();
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(before);
    }

    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;
        var target=new AtomicReference<Piglin>();
        var approaching=new AtomicReference<ServerPlayer>();
        var lastMiss=new AtomicReference<Double>();
        var firstHit=new AtomicReference<Double>();
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((victim,source,base,amount,blocked)->{
            if(victim==target.get() && source.getEntity() instanceof ServerPlayer player)
                System.out.println("CAST player server damage distance="+player.distanceTo(victim)+" amount="+amount);
        });
        ServerTickEvents.END_SERVER_TICK.register(s->{
            var p=approaching.get();
            if(p==null||s!=p.level().getServer())return;
            var pig=target.get();
            double d=p.distanceTo(pig);
            float hp=p.getHealth();
            if(NetheriteGameTests.strike(pig,p)){
                check(p.getHealth()<hp,"Native attack must damage immediately");
                firstHit.set(d);approaching.set(null);
                System.out.println("CAST walking pig last miss="+lastMiss.get()+" first damage="+d);
            }else lastMiss.set(d);
        });
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Casting and reach");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{
                p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                for(int x=-4;x<=4;x++)for(int z=-4;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                p.teleportTo(.5,301,.5);
                p.setItemInHand(InteractionHand.MAIN_HAND,RecipeLessons.NETHERITE.tablet());p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(16);c.getInput().lookAt(0,0);c.waitTicks(4);c.getInput().pressMouse(3);
            c.waitFor(mc->mc.gui.screen()!=null);
            c.waitTicks(6);c.takeScreenshot("casting-piglin-tablet");
            c.runOnClient(mc->mc.gui.setScreen(null));
            server.accept(p->{
                check(RecipeKnowledge.hasLesson(p,RecipeLessons.NETHERITE),"Gold lesson learned");
                NetheriteGameTests.checkWhetstone(p);
                System.out.println("CAST Netherite book and manual whetstone rejection OK");
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
                p.inventoryMenu.broadcastChanges();
                var pig=EntityTypes.PIGLIN.create(p.level(),EntitySpawnReason.COMMAND);
                pig.setNoAi(true);pig.setBaby(false);pig.setImmuneToZombification(true);pig.setPos(.5,301,4.81);pig.setYRot(180);
                pig.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
                p.level().addFreshEntity(pig);target.set(pig);
            });
            c.waitTicks(28);
            for(double d:new double[]{4.31,4.29}){
                server.accept(p->target.get().setPos(.5,301,.5+d));
                c.waitTicks(14);
                c.runOnClient(mc->check((mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Piglin)==(d<4.30),"Actual crosshair at "+d+" "+mc.hitResult));
                c.getInput().pressMouse(1);c.waitTicks(6);
                server.accept(p->{var pig=target.get();System.out.println("CAST stationary player d="+d+" hp="+pig.getHealth());
                    check((pig.getHealth()<pig.getMaxHealth())==(d<4.30),"Actual player attack "+d);});
            }
            c.getInput().lookAt(-45,0);
            for(double d:new double[]{4.44,4.41}){
                server.accept(p->{
                    var pig=target.get();
                    pig.setHealth(pig.getMaxHealth());
                    pig.setDeltaMovement(Vec3.ZERO);
                    pig.setPos(.5+d/Math.sqrt(2),301,.5+d/Math.sqrt(2));
                    check(pig.isWithinMeleeAttackRange(p)==(d<4.42),"Diagonal piglin reach "+d);
                });
                c.waitTicks(18);
                c.runOnClient(mc->check((mc.hitResult instanceof EntityHitResult hit&&hit.getEntity() instanceof Piglin)==(d<4.42),"Diagonal aim "+d));
                c.getInput().pressMouse(1);c.waitTicks(6);
                server.accept(p->{
                    var pig=target.get();
                    System.out.println("CAST diagonal d="+d+" hp="+pig.getHealth());
                    check((pig.getHealth()<pig.getMaxHealth())==(d<4.42),"Diagonal player attack "+d);
                });
            }
            server.accept(p->{var pig=target.get();pig.setHealth(pig.getMaxHealth());pig.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                pig.setPos(.5,301,6.5);});
            c.waitTicks(30);c.getInput().lookAt(0,0);c.waitTicks(4);
            c.getInput().holdKey(o->o.keyUp);
            c.waitFor(mc->mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Piglin);
            c.runOnClient(mc->System.out.println("CAST walking player first crosshair="+mc.player.distanceTo(((EntityHitResult)mc.hitResult).getEntity())));
            c.waitTicks(1);
            c.getInput().pressMouse(1);c.waitTicks(1);c.getInput().releaseKey(o->o.keyUp);c.waitTicks(6);
            server.accept(p->{var pig=target.get();check(pig.getHealth()<pig.getMaxHealth(),"Walking player actually hit "+p.position()+" vs "+pig.position()+" hp="+pig.getHealth());
                pig.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);pig.setPos(.5,301,6.5);p.teleportTo(.5,301,.5);});
            c.waitTicks(22);c.getInput().lookAt(0,0);c.waitTicks(4);
            server.accept(approaching::set);
            c.getInput().holdKey(o->o.keyUp);
            world.getServer().waitFor(s->firstHit.get()!=null);
            c.getInput().releaseKey(o->o.keyUp);
            check(lastMiss.get()>4.30 && firstHit.get()<=4.301 && firstHit.get()>4.0,"Walking boundary");
            server.accept(p->target.get().discard());
            c.waitTicks(24);
            server.accept(p->checkBarbarianReach(p,ModItems.STONE_AXE,3.5));
            c.waitTicks(30);
            server.accept(p->checkBarbarianReach(p,ModItems.STONE_SPEAR,4.5));
            server.accept(p->{
                var hammer=new ItemStack(ModItems.NETHERITE_HAMMER);
                hammer.setDamageValue(6543);
                p.getInventory().setItem(29,hammer);
                var loaded=new ItemStack(dev.primitivesurvival.combat.Javelins.ITEMS.get("netherite"));
                var spear=new ItemStack(Items.NETHERITE_SPEAR);
                spear.setDamageValue(421);
                dev.primitivesurvival.combat.Javelins.load(loaded,spear);
                p.getInventory().setItem(30,loaded);
            });
        }finally{approaching.set(null);target.set(null);}
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                check(RecipeKnowledge.hasLesson(p,RecipeLessons.NETHERITE),"Lesson survived world reload");
                var hammer=p.getInventory().getItem(29);
                var spear=dev.primitivesurvival.combat.Javelins.payload(p.getInventory().getItem(30));
                check(hammer.getMaxDamage()==7500 && hammer.getDamageValue()==6543,"Hammer after disk reload");
                check(spear.getMaxDamage()==750 && spear.getDamageValue()==421,"Javelin after disk reload");
                var pos=p.blockPosition().east();
                p.level().setBlock(pos,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
                p.level().getBlockState(pos).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
            });
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen && InventoryRecipeBook.get(screen).hasCatalog());
            c.runOnClient(mc->{
                try{
                    var field=InventoryRecipeBook.class.getDeclaredField("recipes");
                    field.setAccessible(true);
                    var rows=(com.google.gson.JsonArray)field.get(InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()));
                    long count=rows.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject)
                        .filter(row->row.has("blaze_fuel") && row.get("id").getAsString().matches("primitive_survival:netherite_(scrap|ingot)")).count();
                    check(count==2,"Both fuel-marked casting rows reach client after reload, got "+count);
                    System.out.println("CAST reloaded lesson, both cards received");
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}
            });
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(5);
            Consumer<Consumer<ServerPlayer>> equip=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            equip.accept(p->{
                p.teleportTo(.5,301,.5);
                p.getInventory().clearContent();
                p.getInventory().setSelectedSlot(0);
                var items=java.util.List.of(Items.NETHERITE_SPEAR,Items.NETHERITE_PICKAXE,Items.NETHERITE_SHOVEL,
                    Items.NETHERITE_AXE,ModItems.NETHERITE_HAMMER,ModItems.NETHERITE_KNIFE,
                    MetalWeapons.ITEMS.get("netherite_longsword"),ModItems.IRON_KNIFE,Items.NETHERITE_INGOT);
                for(int i=0;i<items.size();i++)p.getInventory().setItem(i,new ItemStack(items.get(i)));
                int slot=9;
                for(String id:java.util.List.of("netherite_axe_head","netherite_pickaxe_head","netherite_hammer_head",
                        "netherite_shovel_head","netherite_knife_blade","iron_spear_head","netherite_spear_head","bronze_spear_head",
                        "netherite_plate","iron_greaves")){
                    p.getInventory().setItem(slot++,new ItemStack(RecipeCatalog.item("primitive_survival:"+id)));
                }
                for(var piece:java.util.List.of(Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS))
                    p.getInventory().setItem(slot++,new ItemStack(piece));
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.NETHERITE_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(12);
            c.getInput().lookAt(0,0);
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            c.waitTicks(8);
            c.takeScreenshot("netherite-equipped");
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitTicks(8);
            c.runOnClient(mc->{
                String name=new ItemStack(Items.NETHERITE_LEGGINGS).getHoverName().getString();
                check(name.equals("네더라이트 각반"),"Netherite greaves label: "+name);
            });
            c.takeScreenshot("netherite-inventory");
            c.runOnClient(mc->mc.player.closeContainer());
            equip.accept(p->{
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.ITEMS.get("netherite_longsword")));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(47);
            c.takeScreenshot("netherite-front");
            equip.accept(p->{
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.NETHERITE_LEGGINGS));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(10);
            c.takeScreenshot("netherite-greaves-label");
            equip.accept(p->{
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(RecipeCatalog.item("primitive_survival:meteoric_iron_helmet")));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(RecipeCatalog.item("primitive_survival:meteoric_iron_chestplate")));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(RecipeCatalog.item("primitive_survival:meteoric_iron_greaves")));
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RecipeCatalog.item("primitive_survival:meteoric_iron_longsword")));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(47);
            c.takeScreenshot("meteor-front");
            equip.accept(p->{
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RecipeCatalog.item("primitive_survival:iron_longsword")));
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(RecipeCatalog.item("primitive_survival:iron_greaves")));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(47);
            c.takeScreenshot("iron-matched-greaves");
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            equip.accept(p->{
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.NETHERITE_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS,ItemStack.EMPTY);
                p.inventoryMenu.broadcastChanges();
                var w=p.level().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
                for(int x=2;x<=14;x++)for(int z=3;z<20;z++)
                    w.setBlock(new BlockPos(x,147,z),((x+z)%3==0?Blocks.SHROOMLIGHT:Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState(),3);
                p.teleportTo(w,8.5,148,8.5,java.util.Set.of(),0,8,true);
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==net.minecraft.world.level.Level.NETHER && mc.gui.overlay()==null,900);
            world.getConnection().waitForChunksRender();
            equip.accept(p->{
                var w=p.level();
                for(int i=0;i<4;i++){
                    var mob=(i%2==0?EntityTypes.PIGLIN:EntityTypes.PIGLIN_BRUTE).create(w,EntitySpawnReason.COMMAND);
                    mob.setPos(5.8+i*1.8,148,13.5);
                    mob.setImmuneToZombification(true);
                    mob.setBaby(false);
                    mob.setNoAi(true);
                    mob.setPersistenceRequired();
                    mob.setYRot(180);mob.setYBodyRot(180);mob.setYHeadRot(180);
                    mob.setItemSlot(EquipmentSlot.LEGS,new ItemStack(i<2?
                        RecipeCatalog.item("primitive_survival:gold_greaves"):Items.NETHERITE_LEGGINGS));
                    check(w.addFreshEntity(mob),"Spawn "+mob.getType());
                }
            });
            c.getInput().lookAt(0,8);
            c.waitTicks(14);
            c.runOnClient(mc->Metal324GameTests.verifyEquipment());
            c.runOnClient(mc->check(mc.player.getArmorValue()==20,"Full first armor row"));
            c.runOnClient(mc->{
                var pigs=mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.piglin.AbstractPiglin.class,mc.player.getBoundingBox().inflate(9));
                check(pigs.size()==4,"Four visible subjects: "+pigs);
            });
            c.takeScreenshot("armor-20");
            for(int amount:new int[]{21,24}){
                equip.accept(p->{
                    p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(amount==21?
                        RecipeCatalog.item("primitive_survival:gold_greaves"):Items.NETHERITE_LEGGINGS));
                    p.inventoryMenu.broadcastChanges();
                });
                c.waitTicks(12);
                c.runOnClient(mc->check(mc.player.getArmorValue()==amount,"Overflow armor "+amount));
                c.takeScreenshot("armor-"+amount);
            }
        }
    }
}
