package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.WildAnimalRenderer;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Actual creative eggs, species art, natural population rules, movement, hunting and save/reopen. */
public final class WildlifeRevisionClientTest implements FabricClientGameTest {
    private static final List<String> SPECIES=List.of("deer","boar","bear","aurochs","mouflon");
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void player(ServerPlayer p,double x,double z){p.teleportTo(x,301,z);p.setDeltaMovement(Vec3.ZERO);p.getAbilities().flying=false;p.onUpdateAbilities();}
    private static PathfinderMob spawn(ServerPlayer p,String id,double x,double z){var a=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);a.setPos(x,301,z);a.setPersistenceRequired();p.level().addFreshEntity(a);return a;}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave saved;var display=new ArrayList<UUID>();var domestic=new ArrayList<UUID>();var survivor=new AtomicReference<UUID>();var wolfId=new AtomicReference<UUID>();var corpseId=new AtomicReference<UUID>();var active=new AtomicReference<PathfinderMob>();
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Wildlife art and ecology 0.13.0");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            saved=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{
                p.setGameMode(GameType.CREATIVE);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                var biomes=p.level().registryAccess().lookupOrThrow(Registries.BIOME);
                for(var biome:biomes)for(var category:MobCategory.values()){
                    var rows=biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,MobSpawnSettings.EMPTY).getMobsToSpawn(category).unwrap();
                    check(rows.stream().noneMatch(row->Wildlife.domestic(row.value().type())),"All actual Normal biome tables exclude pig/cow/sheep");
                }
                for(var key:List.of(Biomes.MEADOW,Biomes.WINDSWEPT_HILLS,Biomes.WINDSWEPT_FOREST)){
                    var rows=biomes.getOrThrow(key).value().getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,MobSpawnSettings.EMPTY).getMobsToSpawn(MobCategory.CREATURE).unwrap();
                    check(rows.stream().anyMatch(row->row.value().type()==Wildlife.TYPES.get("mouflon")),"Mouflon herd exists in actual Normal mountain habitat "+key);
                }
                check(p.level().getEntitiesOfClass(Animal.class,new AABB(-256,-64,-256,256,320,256),a->Wildlife.domestic(a.getType())).isEmpty(),"New world's loaded natural population has no domestic livestock");
                for(int x=-30;x<=52;x++)for(int z=-25;z<=45;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);player(p,0,0);
            });c.waitTicks(8);
            c.runOnClient(mc->{try{
                var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var iris=api.getMethod("getInstance").invoke(null);
                check(Boolean.TRUE.equals(api.getMethod("isShaderPackInUse").invoke(iris)),"Actual inspection uses a running shader pack");
                check(Boolean.FALSE.equals(Class.forName("net.irisshaders.iris.Iris").getMethod("isFallback").invoke(null)),"Iris is rendering without fallback");
            }catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            c.setScreen(()->new CreativeModeInventoryScreen(Minecraft.getInstance().player,Minecraft.getInstance().level.enabledFeatures(),true));c.waitTicks(4);
            c.runOnClient(mc->{var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));((FabricCreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(tab);for(var egg:Wildlife.EGGS.values())check(tab.getDisplayItems().stream().anyMatch(stack->stack.is(egg)),"Native creative tab contains every mod animal egg");});
            c.getInput().scroll(-100);c.waitTicks(4);c.takeScreenshot("creative-mod-tab-five-wildlife-spawn-eggs");c.runOnClient(mc->((FabricCreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(CreativeModeTabs.getDefaultTab()));c.setScreen(()->null);
            for(int i=0;i<SPECIES.size();i++){
                String species=SPECIES.get(i);double x=i*8;
                server.accept(p->{player(p,x+.5,2);p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Wildlife.EGGS.get(species)));p.inventoryMenu.broadcastChanges();});c.waitTicks(7);aim(c,new Vec3(x+.5,301,6.5));
                c.getInput().holdMouse(3);c.waitTicks(2);c.getInput().releaseMouse(3);c.waitTicks(4);
                server.accept(p->{var matches=p.level().getEntitiesOfClass(WildAnimal.class,new AABB(x-3,300,3,x+4,307,10),a->a.species().equals(species));check(matches.size()==1,"Real right mouse egg creates exactly one "+species);var a=matches.getFirst();a.setNoAi(true);a.setPos(x+.5,301,6.5);a.setYRot(0);a.setYBodyRot(0);a.setYHeadRot(0);a.setPersistenceRequired();display.add(a.getUUID());p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);player(p,x+(species.equals("aurochs")?4:2.5),species.equals("aurochs")?11.5:9.7);});c.waitTicks(7);
                aim(c,new Vec3(x+.5,302,6.5));c.takeScreenshot(species+"-adult-three-quarter-model-and-coat");
                c.runOnClient(mc->{var a=(WildAnimal)mc.level.getEntity(display.getLast());var r=(WildAnimalRenderer)mc.getEntityRenderDispatcher().getRenderer(a);var state=r.createRenderState(a,0);check(Math.abs(state.scale-Wildlife.modelScale(species)*(species.equals("bear")?Wildlife.GRIZZLY_SCALE:1))<.001,"Adult rendered scale matches requested size "+species);check(r.getTextureLocation(state).getPath().equals("textures/entity/"+species+".png"),"Actual species has distinct original atlas");});
                server.accept(p->player(p,x+(species.equals("aurochs")?5.5:species.equals("bear")?4.3:3.5),6.5));c.waitTicks(4);aim(c,new Vec3(x+.5,302,6.5));c.takeScreenshot(species+"-side-silhouette");
                server.accept(p->{var a=(WildAnimal)p.level().getEntity(display.getLast());a.setBaby(true);});c.waitTicks(4);
                c.runOnClient(mc->{var a=(WildAnimal)mc.level.getEntity(display.getLast());var r=(WildAnimalRenderer)mc.getEntityRenderDispatcher().getRenderer(a);var state=r.createRenderState(a,0);check(Math.abs(state.scale-Wildlife.modelScale(species)*(species.equals("bear")?Wildlife.GRIZZLY_SCALE:1)*.5)<.001,"Calf physical and rendered scale halve together "+species);});
                c.takeScreenshot(species+"-calf-no-oversized-adult-horns");server.accept(p->((WildAnimal)p.level().getEntity(display.getLast())).setBaby(false));
            }
            server.accept(p->{var grizzly=(WildAnimal)p.level().getEntity(display.get(2));grizzly.setPos(0,301,16);grizzly.setYRot(0);grizzly.setYBodyRot(0);grizzly.setYHeadRot(0);var polar=spawn(p,"minecraft:polar_bear",0,21);polar.setNoAi(true);polar.setYRot(0);polar.setYBodyRot(0);polar.setYHeadRot(0);display.add(polar.getUUID());check(Math.abs(grizzly.getBbWidth()-1.68)<.001&&Math.abs(polar.getBbWidth()-1.89)<.001,"Each bear uses its own larger physical dimensions");player(p,8,18.5);});c.waitTicks(6);aim(c,new Vec3(0,302.2,18.5));c.takeScreenshot("grizzly-and-native-polar-bear-size-shoulder-hump-and-paws");
            server.accept(p->{for(var id:display){var a=p.level().getEntity(id);if(a!=null)a.discard();}display.clear();var wolf=(Wolf)spawn(p,"minecraft:wolf",0,8);wolf.setNoAi(true);wolfId.set(wolf.getUUID());player(p,4,4);});c.waitTicks(6);aim(c,new Vec3(0,301.7,8));
            c.runOnClient(mc->{var wolf=(Wolf)mc.level.getEntity(wolfId.get());var r=(net.minecraft.client.renderer.entity.WolfRenderer)mc.getEntityRenderDispatcher().getRenderer(wolf);check(Math.abs(r.createRenderState(wolf,0).scale-1.6)<.001&&wolf.getTexture().getPath().contains("angry"),"Native angry wolf is exactly twenty percent smaller than prior scale2");});c.takeScreenshot("native-wolf-reduced-to-scale-1-6-angry-appearance");server.accept(p->p.level().getEntity(wolfId.get()).discard());
            var start=new AtomicReference<Vec3>();server.accept(p->{p.setGameMode(GameType.SURVIVAL);player(p,.5,.5);var a=spawn(p,"primitive_survival:mouflon",.5,30.5);active.set(a);start.set(a.position());});c.waitTicks(40);
            server.accept(p->{var a=active.get();check(AnimalBrain.get(a).state()==AnimalBrain.State.FLEE&&a.position().distanceTo(start.get())>1,"New mouflon actually flees nearby survival player using native navigation");player(p,a.getX(),a.getZ()-50);});c.waitTicks(3);server.accept(p->check(AnimalBrain.get(active.get()).state()==AnimalBrain.State.FLEE,"Mouflon keeps fleeing between forty and sixty"));c.takeScreenshot("mouflon-actual-flee-navigation");server.accept(p->{var a=active.get();player(p,a.getX(),a.getZ()-66);});c.waitTicks(4);server.accept(p->{check(AnimalBrain.get(active.get()).state()==AnimalBrain.State.ROAM,"Safe distance releases mouflon");active.get().discard();p.setGameMode(GameType.CREATIVE);player(p,-12,0);var wolf=spawn(p,"minecraft:wolf",.5,.5);wolfId.set(wolf.getUUID());var prey=spawn(p,"primitive_survival:mouflon",.5,10.5);prey.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);});c.waitTicks(25);
            server.accept(p->{var wolf=(Wolf)p.level().getEntity(wolfId.get());check(AnimalBrain.get(wolf).state()==AnimalBrain.State.HUNT&&AnimalBrain.get(wolf).focus() instanceof WildAnimal prey&&prey.species().equals("mouflon"),"Native wolf selects the new species as an actual HUNT target");});
            c.waitFor(mc->!mc.level.getEntitiesOfClass(CarcassEntity.class,new AABB(-10,300,-10,15,307,35),b->b.species().equals("primitive_survival:mouflon")).isEmpty(),600);
            server.accept(p->{var bodies=p.level().getEntitiesOfClass(CarcassEntity.class,new AABB(-10,300,-10,15,307,35),b->b.species().equals("primitive_survival:mouflon"));check(bodies.size()==1&&bodies.getFirst().getItem(0).isEmpty()&&bodies.getFirst().getItem(1).is(Items.WOOL.pick(DyeColor.BROWN)),"Real native wolf hunts mouflon, consumes meat and leaves brown wool and bones");corpseId.set(bodies.getFirst().getUUID());((Mob)p.level().getEntity(wolfId.get())).setNoAi(true);player(p,5,7);});c.waitTicks(6);aim(c,new Vec3(.5,301.4,10.5));c.takeScreenshot("wolf-hunted-mouflon-actual-fallen-model");
            server.accept(p->{var a=spawn(p,"primitive_survival:mouflon",15,15);a.setNoAi(true);a.setHealth(13);a.setCustomName(net.minecraft.network.chat.Component.literal("Saved mouflon"));survivor.set(a.getUUID());for(String type:List.of("pig","cow","sheep")){var domesticAnimal=spawn(p,"minecraft:"+type,15+domestic.size()*4,24);domesticAnimal.setNoAi(true);domestic.add(domesticAnimal.getUUID());}var wolf=(Wolf)p.level().getEntity(wolfId.get());wolf.getAttribute(Attributes.SCALE).setBaseValue(2);});
        }
        try(var world=saved.open()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(WildAnimal)p.level().getEntity(survivor.get());check(a!=null&&a.getHealth()==13&&a.species().equals("mouflon")&&a.hasCustomName(),"New species retains UUID, name, health and visual after actual reopen");for(var id:domestic)check(p.level().getEntity(id) instanceof Animal,"Existing domestic animals survive reload despite natural spawn ban");var wolf=(Wolf)p.level().getEntity(wolfId.get());check(wolf!=null&&Math.abs(wolf.getScale()-1.6)<.001&&Math.abs(wolf.getBbHeight()-1.36)<.001,"Previously saved scale2 migrates to1.6 with actual collision refreshed");var body=(CarcassEntity)p.level().getEntity(corpseId.get());check(body!=null&&body.getItem(0).isEmpty()&&body.getItem(1).getCount()==2,"Hunted mouflon corpse resources remain correct on reopen");player(p,20,12);});c.waitTicks(8);aim(c,new Vec3(15,301.8,15));c.takeScreenshot("mouflon-and-preserved-domestic-livestock-after-actual-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_WILDLIFE_REVISION_CLIENT_OK naturalDomesticSpawns=0 eggsActualMouse=5 speciesVisuals=5 calfScale=true bearCollisionScales=true wolfScale=1.6 mouflonActualFlee=true wolfHuntMouflon=true actualReopen=true existingLivestockPreserved=true");
    }
}
