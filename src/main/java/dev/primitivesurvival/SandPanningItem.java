package dev.primitivesurvival;

import com.google.gson.JsonParser;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.List;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** One server-owned panning action, completed by native item use after forty ticks. */
public final class SandPanningItem extends Item {
    public static final int DURATION=40;
    private static volatile PanningLoot.Rules loot=new PanningLoot.Rules(List.of(),List.of(),List.of());
    public SandPanningItem(Properties properties){super(properties);}
    public static List<RecipeByproducts.Entry> loot(){return loot.ordinary();}
    public static List<RecipeByproducts.Entry> loot(ItemStack sand){return sand.is(dev.primitivesurvival.world.BlackSand.BLOCK.asItem())?loot.black():sand.is(Items.RED_SAND)?loot.red():loot.ordinary();}
    public static void initialize(){
        PanningRewards.initialize();
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:panning"),new SimpleReloadListener<PanningLoot.Rules>(){
            @Override protected PanningLoot.Rules prepare(PreparableReloadListener.SharedState state){
                try(var reader=state.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:panning/loot.json")).openAsReader()){
                    var rows=PanningLoot.read(JsonParser.parseReader(reader).getAsJsonObject());
                    java.util.stream.Stream.of(rows.ordinary(),rows.red(),rows.black()).flatMap(List::stream).forEach(row->RecipeCatalog.item(row.item()));return rows;
                }catch(java.io.IOException e){throw new IllegalArgumentException("Cannot load panning loot",e);}
            }
            @Override protected void apply(PanningLoot.Rules rows,PreparableReloadListener.SharedState state){loot=rows;}
        });
    }
    public static boolean shallow(Player player){return player.isInWater()&&!player.isUnderWater();}
    private static ItemStack sand(ServerPlayer p){
        for(var container:List.of(p.getInventory(),MaterialPouch.get(p)))for(int i=0;i<container.getContainerSize();i++){
            var stack=container.getItem(i);if(stack.is(ItemTags.SAND)&&!stack.isEmpty())return stack;
        }
        return ItemStack.EMPTY;
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity entity){return DURATION;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.NONE;}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!shallow(player)||player instanceof ServerPlayer p&&sand(p).isEmpty())return InteractionResult.FAIL;
        player.startUsingItem(hand);return InteractionResult.CONSUME;
    }
    @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining){
        if(!(entity instanceof Player p))return;
        if(!shallow(p)||p instanceof ServerPlayer server&&sand(server).isEmpty()){p.stopUsingItem();return;}
        // Integer extrema of the existing forty-tick hand/arm shake wave.
        // Broadcast once from the server; client prediction must not double the beat.
        if(level.isClientSide())return;
        var sound=switch(DURATION-remaining){
            case 6,25->SoundEvents.AMBIENT_UNDERWATER_ENTER;
            case 15,34->SoundEvents.AMBIENT_UNDERWATER_EXIT;
            default->null;
        };
        if(sound!=null)level.playSound(null,p.getX(),p.getY(),p.getZ(),sound,SoundSource.PLAYERS,.7F,1F);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        if(!(entity instanceof ServerPlayer p)||!p.isUsingItem()||p.getUseItem()!=stack||p.getUseItemRemainingTicks()>0)return stack;
        var hand=p.getUsedItemHand();p.stopUsingItem();
        var material=sand(p);if(!shallow(p)||material.isEmpty())return stack;
        var rewards=loot(material); // Capture the consumed type before the final unit becomes an empty stack.
        material.shrink(1);
        stack.hurtAndBreak(1,p,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
        RecipeByproducts.roll(rewards,1,p.getRandom()::nextDouble).forEach((id,count)->PanningRewards.spawn(p,new ItemStack(RecipeCatalog.item(id),count)));
        p.getInventory().setChanged();MaterialPouch.get(p).setChanged();p.inventoryMenu.broadcastChanges();
        p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));return stack;
    }
}
