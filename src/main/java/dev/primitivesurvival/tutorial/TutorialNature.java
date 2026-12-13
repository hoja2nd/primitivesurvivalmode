package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Schema 3's authored natural resources and ordered first-room lessons. */
public final class TutorialNature {
    public static final String CHICKEN="primitive_tutorial_room_chicken";
    public static final int ROPE=1,FLAKES=2,KNIFE=4,AXE=8,HAMMER=16,UNLIT=32,DRILL=64,SHARPENING=128;
    public record Resource(BlockPos pos,Block block,Item item,int count){}
    private static Resource resource(int x,int z,Block block,Item item,int count){return new Resource(new BlockPos(x,TutorialLessons.Y,z),block,item,count);}
    public static final List<Resource> FIRST=List.of(
        resource(6,-3,SurfaceResources.CHERT,ModItems.CHERT_PEBBLE,1),
        resource(9,2,SurfaceResources.BASALT,ModItems.BASALT_PEBBLE,1),
        resource(5,3,SurfaceResources.MEDIUM_BRANCH,ModItems.BRANCH,1),resource(12,-2,SurfaceResources.MEDIUM_BRANCH,ModItems.BRANCH,1),resource(16,3,SurfaceResources.MEDIUM_BRANCH,ModItems.BRANCH,1),
        resource(7,4,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(11,-4,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(14,2,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(17,-3,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(19,4,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,1));
    public static final List<Resource> SECOND=List.of(
        resource(27,1,SurfaceResources.MEDIUM_BRANCH,ModItems.BRANCH,1),resource(29,1,SurfaceResources.MEDIUM_BRANCH,ModItems.BRANCH,1),
        resource(27,-1,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(28,2,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(30,1,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,2),resource(30,-1,SurfaceResources.DRY_PLANT,ModItems.PLANT_FIBER,1));
    public static final BlockPos DARK_LIGHT=new BlockPos(27,TutorialLessons.Y+6,0),DARK_RESIN=new BlockPos(29,TutorialLessons.Y,-2);
    public static BlockPos flag(TutorialLessons.Lesson lesson){return lesson.flag().below(7);}
    public static int phase(Level world,TutorialLessons.Lesson lesson){var state=world.getBlockState(flag(lesson));return state.is(Blocks.NOTE_BLOCK)?state.getValue(NoteBlock.NOTE):0;}
    public static void phase(net.minecraft.server.level.ServerLevel world,TutorialLessons.Lesson lesson,int value){var at=flag(lesson);var state=Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE,value);if(!world.getBlockState(at).equals(state))world.setBlock(at,state,2);}
    public static List<ItemStack> owned(ServerPlayer player){
        var result=new ArrayList<ItemStack>();for(Container c:List.of(player.getInventory(),MaterialPouch.get(player),player.inventoryMenu.getCraftSlots()))for(int i=0;i<c.getContainerSize();i++)result.add(c.getItem(i));
        result.add(player.getOffhandItem());result.add(player.containerMenu.getCarried());return result;
    }
    private static int count(List<ItemStack> owned,Item item){return owned.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    public static boolean firstCollected(ServerPlayer player){
        if(FIRST.stream().anyMatch(r->player.level().getBlockState(r.pos()).is(r.block())))return false;
        var items=owned(player);int knife=count(items,ModItems.STONE_KNIFE),axe=count(items,ModItems.STONE_AXE),hammer=count(items,ModItems.STONE_HAMMER),tools=knife+axe+hammer;
        // Preserve progress if the player crafts while gathering; account for committed ingredients.
        return count(items,ModItems.CHERT_PEBBLE)*2+count(items,ModItems.CHERT_FLAKE)+knife+axe>=2
            &&count(items,ModItems.BASALT_PEBBLE)+hammer>=1&&count(items,ModItems.BRANCH)+tools>=3
            &&count(items,ModItems.PLANT_FIBER)+3*(count(items,ModItems.ROPE)+tools)>=9;
    }
    public static boolean toolsOwned(ServerPlayer player){var items=owned(player);return count(items,ModItems.STONE_AXE)>0&&count(items,ModItems.STONE_HAMMER)>0;}
    public static boolean goalOwned(ServerPlayer player,TutorialLessons.Lesson lesson){
        if(lesson.index()==1)return burning(player.getMainHandItem())||burning(player.getOffhandItem());
        var items=owned(player);return lesson.ready(new net.minecraft.world.SimpleContainer(items.toArray(ItemStack[]::new)));
    }
    private static boolean burning(ItemStack stack){return stack.is(Torches.ITEM)&&stack.has(ModComponents.TORCH_DEADLINE)&&Torches.ignition(stack,LightingClock.now());}
    public static int craftBit(String id){return switch(id){case "primitive_survival:rope"->ROPE;case "primitive_survival:chert_flakes"->FLAKES;case "primitive_survival:stone_knife"->KNIFE;case "primitive_survival:stone_axe"->AXE;case "primitive_survival:stone_hammer"->HAMMER;case "primitive_survival:unlit_torch"->UNLIT;case "primitive_survival:bow_drill"->DRILL;default->0;};}
    public static boolean recipeVisible(int room,int learned,String id){
        if(room==0)return switch(id){case "primitive_survival:rope","primitive_survival:chert_flakes"->true;case "primitive_survival:stone_knife"->(learned&3)==3;case "primitive_survival:stone_axe"->(learned&KNIFE)!=0;case "primitive_survival:stone_hammer"->(learned&AXE)!=0;default->false;};
        if(room==1)return switch(id){case "primitive_survival:rope","primitive_survival:unlit_torch"->true;case "primitive_survival:bow_drill","primitive_survival:oak_planks"->(learned&UNLIT)!=0;case "primitive_survival:ember","primitive_survival:torch","primitive_survival:light_torch_ember"->(learned&DRILL)!=0;default->false;};
        if(room==2||room==4||room==5)return false;
        if(room==3){if(id.equals(dev.primitivesurvival.crafting.RecipeCatalog.HEARTH_EMBER))return true;String sharpen="primitive_survival:sharpening/primitive_survival/iron_longsword";if(id.equals(sharpen)||id.equals(dev.primitivesurvival.crafting.RecipeCatalog.bookGroup(sharpen)))return (learned&SHARPENING)!=0;return TutorialFinale.recipe(id);}
        return TutorialLessons.recipeVisible(room,id);
    }
    /** Only the two authored last grass clumps are sparse; normal-world loot stays exact. */
    public static List<ItemStack> drops(BlockState state,LootParams.Builder context,List<ItemStack> original){
        if(!state.is(SurfaceResources.DRY_PLANT)||!TutorialRooms.modern(context.getLevel()))return original;
        var origin=context.getOptionalParameter(LootContextParams.ORIGIN);if(origin==null)return original;var at=BlockPos.containing(origin);
        if(!at.equals(FIRST.getLast().pos())&&!at.equals(SECOND.getLast().pos()))return original;
        return original.stream().map(s->s.is(ModItems.PLANT_FIBER)?s.copyWithCount(1):s).toList();
    }
    public static String title(int room,int phase){
        if(room>=3)return TutorialFinale.title(room,phase);
        if(room==0)return switch(phase){case 0->"바닥 재료 전부 채집";case 1->"밧줄·처트 박편 제작";case 2->"돌칼 제작";case 3->"돌도끼 제작";case 4->"돌망치 제작·도구 소지";default->"출구를 뚫으세요";};
        if(room==1&&phase!=1)return phase==0?"미점화 횃불 제작":phase==2?"보우드릴 제작":"불씨로 횃불 점화";
        if(phase==1)return "발판을 밟으세요";
        return room==1?"어둠 속에서 횃불 제작":room==2?(phase==2?"닭의 전리품 전부 회수":"돌아다니는 닭 사냥"):TutorialLessons.ALL.get(room).title();
    }
    public static String instruction(int room,int phase){
        if(room>=3)return TutorialFinale.instruction(room,phase);
        if(room==0)return switch(phase){case 0->"처트1·현무암1·가지3\n마른 풀5곳 전부 채집";case 1->"밧줄과 박편을 만들면\n돌칼 제작법 해금";case 2->"돌칼을 제작하면\n돌도끼 제작법 해금";case 3->"돌도끼를 제작하면\n돌망치 제작법 해금";case 4->"돌도끼와 돌망치를\n모두 소지하세요";default->"위 원목은 도끼로\n아래 돌은 망치로 파괴";};
        if(phase==1)return room==1?"켜진 횃불을 손에 들고\n출구 앞 발판 밟기":"출구 앞 발판을 밟아\n다음 방으로 이동하세요";
        if(room==1)return phase==0?"가지2·마른 풀4곳·송진 채집\n밧줄로 미점화 횃불 제작":phase==2?"앞방의 원목·돌멩이 활용\n판재·밧줄로 보우드릴 제작":"불씨로 미점화 횃불 점화\n손에 들고 빛 확인";
        if(room==2)return phase==2?"칼로 사체의 모든 물품 회수\n전부 소지한 채 발판 밟기":"닭을 잡고 모든 전리품 회수\n소지한 채 출구 발판 밟기";
        return TutorialLessons.ALL.get(room).instruction().replace("통에 넣고 발판 밟기","소지한 채 발판 밟기");
    }
}
