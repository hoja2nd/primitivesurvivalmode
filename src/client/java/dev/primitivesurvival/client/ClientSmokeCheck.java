package dev.primitivesurvival.client;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.ModItems;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Opt-in launcher check; disabled in ordinary development and distribution play. */
final class ClientSmokeCheck {
    private static int ticks, loaded;
    private static boolean capture;
    static void tick(Minecraft client) {
        if (ticks == 0) {
            for (var source : SoundSource.values())
                if (client.options.getFinalSoundSourceVolume(source) != 0.0F)
                    throw new IllegalStateException("Smoke check game audio must be muted: " + source);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_TEST_AUDIO muted; saved master volume={}",
                client.options.getSoundSourceVolume(SoundSource.MASTER));
        }
        if (++ticks > 2400) throw new IllegalStateException("Launcher smoke check timed out");
        if (client.player == null || client.level == null) return;
        if (client.gui.screen() == null) {
            client.gui.setScreen(new InventoryScreen(client.player));
        }
        boolean ready = false;
        if (client.gui.screen() instanceof InventoryScreen screen)
            ready = InventoryRecipeBook.get(screen) != null && InventoryRecipeBook.get(screen).hasCatalog();
        else if (client.gui.screen() instanceof CreativeModeInventoryScreen screen) {
            var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));
            if (tab != null && tab.shouldDisplay()) {
                var creative = (FabricCreativeModeInventoryScreen) screen;
                creative.setSelectedTab(tab);
                ready = creative.getSelectedTab() == tab && tab.contains(new ItemStack(ModItems.STONE_HAMMER));
            }
        }
        if (!capture && client.gui.overlay() == null && ready && ++loaded > 40) {
            capture = true;
            if(client.player.getFoodData().getFoodLevel() != 18) throw new IllegalStateException("Test profile hunger must stay at 18");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "launcher-smoke.png", client.gameRenderer.mainRenderTarget(), 1,
                message -> client.execute(() -> {
                    PrimitiveSurvival.LOGGER.info("PRIMITIVE_SMOKE_OK profile={} inventory verified; {}; clean shutdown", System.getProperty("primitive.profile"), message.getString());
                    client.stop();
                }));
        }
    }
}
