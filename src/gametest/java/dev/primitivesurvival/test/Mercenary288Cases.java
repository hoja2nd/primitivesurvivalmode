package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.util.ProblemReporter;
public final class Mercenary288Cases {
    public static TribeNpc npc(ServerLevel w,boolean barbarian,double x,double y,double z){var n=Tribes.TYPES.get(barbarian?"neanderthal":"tribesman").create(w,EntitySpawnReason.COMMAND);n.setPos(x,y,z);n.camp(BlockPos.containing(x,y,z));n.job(barbarian?"warrior":"guard");n.prepareEquipment();n.setNoAi(true);for(var slot:EquipmentSlot.values())n.setItemSlot(slot,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.STONE_SPEAR));n.stock().clearContent();n.cargo.clearContent();w.addFreshEntity(n);return n;}
    static TribeNpc campmate(TribeNpc resident, double x, double y, double z) {
        var world = (ServerLevel) resident.level();
        var npc = (TribeNpc) resident.getType().create(world, EntitySpawnReason.COMMAND);
        npc.setPos(x,y,z);
        npc.configure(resident.campId(), resident.culture(), resident.getHomePosition(), false);
        npc.job("guard");
        npc.prepareEquipment();
        for (var slot : EquipmentSlot.values()) npc.setItemSlot(slot, ItemStack.EMPTY);
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.STONE_SPEAR));
        npc.setNoAi(true);
        world.addFreshEntity(npc);
        return npc;
    }
    public static CarcassEntity kill(TribeNpc n){n.hurtServer((ServerLevel)n.level(),n.damageSources().genericKill(),10000);return n.level().getEntitiesOfClass(CarcassEntity.class,n.getBoundingBox().inflate(4),c->n.getUUID().equals(c.source())).stream().findFirst().orElseThrow();}
    public static net.minecraft.nbt.CompoundTag save(Entity e){var o=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,e.registryAccess());e.saveWithoutId(o);return o.buildResult();}
    public static <T extends Entity>T reload(T e){return reload(e,save(e));}
    @SuppressWarnings("unchecked") static <T extends Entity>T reload(T e,net.minecraft.nbt.CompoundTag saved){var copy=(T)e.getType().create(e.level(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,e.registryAccess(),saved));return copy;}
}
