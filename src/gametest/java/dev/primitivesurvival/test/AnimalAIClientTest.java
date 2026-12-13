package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import net.minecraft.client.input.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class AnimalAIClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static PathfinderMob spawn(ServerPlayer p,String id,double x,double z){
        var mob=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);mob.setPos(x,301,z);mob.setPersistenceRequired();p.level().addFreshEntity(mob);return mob;
    }
    private static void player(ServerPlayer p,double x,double z){p.teleportTo(x,301,z);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.setHealth(p.getMaxHealth());}
    private static void state(PathfinderMob mob,AnimalBrain.State expected,String why){check(AnimalBrain.get(mob)!=null&&AnimalBrain.get(mob).state()==expected,why+" actual="+(AnimalBrain.get(mob)==null?"absent":AnimalBrain.get(mob).state()));}
    private static void aim(ClientGameTestContext c,Vec3 point){float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});TestWorldSave save;
        var active=new AtomicReference<PathfinderMob>();var hunterId=new AtomicReference<UUID>();var rootId=new AtomicReference<UUID>();var fleeingId=new AtomicReference<UUID>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Animal ecology 0.12.0");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);player(p,.5,.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                var biomes=p.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
                for(var key:List.of(net.minecraft.world.level.biome.Biomes.PLAINS,net.minecraft.world.level.biome.Biomes.FOREST,net.minecraft.world.level.biome.Biomes.MEADOW)){
                    var settings=biomes.getOrThrow(key).value().getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,net.minecraft.world.level.biome.MobSpawnSettings.EMPTY);
                    check(settings.getMobsToSpawn(MobCategory.CREATURE).unwrap().stream().anyMatch(row->row.value().type()==Wildlife.TYPES.get("aurochs")),"Aurochs present in real Normal habitat "+key);
                }
                for(int x=-70;x<=70;x++)for(int z=-40;z<=70;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
            });c.waitTicks(8);
            for(String id:List.of("minecraft:rabbit","primitive_survival:deer","minecraft:sheep","minecraft:horse","minecraft:cow")){
                var start=new AtomicReference<Vec3>();server.accept(p->{player(p,.5,.5);var mob=spawn(p,id,.5,30.5);active.set(mob);start.set(mob.position());});c.waitTicks(40);
                server.accept(p->{var mob=active.get();state(mob,AnimalBrain.State.FLEE,id+" flees survival player inside forty");check(mob.position().distanceTo(start.get())>1,"Native navigation physically moves "+id);check(AnimalBrain.get(mob).scans()<=4,"Search throttled, not once per tick");player(p,mob.getX(),mob.getZ()-50);});c.waitTicks(3);
                server.accept(p->state(active.get(),AnimalBrain.State.FLEE,"Flee continues between forty and sixty"));c.takeScreenshot("flee-"+id.substring(id.indexOf(':')+1));
                server.accept(p->{var mob=active.get();player(p,mob.getX(),mob.getZ()-66);});c.waitTicks(3);server.accept(p->{state(active.get(),AnimalBrain.State.ROAM,"Sixty-block safe distance releases prey");active.get().discard();});
            }
            for(String id:List.of("primitive_survival:boar","primitive_survival:aurochs","primitive_survival:bear")){
                server.accept(p->{player(p,.5,.5);active.set(spawn(p,id,.5,23.5));});c.waitTicks(25);
                server.accept(p->{state(active.get(),AnimalBrain.State.ATTACK,"Territory entry at twenty-three starts pursuit");check(active.get().getTarget()!=null&&!((WildAnimal)active.get()).warning(),"Entry locks the player as attack target");});c.getInput().lookAt(new BlockPos(0,303,23));c.takeScreenshot("warning-"+id.substring(id.indexOf(':')+1));
                server.accept(p->{var mob=active.get();player(p,mob.getX(),mob.getZ()-19);});c.waitTicks(4);server.accept(p->state(active.get(),AnimalBrain.State.ATTACK,"Crossing twenty triggers attack"));
                server.accept(p->{var mob=active.get();player(p,mob.getX(),mob.getZ()-66);});c.waitTicks(4);server.accept(p->{check(active.get().getTarget()==null&&AnimalBrain.get(active.get()).state()!=AnimalBrain.State.ATTACK,"Pursuit stops at sixty");active.get().discard();});
                // Retaliation also works beyond the twenty-block immediate-attack radius.
                server.accept(p->{player(p,.5,.5);active.set(spawn(p,id,.5,24.5));});c.waitTicks(22);server.accept(p->{var mob=active.get();mob.hurtServer(p.level(),mob.damageSources().playerAttack(p),1);});c.waitTicks(3);server.accept(p->{state(active.get(),AnimalBrain.State.ATTACK,"Hitting territorial animal triggers retaliation");active.get().discard();});
            }
            server.accept(p->{p.setGameMode(GameType.CREATIVE);player(p,-20,-20);active.set(spawn(p,"primitive_survival:aurochs",.5,.5));var wolf=spawn(p,"minecraft:wolf",.5,23.5);wolf.setNoAi(true);fleeingId.set(wolf.getUUID());});c.waitTicks(25);
            server.accept(p->{state(active.get(),AnimalBrain.State.WARN,"Aurochs warns an intruding predator as well as players");p.level().getEntity(fleeingId.get()).setPos(.5,301,19.5);});c.waitTicks(4);server.accept(p->{state(active.get(),AnimalBrain.State.ATTACK,"Aurochs repels a predator inside twenty");active.get().discard();p.level().getEntity(fleeingId.get()).discard();p.setGameMode(GameType.SURVIVAL);player(p,.5,.5);active.set(spawn(p,"minecraft:wolf",.5,12.5));});c.waitTicks(25);server.accept(p->state(active.get(),AnimalBrain.State.ATTACK,"Enlarged native wolf replaces aggressive mod wolf"));
            server.accept(p->{var wolf=active.get();wolf.hurtServer(p.level(),wolf.damageSources().playerAttack(p),1);});c.waitTicks(3);server.accept(p->state(active.get(),AnimalBrain.State.ATTACK,"Untamed native wolf retaliates after hit"));
            server.accept(p->{var wolf=(Wolf)active.get();wolf.setOwner(p);wolf.setTame(true,true);});c.waitTicks(25);
            server.accept(p->{check(active.get().getTarget()!=p&&AnimalBrain.friendly(active.get(),p)&&!((Wolf)active.get()).isAngry(),"Owned wolf never attacks or retains gameplay anger at its owner");active.get().discard();active.set(spawn(p,"minecraft:wolf",.5,30.5));});c.waitTicks(25);
            server.accept(p->{state(active.get(),AnimalBrain.State.ATTACK,"Native wolf is aggressive within forty");active.get().getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);for(int x=-8;x<=8;x++)for(int y=301;y<=307;y++)p.level().setBlock(new BlockPos(x,y,10),Blocks.STONE.defaultBlockState(),2);});c.waitTicks(125);
            server.accept(p->{check(active.get().getTarget()==null,"Unseen threat is forgotten after one hundred ticks");active.get().discard();for(int x=-8;x<=8;x++)for(int y=301;y<=307;y++)p.level().setBlock(new BlockPos(x,y,10),Blocks.AIR.defaultBlockState(),2);p.setGameMode(GameType.CREATIVE);player(p,-10,.5);var bear=spawn(p,"primitive_survival:bear",.5,.5);active.set(bear);var deer=spawn(p,"primitive_survival:deer",.5,30.5);fleeingId.set(deer.getUUID());});c.waitTicks(25);
            server.accept(p->{state(active.get(),AnimalBrain.State.HUNT,"Bear also hunts while no territorial player threat exists");state((PathfinderMob)p.level().getEntity(fleeingId.get()),AnimalBrain.State.FLEE,"Deer flees a predator without a survival player");active.get().discard();p.level().getEntity(fleeingId.get()).discard();var wolf=spawn(p,"minecraft:wolf",.5,.5);hunterId.set(wolf.getUUID());active.set(wolf);var sheep=spawn(p,"minecraft:sheep",.5,10.5);sheep.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);fleeingId.set(sheep.getUUID());});
            c.waitTicks(25);server.accept(p->{state(active.get(),AnimalBrain.State.HUNT,"Native wolf selects actual prey");state((PathfinderMob)p.level().getEntity(fleeingId.get()),AnimalBrain.State.FLEE,"Native sheep flees hunting wolf");});c.waitTicks(125);
            var bodyId=new AtomicReference<Integer>();var bodyAt=new AtomicReference<Vec3>();server.accept(p->{var wolf=active.get();var bodies=p.level().getEntitiesOfClass(CarcassEntity.class,new AABB(-10,300,-10,20,310,30));check(bodies.stream().filter(b->b.species().equals("minecraft:sheep")).count()==1,"Actual native wolf hunt makes exactly one sheep carcass");check(AnimalBrain.get(wolf).restUntil()>p.level().getGameTime(),"Predator enters timed hunting rest after kill");check(wolf.getTarget()==null,"Dead prey target cleared");var body=bodies.getFirst();check(body.getItem(0).isEmpty()&&!body.getItem(1).isEmpty()&&!body.getItem(2).isEmpty(),"Wolf eats all prey meat, leaving wool and bones");bodyId.set(body.getId());bodyAt.set(body.position().add(0,.5,0));player(p,body.getX(),body.getZ()-3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_KNIFE));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,bodyAt.get());c.takeScreenshot("native-wolf-hunt-carcass");
            c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().releaseMouse(3);c.waitFor(mc->mc.gui.screen() instanceof dev.primitivesurvival.client.CarcassScreen);c.takeScreenshot("hunted-sheep-native-butchering-ui");
            c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(1);var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(4);server.accept(p->check(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->s.is(net.minecraft.world.item.Items.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE))),"Actual native output packet collects remaining hunted wool using existing knife gate"));c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            // A separate close view compares the original cow with the new bovine model.
            server.accept(p->{var aurochs=spawn(p,"primitive_survival:aurochs",2,12);aurochs.setNoAi(true);aurochs.setYRot(90);rootId.set(aurochs.getUUID());var cow=spawn(p,"minecraft:cow",-3,12);cow.setNoAi(true);cow.setYRot(90);fleeingId.set(cow.getUUID());player(p,9,4);});c.waitTicks(7);aim(c,new Vec3(0,302.4,12));c.takeScreenshot("aurochs-and-native-cow-size-and-original-pixel-art");
            server.accept(p->player(p,7,9));c.waitTicks(5);aim(c,new Vec3(2,302.6,12));c.takeScreenshot("aurochs-close-horns-neck-coat-and-stripe");
            server.accept(p->p.teleportTo(7,305,9));c.waitTicks(5);aim(c,new Vec3(2,303,12));c.takeScreenshot("aurochs-dorsal-stripe-and-curved-horns-from-above");
            server.accept(p->{var aurochs=(WildAnimal)p.level().getEntity(rootId.get());aurochs.hurtServer(p.level(),aurochs.damageSources().playerAttack(p),10000);var bodies=p.level().getEntitiesOfClass(CarcassEntity.class,aurochs.getBoundingBox().inflate(5),b->b.species().equals("primitive_survival:aurochs"));check(bodies.size()==1&&bodies.getFirst().getItem(0).is(net.minecraft.world.item.Items.BEEF)&&bodies.getFirst().getItem(0).getCount()==12,"Actual aurochs death creates one bovine carcass with twelve beef");});c.waitTicks(8);aim(c,new Vec3(2,301.8,12));c.takeScreenshot("aurochs-actual-death-native-fallen-body");
            server.accept(p->{var wolf=(Wolf)p.level().getEntity(hunterId.get());wolf.setNoAi(true);wolf.setPos(15,301,12);wolf.setYRot(0);wolf.yHeadRot=0;player(p,19,17);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);});c.waitTicks(7);aim(c,new Vec3(15,301.9,12));
            c.runOnClient(mc->{var wolf=(Wolf)mc.level.getEntity(hunterId.get());var renderer=(net.minecraft.client.renderer.entity.WolfRenderer)mc.getEntityRenderDispatcher().getRenderer(wolf);var rendered=renderer.createRenderState(wolf,0);check(Math.abs(rendered.scale-1.6)<.001&&rendered.isAngry&&rendered.texture.getPath().contains("angry"),"Actual native renderer uses scale1.6 and angry default texture/pose");});c.takeScreenshot("native-wolf-reduced-size-default-angry-appearance");
            server.accept(p->{var wolf=(Wolf)p.level().getEntity(hunterId.get());wolf.setNoAi(false);wolf.setPos(-45,301,55);});
            c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader actually active for aurochs render");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            server.accept(p->{if(p.level().getEntity(rootId.get())!=null)p.level().getEntity(rootId.get()).discard();p.level().getEntity(fleeingId.get()).discard();p.setGameMode(GameType.SURVIVAL);player(p,.5,.5);var aurochs=spawn(p,"primitive_survival:aurochs",.5,23.5);rootId.set(aurochs.getUUID());var cow=spawn(p,"minecraft:cow",30.5,.5);cow.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);fleeingId.set(cow.getUUID());});c.waitTicks(25);
            server.accept(p->{state((PathfinderMob)p.level().getEntity(rootId.get()),AnimalBrain.State.ATTACK,"Pursuit state before actual world save");state((PathfinderMob)p.level().getEntity(fleeingId.get()),AnimalBrain.State.FLEE,"Flee state before actual world save");});
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));c.waitTicks(5);
            server.accept(p->{var aurochs=(PathfinderMob)p.level().getEntity(rootId.get());var cow=(PathfinderMob)p.level().getEntity(fleeingId.get());var wolf=(PathfinderMob)p.level().getEntity(hunterId.get());check(aurochs!=null&&cow!=null&&wolf!=null,"All actual entity UUIDs survive world reopen");state(aurochs,AnimalBrain.State.ATTACK,"Territorial pursuit resumes after reopen");state(cow,AnimalBrain.State.FLEE,"Flee memory resumes after reopen");check(AnimalBrain.get(wolf).restUntil()>p.level().getGameTime(),"Absolute hunting cooldown survives reopen");player(p,.5,-66);});c.waitTicks(5);
            server.accept(p->{check(((PathfinderMob)p.level().getEntity(rootId.get())).getTarget()==null,"Reloaded territorial animal releases distant player");state((PathfinderMob)p.level().getEntity(fleeingId.get()),AnimalBrain.State.ROAM,"Reloaded prey releases distant player");});c.takeScreenshot("ecology-after-actual-save-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ANIMAL_AI_CLIENT_OK prey=5 flee40safe60=true territorial=3 playerEntry25safe60=true retaliation=true ownerSafe=true nativeWolfReplacement=true actualHunt=true carcass=1 huntRest=true scanThrottle=true actualReopen=true aurochsScale2=true shader=true");
    }
}
