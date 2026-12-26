package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.combat.Sharpening;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

/** The six-room course's smithing, combat and finite key trade. No ordinary world rules change. */
public final class TutorialFinale {
    public static final int COUNT=6,BARB_DEAD=1,COIN_TRADED=2,KEY_BOUGHT=4,KEY_USED=8,KEY_RECOVERED=16;
    public static final BlockPos BARBARIAN_EXIT=new BlockPos(118,TutorialLessons.Y,5),BARBARIAN_PLATE=new BlockPos(116,TutorialLessons.Y,5),VILLAGE_ENTRY=new BlockPos(120,TutorialLessons.Y,5);
    public static final BlockPos EXIT=new BlockPos(142,TutorialLessons.Y,5);
    public static final String BARBARIAN="primitive_tutorial_barbarian",RESIDENT="primitive_tutorial_resident",MERCHANT="primitive_tutorial_merchant";
    public static final List<BlockPos> HEARTHS=List.of(new BlockPos(77,-60,-4),new BlockPos(81,-60,-4),new BlockPos(85,-60,-4),new BlockPos(89,-60,-4));
    public static ItemStack key(){var key=new ItemStack(Items.TRIPWIRE_HOOK);var data=new CompoundTag();data.putBoolean("PrimitiveTutorialKey",true);key.set(DataComponents.CUSTOM_DATA,CustomData.of(data));key.set(DataComponents.CUSTOM_NAME,Component.literal("튜토리얼 출구 열쇠"));return key;}
    public static boolean key(ItemStack stack){return stack.is(Items.TRIPWIRE_HOOK)&&stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getBooleanOr("PrimitiveTutorialKey",false);}
    /** One repair of an old placed/broken key, only after the saved purchase and before use. */
    public static boolean recoverKey(net.minecraft.server.level.ServerLevel world){
        if(world.players().stream().flatMap(p->TutorialNature.owned(p).stream()).anyMatch(TutorialFinale::key))return false;
        for(var e:world.getAllEntities()){
            if(e instanceof net.minecraft.world.entity.item.ItemEntity item&&key(item.getItem()))return false;
            if(e instanceof dev.primitivesurvival.tribes.TribeNpc npc)for(int i=0;i<npc.stock().getContainerSize();i++)if(key(npc.stock().getItem(i)))return false;
            if(e instanceof dev.primitivesurvival.tribes.RoamingTraderAccess trader)for(int i=0;i<trader.stock().getContainerSize();i++)if(key(trader.stock().getItem(i)))return false;
        }
        for(int x=0;x<=9;x++)for(int z=-1;z<=0;z++){var chunk=world.getChunkSource().getChunkNow(x,z);if(chunk!=null)for(var block:chunk.getBlockEntities().values())if(block instanceof Container items)for(int i=0;i<items.getContainerSize();i++)if(key(items.getItem(i)))return false;}
        for(var p:world.players())for(var plain:TutorialNature.owned(p))if(plain.is(Items.TRIPWIRE_HOOK)&&!key(plain)){
            var restored=plain.getCount()==1?plain:plain.split(1);var data=restored.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();data.putBoolean("PrimitiveTutorialKey",true);restored.set(DataComponents.CUSTOM_DATA,CustomData.of(data));restored.set(DataComponents.CUSTOM_NAME,Component.literal("튜토리얼 출구 열쇠"));
            if(restored!=plain){p.getInventory().add(restored);if(!dev.primitivesurvival.storage.MaterialPouch.insert(dev.primitivesurvival.storage.MaterialPouch.get(p),restored))p.drop(restored,false,net.minecraft.util.Prediction.SERVER_ONLY);}
            p.inventoryMenu.broadcastChanges();p.containerMenu.broadcastChanges();return true;
        }return false;
    }
    private static boolean has(ServerPlayer player,String id){return TutorialNature.owned(player).stream().anyMatch(s->!s.isEmpty()&&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(id));}
    public static boolean sword(ServerPlayer player){return TutorialNature.owned(player).stream().anyMatch(s->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("primitive_survival:iron_longsword")&&Sharpening.remaining(s)>0);}
    public static int smithStage(ServerPlayer player,int previous){
        int next=previous;String[] output={"primitive_survival:hematite","primitive_survival:iron_piece","primitive_survival:iron_bloom","minecraft:iron_ingot","primitive_survival:iron_longsword"};
        for(int i=0;i<output.length;i++){
            boolean found=has(player,output[i]);
            if(i>0&&player.level().getBlockEntity(HEARTHS.get(i-1)) instanceof FacilityBlockEntity be){for(int cell=0;cell<9;cell++){var stack=be.getItem(FacilityBlockEntity.outputSlot(cell));found|=!stack.isEmpty()&&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(output[i]);}}
            if(found)next=Math.max(next,i+2);
        }return next;
    }
    public static boolean recipe(String id){
        if(Set.of("primitive_survival:refine_iron_pieces","primitive_survival:refine_bloom","primitive_survival:weapons/iron_longsword","primitive_survival:sharpening/primitive_survival/iron_longsword").contains(id))return true;
        var row=dev.primitivesurvival.crafting.RecipeCatalog.all().get(id);return row!=null&&row.has("native_recipe")&&row.get("native_recipe").getAsString().equals("primitive_survival:hematite_smelting");
    }
    /** Keep CampMarket's atomic escrow transaction; only this authored merchant has an exact quote. */
    public static Integer judgement(TradePartner npc,Container give,Container take,net.minecraft.world.entity.player.Player owner){
        if(!(owner instanceof ServerPlayer player)||!TutorialRooms.modern(player.level())||!npc.entity().entityTags().contains(MERCHANT))return null;
        int coins=0,keys=0;boolean other=false;
        for(int i=0;i<give.getContainerSize();i++){var s=give.getItem(i);if(s.isEmpty())continue;if(s.is(Minerals.GOLD_COIN))coins+=s.getCount();else other=true;}
        for(int i=0;i<take.getContainerSize();i++){var s=take.getItem(i);if(s.isEmpty())continue;if(key(s))keys+=s.getCount();else other=true;}
        if(coins==0&&keys==0&&!other)return 0;
        return !other&&coins==1&&keys==1?1:2;
    }
    public static String title(int room,int phase){
        if(phase==1)return "발판을 밟으세요";
        if(room==3)return switch(phase){case 0->"적철석 1개 채굴";case 2->"첫 화로에서 철 조각 만들기";case 3->"둘째 화로에서 괴련철 만들기";case 4->"셋째 화로에서 철괴 만들기";case 5->"마지막 화로에서 철 장검 제작";default->"철 장검 연마";};
        if(room==4)return phase==0?"도끼 든 야만인과 전투":"사체에서 이빨 회수";
        return phase==0?"부족민과 교역해 금화 획득":phase==2?"떠돌이 상인에게 열쇠 구매":phase==3?"열쇠로 철문 열기":"출구로 이동하세요";
    }
    public static String instruction(int room,int phase){
        if(phase==1)return "목표를 달성한 상태로\n출구 앞 발판 밟기";
        if(room==3)return switch(phase){case 0->"돌망치로 적철석 채굴\n첫 화로에 넣어 가열";case 2->"적철석을 첫 화로에 넣기\n철 조각 1개 꺼내기";case 3->"철 조각 8개에 1개 추가\n괴련철 1개 꺼내기";case 4->"괴련철 1개 넣기\n철괴 1개 꺼내기";case 5->"마지막 화로의 빈 칸 채우기\n철 장검 1개 꺼내기";default->"옆 통에서 숫돌 가져오기\n철 장검을 갈기";};
        if(room==4)return phase==0?"야영지의 야만인 처치\n체력은 1 아래로 내려가지 않음":"사체를 열고 망치로\n이빨을 회수한 뒤 발판 밟기";
        return phase==0?"일반 부족민과 교역해\n금화 1개 얻기":phase==2?"금화 1개로\n출구 열쇠 1개 구매":phase==3?"열쇠를 들고\n출구 철문 우클릭":"철문을 지나 나가면\n튜토리얼 완료";
    }
}
