package dev.primitivesurvival.bees;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
/** Native consumable and recipe remainders share the same reusable wax item. */
public final class Honey {
    private static Item add(String name,Item.Properties properties){var id=Identifier.parse("primitive_survival:"+name);return Registry.register(BuiltInRegistries.ITEM,id,new Item(properties.setId(ResourceKey.create(Registries.ITEM,id))));}
    public static final Item WAX=add("beeswax_piece",new Item.Properties());
    public static final Item REFINED_WAX=add("refined_beeswax_piece",new Item.Properties());
    public static final Item COMB=add("honeycomb_piece",new Item.Properties().food(new FoodProperties(2,.4F,false)).craftRemainder(WAX).usingConvertsTo(WAX));
    public static void dropTowardPlayer(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,int count){
        if(!(level instanceof net.minecraft.server.level.ServerLevel server)||count<=0||!server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS))return;
        var centre=net.minecraft.world.phys.Vec3.atCenterOf(pos);var direction=player.getEyePosition().add(0,-.3,0).subtract(centre).normalize();
        if(direction.lengthSqr()<.0001)direction=player.getLookAngle().scale(-1);
        double edge=.68/Math.max(Math.abs(direction.x),Math.max(Math.abs(direction.y),Math.abs(direction.z)));var spawn=centre.add(direction.scale(edge));
        var item=new net.minecraft.world.entity.item.ItemEntity(level,spawn.x,spawn.y,spawn.z,new ItemStack(COMB,count));item.setDefaultPickUpDelay();item.setDeltaMovement(direction.scale(.16).add(0,.06,0));level.addFreshEntity(item);
    }
    /** Native target assignment must include neutral anger so retaliate-only ecology accepts it. */
    public static void anger(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player){
        if(!player.canBeSeenAsEnemy())return;
        for(var bee:level.getEntitiesOfClass(net.minecraft.world.entity.animal.bee.Bee.class,new net.minecraft.world.phys.AABB(pos).inflate(8,6,8))){
            bee.setPersistentAngerTarget(net.minecraft.world.entity.EntityReference.of(player));bee.startPersistentAngerTimer();bee.setTarget(player);
        }
    }
    public static void initialize(){}
    private Honey(){}
}
