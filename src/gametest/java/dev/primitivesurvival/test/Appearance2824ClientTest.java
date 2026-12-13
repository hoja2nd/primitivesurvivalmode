package dev.primitivesurvival.test;

import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.client.appearance.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A real Survival first-join screen, native hostile damage and actual submit/cancel packets. */
public final class Appearance2824ClientTest implements FabricClientGameTest {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void click(ClientGameTestContext c,String key){c.runOnClient(mc->{var s=(AppearanceScreen)mc.gui.screen();var b=s.action(key);var event=new MouseButtonEvent(b.getX()+b.getWidth()/2D,b.getY()+b.getHeight()/2D,new MouseButtonInfo(1,0));check(s.mouseClicked(event,false),"Native mouse reaches "+key);s.mouseReleased(event);});c.waitTicks(3);}
    private static float attack(ServerPlayer p,Wolf wolf){p.setInvulnerableTime(0);p.damageCooldownTime=0;float before=p.getHealth();wolf.setPos(p.position().add(0,0,1.5));wolf.setTarget(p);wolf.doHurtTarget(p.level(),p);return before-p.getHealth();}
    private static void tradeList(){var rows=new com.google.gson.JsonArray();for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM){var stack=new net.minecraft.world.item.ItemStack(item);if(dev.primitivesurvival.tribes.CampMarket.baseValue(stack)!=.05)continue;var row=new com.google.gson.JsonObject();row.addProperty("id",net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());row.addProperty("translation",item.getDescriptionId());rows.add(row);}try{java.nio.file.Files.writeString(java.nio.file.Path.of("trade005-0.28.24.json"),rows.toString());}catch(java.io.IOException e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        boolean baseline=Boolean.getBoolean("primitive.appearanceBaseline");
        var selected=new AtomicReference<AppearanceProfile>();
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave saved;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Survival character safety2824");ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);ui.setDifficulty(Difficulty.NORMAL);ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));var animal=new AtomicReference<Wolf>();
            c.waitFor(mc->mc.gui.screen() instanceof AppearanceScreen);
            server.accept(p->{check(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL&&!p.getAbilities().invulnerable&&PlayerAppearance.get(p)==null,"World creation starts in actual Survival with no committed skin");for(var at:BlockPos.betweenClosed(new BlockPos(-8,300,-8),new BlockPos(8,300,8)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);p.setHealth(100);var wolf=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);wolf.setPos(.5,301,2);wolf.setNoAi(true);p.level().addFreshEntity(wolf);animal.set(wolf);});c.waitTicks(80);
            server.accept(p->{float damage=attack(p,animal.get());check(baseline?damage>0:damage==0,"Initial customization native wolf damage: baseline="+baseline+" damage="+damage);dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("APPEARANCE2824_NATIVE_DAMAGE baseline={} damage={} screenOpen=true survival=true",baseline,damage);});c.takeScreenshot(baseline?"2824-before-fix-wolf-damages-survival-creator":"2824-first-join-wolf-damage-blocked");
            if(baseline){server.accept(p->animal.get().discard());return;}server.accept(p->tradeList());
            var expected=List.of(6,8,7,0,9,10,1,11,3,2,13,12,14,4,15,5,16,17);
            for(int index:expected){c.runOnClient(mc->check(((AppearanceScreen)mc.gui.screen()).draft().skin()==index,"Next skin follows authored light-to-dark order: "+index));click(c,"next_0");}
            c.runOnClient(mc->check(((AppearanceScreen)mc.gui.screen()).draft().skin()==6,"The skin sequence wraps back to its lightest shade"));click(c,"previous_0");c.runOnClient(mc->check(((AppearanceScreen)mc.gui.screen()).draft().skin()==17,"Previous wraps from lightest to darkest"));c.takeScreenshot("2824-darkest-skin-after-ordered-cycle");click(c,"cancel");server.accept(p->check(PlayerAppearance.get(p)==null&&attack(p,animal.get())>0,"Cancel removes first-join protection without saving a skin"));
            c.runOnClient(mc->mc.player.connection.sendCommand("primitive appearance"));c.waitFor(mc->mc.gui.screen() instanceof AppearanceScreen);server.accept(p->check(attack(p,animal.get())>0,"Reopening a later editor cannot grant initial-join protection"));click(c,"next_0");c.runOnClient(mc->selected.set(((AppearanceScreen)mc.gui.screen()).draft()));click(c,"confirm");c.waitFor(mc->mc.gui.screen()==null&&selected.get().equals(AppearanceClient.profile(mc.player.getUUID())));server.accept(p->{check(selected.get().equals(PlayerAppearance.get(p))&&attack(p,animal.get())>0,"Confirmed native profile preserves its original stable ID and ordinary damage");animal.get().discard();});
            Pen2824ClientCases.run(c,server);Flake2824ClientCases.run(c,server);
        }
        try(var world=saved.open()){world.getConnection().waitForChunksRender();c.waitTicks(10);world.getServer().runOnServer(s->check(selected.get().equals(PlayerAppearance.get(world.getConnection().getServerPlayer())),"Native disk reopening keeps the selected stable skin ID"));c.runOnClient(mc->check(!(mc.gui.screen() instanceof AppearanceScreen),"A saved player is not returned to first customization"));c.takeScreenshot("2824-stable-skin-after-disk-reopen");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("APPEARANCE2824_CLIENT_OK ordered18SkinIDs=true survivalFirstJoin=true nativeWolfBlockedOnlyDuringInitialScreen=true cancelAndConfirmRestoreDamage=true diskReopen=true");
    }
}
