package dev.primitivesurvival.test;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.MeteoricArmorGlint;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

/** Actual armor shader/trim passes, before/after imagery, edge bar alignment, reload and disk reopen. */
public final class MeteoricGlintClientTest implements FabricClientGameTest {
    public static volatile boolean nativeComparison;
    public static volatile int nativeCalls,enhancedCalls,trimCalls,itemDraws,gemDraws,inlayDraws;
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Object call(Object target,String method,Object...args){try{for(var m:(target instanceof Class<?> c?c:target.getClass()).getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(method);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Object iris(){try{return call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance");}catch(ClassNotFoundException e){throw new AssertionError(e);}}
    private static boolean hasIris(){try{Class.forName("net.irisshaders.iris.api.v0.IrisApi");return true;}catch(ClassNotFoundException e){return false;}}
    private static void verifySoftFoil(net.minecraft.client.Minecraft mc){
        verifyFoil(mc,MeteoricArmorGlint.SOFT_GLINT,.65);
        verifyFoil(mc,MeteoricArmorGlint.GEM_GLINT,.45);
    }
    private static void verifyFoil(net.minecraft.client.Minecraft mc,Identifier id,double scale){
        var texture=mc.getTextureManager().getTexture(id);
        check(texture instanceof MeteoricArmorGlint.SoftGlintTexture,"Dedicated reloadable sampler");
        try(var base=net.minecraft.client.renderer.texture.TextureContents.load(mc.getResourceManager(),
                net.minecraft.client.renderer.feature.ItemFeatureRenderer.ENCHANTED_GLINT_ITEM);
            var soft=((MeteoricArmorGlint.SoftGlintTexture)texture).loadContents(mc.getResourceManager())){
            var a=base.image().getPixels();
            var b=soft.image().getPixels();
            check(a.length==b.length && base.blur()==soft.blur() && base.clamp()==soft.clamp(),"Original glint mask and filtering");
            long full=0,dim=0;
            for(int i=0;i<a.length;i++){
                check((a[i]>>>24)==(b[i]>>>24),"Glint alpha preserved");
                for(int bit=0;bit<=16;bit+=8){
                    int source=(a[i]>>>bit)&255, reduced=(b[i]>>>bit)&255;
                    check(Math.abs(source*scale-reduced)<=1,"Scaled glint channel");
                    full+=source*source;
                    dim+=reduced*reduced;
                }
            }
            double ratio=dim/(double)full;
            check(Math.abs(ratio-scale*scale)<.01,"Soft foil contribution "+ratio);
            PrimitiveSurvival.LOGGER.info("SOFT326_OK sampler={} pixels={} squaredRgbRatio={}",id,a.length,ratio);
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
    private static void armor(ServerPlayer p,boolean foil,boolean trim){
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS)){
            var item=MeteoricIron.ITEMS.get("meteoric_iron_"+(slot==EquipmentSlot.HEAD?"helmet":slot==EquipmentSlot.LEGS?"greaves":"chestplate"));var stack=MeteoricFinish.finish(new ItemStack(item));stack.setDamageValue(7);stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,foil);
            if(trim)stack.set(DataComponents.TRIM,new ArmorTrim(p.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(ResourceKey.create(Registries.TRIM_MATERIAL,Identifier.withDefaultNamespace("gold"))),p.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN,Identifier.withDefaultNamespace("spire")))));
            p.setItemSlot(slot,stack);
        }p.inventoryMenu.broadcastChanges();
    }
    private static void barSnapshot(ClientGameTestContext c,String name){
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(6);c.takeScreenshot(name);
        c.runOnClient(mc->{var b=(ContainerScreenAccessor)mc.gui.screen();var rows=new ArrayList<Map<String,Object>>();for(int index=0;index<5;index++){
            final int nativeSlot=index;var s=mc.player.getInventory().getItem(index);var slot=mc.player.inventoryMenu.slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==nativeSlot).findFirst().orElseThrow();
            rows.add(Map.of("x",b.primitive$getLeft()+slot.x+2,"y",b.primitive$getTop()+slot.y+13,"damage",s.getDamageValue(),"maximum",s.getMaxDamage(),"edge",Sharpening.remaining(s),"stone",s.is(Minerals.WHETSTONE),"stoneWear",s.getOrDefault(ModComponents.POLISH_WEAR,0)));
        }try{Files.writeString(Path.of(name+".json"),new Gson().toJson(Map.of("guiWidth",mc.getWindow().getGuiScaledWidth(),"guiHeight",mc.getWindow().getGuiScaledHeight(),"bars",rows)));}catch(java.io.IOException e){throw new AssertionError(e);}});c.runOnClient(mc->mc.player.closeContainer());
    }
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Meteoric worn glint 0.18.1");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");armor(p,true,false);
                for(int i=0;i<4;i++){var sharp=Sharpening.finish(new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));if(i>0)sharp.hurtAndBreak(i==1?13:i==2?24:25,p.level(),p,ignored->{});p.getInventory().setItem(i,sharp);}var stone=new ItemStack(Minerals.WHETSTONE);stone.set(ModComponents.POLISH_WEAR,1024);p.getInventory().setItem(4,stone);
                p.getInventory().setItem(5,MeteoricFinish.finish(new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword"))));
                p.getInventory().setItem(6,MeteoricFinish.finish(new ItemStack(MeteoricIron.ITEMS.get("meteoric_iron_knife"))));
                p.getInventory().setItem(7,new ItemStack(Items.DIAMOND));
                p.getInventory().setItem(8,new ItemStack(Minerals.ROUGH_RUBY));
                var gems=List.of(Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.QUARTZ,
                    Minerals.ROUGH_OPAL,Minerals.ROUGH_RUBY,Minerals.ROUGH_SAPPHIRE,Minerals.ROUGH_GARNET,Items.LAPIS_LAZULI);
                for(int i=0;i<gems.size();i++){
                    var gem=new ItemStack(gems.get(i));
                    check(gem.hasFoil()==(i<7),"Existing gem foil flags");
                    p.getInventory().setItem(i+9,gem);
                }
                var bracelet=new ItemStack(ModItems.GOLD_BRACELET);
                bracelet.set(ModComponents.BRACELET_GEMS,Collections.nCopies(16,"minecraft:diamond"));
                p.setItemSlot(EquipmentSlot.FEET,bracelet);
                p.inventoryMenu.broadcastChanges();
            });c.runOnClient(mc->{mc.options.fov().set(35);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.getInput().lookAt(0,0);c.waitTicks(24);
            c.runOnClient(mc->{verifySoftFoil(mc);var stack=mc.player.getItemBySlot(EquipmentSlot.CHEST);check(MeteoricArmorGlint.applies(stack.get(DataComponents.EQUIPPABLE).assetId().orElseThrow(),stack),"Etched native synchronized equipment selects soft foil");var type=MeteoricArmorGlint.fused(Identifier.parse("primitive_survival:textures/entity/equipment/humanoid/meteoric_iron_etched.png"));check(type.pipeline()==RenderPipelines.ARMOR_CUTOUT_NO_CULL_GLINT,"The exact native fused armor shader preserves alpha and Iris support");});
            for(boolean shader:hasIris()?new boolean[]{true,false}:new boolean[]{false}){
                if(hasIris())c.runOnClient(mc->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",shader));c.waitTicks(24);if(hasIris())c.runOnClient(mc->check(Boolean.valueOf(shader).equals(call(iris(),"isShaderPackInUse")),"Actual requested Iris shader state"));
                c.runOnClient(mc->{
                    mc.player.getInventory().setSelectedSlot(5);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    mc.options.fov().set(65);
                });
                c.waitTicks(15);
                c.runOnClient(mc->check(MeteoricFinish.etched(mc.player.getMainHandItem()),"Etched sword in hand"));
                c.takeScreenshot("etched-held-shader-"+shader);
                for(int slot:new int[]{7,8}){
                    c.runOnClient(mc->mc.player.getInventory().setSelectedSlot(slot));
                    c.waitTicks(12);
                    c.takeScreenshot((slot==7?"diamond":"ruby")+"-held-shader-"+shader);
                }
                c.runOnClient(mc->mc.player.getInventory().setSelectedSlot(5));
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                c.getInput().lookAt(0,11);
                c.waitTicks(8);
                c.takeScreenshot("etched-full-shader-"+shader);
                c.getInput().lookAt(0,0);
                c.runOnClient(mc->mc.options.fov().set(35));
                for(String mode:List.of("nofoil","native","enhanced")){
                    server.accept(p->armor(p,!mode.equals("nofoil"),false));c.runOnClient(mc->nativeComparison=mode.equals("native"));c.waitTicks(10);
                    c.takeScreenshot("front-"+mode+"-shader-"+shader);c.waitTicks(18);c.takeScreenshot("front-"+mode+"-moving-shader-"+shader);
                }
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));c.waitTicks(6);c.takeScreenshot("back-enhanced-shader-"+shader);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                server.accept(p->armor(p,true,true));c.waitTicks(10);c.takeScreenshot("native-trim-enhanced-glint-shader-"+shader);server.accept(p->armor(p,true,false));
            }
            c.runOnClient(mc->{check(nativeCalls>10&&enhancedCalls>10&&trimCalls>0,"Actual worn native, enhanced fused and trimmed glint passes all executed");check(MeteoricArmorGlint.drawing()==null,"The draw-local Iris binding never leaks into later equipment");nativeComparison=false;});
            barSnapshot(c,"edge-right-full-partial-last-expired");server.accept(p->{for(int i=0;i<3;i++){var stack=p.getInventory().getItem(i);stack.hurtAndBreak(1,p.level(),p,ignored->{});}p.inventoryMenu.broadcastChanges();});c.waitTicks(5);barSnapshot(c,"edge-right-after-one-native-wear");
            var future=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->future.set(mc.reloadResourcePacks()));c.waitFor(mc->future.get().isDone()&&mc.gui.overlay()==null);c.waitTicks(10);c.takeScreenshot("etched-worn-glint-after-resource-reload");
            c.runOnClient(mc->{verifySoftFoil(mc);check(itemDraws>0,"Soft etched weapon draw");
                check(gemDraws>0 && inlayDraws>0,"Both item and wrist gem draws");
                PrimitiveSurvival.LOGGER.info("GEM326_OK items={} wrist={}",gemDraws,inlayDraws);});
            server.accept(p->{for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS))check(MeteoricFinish.etched(p.getItemBySlot(slot))&&p.getItemBySlot(slot).hasFoil()&&p.getItemBySlot(slot).getDamageValue()==7,"Rendering preserves both native gear states and exact damage");});save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(MeteoricFinish.etched(p.getItemBySlot(EquipmentSlot.CHEST))&&p.getItemBySlot(EquipmentSlot.CHEST).hasFoil()&&p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==7,"Actual player.dat retains processed foil armor and damage");check(Sharpening.remaining(p.getInventory().getItem(0))==24&&Sharpening.remaining(p.getInventory().getItem(2))==0,"Disk reopen retains blue edge wear/expiry");});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(8);c.takeScreenshot("etched-worn-glint-after-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_METEORIC_GLINT_CLIENT_OK irisPresent={} softItemDraws={} actualFusedCalls={} nativeComparisonCalls={} trimCalls={} nativeTexture=true transparentMask=true rightEdgeBars=true actualDiskReopen=true",hasIris(),itemDraws,enhancedCalls,nativeCalls,trimCalls);
    }
}
