package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Authored map source, used offline to build the bundled native save. No runtime world edits. */
public final class Tutorial2828Layout {
    public static final int Y=-60;
    private static void block(ServerLevel w,int x,int y,int z,BlockState state){w.setBlock(new BlockPos(x,y,z),state,3);}
    private static void sign(ServerLevel w,int x,int z,String... lines){
        block(w,x,Y,z,Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION,0));
        var be=(SignBlockEntity)w.getBlockEntity(new BlockPos(x,Y,z));
        var messages=new ArrayList<Component>();for(int i=0;i<4;i++)messages.add(Component.literal(i<lines.length?lines[i]:""));
        var text=new SignText(List.copyOf(messages),List.copyOf(messages),DyeColor.BLACK,false);
        be.setText(text,SignTextSlot.FRONT);be.setText(text,SignTextSlot.BACK);be.setWaxed(true);be.setChanged();
    }
    private static void chest(ServerLevel w,int x,int z,ItemStack... contents){
        var at=new BlockPos(x,Y,z);w.setBlock(at,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH),3);
        var c=(Container)w.getBlockEntity(at);for(int i=0;i<contents.length;i++)c.setItem(i,contents[i]);c.setChanged();
    }
    private static ItemStack stack(Item i,int n){return new ItemStack(i,n);}
    private static void station(ServerLevel w,int x,int z,String title,String a,String b,String c){
        for(int dx=-6;dx<=6;dx++)for(int dz=-5;dz<=5;dz++)block(w,x+dx,Y-1,z+dz,Blocks.SMOOTH_STONE.defaultBlockState());
        for(int dx=-6;dx<=6;dx++)block(w,x+dx,Y-1,z+5,Blocks.OAK_PLANKS.defaultBlockState());
        sign(w,x,z-4,title,a,b,c);
    }
    public static void build(ServerLevel w){
        for(int cx=-1;cx<=4;cx++)for(int cz=-1;cz<=2;cz++)w.getChunk(cx,cz);
        for(int x=-8;x<=70;x++)for(int z=2;z<=4;z++)block(w,x,Y-1,z,Blocks.STONE_BRICKS.defaultBlockState());
        for(int x=-8;x<=70;x++)for(int z=18;z<=20;z++)block(w,x,Y-1,z,Blocks.STONE_BRICKS.defaultBlockState());
        for(int z=2;z<=20;z++)for(int x=-2;x<=0;x++)block(w,x,Y-1,z,Blocks.STONE_BRICKS.defaultBlockState());
        station(w,0,-5,"원시 생존 안내","선택형 연습 월드","상자 재료로 연습","언제든 저장/종료");
        sign(w,-4,-7,"기본 조작","E: 제작/소지품","우클릭: 시설 열기","책에서 제작법 선택");
        sign(w,4,-7,"학습 순서 →","도구 / 불 / 음식","제철 / 물 / 양조","마지막은 교역");
        chest(w,-3,-3,stack(Items.COOKED_BEEF,32),stack(Items.OAK_PLANKS,32),stack(ModItems.PLANT_FIBER,32));
        block(w,3,Y,-3,dev.primitivesurvival.equipment.FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH));
        block(w,3,Y,-4,dev.primitivesurvival.equipment.FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH).setValue(BedBlock.PART,BedPart.HEAD));
        station(w,16,-5,"1. 돌과 도구","돌/가지는 우클릭","박편과 밧줄 제작","책의 재료도 클릭");
        chest(w,12,-3,stack(ModItems.CHERT_PEBBLE,32),stack(ModItems.GRANITE_PEBBLE,16),stack(ModItems.BRANCH,32),stack(ModItems.THICK_BRANCH,16),stack(ModItems.PLANT_FIBER,64),stack(ModItems.RESIN,16));
        for(int x=15;x<=19;x++){block(w,x,Y,-3,SurfaceResources.CHERT.defaultBlockState());block(w,x,Y,-1,SurfaceResources.MEDIUM_BRANCH.defaultBlockState());}
        station(w,32,-5,"2. 불 피우기","보우드릴+섬유","불씨는 20초 유지","화로에 불씨/연료");
        block(w,32,Y,-3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        block(w,36,Y,-3,Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,false));
        chest(w,28,-3,stack(ModItems.BOW_DRILL,1),stack(ModItems.PLANT_FIBER,32),stack(ModItems.BRANCH,32),stack(Items.CHARCOAL,32),stack(ModItems.UNLIT_TORCH,8));
        sign(w,34,-1,"불 사용","불씨로 직접 점화","켜진 불로 재점화","물에 닿으면 소등");
        station(w,48,-5,"3. 음식과 사냥","박편/단검 준비","동물 사체 우클릭","고기는 화로 가열");
        block(w,48,Y,-3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        chest(w,44,-3,stack(ModItems.STONE_KNIFE,1),stack(ModItems.CHERT_FLAKE,8),stack(ModItems.GAME_MEAT,16),stack(Items.CHARCOAL,16),stack(ModItems.BOW_DRILL,1),stack(ModItems.PLANT_FIBER,16));
        for(int x=50;x<=54;x++)for(int z=-3;z<=1;z++)if(x==50||x==54||z==-3||z==1)block(w,x,Y,z,Blocks.OAK_FENCE.defaultBlockState());
        block(w,52,Y,1,Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,Direction.SOUTH));
        var chicken=EntityTypes.CHICKEN.create(w,EntitySpawnReason.COMMAND);chicken.setPos(52.5,Y,-.5);chicken.setPersistenceRequired();w.addFreshEntity(chicken);
        station(w,64,-5,"4. 제철 연습","큰 화로와 풀무","책에서 제련 선택","철조각→괴→부품");
        block(w,64,Y,-3,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
        chest(w,60,-3,stack(ModItems.IRON_SAND,32),stack(Items.CHARCOAL,64),stack(ModItems.BELLOWS,1),stack(ModItems.IRON_HAMMER,1),stack(Items.IRON_AXE,1),stack(ModItems.BOW_DRILL,1),stack(ModItems.PLANT_FIBER,16),stack(Items.IRON_INGOT,8));
        station(w,16,13,"5. 물과 분리","얕은 물에 들어가","머리는 물 밖으로","모래+분리기 사용");
        for(int x=15;x<=19;x++)for(int z=12;z<=15;z++){block(w,x,Y-2,z,Blocks.SAND.defaultBlockState());block(w,x,Y-1,z,Blocks.WATER.defaultBlockState());}
        chest(w,12,15,stack(Items.SAND,32),stack(ModItems.SAND_SEPARATOR,1),stack(ModItems.FIRED_POT,4),stack(ModItems.CLAY_POT,4));
        station(w,32,13,"6. 양조와 증류","물토기+맥아 8개","작은 화로에 당화","발효 뒤 술 증류");
        block(w,31,Y,12,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        block(w,35,Y,12,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());block(w,35,Y+1,12,Brewing.STILL.defaultBlockState());
        chest(w,28,15,PotBrews.create("water"),PotBrews.create("beer"),stack(BrewingItems.MALT,32),stack(Items.GLASS_BOTTLE,16),stack(Items.CHARCOAL,32),stack(ModItems.BOW_DRILL,1),stack(ModItems.PLANT_FIBER,16));
        sign(w,35,16,"증류 안내","발효 완료 술 사용","빈 유리병 준비","아래 화로에 열원");
        station(w,48,13,"7. 조명과 보관","등잔에 송진 보충","불씨로 다시 점화","E의 주머니도 사용");
        block(w,49,Y,12,dev.primitivesurvival.fire.Lanterns.STONE_BLOCK.defaultBlockState());block(w,52,Y,12,Blocks.DECORATED_POT.defaultBlockState());
        chest(w,44,15,stack(dev.primitivesurvival.fire.Lanterns.STONE_ITEM,2),stack(dev.primitivesurvival.fire.Lanterns.ITEM,1),stack(ModItems.RESIN,16),stack(ModItems.UNLIT_TORCH,8),stack(ModItems.BOW_DRILL,1),stack(ModItems.PLANT_FIBER,16));
        station(w,64,13,"8. 교역 연습","상인에게 우클릭","양쪽 물품을 제안","동의하면 거래 확정");
        sign(w,64,16,"거래 반응","턱없이 부족함","조금 부족함: 노랑","동의함: 거래 가능");
        var n=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);n.configure(UUID.nameUUIDFromBytes("PrimitiveTutorialMerchant".getBytes(java.nio.charset.StandardCharsets.UTF_8)),"woodland",new BlockPos(64,Y,12),false);n.job("merchant");n.setNoAi(true);n.setPersistenceRequired();n.setPos(64.5,Y,12.5);n.setCustomName(Component.literal("튜토리얼 상인"));n.setCustomNameVisible(true);w.addFreshEntity(n);n.tradeAllowed(new net.minecraft.server.level.ServerPlayer(w.getServer(),w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TutorialBuilder"),net.minecraft.server.level.ClientInformation.createDefault()));n.stock().clearContent();n.stock().setItem(0,stack(Minerals.GOLD_COIN,8));n.stock().setItem(1,stack(ModItems.RESIN,8));n.stock().setItem(2,stack(ModItems.STONE_KNIFE,1));
        chest(w,60,15,stack(Minerals.GOLD_COIN,16),stack(ModItems.CHERT_PEBBLE,64),stack(ModItems.CHERT_PEBBLE,64),stack(ModItems.CHERT_PEBBLE,64),stack(ModItems.CHERT_PEBBLE,8),stack(Items.LEATHER,16));
    }
}
