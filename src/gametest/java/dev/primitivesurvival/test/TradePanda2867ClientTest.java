package dev.primitivesurvival.test;

import com.google.gson.JsonArray;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.TabletScreens;
import dev.primitivesurvival.client.TribeTradeScreen;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.crafting.RecipeKnowledge;
import dev.primitivesurvival.entities.AnimalBrain;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.mounts.BolaEntity;
import dev.primitivesurvival.mounts.Mounts;
import dev.primitivesurvival.tribes.MolarReputation;
import dev.primitivesurvival.tribes.TradeMenu;
import dev.primitivesurvival.tribes.TribeTrade;
import dev.primitivesurvival.tribes.Tribes;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class TradePanda2867ClientTest implements FabricClientGameTest {
    private static final String BOW="primitive_survival:archery/horn_bow";

    private static void check(boolean value,String message) {
        if(!value)throw new AssertionError(message);
    }

    private static boolean catalogHas(InventoryRecipeBook book,String id) {
        try {
            var field=InventoryRecipeBook.class.getDeclaredField("recipes");
            field.setAccessible(true);
            return ((JsonArray)field.get(book)).asList().stream()
                .anyMatch(row->row.getAsJsonObject().get("id").getAsString().equals(id));
        } catch(ReflectiveOperationException err) {
            throw new AssertionError(err);
        }
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Recipes and panda 0.28.70");
            ui.setAllowCommands(true);
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()){
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> server=action->
                world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));

            server.accept(p->{
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(.5,301,.5);
                for(var pos:BlockPos.betweenClosed(new BlockPos(-8,300,-6),new BlockPos(8,300,44)))
                    p.level().setBlock(pos,Blocks.GRASS_BLOCK.defaultBlockState(),2);
                p.getInventory().clearContent();
                p.setAttached(MolarReputation.TYPE,128L);
                p.getInventory().setItem(9,new ItemStack(Minerals.GOLD_COIN,8));
                p.getInventory().setItem(10,new ItemStack(Archery.HORN,2));
                p.getInventory().setItem(11,new ItemStack(ModItems.RESIN));
                p.getInventory().setItem(12,new ItemStack(ModItems.ROPE));
            });
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen screen&&InventoryRecipeBook.get(screen).hasCatalog());
            c.runOnClient(mc->check(!catalogHas(InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()),BOW),"Locked bow is absent from the synchronized book"));
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(5);
            server.accept(p->{
                var npc=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);
                npc.setUUID(new UUID(0,28700));
                npc.setPos(.5,301,2.5);
                npc.configure(UUID.randomUUID(),"woodland",npc.blockPosition(),false);
                npc.job("merchant");
                npc.setNoAi(true);
                p.level().addFreshEntity(npc);
                TribeTrade.open(p,npc);
            });
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen&&mc.player.containerMenu instanceof TradeMenu menu&&bowSlot(menu)>=0);
            int bowSlot=c.computeOnClient(mc->bowSlot((TradeMenu)mc.player.containerMenu));
            c.waitTicks(4);
            c.takeScreenshot("2867-bow-lesson-before-selection");
            server.accept(p->check(p.containerMenu instanceof TradeMenu m&&m.stillValid(p),"Server player is within the trade range"));
            c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,bowSlot,0,ContainerInput.QUICK_MOVE,mc.player));
            c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu menu&&RecipeLessons.onTablet(menu.getSlot(TradeMenu.TAKE_START).getItem())==RecipeLessons.HORN_BOW);
            c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,0,0,ContainerInput.QUICK_MOVE,mc.player));
            c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu menu&&menu.status()==1);
            c.takeScreenshot("2867-bow-lesson-barter");
            c.clickScreenButton(Component.translatable("primitive.trade.accept").getString());
            c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu menu&&menu.status()==6&&bowSlot(menu)<0);
            server.accept(p->check(!RecipeKnowledge.hasLesson(p,RecipeLessons.HORN_BOW),"The transaction alone keeps the bow locked"));
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitFor(mc->RecipeLessons.onTablet(mc.player.getMainHandItem())==RecipeLessons.HORN_BOW);
            c.getInput().lookAt(180,-45);
            c.waitTicks(4);
            c.getInput().pressMouse(3);
            c.waitFor(mc->mc.gui.screen() instanceof TabletScreens.Reader reader&&reader.pageCount()==1);
            c.takeScreenshot("2869-actual-recipe-tablet-glyph-reader");
            server.accept(p->check(RecipeKnowledge.hasLesson(p,RecipeLessons.HORN_BOW)&&
                RecipeLessons.onTablet(p.getMainHandItem())==RecipeLessons.HORN_BOW,"A real use packet teaches and preserves the tablet"));
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitTicks(5);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen screen&&InventoryRecipeBook.get(screen).hasCatalog());
            c.runOnClient(mc->{
                var book=InventoryRecipeBook.get((InventoryScreen)mc.gui.screen());
                check(catalogHas(book,BOW),"The recipe appears in the first book sync after reading");
                book.select(BOW);
            });
            c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Archery.HORN_BOW));
            c.takeScreenshot("2867-learned-horn-bow");
            c.runOnClient(mc->mc.player.closeContainer());

            var panda=new AtomicReference<Panda>();
            var damage=new java.util.concurrent.atomic.AtomicInteger();
            server.accept(p->{
                p.teleportTo(.5,301,.5);
                p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                p.setHealth(100);
                var animal=EntityTypes.PANDA.create(p.level(),EntitySpawnReason.COMMAND);
                animal.setPos(.5,301,32.5);
                animal.setPersistenceRequired();
                p.level().addFreshEntity(animal);
                panda.set(animal);
            });
            c.waitTicks(30);
            server.accept(p->{
                check(AnimalBrain.get(panda.get()).state()==AnimalBrain.State.ROAM,"Panda stays calm beyond 25 blocks");
                damage.set(p.getStats().getValue(Stats.CUSTOM.get(Stats.DAMAGE_TAKEN)));
                p.teleportTo(panda.get().getX(),301,panda.get().getZ()-22);
            });
            c.waitTicks(25);
            server.accept(p->check(panda.get().getTarget()==p&&AnimalBrain.get(panda.get()).state()==AnimalBrain.State.ATTACK,
                "Panda targets the approaching player before taking a hit"));
            c.waitTicks(120);
            server.accept(p->{
                var animal=panda.get();
                PrimitiveSurvival.LOGGER.info("REVISION2867_PANDA_CHASE distance={} target={} panda={} player={} path={}",
                    animal.distanceTo(p),animal.getTarget(),animal.position(),p.position(),animal.getNavigation().getPath());
                if(p.getStats().getValue(Stats.CUSTOM.get(Stats.DAMAGE_TAKEN))==damage.get())
                    p.teleportTo(animal.getX(),301,animal.getZ()-5);
            });
            c.waitTicks(135);
            server.accept(p->{
                var animal=panda.get();
                check(p.getStats().getValue(Stats.CUSTOM.get(Stats.DAMAGE_TAKEN))>damage.get(),
                    "The unprovoked panda lands a real hit, state="+AnimalBrain.get(animal).state()+
                        " distance="+animal.distanceTo(p)+" path="+animal.getNavigation().getPath());
            });
            c.takeScreenshot("2867-panda-initiates-combat");
            server.accept(p->{
                panda.get().discard();
                String[] raw={"pine_log","willow_log","coca_log","tea_log","yew_log"};
                String[] stripped={"stripped_pine_log","willow_log","stripped_coca_log","stripped_tea_log","stripped_yew_log"};
                for(int i=0;i<raw.length;i++)for(int j=0;j<4;j++){
                    var block=BuiltInRegistries.BLOCK.getValue(Identifier.parse("primitive_survival:"+(j%2==0?raw[i]:stripped[i])));
                    var state=block.defaultBlockState().setValue(RotatedPillarBlock.AXIS,j<2?Direction.Axis.Y:Direction.Axis.Z);
                    if(i==1&&j%2==1)state=state.setValue(dev.primitivesurvival.brewing.HerbPlants.BARK,false);
                    p.level().setBlock(new BlockPos(i*2-4+j%2,301,5+j/2*2),state,3);
                }
                p.teleportTo(.5,305,1.5);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                p.setDeltaMovement(Vec3.ZERO);
            });
            c.getInput().lookAt(new BlockPos(0,301,6));
            c.waitTicks(25);
            c.takeScreenshot("2867-five-wood-species-y-and-z-axis");

            var bolaId=new java.util.concurrent.atomic.AtomicInteger();
            server.accept(p->{
                var bola=new BolaEntity(p.level(),p,new ItemStack(Mounts.BOLA));
                check(Math.abs(bola.getBbWidth()-.3)<.001&&Math.abs(bola.getBbHeight()-.3)<.001,
                    "Flight keeps the original collision dimensions");
                bola.setPos(.5,304,5);
                bola.setNoGravity(true);
                bola.setDeltaMovement(.015,0,0);
                p.level().addFreshEntity(bola);
                bolaId.set(bola.getId());
            });
            c.waitFor(mc->mc.level.getEntity(bolaId.get()) instanceof BolaEntity);
            c.runOnClient(mc->{
                var bola=(BolaEntity)mc.level.getEntity(bolaId.get());
                var renderer=mc.getEntityRenderDispatcher().getRenderer(bola);
                try {
                    var scale=renderer.getClass().getDeclaredField("scale");
                    scale.setAccessible(true);
                    check(Math.abs(scale.getFloat(renderer)*.5F*27F/32F-1F)<.0001F,"The opaque flight sprite spans one block");
                } catch(ReflectiveOperationException err) {
                    throw new AssertionError(err);
                }
            });
            c.getInput().lookAt(new BlockPos(0,304,5));
            c.takeScreenshot("2867-bola-one-block-flight-renderer");
        }
        PrimitiveSurvival.LOGGER.info("REVISION2867_CLIENT_OK lessonMouse=true catalogSync=true pandaFirstHit=true woodFaces=true bolaFlightBlocks=1");
    }

    private static int bowSlot(TradeMenu menu) {
        for(int slot=TradeMenu.NPC_START;slot<TradeMenu.GIVE_START;slot++)
            if(RecipeLessons.onTablet(menu.getSlot(slot).getItem())==RecipeLessons.HORN_BOW)return slot;
        return -1;
    }
}
