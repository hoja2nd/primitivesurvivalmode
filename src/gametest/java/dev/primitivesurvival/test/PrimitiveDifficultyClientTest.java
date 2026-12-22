package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.Choice;
import dev.primitivesurvival.entities.AnimalBrain;
import java.util.*;
import java.nio.file.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.difficulty.EraContent;
import dev.primitivesurvival.dimensions.NetherFlask;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

/** Native difficulty widgets/packets, ordinary hunger, vanilla armadillo ticks and actual disk reopen. */
public final class PrimitiveDifficultyClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void command(ClientGameTestContext c,String text){c.runOnClient(mc->mc.player.connection.sendCommand(text));c.waitTicks(5);}
    private static void clickDifficulty(ClientGameTestContext c){c.runOnClient(mc->{var screen=mc.gui.screen();var b=PrimitiveDifficultyClient.buttons(screen).getFirst();var e=new MouseButtonEvent(b.getX()+b.getWidth()/2,b.getY()+10,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});}
    private static void options(ClientGameTestContext c){c.setScreen(()->new WorldOptionsScreen(null,net.minecraft.client.Minecraft.getInstance().level));c.waitTicks(3);}
    private static String tooltip(CycleButton<?> button){
        try{
            var field=net.minecraft.client.gui.components.AbstractWidget.class.getDeclaredField("tooltip");
            field.setAccessible(true);var holder=field.get(button);
            field=holder.getClass().getDeclaredField("tooltip");field.setAccessible(true);var tooltip=field.get(holder);
            field=tooltip.getClass().getDeclaredField("message");field.setAccessible(true);
            return ((net.minecraft.network.chat.Component)field.get(tooltip)).getString();
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
    }

    private static void primitiveWorld(ServerPlayer player){
        var level=player.level();
        var server=level.getServer();
        check(PrimitiveDifficulty.realistic(level)&&!player.canUsePortal(false),"Existing portals blocked");
        for(var dimension:List.of(Level.NETHER,Level.END)){
            var target=server.getLevel(dimension);
            check(!player.teleportTo(target,0,80,0,Set.of(),0,0,true)&&player.level()==level,"Survival travel blocked "+dimension);
        }
        check(level.findNearestMapStructure(net.minecraft.tags.StructureTags.EYE_OF_ENDER_LOCATED,BlockPos.ZERO,100,false)==null,"No eye target");
        var spot=player.blockPosition().offset(2,0,0);
        var frame=Blocks.END_PORTAL_FRAME.defaultBlockState();
        level.setBlock(spot,frame,3);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(spot),net.minecraft.core.Direction.UP,spot,false);
        for(var hand:InteractionHand.values()){
            var eye=new ItemStack(Items.ENDER_EYE,2);
            player.setItemInHand(hand,eye);
            check(player.gameMode.useItemOn(player,level,eye,hand,hit)==InteractionResult.FAIL&&eye.getCount()==2&&level.getBlockState(spot)==frame,"End portal blocked");
        }
        level.setBlock(spot,Blocks.SOUL_SAND.defaultBlockState(),3);
        check(!net.minecraft.world.level.block.BaseFireBlock.getState(level,spot.above()).is(Blocks.SOUL_FIRE),"No soul fire");
        level.removeBlock(spot,false);
        for(var block:List.of(Blocks.NETHERRACK,Blocks.REDSTONE_ORE,Blocks.DEEPSLATE_REDSTONE_ORE,Blocks.SOUL_SAND)){
            var loot=net.minecraft.world.level.block.Block.getDrops(block.defaultBlockState(),level,spot,null,player,new ItemStack(Items.IRON_PICKAXE));
            check(loot.isEmpty(),"No forbidden block loot "+loot);
        }
        var start=level.getChunk(107,48);
        check(start.getAllStarts().keySet().stream().noneMatch(s->s instanceof net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure),"Seed 42 has no stronghold start");
        for(var at:List.of(new BlockPos(-18,-53,-16),new BlockPos(-99,1,-124))){
            var chunk=level.getChunkAt(at);
            for(var section:chunk.getSections())check(!section.maybeHas(state->state.is(Blocks.REDSTONE_ORE)||state.is(Blocks.DEEPSLATE_REDSTONE_ORE)),"Redstone absent "+at);
        }
        var plan=new CampPlan(BlockPos.ZERO,"pale",42,false).forWorld(level);
        var sites=plan.sites().places();
        check(!sites.containsKey("laboratory_portal")&&sites.keySet().containsAll(List.of("laboratory_research","laboratory_spirit_still","laboratory_distiller","laboratory_goods")),"Research preserved");
        check(plan.blocks().values().stream().noneMatch(state->state.is(Blocks.ENCHANTING_TABLE)||state.is(dev.primitivesurvival.world.Geology.ROCKS.get("obsidian"))),"No research frame");
        int sixHerbStock=0;
        for(int i=1;i<=128;i++){
            var seller=Tribes.TYPES.get("pale_tribesman").create(level,EntitySpawnReason.COMMAND);
            seller.setUUID(new UUID(0,i));
            seller.configure(UUID.randomUUID(),"pale",player.blockPosition(),false);
            for(int j=0;j<seller.stock().getContainerSize();j++){
                var bottle=seller.stock().getItem(j);
                check(!EraContent.hidden(bottle),"No supernatural trade");
                var dose=bottle.get(ModComponents.HERBAL_DOSE);
                if(dose!=null&&dose.herbs().size()==6){
                    check(bottle.is(dev.primitivesurvival.brewing.BrewingItems.ULTIMATE),"Primitive six-herb stock");
                    sixHerbStock++;
                }
            }
            seller.discard();
        }
        check(sixHerbStock>0,"Six-herb pale stock remains available");
        RecipeLessons.read(player,RecipeLessons.NETHER_FLASK.tablet());
        check(!RecipeKnowledge.hasLesson(player,RecipeLessons.NETHER_FLASK),"Blocked lesson");
        var catalog=RecipeCatalog.forLevel(level);
        for(var key:List.of("nether_flask","brewing/nether_wart","ender_eye","blaze_powder","netherite_plates","netherite_nuggets")){
            var id="primitive_survival:"+key;
            check(!catalog.containsKey(id)&&!RecipeKnowledge.known(player).contains(id),"Blocked recipe "+key);
        }
        check(catalog.containsKey("primitive_survival:fire_bottle")&&catalog.containsKey("primitive_survival:fire_bottle_fat"),"Ordinary fire bottles");
        for(var item:List.of(Items.OBSIDIAN,Items.AMETHYST_SHARD,Items.GOLD_INGOT,Items.QUARTZ,Items.BASALT,Items.SULFUR))
            check(!EraContent.hidden(new ItemStack(item)),"Real material "+item);
        for(var hand:InteractionHand.values())for(var item:List.of(NetherFlask.BOTTLE,NetherFlask.LIT,Items.ENDER_EYE,Items.ENDER_PEARL)){
            var stack=new ItemStack(item);
            player.setItemInHand(hand,stack);
            check(player.gameMode.useItem(player,level,stack,hand)==InteractionResult.FAIL&&stack.getCount()==1,"Forbidden use "+item);
        }
        player.getInventory().clearContent();
        var grid=player.inventoryMenu.getCraftSlots();
        var id="primitive_survival:brewing/ultimate";
        var materials=catalog.get(id).getAsJsonArray("materials");
        check(materials.size()==7&&RecipeCatalog.all().get(id).getAsJsonArray("materials").size()==8,"Independent catalogs");
        for(int i=0;i<materials.size();i++)grid.setItem(i,new ItemStack(RecipeCatalog.item(materials.get(i).getAsJsonObject().get("item").getAsString())));
        HandCrafting.refresh(player);
        var book=dev.primitivesurvival.tutorial.TutorialRooms.bookRow(player,id,id);
        check(book.getAsJsonArray("herbs").size()==6&&!book.toString().contains("nether_wart"),"Recipe book uses six herbs");
        var result=player.inventoryMenu.getResultSlot().getItem();
        var dose=result.get(ModComponents.HERBAL_DOSE);
        check(dose!=null&&dose.herbs().size()==6&&dose.effects().stream().noneMatch(e->e.id().equals("minecraft:fire_resistance")),"Six herbs only "+result);
        check(HandCrafting.craft(player,id,1,Map.of(),false).equals("crafted:1"),"Craft the six herb potion");
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_CONTENT_OK seed=42 travel=2 sellers=128 ores=2 sixHerbs=true");
    }

    private static void legacy(TestWorldSave save,Choice expected){
        // Only the disposable test world is edited to simulate an unversioned pre-split save.
        var file=save.getSaveDirectory().resolve("level.dat");
        try{
            var root=NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap());
            var data=root.getCompoundOrEmpty("Data");
            check(data.contains("primitive_survival:profile"),"Profile saved");
            data.remove("primitive_survival:profile");
            NbtIo.writeCompressed(root,file);
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        try(var old=save.open()){
            old.getServer().runOnServer(s->{
                check(PrimitiveDifficulty.choice(s)==expected&&!PrimitiveDifficulty.realistic(s.overworld()),"Migration "+expected+" got "+PrimitiveDifficulty.choice(s));
                check(s.overworld().getBlockState(new BlockPos(3,290,4)).is(Blocks.GOLD_BLOCK),"Saved build survived");
                check(old.getConnection().getServerPlayer().getInventory().countItem(Items.DIAMOND)==3,"Saved inventory survived");
                s.getGameRules().set(PrimitiveDifficulty.RULE,true,s);
                PrimitiveSurvival.LOGGER.info("ERA_MIGRATION_OK choice={} terrain=true inventory=true",expected);
            });
        }
    }

    private static void dedicated(ClientGameTestContext c){
        try{
            Files.copy(Path.of("..","gameTest","eula.txt"),Path.of("eula.txt"),StandardCopyOption.REPLACE_EXISTING);
            var props=new Properties();
            try(var socket=new java.net.ServerSocket(0)){props.setProperty("server-port",Integer.toString(socket.getLocalPort()));}
            props.setProperty("server-ip","127.0.0.1");
            props.setProperty("online-mode","false");props.setProperty("enforce-secure-profile","false");
            props.setProperty("level-name","era-test");props.setProperty("difficulty","hard");
            props.setProperty("view-distance","4");props.setProperty("simulation-distance","4");
            try(var server=c.worldBuilder().adjustSettings(ui->PrimitiveDifficultyClient.select(ui,Choice.PRIMITIVE)).createServer(props);
                var connection=server.connect()){
                connection.waitForChunksRender();
                c.waitFor(mc->PrimitiveDifficultyClient.current()==Choice.PRIMITIVE&&PrimitiveDifficulty.clientRealistic());
                server.runCommand("difficulty ancient");
                server.runOnServer(s->check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE&&s.overworld().getDifficulty()==Difficulty.NORMAL,"Dedicated world beats properties"));
                PrimitiveSurvival.LOGGER.info("ERA_DEDICATED_OK locked=true synchronized=true");
            }
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
    }

    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var armadilloId=new AtomicReference<UUID>();var origin=new AtomicReference<BlockPos>();
        try(var world=c.worldBuilder().adjustSettings(ui->{
            check(PrimitiveDifficultyClient.initial(ui)==Choice.ANCIENT,"New native world UI defaults to Ancient");
            var button=PrimitiveDifficultyClient.buttons(net.minecraft.client.Minecraft.getInstance().gui.screen()).getFirst();
            for(var expected:List.of(Choice.ANCIENT,Choice.PRIMITIVE,Choice.ANCIENT)){
                check(PrimitiveDifficultyClient.initial(ui)==expected&&button.getMessage().getString().contains(expected.label().getString()),"Choice "+expected+" "+button.getMessage());
                check(!expected.info().getString().contains(".difficulty.")&&tooltip(button).equals(expected.info().getString()),"Tooltip "+expected+" got "+tooltip(button));
                PrimitiveDifficultyClient.cycle(button,expected==Choice.PRIMITIVE?-1:1);
            }
            ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setGenerateStructures(true);
            ui.setName("Primitive difficulty and native armadillo");ui.setDifficulty(Difficulty.NORMAL);ui.setAllowCommands(true);
        }).create()){
            world.getConnection().waitForChunksRender();c.setScreen(()->null);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE,"Explicit Primitive selection is active");});
            c.waitFor(mc->PrimitiveDifficultyClient.current()==Choice.PRIMITIVE);options(c);c.takeScreenshot("world-options-default-primitive");
            world.getServer().runOnServer(s->primitiveWorld(world.getConnection().getServerPlayer()));
            c.runOnClient(mc->{
                check(PrimitiveDifficulty.clientRealistic()&&CreativeCatalog.entries().stream().noneMatch(EraContent::hidden),"Primitive creative list");
                for(var shelf:dev.primitivesurvival.records.RecordShelves.BLOCKS.values())
                    for(var state:shelf.getStateDefinition().getPossibleStates())
                        check(mc.getModelManager().getBlockStateModelSet().get(state) instanceof dev.primitivesurvival.client.RecordShelfModel,"Tablets render on "+state);
                CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(),true,mc.level.registryAccess());
                for(var tab:CreativeModeTabs.allTabs()){
                    for(var stack:tab.getDisplayItems())check(!EraContent.hidden(stack),"Creative entry "+stack);
                    for(var stack:tab.getSearchTabDisplayItems())check(!EraContent.hidden(stack),"Creative search "+stack);
                }
            });
            clickDifficulty(c);
            c.runOnClient(mc->check(PrimitiveDifficultyClient.buttons(mc.gui.screen()).stream().allMatch(w->!w.active),"locked widget"));
            c.setScreen(()->null);command(c,"difficulty normal");command(c,"difficulty ancient");command(c,"difficulty hard");
            world.getServer().runOnServer(s->{
                s.setDifficultyLocked(false);s.setDifficulty(Difficulty.HARD,true);s.getGameRules().set(PrimitiveDifficulty.RULE,false,s);
                check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE&&s.getWorldData().isDifficultyLocked()&&s.getWorldData().getDifficulty()==Difficulty.NORMAL,"difficulty change refused");
            });
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.removeAllEffects();p.setHealth(10);p.getFoodData().setFoodLevel(12);p.getFoodData().setSaturation(0);((dev.primitivesurvival.mixin.FoodDataAccessor)p.getFoodData()).primitive$exhaustion(0);p.causeFoodExhaustion(4.1F);
                var floor=p.blockPosition().offset(0,-1,0);origin.set(floor);for(int x=-8;x<9;x++)for(int z=-8;z<12;z++)for(int y=0;y<5;y++)p.level().setBlock(floor.offset(x,y,z),y==0?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);p.teleportTo(floor.getX()+.5,floor.getY()+1,floor.getZ()+.5);p.setYRot(0);p.setXRot(20);
                var a=EntityTypes.ARMADILLO.create(p.level(),EntitySpawnReason.COMMAND);a.setPos(floor.getX()+3.5,floor.getY()+1,floor.getZ()+3.5);p.level().addFreshEntity(a);a.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DANGER_DETECTED_RECENTLY,true,100L);a.rollUp();armadilloId.set(a.getUUID());check(AnimalBrain.get(a)==null&&AnimalBrain.runNativeBrain(a),"Real spawned armadillo has no ecology brain");
                var zombie=EntityTypes.ZOMBIE.create(p.level(),EntitySpawnReason.COMMAND);zombie.setPos(p.position().add(3,0,0));p.level().addFreshEntity(zombie);zombie.checkDespawn();check(zombie.isRemoved(),"Native Peaceful monster removal works in the actual Primitive world");
            });
            c.waitTicks(30);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(Armadillo)p.level().getEntity(armadilloId.get());PrimitiveSurvival.LOGGER.info("ARMADILLO_NATIVE state={} pos={} expected={} brain={}",a.getState(),a.position(),origin.get(),AnimalBrain.get(a));check(a.isScared()&&a.position().distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(origin.get().offset(3,1,3)))<.05&&AnimalBrain.get(a)==null,"Thirty actual native ticks keep a rolled armadillo stationary instead of fleeing");check(p.getFoodData().getFoodLevel()==11&&p.getHealth()==10,"Native Normal hunger drains once without Peaceful free healing");});
            c.getInput().lookAt(-45,20);c.takeScreenshot("primitive-normal-hunger-and-native-rolled-armadillo");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(Armadillo)p.level().getEntity(armadilloId.get());a.rollOut();a.setPersistenceRequired();check(!a.isScared()&&AnimalBrain.runNativeBrain(a),"Native unroll restores the vanilla Brain without ecology goals");});
            world.getServer().runOnServer(s->{
                s.overworld().setBlock(new BlockPos(3,290,4),Blocks.GOLD_BLOCK.defaultBlockState(),3);
                world.getConnection().getServerPlayer().getInventory().add(new ItemStack(Items.DIAMOND,3));
            });
            save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE&&p.level().getDifficulty()==Difficulty.NORMAL,"Disk reopen retains distinct Primitive choice with native Normal backend");var a=(Armadillo)p.level().getEntity(armadilloId.get());check(a!=null&&AnimalBrain.get(a)==null&&AnimalBrain.runNativeBrain(a),"Saved armadillo still uses native AI");});options(c);c.takeScreenshot("primitive-and-native-armadillo-after-disk-reopen");
            c.runOnClient(mc->check(PrimitiveDifficultyClient.buttons(mc.gui.screen()).stream().allMatch(w->!w.active),"Native locked difficulty disables the extended profile widget"));c.takeScreenshot("native-difficulty-lock-retained");
        }
        for(var choice:List.of(Choice.PEACEFUL,Choice.EASY,Choice.HARD,Choice.NORMAL)){
            var file=save.getSaveDirectory().resolve("level.dat");
            try{
                var root=NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap());
                var data=root.getCompoundOrEmpty("Data");
                var profile=data.getCompoundOrEmpty("primitive_survival:profile");
                profile.putString("era","ANCIENT");
                profile.putString("difficulty",choice.name());
                data.getCompoundOrEmpty("difficulty_settings").putString("difficulty",choice.base.getSerializedName());
                NbtIo.writeCompressed(root,file);
            }catch(java.io.IOException ex){throw new AssertionError(ex);}
            try(var old=save.open()){
                old.getServer().runOnServer(s->{
                    check(PrimitiveDifficulty.choice(s)==choice&&s.overworld().getDifficulty()==choice.base
                        &&s.getWorldData().isDifficultyLocked(),"Saved vanilla profile "+choice);
                    s.getGameRules().set(PrimitiveDifficulty.RULE,false,s);
                });
                c.waitFor(mc->PrimitiveDifficultyClient.current()==choice);
                PrimitiveSurvival.LOGGER.info("SAVED_PROFILE_OK choice={}",choice);
            }
        }
        legacy(save,Choice.NORMAL);
        legacy(save,Choice.ANCIENT);
        try(var world=save.open()){
            world.getServer().runOnServer(s->check(PrimitiveDifficulty.choice(s)==Choice.ANCIENT,"Migrated profile persisted"));
            c.runOnClient(mc->check(!PrimitiveDifficulty.clientRealistic()&&CreativeCatalog.entries().stream().anyMatch(stack->stack.is(NetherFlask.BOTTLE)),"Ancient creative restored"));
        }
        dedicated(c);
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_DIFFICULTY_CLIENT_OK default=true commandsLocked=true normalHunger=true monstersRemoved=true armadilloNative=true actualDiskReopen=true lock=true");
    }
}
