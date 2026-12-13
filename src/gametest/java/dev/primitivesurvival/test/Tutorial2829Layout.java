package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.tutorial.TutorialLessons;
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

/** Built offline into a flat saved world: eight enclosed rooms, no sign blocks or command blocks. */
public final class Tutorial2829Layout {
    public static final int Y=TutorialLessons.Y;
    private static void put(ServerLevel w,int x,int y,int z,BlockState s){w.setBlock(new BlockPos(x,y,z),s,2);}
    private static ItemStack s(Item i,int n){return new ItemStack(i,n);}
    private static void supplies(ServerLevel w,int base,ItemStack... contents){
        var at=new BlockPos(base+3,Y,3);w.setBlock(at,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.NORTH),2);
        var chest=(Container)w.getBlockEntity(at);for(int i=0;i<contents.length;i++)chest.setItem(i,contents[i]);chest.setChanged();
    }
    public static void build(ServerLevel w){
        for(int x=-1;x<=13;x++)for(int z=-1;z<=0;z++)w.getChunk(x,z);
        for(var lesson:TutorialLessons.ALL){int b=lesson.base();
            for(int x=b;x<=b+22;x++)for(int z=-7;z<=7;z++){
                put(w,x,Y-1,z,Blocks.STONE_BRICKS.defaultBlockState());put(w,x,Y+6,z,Blocks.OAK_PLANKS.defaultBlockState());
                for(int y=Y;y<Y+6;y++){
                    boolean edge=x==b||x==b+22||z==-7||z==7;
                    BlockState state=edge?Blocks.STONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState();
                    if(edge&&(z==-7||z==7)&&x>b+2&&x<b+20&&y>=Y+2&&y<=Y+3)state=Blocks.GLASS.defaultBlockState();
                    put(w,x,y,z,state);
                }
            }
            for(int x=b+4;x<=b+18;x+=7)put(w,x,Y+6,0,Blocks.GLOWSTONE.defaultBlockState());
            if(lesson.index()>0){put(w,b,Y,0,Blocks.AIR.defaultBlockState());put(w,b,Y+1,0,Blocks.AIR.defaultBlockState());}
            var door=Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST).setValue(DoorBlock.HINGE,DoorHingeSide.LEFT);
            w.setBlock(lesson.door(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),2);w.setBlock(lesson.door().above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
            w.setBlock(lesson.plate(),Blocks.STONE_PRESSURE_PLATE.defaultBlockState(),2);
            w.setBlock(lesson.barrel(),Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.NORTH),2);
            w.setBlock(lesson.flag(),Blocks.CONCRETE.white().defaultBlockState(),2);
            for(int z=-2;z<=2;z++)for(int y=Y-1;y<=Y+6;y++)put(w,b+23,y,z,(y==Y-1||y==Y+6||Math.abs(z)==2)?Blocks.STONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState());
        }
        supplies(w,0,s(ModItems.CHERT_PEBBLE,32),s(ModItems.GRANITE_PEBBLE,16),s(ModItems.BRANCH,32),s(ModItems.PLANT_FIBER,64));
        for(int x=7;x<=11;x++){put(w,x,Y,-3,SurfaceResources.CHERT.defaultBlockState());put(w,x,Y,3,SurfaceResources.MEDIUM_BRANCH.defaultBlockState());}
        supplies(w,24,s(ModItems.BOW_DRILL,2),s(ModItems.PLANT_FIBER,32),s(ModItems.BRANCH,32),s(ModItems.ROPE,16),s(ModItems.RESIN,16),s(ModItems.UNLIT_TORCH,8),s(Items.OAK_PLANKS,32),s(ModItems.CHERT_PEBBLE,8));
        put(w,34,Y,-3,Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,false));
        put(w,57,Y,-3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        supplies(w,48,s(ModItems.STONE_KNIFE,1),s(ModItems.CHERT_FLAKE,8),s(ModItems.GAME_MEAT,16),s(Items.CHARCOAL,32),s(ModItems.BOW_DRILL,2),s(ModItems.PLANT_FIBER,32));
        for(int x=60;x<=64;x++)for(int z=-4;z<=0;z++)if(x==60||x==64||z==-4||z==0)put(w,x,Y,z,Blocks.OAK_FENCE.defaultBlockState());
        put(w,62,Y,0,Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,Direction.SOUTH));
        var chicken=EntityTypes.CHICKEN.create(w,EntitySpawnReason.COMMAND);chicken.setPos(62.5,Y,-1.5);chicken.setPersistenceRequired();w.addFreshEntity(chicken);
        put(w,81,Y,-3,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
        ((FacilityBlockEntity)w.getBlockEntity(new BlockPos(81,Y,-3))).setItem(FacilityBlockEntity.BELLOWS,s(ModItems.BELLOWS,1));
        supplies(w,72,s(ModItems.IRON_SAND,32),s(Items.CHARCOAL,64),s(ModItems.BOW_DRILL,2),s(ModItems.PLANT_FIBER,32));
        for(int x=104;x<=109;x++)for(int z=-4;z<=0;z++){put(w,x,Y-2,z,Blocks.SAND.defaultBlockState());put(w,x,Y-1,z,Blocks.WATER.defaultBlockState());}
        supplies(w,96,s(Items.SAND,64),s(ModItems.SAND_SEPARATOR,1),s(ModItems.FIRED_POT,4),s(ModItems.CLAY_POT,4));
        put(w,128,Y,-3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());put(w,133,Y,-3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());put(w,133,Y+1,-3,Brewing.STILL.defaultBlockState());
        supplies(w,120,PotBrews.create("water"),PotBrews.create("beer"),s(BrewingItems.MALT,32),s(Items.GLASS_BOTTLE,16),s(Items.CHARCOAL,64),s(ModItems.BOW_DRILL,2),s(ModItems.PLANT_FIBER,32));
        put(w,154,Y,-3,dev.primitivesurvival.fire.Lanterns.STONE_BLOCK.defaultBlockState());put(w,157,Y,-3,Blocks.DECORATED_POT.defaultBlockState());
        supplies(w,144,s(dev.primitivesurvival.fire.Lanterns.STONE_ITEM,2),s(ModItems.RESIN,16),s(ModItems.BOW_DRILL,2),s(ModItems.PLANT_FIBER,32),s(ModItems.ROPE,16),s(ModItems.SANDSTONE_PEBBLE,16),s(ModItems.STONE_KNIFE,1));
        var n=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);n.configure(UUID.nameUUIDFromBytes("PrimitiveTutorialRoomsMerchant".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"woodland",new BlockPos(180,Y,-3),false);n.job("merchant");n.setNoAi(true);n.setPersistenceRequired();n.setPos(180.5,Y,-2.5);n.setCustomName(Component.literal("연습 상인"));n.setCustomNameVisible(true);w.addFreshEntity(n);
        n.tradeAllowed(new net.minecraft.server.level.ServerPlayer(w.getServer(),w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TutorialBuilder"),net.minecraft.server.level.ClientInformation.createDefault()));n.stock().clearContent();n.stock().setItem(0,s(ModItems.RESIN,16));n.stock().setItem(1,s(Minerals.GOLD_COIN,8));
        supplies(w,168,s(Minerals.GOLD_COIN,16),s(Items.LEATHER,16),s(ModItems.CHERT_PEBBLE,64));
        for(int x=192;x<=204;x++)for(int z=-7;z<=7;z++)put(w,x,Y-1,z,Blocks.SMOOTH_STONE.defaultBlockState());
    }
}
