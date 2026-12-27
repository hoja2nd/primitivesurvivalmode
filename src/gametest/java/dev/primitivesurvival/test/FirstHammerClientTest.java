package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;

public final class FirstHammerClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static int count(ServerPlayer p,Item item){
        return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    private static ItemStack take(ServerPlayer p,Item item,int n){
        var out=new ItemStack(item,n);
        for(int i=0;i<36&&n>0;i++){
            var s=p.getInventory().getItem(i);
            if(s.is(item)){int amount=Math.min(s.getCount(),n);s.shrink(amount);n-=amount;}
        }
        check(n==0,"Short "+item+" by "+n);
        return out;
    }
    private static void craft(ServerPlayer p,String path,int amount){
        String id="primitive_survival:"+path;
        for(int i=0;i<amount;i++){
            var status=HandCrafting.select(p,id);
            check(status.isEmpty()&&HandCrafting.craft(p,id,1,Map.of()).equals("crafted:1"),path+" "+status+" "+p.getInventory().getNonEquipmentItems());
        }
    }
    private static FacilityBlockEntity place(ServerPlayer p,BlockPos at,int station){
        var block=Facilities.BLOCKS[station];
        take(p,block.asItem(),1);
        p.level().setBlockAndUpdate(at,block.defaultBlockState());
        var be=(FacilityBlockEntity)p.level().getBlockEntity(at);
        be.setItem(10,take(p,ModItems.EMBER,1));
        be.setItem(11,take(p,Items.OAK_PLANKS,station==Facilities.SMALL?12:42));
        be.bind(p);
        return be;
    }
    private static int heat(ServerPlayer p,FacilityBlockEntity be,Item item,int expected){
        int ticks=0,amount=0;
        while(amount<expected&&ticks<12000){
            FacilityBlockEntity.tick(p.level(),be.getBlockPos(),be.getBlockState(),be);
            ticks++;
            for(int i=9;i<be.getContainerSize();i++){
                if(!be.getItem(i).is(item))continue;
                var result=be.removeItemNoUpdate(i);
                amount+=result.getCount();
                check(p.getInventory().add(result),"Fit "+item);
            }
        }
        check(expected==amount,"Heating "+item+" "+amount+" "+be.selected+" "+be.progress);
        return ticks;
    }
    private static int forge(ServerPlayer p,FacilityBlockEntity be,String path,int n,Item item){
        var menu=new FacilityMenu(1,p.getInventory(),be);
        for(int i=0;i<n;i++)check(FacilityCrafting.select(p,menu,"primitive_survival:"+path).isEmpty(),path);
        return heat(p,be,item,n);
    }
    private static BlockPos water(ServerPlayer p){
        for(var at:BlockPos.spiralAround(p.blockPosition(),96,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.SOUTH)){
            var pos=p.level().getHeightmapPos(Heightmap.Types.WORLD_SURFACE,at).below();
            if(p.level().getBlockState(pos).is(Blocks.WATER))return pos.immutable();
        }
        throw new AssertionError("Natural water");
    }
    private static void measure(ServerPlayer p,boolean controlled){
        var w=p.level();
        check(w.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Natural world");
        p.setGameMode(GameType.SURVIVAL);
        var water=water(p);
        p.teleportTo(water.getX()+.5,water.getY()+.1,water.getZ()+.5);
        p.baseTick();p.baseTick();
        int blooms=2*RecipeCatalog.all().get("primitive_survival:refine_bloom").getAsJsonArray("materials").get(0).getAsJsonObject().get("count").getAsInt();
        int sand=blooms*9,pans=1;
        // Run the same raw-material route with successful rolls, then with the ordinary drop table.
        for(var stack:List.of(new ItemStack(ModItems.CHERT_PEBBLE,4),new ItemStack(ModItems.GRANITE_PEBBLE,2),
            new ItemStack(ModItems.BRANCH,32),new ItemStack(ModItems.PLANT_FIBER,64),new ItemStack(Items.OAK_LOG,16),
            new ItemStack(Items.CLAY_BALL,64),new ItemStack(Items.SAND,64),new ItemStack(Items.LEATHER,4)))
            check(p.getInventory().add(stack),"Raw supply");
        craft(p,"rope",10);craft(p,"chert_flakes",2);craft(p,"stone_knife",1);craft(p,"stone_axe",1);
        craft(p,"stone_hammer",1);craft(p,"oak_planks",16);craft(p,"bow_drill",1);craft(p,"ember",2);
        craft(p,"clay_furnace",1);craft(p,"sand_separator",pans);craft(p,"bellows",1);
        var small=place(p,water.offset(2,1,0),Facilities.SMALL);
        small.setItem(4,take(p,ModItems.UNFIRED_SAND_SEPARATOR,pans));
        int prep=heat(p,small,ModItems.SAND_SEPARATOR,pans);
        small.setItem(4,take(p,Items.CLAY_BALL,6));
        prep+=heat(p,small,Items.BRICK,6);
        craft(p,"large_hearth",1);
        var large=place(p,water.offset(-2,1,0),Facilities.LARGE);
        large.setItem(20,take(p,ModItems.BELLOWS,1));
        var rolls=new Random(42);
        int attempts=0;
        while(count(p,ModItems.IRON_SAND)<sand){
            check(++attempts<=640,"Insufficient sand in benchmark");
            if(count(p,Items.SAND)==0)check(p.getInventory().add(new ItemStack(Items.SAND,64)),"Raw sand");
            if(!p.getMainHandItem().is(ModItems.SAND_SEPARATOR)){
                if(count(p,ModItems.SAND_SEPARATOR)==0){
                    craft(p,"sand_separator",1);
                    small.setItem(4,take(p,ModItems.UNFIRED_SAND_SEPARATOR,1));
                    prep+=heat(p,small,ModItems.SAND_SEPARATOR,1);
                    pans++;
                }
                var pan=take(p,ModItems.SAND_SEPARATOR,1);
                var old=p.getMainHandItem();
                p.setItemInHand(InteractionHand.MAIN_HAND,pan);
                if(!old.isEmpty())check(p.getInventory().add(old),"Free hand");
            }
            ModItems.SAND_SEPARATOR.use(w,p,InteractionHand.MAIN_HAND);
            check(p.isUsingItem(),"Natural water "+water);
            PanningRevisionGameTests.useTicks(p,39);
            p.getRandom().setSeed(controlled?PanningRevisionGameTests.ironSeed():rolls.nextLong());
            PanningRevisionGameTests.useTicks(p,1);
            for(var e:w.getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3))){
                if(e.getItem().is(ModItems.IRON_SAND)&&p.getInventory().add(e.getItem()))e.discard();
            }
        }
        check(count(p,ModItems.IRON_SAND)==sand,"Actual pan drops");
        p.containerMenu=new FacilityMenu(1,p.getInventory(),large);
        int smelt=0;
        if(blooms==2){
            for(int i=0;i<9;i++)large.setItem(i,take(p,ModItems.IRON_SAND,2));
            smelt=heat(p,large,ModItems.IRON_PIECE,18);
        }else for(int i:new int[]{64,8}){
            large.setItem(4,take(p,ModItems.IRON_SAND,i));
            smelt+=heat(p,large,ModItems.IRON_PIECE,i);
        }
        int forge=forge(p,large,"refine_iron_pieces",blooms,ModItems.IRON_BLOOM);
        forge+=forge(p,large,"refine_bloom",2,Items.IRON_INGOT);
        forge+=forge(p,large,"iron_hammer_head",1,ModItems.IRON_HAMMER_HEAD);
        p.containerMenu=p.inventoryMenu;
        craft(p,"iron_hammer",1);
        check(count(p,ModItems.IRON_HAMMER)==1,"First iron hammer");
        System.out.println("FIRST_HAMMER controlled="+controlled+" attempts="+attempts+" water="+water+" pans="+pans+" sand="+sand+" blooms="+blooms+" prep="+prep
            +" panTicks="+(attempts*40)+" smelt="+smelt+" forge="+forge+" total="+(prep+attempts*40+smelt+forge));
    }
    @Override public void runTest(ClientGameTestContext c){
        for(boolean controlled:new boolean[]{true,false})try(var w=c.worldBuilder().adjustSettings(ui->{
            ui.setWorldType(ui.getNormalPresetList().getFirst());
            ui.setName("First hammer");ui.setSeed("42");
        }).create()){
            c.waitFor(mc->mc.player!=null&&mc.level!=null&&mc.gui.overlay()==null);
            w.getServer().runOnServer(s->measure(w.getConnection().getServerPlayer(),controlled));
        }
    }
}
