package dev.primitivesurvival.tutorial;

import java.util.*;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.fire.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Shared authored tasks. Completion uses server containers; client instructions use native block state. */
public final class TutorialLessons {
    public static final int Y=-60,WIDTH=24,COUNT=8,NORMAL=-1;
    public static final String FOLDER="Primitive-Tutorial-Themed",ARCHIVE="/tutorial/primitive-tutorial-v3.zip";
    public record Lesson(int index,String title,String instruction,String result,String state,Set<String> recipes){
        public int base(){return index*WIDTH;}
        public BlockPos barrel(){return new BlockPos(base()+19,Y,3);}
        public BlockPos plate(){return new BlockPos(base()+20,Y,0);}
        public BlockPos door(){return new BlockPos(base()+22,Y,0);}
        public BlockPos flag(){return new BlockPos(base()+20,Y+4,5);}
        public boolean ready(Container contents){
            int count=0;for(int i=0;i<contents.getContainerSize();i++){
                var stack=contents.getItem(i);if(stack.isEmpty())continue;if(!BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(result))continue;
                if(state.equals("lit_lamp")&&!Lanterns.burning(stack,LightingClock.now()))continue;
                if(state.equals("lit_torch")&&(!stack.has(ModComponents.TORCH_DEADLINE)||!Torches.ignition(stack,LightingClock.now())))continue;
                count+=stack.getCount();
            }return count>=1;
        }
        public boolean completed(Level level){return level.getBlockState(flag()).is(Blocks.CONCRETE.lime());}
        public boolean submitted(Level level){return level.getBlockState(flag()).is(Blocks.CONCRETE.yellow());}
    }
    private static Set<String> ids(String... names){var result=new HashSet<String>();for(var name:names)result.add("primitive_survival:"+name);return Set.copyOf(result);}
    public static final List<Lesson> ALL=List.of(
        new Lesson(0,"돌도끼 1개 제작","제작법 책으로 제작\n통에 넣고 발판 밟기","primitive_survival:stone_axe","",ids("rope","chert_flakes","quartzite_flakes","hornfels_flakes","stone_knife","stone_hammer","stone_axe")),
        new Lesson(1,"횃불 1개 점화","불씨로 횃불 점화\n통에 넣고 발판 밟기","primitive_survival:torch","lit_torch",ids("rope","bow_drill","ember","unlit_torch","torch","light_torch_ember","light_torch_torch","oak_planks")),
        new Lesson(2,"익힌 고기 1개 만들기","작은 화로로 고기 가열\n통에 넣고 발판 밟기","primitive_survival:cooked_game_meat","",ids("ember")),
        new Lesson(3,"철 조각 1개 제련","큰 화로로 사철 가열\n통에 넣고 발판 밟기","primitive_survival:iron_piece","",ids("ember")),
        new Lesson(4,"사철 1개 분리","얕은 물에서 모래 분리\n통에 넣고 발판 밟기","primitive_survival:iron_sand","",ids("sand_separator")),
        new Lesson(5,"주정 1병 증류","술·빈 병·화로 사용\n통에 넣고 발판 밟기","primitive_survival:neutral_spirit","",ids("ember","brewing/prepare_beer_pot","brewing/mash_in_pot","brewing/distill_emmer_beer")),
        new Lesson(6,"돌 등잔 1개 점화","송진 충전·불씨 점화\n통에 넣고 발판 밟기","primitive_survival:stone_lamp","lit_lamp",ids("ember","rope","stone_lamp","stone_lamp_refuel","light_stone_lamp_ember","light_stone_lamp_flame")),
        new Lesson(7,"교역으로 송진 1개 얻기","상인과 교역해 송진 얻기\n통에 넣고 발판 밟기","primitive_survival:resin","",Set.of())
    );
    public static Lesson at(double x,double y,double z){
        if(y<Y-2||y>Y+6||z< -8||z>8||x<0||x>=COUNT*WIDTH)return null;
        return ALL.get((int)x/WIDTH);
    }
    public static boolean recipeVisible(int room,String id){
        if(room==NORMAL)return true;if(room<0||room>=COUNT)return false;
        var lesson=ALL.get(room);String group=RecipeCatalog.bookGroup(id);
        if(lesson.recipes.contains(id)||lesson.recipes.contains(group))return true;
        var row=RecipeCatalog.all().get(id);if(row==null)return false;
        String nativeId=row.has("native_recipe")?row.get("native_recipe").getAsString():"";
        if(room==2)return nativeId.equals("primitive_survival:cook_game_meat")||nativeId.equals("primitive_survival:campfire_game_meat");
        if(room==3)return nativeId.equals("primitive_survival:iron_sand_smelting");
        if(room==4)return nativeId.equals("primitive_survival:sand_separator_firing");
        return false;
    }
}
