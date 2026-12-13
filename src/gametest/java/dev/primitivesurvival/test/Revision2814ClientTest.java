package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.*;
public final class Revision2814ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static final List<Item> GEMS=List.of(Minerals.ROUGH_RUBY,Minerals.ROUGH_SAPPHIRE,Minerals.ROUGH_GARNET,Minerals.ROUGH_OPAL,Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.QUARTZ,Items.LAPIS_LAZULI);
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void inventory(ClientGameTestContext c){c.getInput().pressKey(o->o.keyInventory);c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen);c.waitTicks(4);}
    private static void clickTooth(ClientGameTestContext c,int button,boolean shift){c.runOnClient(mc->{var slot=mc.player.containerMenu.getSlot(CorpseInventoryMenu.TOOTH_CELL);var screen=(ContainerScreenAccessor)mc.gui.screen();var event=new MouseButtonEvent(screen.primitive$getLeft()+slot.x+8,screen.primitive$getTop()+slot.y+8,new MouseButtonInfo(button,shift?1:0));check(event.hasShiftDown()==shift,"Native event carries real Shift modifier");mc.gui.screen().mouseClicked(event,false);mc.gui.screen().mouseReleased(event);});c.waitTicks(5);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var plan=Pen2814GameTests.plan(new BlockPos(0,301,0),"woodland",42);var id=new AtomicReference<UUID>();var animalIds=new ArrayList<UUID>();var claimed=new ArrayList<UUID>();var body=new AtomicReference<CarcassEntity>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Stepped pens, small gems and molar clicks2814");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();java.util.function.Consumer<java.util.function.Consumer<net.minecraft.server.level.ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(var e:plan.terrain.entrySet()){var v=e.getKey().split(",");p.level().setBlock(new BlockPos(Integer.parseInt(v[0]),e.getValue()-1,Integer.parseInt(v[1])),Blocks.STONE.defaultBlockState(),2);}var piece=new CampPiece(plan);id.set(piece.id(p.level()));var box=piece.getBoundingBox();for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)piece.postProcess(p.level(),p.level().structureManager(),p.level().getChunkSource().getGenerator(),RandomSource.create(1),new BoundingBox(x*16,280,z*16,x*16+15,319,z*16+15),new ChunkPos(x,z),plan.home);
                var marker=(CampStandard.Marker)p.level().getBlockEntity(plan.marker());CampLedger.get(p.level()).generated(id.get(),p.level(),plan.marker(),plan.culture,marker.sites);CampLife.loaded(p.level(),marker);for(var n:p.level().getEntitiesOfClass(TribeNpc.class,new AABB(plan.home).inflate(40)))n.setNoAi(true);Pen2814GameTests.verify(plan,p.level()::getBlockState);
                var pen=PenNavigation.pen(id.get(),CampLedger.get(p.level()).get(id.get()));int i=0;for(var type:List.of(EntityTypes.COW,EntityTypes.SHEEP,EntityTypes.PIG,EntityTypes.CHICKEN,EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){var a=(Animal)type.create(p.level(),EntitySpawnReason.STRUCTURE);a.setPos(Vec3.atBottomCenterOf(plan.at(13+i%3,0,-2+i/3)));a.setPersistenceRequired();if(a instanceof AbstractHorse horse)horse.setTamed(true);CampLivestock.assign(a,id.get(),pen.centre());p.level().addFreshEntity(a);animalIds.add(a.getUUID());i++;}
                var view=plan.flatAt(5,7,10);p.teleportTo(view.getX()+.5,view.getY(),view.getZ()+.5);p.getAbilities().flying=true;p.onUpdateAbilities();
            });
            c.waitTicks(10);c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));c.getInput().lookAt(plan.at(10,1,0));c.waitTicks(4);c.takeScreenshot("2814-one-step-dip-two-rails-flat-one-rail");
            server.accept(p->{p.getAbilities().flying=true;p.onUpdateAbilities();var gate=plan.at(14,0,5);p.level().setBlock(gate,p.level().getBlockState(gate).setValue(FenceGateBlock.OPEN,true),3);});
            for(int sample=0;sample<12;sample++){c.waitTicks(20);server.accept(p->{var pen=PenNavigation.pen(id.get(),CampLedger.get(p.level()).get(id.get()));for(var uuid:animalIds){var a=(Animal)p.level().getEntity(uuid);check(a!=null&&pen.horizontal(a.getX(),a.getZ(),-.5),"Eight live livestock species remain inside the stepped pen");a.push(-.35,0,0);}Pen2814GameTests.verify(plan,at->{var state=p.level().getBlockState(at);return state.getBlock() instanceof FenceGateBlock?state.setValue(FenceGateBlock.OPEN,false):state;});});}
            c.takeScreenshot("2814-eight-species-stay-in-stepped-open-pen");
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,2.5);p.getInventory().clearContent();for(int i=0;i<9;i++)p.getInventory().setItem(9+i,new ItemStack(GEMS.get(i)));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);inventory(c);c.takeScreenshot("2814-smaller-nine-gems-sharp-one-pixel-contours");close(c);
            var crits=new java.util.concurrent.atomic.AtomicInteger();net.minecraft.client.sounds.SoundEventListener listener=(sound,event,range)->{if(sound.getIdentifier().toString().equals("minecraft:entity.player.attack.crit"))crits.incrementAndGet();};c.runOnClient(mc->mc.getSoundManager().addListener(listener));
            for(int i=0;i<3;i++){final int index=i;server.accept(p->{body.set(Mercenary288Cases.kill(Mercenary288Cases.npc(p.level(),true,p.getX()+1,p.getY(),p.getZ())));claimed.add(body.get().getUUID());body.get().interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);});c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.waitTicks(4);
                if(i==0){clickTooth(c,3,true);server.accept(p->check(MolarReputation.count(p)==0&&body.get().toothAvailable(),"Shift-right without hammer cannot claim or spend"));check(crits.get()==0,"Rejected extraction is silent");server.accept(p->{p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->((CorpseInventoryMenu)mc.player.containerMenu).hasHammer());}
                clickTooth(c,i==0?1:3,i==2);c.waitFor(mc->MolarReputation.count(mc.player)==index+1&&!((CorpseInventoryMenu)mc.player.containerMenu).hasTooth());server.accept(p->check(!body.get().toothAvailable()&&p.getInventory().getItem(0).getDamageValue()==index+1,"Each native left/right/Shift-right click wears the hammer and claims once"));check(crits.get()==index+1,"Exactly one native critical-hit sound arrives per successful extraction");clickTooth(c,3,true);server.accept(p->check(MolarReputation.count(p)==index+1&&p.getInventory().getItem(0).getDamageValue()==index+1,"Repeated native clicks cannot award twice"));check(crits.get()==index+1,"Repeated clicks cannot replay the extraction sound");c.takeScreenshot("2814-molar-"+(i==0?"left":i==1?"right":"shift-right")+"-claims-once");close(c);
            }
            c.runOnClient(mc->mc.getSoundManager().removeListener(listener));
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<?>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone());inventory(c);c.takeScreenshot("2814-resource-reload-keeps-small-gems-and-bound-x3");close(c);
            if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual shader enabled");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();Pen2814GameTests.verify(plan,p.level()::getBlockState);check(MolarReputation.count(p)==3&&p.getInventory().getItem(0).getDamageValue()==3,"Real player.dat reopen preserves bound count and hammer wear");for(var uuid:claimed)check(!((CarcassEntity)p.level().getEntity(uuid)).toothAvailable(),"Real corpse NBT keeps every click claim");for(var uuid:animalIds)check(id.get().equals(CampLivestock.owner(p.level().getEntity(uuid))),"Actual disk reopen keeps livestock ownership");});inventory(c);c.takeScreenshot("2814-disk-reopen-keeps-rails-small-gems-and-three-claims");close(c);}
        PrimitiveSurvival.LOGGER.info("REVISION2814_CLIENT_OK actualCrossChunkPiece=true oneStepOnlyTwoHigh=true species8Containment240ticks=true mouseLeftRightShiftRight=true noHammerDenied=true oneWearEach=true duplicateDenied=true exactNativeCriticalSoundPerSuccess=true gems9=true resourceReload=true realDiskReopen=true");
    }
}
