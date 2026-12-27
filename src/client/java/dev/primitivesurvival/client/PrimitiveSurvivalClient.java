package dev.primitivesurvival.client;

import net.fabricmc.api.ClientModInitializer;
import com.google.gson.JsonParser;
import dev.primitivesurvival.network.HandPayloads;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.tribes.MercenaryView;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.RecipeBookType;

public final class PrimitiveSurvivalClient implements ClientModInitializer {
    private LocalPlayer cameraPlayer;
    private int cameraMode;

    private void syncMercenaryView(Minecraft client) {
        if (client.player == null) {
            cameraPlayer = null;
            return;
        }
        var view = client.options.getCameraType();
        int mode = switch (view) {
            case FIRST_PERSON -> MercenaryView.FIRST_PERSON;
            case THIRD_PERSON_BACK -> MercenaryView.THIRD_PERSON_REAR;
            case THIRD_PERSON_FRONT -> MercenaryView.THIRD_PERSON_FRONT;
        };
        if ((cameraPlayer != client.player || cameraMode != mode) && ClientPlayNetworking.canSend(MercenaryView.TYPE)) {
            ClientPlayNetworking.send(new MercenaryView(mode));
            cameraPlayer = client.player;
            cameraMode = mode;
        }
    }

    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client->{
            var textures=client.getTextureManager();
            textures.registerAndLoad(MeteoricArmorGlint.SOFT_GLINT,new MeteoricArmorGlint.SoftGlintTexture(.65f));
            textures.registerAndLoad(MeteoricArmorGlint.GEM_GLINT,new MeteoricArmorGlint.SoftGlintTexture(.45f));
        });
        TabletScreens.initialize();
        PaintingClient.initialize();
        PaintPalettePresentation.initialize();
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.primitivesurvival.painting.PaintBoxes.TYPE,PaintPaletteRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.PAINT_BOX,PaintBoxScreen::new);
        RecordShelfModel.initialize();
        TutorialWorldInstaller.initialize();
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(net.minecraft.client.color.block.BlockTintSources.water()),dev.primitivesurvival.world.LogTroughs.BY_LOG.values().toArray(net.minecraft.world.level.block.Block[]::new));
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:torch_flame"),TorchFlame.Unbaked.CODEC);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:bottle_flame"),BottleFlame.CODEC);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.primitivesurvival.fire.Torches.TYPE,TorchRenderer::new);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:held_candle_flame"),HeldCandleFlame.Unbaked.CODEC);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:stone_lamp_flame"),StoneLampFlame.Unbaked.CODEC);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:bronze_lantern_flame"),BronzeLanternFlame.Unbaked.CODEC);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.primitivesurvival.fire.Lanterns.TYPE,StoneLampRenderer::new);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:unfired_large_pot"),UnfiredLargePotRenderer.Unbaked.CODEC);
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(net.minecraft.resources.Identifier.parse("primitive_survival:fur_hat"), FurHatItemRenderer.Unbaked.CODEC);
        PrimitiveDifficultyClient.initialize();
        HeldFireWaterClient.initialize();
        dev.primitivesurvival.client.appearance.AppearanceClient.initialize();
        AtlatlMotion.initialize();
        ArcheryClient.initialize();
        LodgedProjectiles.initialize();
        BeltLanternMotion.initialize();
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.combat.Archery.TYPE,StoneArrowRenderer::new);
        LiquorSplashParticle.initialize();
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.primitivesurvival.metallurgy.Distiller.TYPE,DistillationRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.primitivesurvival.brewing.Brewing.TYPE,DistillationRenderer::new);
        dev.primitivesurvival.client.map.WorldMaps.initialize();
        WildAnimalRenderer.initialize();
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.combat.Javelins.TYPE,JavelinRenderer::new);
        TribeRenderer.initialize();
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.minecraft.world.entity.EntityTypes.WANDERING_TRADER,RoamingTraderRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.MERCENARY,MercenaryScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.CORPSE_INVENTORY,CorpseInventoryScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.TRIBE_TRADE,TribeTradeScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(dev.primitivesurvival.tribes.TribeTrade.Sync.TYPE,(payload,context)->{if(context.client().gui.screen() instanceof TribeTradeScreen screen&&screen.getMenu().containerId==payload.menu())screen.update(payload.json());});
        ClientPlayNetworking.registerGlobalReceiver(dev.primitivesurvival.fire.LightingClock.Sync.TYPE,(payload,context)->dev.primitivesurvival.fire.LightingClock.clientSync(payload.millis()));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(mc.player!=null&&!mc.options.keyUse.isDown()&&mc.player.getAttachedOrElse(dev.primitivesurvival.tobacco.Tobacco.LOCK,false)){mc.player.setAttached(dev.primitivesurvival.tobacco.Tobacco.LOCK,false);ClientPlayNetworking.send(new dev.primitivesurvival.tobacco.Tobacco.Release());}});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(mc.level!=null&&!mc.isPaused())dev.primitivesurvival.fire.LightingClock.clientTick();});
        ClientTickEvents.END_CLIENT_TICK.register(DistillationParticles::tick);
        ClientTickEvents.END_CLIENT_TICK.register(this::syncMercenaryView);
        // The opaque bola is 27/32 of the sprite, and the ground transform is half scale.
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.dimensions.NetherFlask.TYPE,net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.fire.FireBottle.TYPE,net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.mounts.Mounts.BOLA_TYPE,context->new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context,64F/27F,false));
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.primitivesurvival.carcass.Carcasses.TYPE,CarcassRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.CARCASS,CarcassScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.FACILITY,FacilityScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.DISTILLER,DistillerScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.BREWING,BrewingScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.COPPER_STILL,CopperStillScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.POUCH, MaterialPouchScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.primitivesurvival.ModMenus.FURNACE, PrimitiveFurnaceScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(HandPayloads.Sync.TYPE, (payload, context) -> {
            if (context.client().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen && InventoryRecipeBook.get(screen) != null) {
                var message = JsonParser.parseString(payload.json()).getAsJsonObject();
                if(message.has("preview")){
                    if(message.get("menu").getAsInt()==screen.getMenu().containerId)InventoryRecipeBook.get(screen).updatePreview(message);
                    return;
                }
                if(message.has("browse_recipes")){
                    if(message.get("menu").getAsInt()==screen.getMenu().containerId)InventoryRecipeBook.get(screen).updateNavigation(message);
                    return;
                }
                if(message.get("station").getAsString().equals(screen instanceof BrewingScreen brewing ? brewing.getMenu().station() : screen instanceof FacilityScreen facility ? facility.getMenu().stationName() : screen instanceof PrimitiveFurnaceScreen ? "furnace" : "hand"))
                    InventoryRecipeBook.get(screen).update(message);
            }
        });
        ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
            if (screen instanceof InventoryScreen) {
                ((ContainerScreenAccessor)screen).primitive$setWidth(190);
                client.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof InventoryScreen inventory) {
                Screens.getWidgets(screen).removeIf(widget -> widget instanceof net.minecraft.client.gui.components.ImageButton);
                InventoryRecipeBook.attach(inventory);
                InventoryTabs.attach(inventory, false);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            TutorialWorldGuide.tick(client);
            GraphicsRuntime.tick(client);
            DynamicTorchLights.tick(client);
            InventoryTabs.tick();
            if (client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen && InventoryRecipeBook.get(screen) != null) InventoryRecipeBook.get(screen).tick();
        });
        if (Boolean.getBoolean("primitive.smokeTest")) ClientTickEvents.END_CLIENT_TICK.register(ClientSmokeCheck::tick);
    }
}
