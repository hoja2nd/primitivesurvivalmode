package dev.primitivesurvival.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.primitivesurvival.*;
import dev.primitivesurvival.network.HandPayloads;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import static dev.primitivesurvival.metallurgy.FacilityBlockEntity.*;

public final class Hearth328GameTests {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static FacilityBlockEntity hearth(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(1,2,1));
        h.getLevel().setBlockAndUpdate(pos,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
        var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(pos);
        be.setItem(EMBER,new ItemStack(ModItems.EMBER));
        be.setItem(FUEL,new ItemStack(Items.CHARCOAL,4));
        return be;
    }
    private static ServerPlayer owner(GameTestHelper h,FacilityBlockEntity be){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(be.getBlockPos()));be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);return p;
    }
    private static void tick(GameTestHelper h,FacilityBlockEntity be,int count){
        for(int i=0;i<count;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
    }
    private static FacilityBlockEntity reload(GameTestHelper h,FacilityBlockEntity be,net.minecraft.nbt.CompoundTag saved){
        var copy=(FacilityBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());
        copy.setLevel(h.getLevel());return copy;
    }
    private static JsonObject bookRequest(FacilityMenu menu) {
        var request = RecipeBookPackets.message(menu);
        request.addProperty("facility", true);
        request.addProperty("browse_revision", "");
        request.addProperty("select", "primitive_survival:iron_plates");
        return request;
    }

    private static List<JsonObject> recordReplies(GameTestHelper h, ServerPlayer player) {
        var replies = new ArrayList<JsonObject>();
        new ServerGamePacketListenerImpl(h.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND),
            player, CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(Packet<?> packet) {
                if (packet instanceof ClientboundCustomPayloadPacket custom && custom.payload() instanceof HandPayloads.Sync sync)
                    replies.add(JsonParser.parseString(sync.json()).getAsJsonObject());
            }
        };
        return replies;
    }

    private static void checkDistillation(ServerPlayer player, List<JsonObject> replies, String recipe, String problem) {
        replies.clear();
        var request = bookRequest((FacilityMenu)player.containerMenu);
        request.remove("select");
        HandCrafting.receive(player, request);
        var list = replies.stream().filter(msg -> msg.has("recipes")).findFirst().orElseThrow();
        var row = list.getAsJsonArray("recipes").asList().stream().map(e -> e.getAsJsonObject())
            .filter(e -> e.get("id").getAsString().equals(recipe)).findFirst().orElseThrow();
        check(row.get("available").getAsBoolean() == problem.isEmpty(), "Availability for " + recipe);
        check(problem.isEmpty() ? !row.has("apparatus_problem") : problem.equals(row.get("apparatus_problem").getAsString()),
            "Missing condition for " + recipe + " " + problem);
        if (!problem.isEmpty()) {
            request.addProperty("select", recipe);
            replies.clear();
            HandCrafting.receive(player,request);
            var result = replies.stream().filter(msg -> msg.has("recipes")).findFirst().orElseThrow();
            check(result.get("status").getAsString().equals(problem), "Selection and list agree for " + recipe);
        }
    }

    @GameTest public void distillationBookUsesLiveRetortSlots(GameTestHelper h) {
        var be = hearth(h);
        var player = owner(h, be);
        var replies = recordReplies(h, player);
        String mercury = "primitive_survival:distill_mercury", zinc = "primitive_survival:distill_zinc";
        player.getInventory().setItem(0, new ItemStack(Minerals.CINNABAR));
        player.getInventory().setItem(1, new ItemStack(Minerals.SPHALERITE));
        player.getInventory().setItem(2, new ItemStack(Items.GLASS_BOTTLE));
        checkDistillation(player,replies,mercury,"distiller_required");
        checkDistillation(player,replies,zinc,"distiller_required");
        h.getLevel().setBlockAndUpdate(be.getBlockPos().above(),Distiller.BLOCK.defaultBlockState());
        var retort = be.distiller();
        checkDistillation(player,replies,mercury,"distiller_bottle_required");
        checkDistillation(player,replies,zinc,"");
        retort.setItem(DistillerBlockEntity.BOTTLE,new ItemStack(Items.GLASS_BOTTLE));
        retort.setItem(DistillerBlockEntity.OUTPUT,new ItemStack(Minerals.ZINC_NUGGET,63));
        checkDistillation(player,replies,mercury,"distiller_output_full");
        checkDistillation(player,replies,zinc,"");
        retort.getItem(DistillerBlockEntity.OUTPUT).grow(1);
        checkDistillation(player,replies,zinc,"distiller_output_full");
        check(be.getItem(4).isEmpty() && player.getInventory().countItem(Minerals.CINNABAR)==1
            && player.getInventory().countItem(Minerals.SPHALERITE)==1,"Blocked requests move no materials");
        retort.setItem(DistillerBlockEntity.OUTPUT,ItemStack.EMPTY);
        checkDistillation(player,replies,mercury,"");
        check(FacilityCrafting.select(player,(FacilityMenu)player.containerMenu,mercury).isEmpty()
            && be.plan().crafted()==1,"Ready mercury has a valid production plan");
        tick(h,be,240);
        check(retort.getItem(0).isEmpty() && retort.getItem(1).is(Minerals.MERCURY_BOTTLE)
            && player.getInventory().countItem(Items.GLASS_BOTTLE)==1,"Only the retort bottle is consumed");
        checkDistillation(player,replies,mercury,"distiller_bottle_required");
        h.getLevel().removeBlock(be.getBlockPos().above(),false);
        checkDistillation(player,replies,zinc,"distiller_required");
        h.succeed();
    }

    @GameTest public void delayedHearthRequestsCannotChangeAnotherMenu(GameTestHelper h) {
        var a = hearth(h);
        var pos = a.getBlockPos().east();
        h.getLevel().setBlockAndUpdate(pos, Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
        var b = (FacilityBlockEntity)h.getLevel().getBlockEntity(pos);
        var player = owner(h, a);
        var replies = recordReplies(h, player);
        player.getInventory().setItem(0, new ItemStack(ModItems.IRON_HAMMER));
        player.getInventory().setItem(1, new ItemStack(Items.IRON_INGOT, 3));
        var old = bookRequest((FacilityMenu)player.containerMenu);
        var menu = new FacilityMenu(2, player.getInventory(), b);
        player.containerMenu = menu;
        var current = bookRequest(menu);
        HandCrafting.receive(player, current);
        check(replies.size() == 3 && replies.stream().allMatch(reply -> RecipeBookPackets.matches(menu, reply))
            && replies.stream().anyMatch(reply -> reply.has("recipes"))
            && replies.stream().anyMatch(reply -> reply.has("browse_recipes"))
            && replies.stream().anyMatch(reply -> reply.has("preview")), "B receives its own catalog, navigation and preview");
        check(b.selected.equals("primitive_survival:iron_plates") && b.batch == 1
            && b.getItem(4).getCount() == 1 && player.getInventory().countItem(Items.IRON_INGOT) == 2,
            "A normal request prepares one batch");
        replies.clear();
        var list = old.deepCopy();
        list.remove("select");
        var missing = current.deepCopy();
        missing.remove("menu");
        var fraction = current.deepCopy();
        fraction.addProperty("menu", 2.5);
        var wrongStation = current.deepCopy();
        wrongStation.addProperty("station", "small_hearth");
        var wrongType = current.deepCopy();
        wrongType.addProperty("furnace", true);
        var disabled = current.deepCopy();
        disabled.addProperty("facility", false);
        FacilityCrafting.request(player, old);
        for (var request : List.of(old, list, missing, fraction, wrongStation, wrongType, disabled))
            HandCrafting.receive(player, request);
        check(replies.isEmpty() && b.batch == 1 && b.getItem(4).getCount() == 1
            && player.getInventory().countItem(Items.IRON_INGOT) == 2, "Rejected requests leave B and supplies intact");
        player.setPos(Vec3.atCenterOf(pos).add(20, 0, 0));
        HandCrafting.receive(player, current);
        player.containerMenu = player.inventoryMenu;
        HandCrafting.receive(player, current);
        check(replies.isEmpty() && b.batch == 1 && a.selected.isEmpty() && a.getItem(4).isEmpty(),
            "Out-of-range and closed menus cannot select or reply");
        h.succeed();
    }

    @GameTest public void tutorialMigrationOnlyRemovesUntouchedKit(GameTestHelper h){
        var at=dev.primitivesurvival.tutorial.TutorialFinale.HEARTHS.get(2);
        for(int scenario=0;scenario<11;scenario++){
            var be=new FacilityBlockEntity(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
            be.setLevel(h.getLevel());
            be.batch=1;be.selected="primitive_survival:refine_bloom";
            for(int i:new int[]{0,1,3})be.setItem(i,new ItemStack(ModItems.IRON_BLOOM));
            switch(scenario){
                case 1->be.setItem(4,new ItemStack(ModItems.IRON_BLOOM));
                case 2->be.setItem(8,new ItemStack(Items.CLAY_BALL));
                case 3->be.getItem(1).grow(1);
                case 4->be.setItem(2,be.removeItemNoUpdate(1));
                case 5->be.progress=211;
                case 6->be.batch=2;
                case 7->be.selected="primitive_survival:refine_iron_pieces";
                case 8->be.setItem(OUTPUT,new ItemStack(Items.IRON_INGOT));
                case 9->be.setItem(outputSlot(8),new ItemStack(Items.BRICK));
                case 10->be.getItem(0).set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("my iron"));
            }
            var before=be.saveWithFullMetadata(h.getLevel().registryAccess());
            var copy=reload(h,be,before);
            for(int pass=0;pass<2;pass++){
                dev.primitivesurvival.tutorial.TutorialHearthRepair.removeOldBlooms(copy);
                var after=copy.saveWithFullMetadata(h.getLevel().registryAccess());
                if(scenario==0)check(copy.isEmpty()&&copy.batch==0,"Unused kit removed");
                else check(before.equals(after),"Preserve edited case "+scenario+" pass "+pass);
                copy=reload(h,copy,after);
            }
        }
        h.succeed();
    }

    @GameTest public void nineSimultaneousAndMixedDurations(GameTestHelper h){
        var be=hearth(h);
        for(int i=0;i<9;i++)be.setItem(i,new ItemStack(ModItems.HEMATITE));
        tick(h,be,199);
        for(int i=0;i<9;i++)check(be.cellProgress(i)==199&&be.getItem(outputSlot(i)).isEmpty(),"All nine heating");
        tick(h,be,1);
        for(int i=0;i<9;i++){
            var out=be.removeItemNoUpdate(outputSlot(i));
            check(out.is(ModItems.IRON_PIECE)&&out.getCount()==1&&be.getItem(i).isEmpty(),"Nine simultaneous results "+i);
        }
        var player=owner(h,be);
        player.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));
        be.setItem(0,new ItemStack(ModItems.IRON_BLOOM));
        be.setItem(8,new ItemStack(Items.CLAY_BALL,2));
        tick(h,be,200);
        check(be.cellProgress(0)==200&&be.getItem(outputSlot(0)).isEmpty()&&be.getItem(outputSlot(8)).is(Items.BRICK),"Different times");
        tick(h,be,100);
        check(be.getItem(outputSlot(0)).is(Items.IRON_INGOT)&&be.cellProgress(8)==100,"Independent second batch");
        check(be.getItem(FUEL).getCount()==3&&be.burn==be.totalBurn-499,"One fuel charge");
        h.succeed();
    }

    @GameTest public void forgePausesAndOnlyAnOpenMenuRunsBellows(GameTestHelper h){
        var be=hearth(h);
        var first=owner(h,be);
        var second=owner(h,be);
        first.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
        second.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
        be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));
        be.setItem(0,new ItemStack(ModItems.HEMATITE));
        be.setItem(4,new ItemStack(Items.IRON_INGOT));
        tick(h,be,10);
        check(be.cellProgress(0)==20&&be.cellProgress(4)==20,"Two viewers give a single bonus");
        second.containerMenu=second.inventoryMenu;
        tick(h,be,10);
        check(be.cellProgress(0)==40&&be.cellProgress(4)==40,"The remaining viewer takes over");
        first.containerMenu=first.inventoryMenu;
        tick(h,be,30);
        check(be.cellProgress(0)==70&&be.cellProgress(4)==40,"Nearby owner cannot forge with a closed menu");
        var otherPos=be.getBlockPos().east();
        h.getLevel().setBlockAndUpdate(otherPos,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        var other=(FacilityBlockEntity)h.getLevel().getBlockEntity(otherPos);
        second.containerMenu=new FacilityMenu(2,second.getInventory(),other);
        tick(h,be,10);
        check(be.cellProgress(0)==80&&be.cellProgress(4)==40,"Different hearth");
        first.containerMenu=new FacilityMenu(3,first.getInventory(),be);
        tick(h,be,79);
        check(be.getItem(OUTPUT).isEmpty()&&be.cellProgress(4)==198,"Resume without any offline work");
        tick(h,be,1);
        check(be.getItem(OUTPUT).getCount()==2&&be.getItem(outputSlot(0)).is(ModItems.IRON_PIECE)
            &&first.getInventory().getItem(0).getDamageValue()==1&&second.getInventory().getItem(0).getDamageValue()==0,"Only the operator pays");
        be.clearContent();
        be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));
        be.setItem(3,new ItemStack(Items.IRON_INGOT));
        be.setItem(4,new ItemStack(Items.IRON_INGOT));
        tick(h,be,15);
        first.containerMenu=first.inventoryMenu;
        tick(h,be,205);
        check(be.progress==30&&be.getItem(OUTPUT).isEmpty()&&be.getItem(3).getCount()==1&&be.getItem(4).getCount()==1,
            "A closed forge reserves the pattern");
        first.containerMenu=new FacilityMenu(4,first.getInventory(),be);
        tick(h,be,85);
        check(be.getItem(OUTPUT).is(ModItems.IRON_HAMMER_HEAD),"Shared recipe resumes");
        h.succeed();
    }

    @GameTest public void sharedFuelAndBlockedLane(GameTestHelper h){
        var be=hearth(h);
        for(int i=0;i<9;i++)be.setItem(i,new ItemStack(ModItems.HEMATITE,2));
        tick(h,be,80);
        int blocked=outputSlot(6);
        be.setItem(blocked,new ItemStack(ModItems.IRON_PIECE,64));
        tick(h,be,120);
        check(be.getItem(FUEL).getCount()==3&&be.burn==be.totalBurn-199,"One heat source");
        for(int i=0;i<9;i++){
            check(be.getItem(i).getCount()==(i==6?2:1)&&be.getItem(outputSlot(i)).getCount()==(i==6?64:1),"Output "+i);
            check(be.cellProgress(i)==(i==6?80:0),"Independent timers "+i);
        }
        be.removeItemNoUpdate(blocked);
        owner(h,be);
        be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));
        tick(h,be,59);check(be.getItem(blocked).isEmpty(),"No early finish");
        tick(h,be,1);check(be.getItem(blocked).is(ModItems.IRON_PIECE),"Resumes from 80");
        tick(h,be,40);
        for(int i=0;i<9;i++)check(be.getItem(outputSlot(i)).getCount()==(i==6?1:2),"Bellows "+i);
        check(Arrays.stream(be.getSlotsForFace(Direction.DOWN)).distinct().count()==9,"All accessible below");
        h.succeed();
    }

    @GameTest public void independentClocksAndLegacyStorage(GameTestHelper h){
        var be=hearth(h);
        be.setItem(2,new ItemStack(ModItems.HEMATITE,2));be.setItem(TOOL,new ItemStack(ModItems.STONE_HAMMER));
        be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));be.setItem(OUTPUT,new ItemStack(Items.BRICK,12));
        tick(h,be,35);
        var old=be.saveWithFullMetadata(h.getLevel().registryAccess());
        old.putInt("InventoryVersion",2);
        for(String name:List.of("Heat2","HeatRecipe2","HeatItem2","Parallel"))old.remove(name);
        var loaded=reload(h,be,old);
        check(loaded.progress==35&&loaded.getItem(OUTPUT).getCount()==12&&loaded.getItem(TOOL).is(ModItems.STONE_HAMMER)
            &&loaded.getItem(FUEL).getCount()==3&&loaded.burn==be.burn&&loaded.getItem(BELLOWS).is(ModItems.BELLOWS),"v2 prefix and progress");
        loaded.setItem(8,new ItemStack(Items.CLAY_BALL));
        tick(h,loaded,30);
        check(loaded.cellProgress(2)==65&&loaded.cellProgress(8)==30,"Old timer assigned once");
        var copy=reload(h,loaded,loaded.saveWithFullMetadata(h.getLevel().registryAccess()));
        tick(h,copy,135);
        check(copy.getItem(outputSlot(2)).is(ModItems.IRON_PIECE)&&copy.cellProgress(8)==165,"New timers survive reload");
        tick(h,copy,35);
        check(copy.getItem(outputSlot(8)).is(Items.BRICK)&&copy.getItem(OUTPUT).getCount()==12,"Mixed outputs");
        copy.setItem(2,new ItemStack(Items.CLAY_BALL));
        tick(h,copy,1);
        check(copy.cellProgress(2)==0&&copy.getItem(outputSlot(2)).is(ModItems.IRON_PIECE),"Incompatible output blocks the replacement");
        copy.removeItemNoUpdate(outputSlot(2));
        tick(h,copy,1);
        check(copy.cellProgress(2)==1,"Changing material resets only its clock");
        copy.setItem(FUEL,ItemStack.EMPTY);copy.burn=1;
        tick(h,copy,10);check(copy.burn==0&&copy.cellProgress(2)==0,"Cold hearth stops");
        copy.setItem(FUEL,new ItemStack(Items.CHARCOAL));copy.setItem(EMBER,ItemStack.EMPTY);
        tick(h,copy,10);check(copy.burn==0&&!copy.getItem(FUEL).isEmpty(),"Ignition required");
        copy.setItem(EMBER,new ItemStack(ModItems.EMBER));
        tick(h,copy,200);check(copy.getItem(outputSlot(2)).is(Items.BRICK),"Reignited");
        h.succeed();
    }

    @GameTest public void layoutReservesInputsBeforeToolsOrSpace(GameTestHelper h){
        var be=hearth(h);var p=owner(h,be);
        var hammer=new ItemStack(ModItems.IRON_HAMMER);
        p.getInventory().setItem(0,hammer);
        be.setItem(4,new ItemStack(Items.IRON_INGOT));
        tick(h,be,180);
        check(be.cellProgress(4)==180,"Loose metal starts plate");
        be.setItem(3,new ItemStack(Items.IRON_INGOT));p.getInventory().setItem(0,ItemStack.EMPTY);
        tick(h,be,210);
        check(be.progress==0&&be.cellProgress(4)==0&&be.selected.endsWith("iron_hammer_head"),"Pattern waits for tool "+be.selected);
        p.getInventory().setItem(0,hammer);be.setItem(OUTPUT,new ItemStack(Items.BRICK,64));
        tick(h,be,210);
        check(!be.getItem(3).isEmpty()&&!be.getItem(4).isEmpty()&&be.getItem(outputSlot(3)).isEmpty()&&ToolWear.damage(hammer)==0,"Reserved with blocked center");
        be.removeItemNoUpdate(OUTPUT);tick(h,be,199);
        check(be.getItem(OUTPUT).isEmpty()&&be.progress==199,"No inherited heat");
        tick(h,be,1);
        check(be.getItem(OUTPUT).is(ModItems.IRON_HAMMER_HEAD)&&be.getItem(3).isEmpty()&&be.getItem(4).isEmpty()
            &&ToolWear.damage(p.getInventory().getItem(0))==2,"Exactly one forge");
        h.succeed();
    }

    @GameTest public void bookPouchAndBreakConserveItems(GameTestHelper h){
        var be=hearth(h);var p=owner(h,be);
        var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
        var bag=MaterialPouch.get(p);
        bag.setItem(31,new ItemStack(ModItems.IRON_PIECE,9));
        be.setItem(0,new ItemStack(ModItems.HEMATITE,2));
        tick(h,be,180);
        check(FacilityCrafting.select(p,menu,"primitive_survival:refine_iron_pieces").isEmpty(),"Book replaces loose input");
        tick(h,be,299);
        check(be.progress==299&&be.getItem(9).isEmpty()&&p.getInventory().countItem(ModItems.HEMATITE)==2
            &&bag.getItem(31).isEmpty(),"Book returned original stack and reset heat");
        tick(h,be,1);
        check(be.getItem(9).is(ModItems.IRON_BLOOM),"Consolidated");
        menu.clickMenuButton(p,2);
        for(int i=0;i<9;i++)if(i!=4)be.setItem(outputSlot(i),new ItemStack(Items.BRICK,i+1));
        int slot=menu.resultIndex(8);
        check(menu.getSlot(slot).getContainerSlot()==outputSlot(8)&&!menu.getSlot(slot).mayPlace(new ItemStack(Items.BRICK)),"Read only");
        menu.quickMoveStack(p,slot);
        check(be.getItem(outputSlot(8)).isEmpty()&&bag.countItem(Items.BRICK)==9,"Shift to second pouch page");
        p.containerMenu=p.inventoryMenu;
        var pos=be.getBlockPos();
        h.getLevel().destroyBlock(pos,false);
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1));
        check(drops.stream().filter(e->e.getItem().is(Items.BRICK)).mapToInt(e->e.getItem().getCount()).sum()==31
            &&drops.stream().filter(e->e.getItem().is(ModItems.IRON_BLOOM)).mapToInt(e->e.getItem().getCount()).sum()==1,"Break returns remaining results once");
        h.succeed();
    }
}
