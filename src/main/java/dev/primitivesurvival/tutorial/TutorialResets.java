package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.combat.Sharpening;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.MolarReputation;
import java.util.*;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.resources.Identifier;

/** Rebuild only the authored room/course. Reset items are persistent tools, not consumables. */
public final class TutorialResets {
    private static final String GENERATION="primitive_tutorial_generation_";
    public static ItemStack tool(boolean all){
        var stack=new ItemStack(all?Items.CLOCK:Items.RECOVERY_COMPASS);var data=new CompoundTag();data.putString("PrimitiveTutorialReset",all?"all":"room");stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(all?"튜토리얼 전체 리셋":"현재 방 리셋"));
        stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("우클릭하여 사용"),Component.literal(all?"모든 방·진행·소지품을 처음으로 복구":"현재 방·목표·시작 소지품을 복구"))));return stack;
    }
    private static String kind(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getStringOr("PrimitiveTutorialReset","");}
    public static void ensure(ServerPlayer p){for(boolean all:new boolean[]{false,true})if(TutorialNature.owned(p).stream().noneMatch(s->kind(s).equals(all?"all":"room"))){var stack=tool(all);int slot=all?8:7;if(p.getInventory().getItem(slot).isEmpty()){p.getInventory().setItem(slot,stack);stack=ItemStack.EMPTY;}else p.getInventory().add(stack);if(!MaterialPouch.insert(MaterialPouch.get(p),stack))p.drop(stack,false,net.minecraft.util.Prediction.SERVER_ONLY);}p.inventoryMenu.broadcastChanges();}
    public static void initialize(){
        UseItemCallback.EVENT.register((p,world,hand)->use(p,hand));
        UseBlockCallback.EVENT.register((p,world,hand,hit)->use(p,hand));
    }
    private static InteractionResult use(net.minecraft.world.entity.player.Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);String action=kind(stack);if(action.isEmpty())return InteractionResult.PASS;
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(!TutorialRooms.modern(p.level())||p.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        int room=action.equals("all")?-1:Math.clamp((int)Math.floor(p.getX()/24),0,5);reset(p,room);
        p.getCooldowns().addCooldown(tool(false),20);p.getCooldowns().addCooldown(tool(true),20);return InteractionResult.SUCCESS;
    }
    public static int role(Entity e){if(e.entityTags().contains(TutorialNature.CHICKEN))return 2;if(e.entityTags().contains(TutorialFinale.BARBARIAN))return 4;if(e.entityTags().contains(TutorialFinale.RESIDENT)||e.entityTags().contains(TutorialFinale.MERCHANT))return 5;return -1;}
    public static void mark(Entity e,int room,net.minecraft.server.level.ServerLevel world){e.addTag(GENERATION+TutorialRooms.generation(world,room));}
    public static boolean stale(Entity e,net.minecraft.server.level.ServerLevel world){int room=role(e);if(room<0)return false;String tag=e.entityTags().stream().filter(t->t.startsWith(GENERATION)).findFirst().orElse(GENERATION+0);return !tag.equals(GENERATION+TutorialRooms.generation(world,room));}
    public static void reset(ServerPlayer player,int room){
        var world=player.level();if(!TutorialRooms.modern(world))return;if(room<0)for(var p:java.util.List.copyOf(world.players()))p.closeContainer();else player.closeContainer();
        var remove=new ArrayList<Entity>();
        for(var e:world.getAllEntities()){
            if(e instanceof ServerPlayer)continue;int role=role(e);boolean inside=e.getX()>=0&&e.getX()<(room<0?157:144)&&Math.abs(e.getZ())<8;
            if(role>=0&&(room<0||role==room)||inside&&(room<0||(int)e.getX()/24==room)&&(e instanceof ItemEntity||e instanceof CarcassEntity||e instanceof net.minecraft.world.entity.item.PrimedTnt||e instanceof net.minecraft.world.entity.item.FallingBlockEntity))remove.add(e);
            else if(room==4&&e instanceof CarcassEntity body&&body.species().equals("primitive_survival:neanderthal"))remove.add(e);
        }remove.forEach(Entity::discard);
        for(int cx=0;cx<9;cx++)for(int cz=-1;cz<=0;cz++)for(var be:java.util.List.copyOf(world.getChunk(cx,cz).getBlockEntities().values())){
            var at=be.getBlockPos();if(at.getX()>=0&&at.getX()<144&&Math.abs(at.getZ())<8&&(room<0||at.getX()/24==room)&&be instanceof net.minecraft.world.Container contents)contents.clearContent();
        }
        TutorialRooms.resetProgress(world,room);TutorialLayout.build(world,room);
        var spill=new java.util.ArrayList<Entity>();for(var e:world.getAllEntities())if(e instanceof ItemEntity&&e.getX()>=0&&e.getX()<(room<0?157:144)&&Math.abs(e.getZ())<8&&(room<0||(int)e.getX()/24==room))spill.add(e);spill.forEach(Entity::discard);
        if(room<0){for(var p:List.copyOf(world.players()))restart(p,0);}else restart(player,room);
    }
    private static void give(ServerPlayer p,Item item,int count){p.getInventory().add(new ItemStack(item,count));}
    private static void restart(ServerPlayer p,int room){
        p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);p.clearFire();p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.resetFallDistance();
        p.getInventory().setItem(7,tool(false));p.getInventory().setItem(8,tool(true));
        if(room>0){give(p,ModItems.STONE_KNIFE,1);give(p,ModItems.STONE_AXE,1);var hammer=new ItemStack(ModItems.STONE_HAMMER);hammer.set(DataComponents.MAX_DAMAGE,160);hammer.set(ModComponents.STONE_MATERIAL,"basalt");p.getInventory().add(hammer);}
        if(room==1){give(p,Items.OAK_LOG,1);give(p,ModItems.STONE_PEBBLE,1);}
        if(room>1){var torch=new ItemStack(Torches.ITEM);Torches.start(torch);p.getInventory().add(torch);give(p,ModItems.BOW_DRILL,1);give(p,Items.OAK_PLANKS,1);}
        if(room>=4){give(p,ModItems.IRON_HAMMER,1);p.getInventory().add(Sharpening.finish(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("primitive_survival:iron_longsword")))));}
        p.setAttached(MolarReputation.TYPE,room>=5?1L:0L);p.teleportTo(p.level(),room*24+3.5,TutorialLessons.Y,.5,java.util.Set.of(),-90,0,true);p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(0));
    }
}
