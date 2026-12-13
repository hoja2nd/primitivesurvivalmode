package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.Choice;
import dev.primitivesurvival.entities.AnimalBrain;
import java.util.*;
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
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var armadilloId=new AtomicReference<UUID>();var origin=new AtomicReference<BlockPos>();
        try(var world=c.worldBuilder().adjustSettings(ui->{
            check(ui.getDifficulty()==Difficulty.NORMAL&&ui.getGameRules().get(PrimitiveDifficulty.RULE),"New native world UI defaults to Primitive");
            ui.setName("Primitive difficulty and native armadillo");ui.setDifficulty(Difficulty.NORMAL);ui.setAllowCommands(true);
        }).create()){
            world.getConnection().waitForChunksRender();c.setScreen(()->null);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE,"Fresh world's default is active Primitive");});
            c.waitFor(mc->PrimitiveDifficultyClient.current()==Choice.PRIMITIVE);options(c);c.takeScreenshot("world-options-default-primitive");
            for(var wanted:List.of(Choice.PEACEFUL,Choice.EASY,Choice.NORMAL,Choice.HARD,Choice.PRIMITIVE)){
                clickDifficulty(c);c.runOnClient(mc->check(PrimitiveDifficultyClient.changed((WorldOptionsScreen)mc.gui.screen()),"Difficulty edits are staged until the native Apply button"));c.clickScreenButton(net.minecraft.network.chat.Component.translatable("menu.multiplayerOptions.applyChanges").getString());world.getServer().waitFor(s->PrimitiveDifficulty.choice(s)==wanted);c.waitFor(mc->PrimitiveDifficultyClient.current()==wanted);options(c);
                c.runOnClient(mc->check(PrimitiveDifficultyClient.buttons(mc.gui.screen()).stream().map(w->w.getMessage().getString()).anyMatch(label->label.contains(wanted.label().getString())),"Native difficulty button labels each distinct choice correctly"));c.takeScreenshot("native-difficulty-cycle-"+wanted.name().toLowerCase(Locale.ROOT));
            }
            c.runOnClient(mc->mc.gui.screen().onClose());c.setScreen(()->null);command(c,"difficulty normal");world.getServer().waitFor(s->PrimitiveDifficulty.choice(s)==Choice.NORMAL);command(c,"difficulty primitive");world.getServer().waitFor(s->PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.removeAllEffects();p.setHealth(10);p.getFoodData().setFoodLevel(12);p.getFoodData().setSaturation(0);((dev.primitivesurvival.mixin.FoodDataAccessor)p.getFoodData()).primitive$exhaustion(0);p.causeFoodExhaustion(4.1F);
                var floor=p.blockPosition().offset(0,-1,0);origin.set(floor);for(int x=-8;x<9;x++)for(int z=-8;z<12;z++)for(int y=0;y<5;y++)p.level().setBlock(floor.offset(x,y,z),y==0?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);p.teleportTo(floor.getX()+.5,floor.getY()+1,floor.getZ()+.5);p.setYRot(0);p.setXRot(20);
                var a=EntityTypes.ARMADILLO.create(p.level(),EntitySpawnReason.COMMAND);a.setPos(floor.getX()+3.5,floor.getY()+1,floor.getZ()+3.5);p.level().addFreshEntity(a);a.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DANGER_DETECTED_RECENTLY,true,100L);a.rollUp();armadilloId.set(a.getUUID());check(AnimalBrain.get(a)==null&&AnimalBrain.runNativeBrain(a),"Real spawned armadillo has no ecology brain");
                var zombie=EntityTypes.ZOMBIE.create(p.level(),EntitySpawnReason.COMMAND);zombie.setPos(p.position().add(3,0,0));p.level().addFreshEntity(zombie);zombie.checkDespawn();check(zombie.isRemoved(),"Native Peaceful monster removal works in the actual Primitive world");
            });
            c.waitTicks(30);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(Armadillo)p.level().getEntity(armadilloId.get());PrimitiveSurvival.LOGGER.info("ARMADILLO_NATIVE state={} pos={} expected={} brain={}",a.getState(),a.position(),origin.get(),AnimalBrain.get(a));check(a.isScared()&&a.position().distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(origin.get().offset(3,1,3)))<.05&&AnimalBrain.get(a)==null,"Thirty actual native ticks keep a rolled armadillo stationary instead of fleeing");check(p.getFoodData().getFoodLevel()==11&&p.getHealth()==10,"Native Normal hunger drains once without Peaceful free healing");});
            c.getInput().lookAt(-45,20);c.takeScreenshot("primitive-normal-hunger-and-native-rolled-armadillo");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(Armadillo)p.level().getEntity(armadilloId.get());a.rollOut();a.setPersistenceRequired();check(!a.isScared()&&AnimalBrain.runNativeBrain(a),"Native unroll restores the vanilla Brain without ecology goals");});
            save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(PrimitiveDifficulty.choice(s)==Choice.PRIMITIVE&&p.level().getDifficulty()==Difficulty.NORMAL,"Disk reopen retains distinct Primitive choice with native Normal backend");var a=(Armadillo)p.level().getEntity(armadilloId.get());check(a!=null&&AnimalBrain.get(a)==null&&AnimalBrain.runNativeBrain(a),"Saved armadillo still uses native AI");});options(c);c.takeScreenshot("primitive-and-native-armadillo-after-disk-reopen");
            // Stage a same-base change (Primitive -> ordinary Normal) and lock in one native Apply.
            for(int i=0;i<3;i++)clickDifficulty(c);
            c.runOnClient(mc->{try{var field=WorldOptionsScreen.class.getDeclaredField("wantedDifficultyLocked");field.setAccessible(true);field.set(mc.gui.screen(),true);}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            c.clickScreenButton(net.minecraft.network.chat.Component.translatable("menu.multiplayerOptions.applyChanges").getString());
            c.waitFor(mc->mc.gui.screen() instanceof net.minecraft.client.gui.components.PopupScreen);
            c.clickScreenButton(net.minecraft.network.chat.CommonComponents.GUI_YES.getString());
            world.getServer().waitFor(s->PrimitiveDifficulty.choice(s)==Choice.NORMAL&&s.getWorldData().isDifficultyLocked());options(c);c.runOnClient(mc->((WorldOptionsScreen)mc.gui.screen()).onDifficultyChanged());
            c.runOnClient(mc->check(PrimitiveDifficultyClient.buttons(mc.gui.screen()).stream().allMatch(w->!w.active),"Native locked difficulty disables the extended profile widget"));c.takeScreenshot("native-difficulty-lock-retained");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_DIFFICULTY_CLIENT_OK default=true fiveNativeWidgetChoices=true nativeCommands=true normalHunger=true monstersRemoved=true armadilloNative=true actualDiskReopen=true lock=true");
    }
}
