package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.tutorial.TutorialLessons;
import dev.primitivesurvival.tutorial.TutorialNature;
import dev.primitivesurvival.tutorial.TutorialFinale;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

/** Built offline into a flat saved world: six themed rooms, no sign blocks or command blocks. */
public final class TutorialLayout {
    public static final int Y=TutorialLessons.Y;
    private static void put(ServerLevel w,int x,int y,int z,BlockState s){w.setBlock(new BlockPos(x,y,z),s,2);}
    private static ItemStack s(Item i,int n){return new ItemStack(i,n);}
    private static void supplies(ServerLevel w,int base,ItemStack... contents){
        var at=new BlockPos(base+3,Y,3);w.setBlock(at,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.NORTH),2);
        var chest=(Container)w.getBlockEntity(at);for(int i=0;i<contents.length;i++)chest.setItem(i,contents[i]);chest.setChanged();
    }
    public static void build(ServerLevel w){build(w,-1);}
    public static void build(ServerLevel w,int only){
        for(int x=-1;x<=13;x++)for(int z=-1;z<=0;z++)w.getChunk(x,z);
        if(only<0)for(int x=0;x<=156;x++)for(int z=-7;z<=7;z++)for(int y=w.getMinY();y<Y-1;y++)put(w,x,y,z,(y==w.getMinY()?Blocks.BEDROCK:Blocks.DIRT).defaultBlockState());
        Block[] floors={Blocks.GRASS_BLOCK,Blocks.COARSE_DIRT,Blocks.GRASS_BLOCK,Blocks.POLISHED_BASALT,dev.primitivesurvival.world.Geology.ROCKS.get("sandstone"),Blocks.BRICKS,Blocks.POLISHED_ANDESITE,Blocks.OAK_PLANKS};
        Block[] walls={Blocks.MOSSY_COBBLESTONE,Blocks.DEEPSLATE_BRICKS,Blocks.OAK_PLANKS,Blocks.POLISHED_BLACKSTONE_BRICKS,Blocks.SMOOTH_SANDSTONE,Blocks.TERRACOTTA,Blocks.STONE_BRICKS,Blocks.STRIPPED_OAK_LOG};
        Block[] roofs={Blocks.OAK_LEAVES,Blocks.DARK_OAK_PLANKS,Blocks.OAK_PLANKS,Blocks.DEEPSLATE_TILES,Blocks.CUT_SANDSTONE,Blocks.SPRUCE_PLANKS,Blocks.SMOOTH_STONE,Blocks.TERRACOTTA};
        for(var lesson:TutorialLessons.ALL.subList(0,TutorialFinale.COUNT)){int b=lesson.base(),room=lesson.index();if(only>=0&&only!=room)continue;
            for(int x=b;x<=b+22;x++)for(int z=-7;z<=7;z++){
                put(w,x,Y-1,z,floors[room].defaultBlockState());put(w,x,Y+6,z,room==0?Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true):roofs[room].defaultBlockState());
                for(int y=Y;y<Y+6;y++){
                    boolean edge=x==b||x==b+22||z==-7||z==7;
                    BlockState state=edge?walls[room].defaultBlockState():Blocks.AIR.defaultBlockState();
                    if(room>1&&edge&&(z==-7||z==7)&&x>b+2&&x<b+20&&y>=Y+2&&y<=Y+3)state=Blocks.GLASS.defaultBlockState();
                    put(w,x,y,z,state);
                }
            }
            if(room>1)for(int x=b+4;x<=b+18;x+=7)put(w,x,Y+6,0,Blocks.GLOWSTONE.defaultBlockState());
            if(lesson.index()>0){int entry=room==5?5:0;put(w,b,Y,entry,Blocks.AIR.defaultBlockState());put(w,b,Y+1,entry,Blocks.AIR.defaultBlockState());}
            if(room==0){w.setBlock(lesson.door(),Blocks.STONE.defaultBlockState(),2);w.setBlock(lesson.door().above(),Blocks.OAK_LOG.defaultBlockState(),2);}
            else{
                var door=Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST).setValue(DoorBlock.HINGE,DoorHingeSide.LEFT);
                var exit=room==4?TutorialFinale.BARBARIAN_EXIT:room==5?TutorialFinale.EXIT:lesson.door();w.setBlock(exit,door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),2);w.setBlock(exit.above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
                if(room!=5)w.setBlock(room==4?TutorialFinale.BARBARIAN_PLATE:lesson.plate(),Blocks.STONE_PRESSURE_PLATE.defaultBlockState(),2);
            }
            TutorialNature.phase(w,lesson,0);
            int center=room==4?5:0;
            if(room==4)for(int z=-2;z<=2;z++)for(int y=Y-1;y<=Y+6;y++)put(w,b+23,y,z,y==Y-1?Blocks.STONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState());
            for(int z=center-2;z<=center+2;z++)for(int y=Y-1;y<=Y+6;y++)put(w,b+23,y,z,(y==Y-1||y==Y+6||Math.abs(z-center)==2)?Blocks.STONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState());
        }
        if(only<0||only==0)for(var resource:TutorialNature.FIRST)w.setBlock(resource.pos(),SurfaceResources.oriented(resource.block(),resource.pos(),w.getSeed()),2);
        if(only<0||only==1)for(var resource:TutorialNature.SECOND)w.setBlock(resource.pos(),SurfaceResources.oriented(resource.block(),resource.pos(),w.getSeed()),2);
        if(only<0||only==1){w.setBlock(TutorialNature.DARK_RESIN,dev.primitivesurvival.world.Pines.LOG.defaultBlockState().setValue(dev.primitivesurvival.world.Pines.PineLog.RESIN_LEVEL,3),2);w.setBlock(TutorialNature.DARK_LIGHT,Blocks.GLOWSTONE.defaultBlockState(),2);}
        if(only<0||only==2){var chicken=EntityTypes.CHICKEN.create(w,EntitySpawnReason.COMMAND);chicken.setPos(60.5,Y,-1.5);chicken.setPersistenceRequired();chicken.addTag(TutorialNature.CHICKEN);TutorialResets.mark(chicken,2,w);w.addFreshEntity(chicken);}
        // Four real hot large hearths, with finite coal and bellows; each input grid lacks one item.
        if(only<0||only==3){for(int i=0;i<4;i++){
            var at=TutorialFinale.HEARTHS.get(i);w.setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState().setValue(BlockStateProperties.LIT,true).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH),2);
            var furnace=(FacilityBlockEntity)w.getBlockEntity(at);furnace.setItem(FacilityBlockEntity.EMBER,s(ModItems.EMBER,1));Embers.maintain(furnace.getItem(FacilityBlockEntity.EMBER));furnace.setItem(FacilityBlockEntity.BELLOWS,s(ModItems.BELLOWS,1));furnace.setItem(FacilityBlockEntity.FUEL,s(Items.COAL,64));furnace.burn=furnace.totalBurn=3200000;furnace.batch=1;
            if(i==1){furnace.selected="primitive_survival:refine_iron_pieces";for(int slot=0;slot<8;slot++)furnace.setItem(slot,s(ModItems.IRON_PIECE,1));}
            if(i==2){furnace.selected="primitive_survival:refine_bloom";for(int slot:new int[]{0,1,3})furnace.setItem(slot,s(ModItems.IRON_BLOOM,1));}
            if(i==3){furnace.selected="primitive_survival:weapons/iron_longsword";furnace.setItem(2,s(Items.IRON_INGOT,1));furnace.setItem(4,s(Items.IRON_INGOT,1));furnace.setItem(FacilityBlockEntity.TOOL,s(ModItems.IRON_HAMMER,1));}
            furnace.setChanged();
        }
        put(w,75,Y,-1,dev.primitivesurvival.world.Geology.ORES.get("hematite_ore").defaultBlockState());
        var stoneBarrel=new BlockPos(91,Y,2);w.setBlock(stoneBarrel,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.NORTH),2);((Container)w.getBlockEntity(stoneBarrel)).setItem(0,s(Minerals.WHETSTONE,1));}
        if(only<0||only==4){TutorialHousing.build(w,4); // Exactly one house in the barbarian camp.
        var barbarian=Tribes.TYPES.get("neanderthal").create(w,EntitySpawnReason.COMMAND);barbarian.configure(UUID.randomUUID(),"neanderthal",new BlockPos(108,Y,-2),false);barbarian.setHomeTo(new BlockPos(108,Y,0),32);barbarian.setPos(108.5,Y,2.5);barbarian.setPersistenceRequired();barbarian.addTag(TutorialFinale.BARBARIAN);TutorialResets.mark(barbarian,4,w);barbarian.setItemSlot(EquipmentSlot.MAINHAND,s(ModItems.STONE_AXE,1));w.addFreshEntity(barbarian);}
        if(only<0||only==5){TutorialHousing.build(w,5);
        var resident=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);resident.configure(UUID.randomUUID(),"woodland",new BlockPos(127,Y,-3),false);resident.job("resident");resident.setNoAi(true);resident.setPermanentlyInvulnerable(true);resident.setPersistenceRequired();resident.setPos(127.5,Y,3.5);resident.setCustomName(Component.literal("연습 부족민"));resident.setCustomNameVisible(true);resident.addTag(TutorialFinale.RESIDENT);TutorialResets.mark(resident,5,w);w.addFreshEntity(resident);
        resident.tradeAllowed(new net.minecraft.server.level.ServerPlayer(w.getServer(),w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TutorialBuilder"),net.minecraft.server.level.ClientInformation.createDefault()));resident.stock().clearContent();resident.stock().setItem(0,s(Minerals.GOLD_COIN,1));
        var trader=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.COMMAND);trader.setNoAi(true);trader.setPermanentlyInvulnerable(true);trader.setPersistenceRequired();trader.setDespawnDelay(Integer.MAX_VALUE);trader.setPos(136.5,Y,3.5);trader.setCustomName(Component.literal("열쇠를 파는 떠돌이 상인"));trader.setCustomNameVisible(true);trader.addTag(TutorialFinale.MERCHANT);TutorialResets.mark(trader,5,w);w.addFreshEntity(trader);var stock=((RoamingTraderAccess)trader).stock();stock.clearContent();stock.setItem(0,TutorialFinale.key());
        var goods=new BlockPos(123,Y,3);w.setBlock(goods,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.NORTH),2);((Container)w.getBlockEntity(goods)).setItem(0,s(Items.LEATHER,16));}
        if(only<0||only==5){put(w,143,Y-1,5,Blocks.BRICKS.defaultBlockState());put(w,143,Y,5,Blocks.AIR.defaultBlockState());put(w,143,Y+1,5,Blocks.AIR.defaultBlockState());}
        if(only<0||only==5)for(int x=144;x<=156;x++)for(int z=-7;z<=7;z++)put(w,x,Y-1,z,Blocks.STONE_BRICKS.defaultBlockState());
    }
}
