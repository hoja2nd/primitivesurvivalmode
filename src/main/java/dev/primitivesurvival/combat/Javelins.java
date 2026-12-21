package dev.primitivesurvival.combat;

import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ChargedProjectiles;

/** Physical payloads are moved, never copied into a second loaded launcher. */
public final class Javelins {
    public static final Map<String,JavelinItem> ITEMS=new LinkedHashMap<>();
    public static EntityType<JavelinEntity> TYPE;
    public static void initialize(){
        Map<String,Item> spears=new LinkedHashMap<>();
        spears.put("wooden",Items.WOODEN_SPEAR);spears.put("fire_hardened",ModItems.FIRE_HARDENED_SPEAR);
        spears.put("stone",ModItems.STONE_SPEAR);spears.put("obsidian",ModItems.OBSIDIAN_SPEAR);
        spears.put("iron",Items.IRON_SPEAR);
        spears.put("netherite",Items.NETHERITE_SPEAR);
        spears.put("bronze",MetalWeapons.ITEMS.get("bronze_spear"));
        spears.forEach((name,spear)->{
            var id=Identifier.parse(PrimitiveSurvival.MOD_ID+":"+name+"_javelin");
            var properties=new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM,id))
                .component(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.of(new ItemStackTemplate(spear)));
            ITEMS.put(name,Registry.register(BuiltInRegistries.ITEM,id,new JavelinItem(properties,spear)));
        });
        var id=Identifier.parse(PrimitiveSurvival.MOD_ID+":javelin");
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<JavelinEntity>of(JavelinEntity::new,MobCategory.MISC)
            .sized(.35F,.35F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
        ServerTickEvents.END_SERVER_TICK.register(server->{for(var player:server.getPlayerList().getPlayers())reunite(player);});
    }
    public static ItemStack payload(ItemStack launcher){
        var contents=launcher.get(DataComponents.CHARGED_PROJECTILES);
        return contents==null?ItemStack.EMPTY:contents.itemCopies().findFirst().orElse(ItemStack.EMPTY);
    }
    public static void load(ItemStack launcher,ItemStack payload){
        var spear=payload.copyWithCount(1);spear.remove(ModComponents.JAVELIN_TOKEN);
        launcher.set(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.ofNonEmpty(List.of(spear)));
        launcher.remove(ModComponents.JAVELIN_TOKEN);
    }
    private static List<ItemStack> carried(Player player){
        List<ItemStack> stacks=new ArrayList<>();
        for(int i=0;i<player.getInventory().getContainerSize();i++)stacks.add(player.getInventory().getItem(i));
        stacks.add(player.getOffhandItem());stacks.add(player.containerMenu.getCarried());
        if(player instanceof ServerPlayer server){var pouch=MaterialPouch.get(server);for(int i=0;i<pouch.getContainerSize();i++)stacks.add(pouch.getItem(i));}
        return stacks;
    }
    public static boolean recover(Player player,ItemStack spear){
        String token=spear.get(ModComponents.JAVELIN_TOKEN);if(token==null)return false;
        for(var launcher:carried(player))if(launcher.getItem() instanceof JavelinItem item&&spear.is(item.spear())
            &&payload(launcher).isEmpty()&&token.equals(launcher.get(ModComponents.JAVELIN_TOKEN))){
            load(launcher,spear);player.getInventory().setChanged();player.containerMenu.broadcastChanges();return true;
        }
        return false;
    }
    public static void reunite(Player player){
        for(var spear:carried(player))if(!spear.isEmpty()&&!(spear.getItem() instanceof JavelinItem)&&spear.has(ModComponents.JAVELIN_TOKEN)&&recover(player,spear))spear.shrink(1);
    }
}
