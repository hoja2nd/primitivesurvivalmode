package dev.primitivesurvival.dimensions;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;

import com.google.gson.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.carcass.Carcasses;
import dev.primitivesurvival.world.Geology;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.storage.*;

public final class PiglinMarket {
    private static final Map<Item,Double> prices = new LinkedHashMap<>();
    private static final List<Item> goods = new ArrayList<>();
    private static int min,max,quantity;
    private static double rareChance;

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(EntityTypes.PIGLIN,Piglin.createAttributes().add(Attributes.ATTACK_SPEED,4));
        FabricDefaultAttributeRegistry.register(EntityTypes.PIGLIN_BRUTE,PiglinBrute.createAttributes().add(Attributes.ATTACK_SPEED,4));
        try (var reader = new java.io.InputStreamReader(Objects.requireNonNull(PiglinMarket.class
                .getResourceAsStream("/data/primitive_survival/settlements/piglins.json")),java.nio.charset.StandardCharsets.UTF_8)) {
            var config = JsonParser.parseReader(reader).getAsJsonObject();
            PiglinEquipment.configure(config.getAsJsonObject("spawn_equipment"));
            rareChance=config.get("netherite_chance").getAsDouble();
            if (!(rareChance>=0 && rareChance<=1)) throw new IllegalArgumentException("Invalid netherite probability");
            min=config.get("min_types").getAsInt();
            max=config.get("max_types").getAsInt();
            quantity=config.get("max_count").getAsInt();
            for (String section : List.of("goods","payments")) {
                for (var entry : config.getAsJsonObject(section).entrySet()) {
                    Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(entry.getKey())).orElseThrow();
                    double value = entry.getValue().getAsDouble();
                    if (!Double.isFinite(value) || value<=0 || prices.put(item,value)!=null)
                        throw new IllegalArgumentException("Invalid piglin price for "+entry.getKey());
                    if (section.equals("goods")) goods.add(item);
                }
            }
            if (goods.size()!=18 || min<2 || max<min || max>goods.size()-2 || quantity<1 || quantity>64)
                throw new IllegalArgumentException("Invalid piglin inventory bounds");
        } catch (java.io.IOException e) {throw new IllegalStateException(e);}
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity,level)->{
            if (entity instanceof Partner pig) pig.primitive$inventory();
        });
        UseEntityCallback.EVENT.register((player,level,hand,target,hit) -> {
            if (!(target instanceof AbstractPiglin pig) || player.isSpectator()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) TribeTrade.open(server,(TradePartner)pig);
            return InteractionResult.SUCCESS;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim,source,base,damage,blocked)->{
            if (damage>0) attacked(victim,source);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(PiglinMarket::attacked);
    }

    public static List<Item> candidates() {return List.copyOf(goods);}
    public static double price(ItemStack item) {
        if (item.is(dev.primitivesurvival.records.ClayTablets.GOLD)) return dev.primitivesurvival.crafting.RecipeLessons.NETHERITE.price;
        if (item.is(Items.OBSIDIAN)) return prices.get(Geology.ROCKS.get("obsidian").asItem());
        if (item.is(Items.NETHER_WART)) return CampMarket.baseValue(item);
        if (dev.primitivesurvival.metallurgy.Minerals.RETIRED_GEMS.containsKey(item.getItem()))
            return CampMarket.baseValue(item);
        return prices.getOrDefault(item.getItem(),0D);
    }

    public static Optional<LivingEntity> unarmoredTribesperson(AbstractPiglin pig) {
        if (!pig.isAdult() || ((Partner)pig).primitive$inventory().trader!=null) return Optional.empty();
        return pig.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
            .flatMap(visible->visible.findClosest(e->e instanceof TribeNpc && !PiglinAi.isWearingSafeArmor(e)
                && pig.canAttack(e)));
    }

    public static boolean safe(AbstractPiglin pig,Player player) {
        return (player.isCreative() || PiglinAi.isWearingSafeArmor(player))
            && pig.getTarget()!=player && !pig.getBrain().getMemory(MemoryModuleType.ANGRY_AT).filter(player.getUUID()::equals).isPresent()
            && !pig.getBrain().hasMemoryValue(MemoryModuleType.UNIVERSAL_ANGER);
    }

    public interface Defender {
        void primitive$defend(LivingEntity attacker);
    }

    private static void attacked(LivingEntity victim,DamageSource source) {
        if (!(victim instanceof AbstractPiglin || victim instanceof Blaze)
            || !(source.getEntity() instanceof LivingEntity attacker) || !(victim.level() instanceof ServerLevel level)
            || attacker instanceof AbstractPiglin || attacker instanceof Blaze || attacker==victim) return;
        if (victim instanceof Defender blaze) blaze.primitive$defend(attacker);
        else if (victim instanceof AbstractPiglin)
            for (var guard:level.getEntitiesOfClass(Blaze.class,victim.getBoundingBox().inflate(16)))
                ((Defender)guard).primitive$defend(attacker);
        if (!(attacker instanceof ServerPlayer player)) return;
        if (victim instanceof AbstractPiglin || victim.getType()==EntityTypes.BLAZE &&
            level.structureManager().getStructureWithPieceAt(victim.blockPosition(),s->s.is(BuiltinStructures.FORTRESS)).isValid())
            anger(level,player,victim.getBoundingBox(),false);
    }

    public static void anger(ServerLevel level,ServerPlayer player,net.minecraft.world.phys.AABB area,boolean sight) {
        if (player.isCreative() || player.isSpectator()) return;
        for (var pig : level.getEntitiesOfClass(AbstractPiglin.class,area.inflate(16))) {
            if (!pig.isAdult() || sight && !pig.hasLineOfSight(player)) continue;
            angerWitness(pig,player);
        }
    }

    public static void angerWitness(AbstractPiglin pig,ServerPlayer player) {
        pig.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        pig.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT,player.getUUID(),600);
        pig.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET,player);
    }

    /** Check before removal. Breaking the last opaque block must not create its own witness. */
    public static List<AbstractPiglin> witnesses(ServerLevel level,ServerPlayer player,BlockPos pos) {
        if (player.isCreative() || player.isSpectator()) return List.of();
        return level.getEntitiesOfClass(AbstractPiglin.class,new AABB(pos).inflate(16),pig->{
            if(!pig.isAdult() || !pig.hasLineOfSight(player)) return false;
            var hit=level.clip(new ClipContext(pig.getEyePosition(),Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,pig));
            return hit.getType()==HitResult.Type.MISS || hit.getBlockPos().equals(pos);
        });
    }

    public static final class Inventory {
        public final SimpleContainer stock = new SimpleContainer(18);
        // Retain purchased gold and jewels for the corpse without advertising them for resale.
        public final SimpleContainer savings = new SimpleContainer(9);
        public UUID trader;
        public TradeMenu menu;
        public boolean transferred;
        boolean equipmentRolled;
        public Inventory(AbstractPiglin pig) {
            if (pig.level().isClientSide() || dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(pig.level())) return;
            var random = new Random(pig.getUUID().getLeastSignificantBits() ^ pig.getUUID().getMostSignificantBits());
            var choices = new ArrayList<>(goods);
            choices.remove(Items.ANCIENT_DEBRIS);
            choices.remove(Items.NETHERITE_SCRAP);
            Collections.shuffle(choices,random);
            int count = random.nextInt(min,max+1);
            // Each rare material rolls independently, replacing an ordinary slot on success.
            int rare=0;
            for (var item:List.of(Items.ANCIENT_DEBRIS,Items.NETHERITE_SCRAP))
                if (random.nextDouble()<rareChance) choices.set(rare++,item);
            for (int i=0;i<count;i++) {
                var item=choices.get(i);
                int limit = prices.get(item)>=9 ? 1 : quantity;
                stock.setItem(i,new ItemStack(item,random.nextInt(1,limit+1)));
            }
            // Roll after ordinary stock so old UUIDs keep both rare draws and all quantities.
            if (pig.isAdult() && random.nextInt(20)==0)
                stock.setItem(count,dev.primitivesurvival.crafting.RecipeLessons.NETHERITE.tablet());
        }
        public void save(ValueOutput out) {
            write(out,"PrimitivePiglinStock",menu==null?stock:menu.ownedStock());
            write(out,"PrimitivePiglinSavings",savings);
            out.putBoolean("PrimitivePiglinTransferred",transferred);
        }
        private static void write(ValueOutput out,String name,SimpleContainer bag) {
            out.store(name,ItemStack.OPTIONAL_CODEC.listOf(),java.util.stream.IntStream.range(0,bag.getContainerSize()).mapToObj(bag::getItem).toList());
        }
        public void load(ValueInput in) {
            // Every loaded piglin, including pre-update saves, already had its spawn.
            equipmentRolled=true;
            read(in,"PrimitivePiglinStock",stock);
            read(in,"PrimitivePiglinSavings",savings);
            transferred=in.getBooleanOr("PrimitivePiglinTransferred",false);
        }
        private static void read(ValueInput in,String name,SimpleContainer bag) {
            in.read(name,ItemStack.OPTIONAL_CODEC.listOf()).ifPresent(list->{
                bag.clearContent();
                for(int i=0;i<Math.min(list.size(),bag.getContainerSize());i++) bag.setItem(i,list.get(i));
            });
        }
    }

    public interface Partner extends TradePartner {
        Inventory primitive$inventory();
        @Override default SimpleContainer stock(){return primitive$inventory().stock;}
        @Override default boolean acquireTrader(UUID player) {
            var inv=primitive$inventory();
            if (inv.trader!=null && !inv.trader.equals(player)) return false;
            inv.trader=player;
            return true;
        }
        @Override default void releaseTrader(UUID player) {
            if (player.equals(primitive$inventory().trader)) {
                primitive$inventory().trader=null;
                primitive$inventory().menu=null;
            }
        }
        @Override default boolean tradeAllowed(Player p) {
            var pig=(AbstractPiglin)entity();
            var inv=primitive$inventory();
            return !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(pig.level()) && pig.isAlive() && pig.isAdult() && p.isAlive() && !p.isSpectator() && pig.level()==p.level()
                && (inv.trader==null || inv.trader.equals(p.getUUID())) && safe(pig,p);
        }
        @Override default String culture(){return "piglin";}
        @Override default void caught(ServerPlayer p){anger(p.level(),p,entity().getBoundingBox(),false);}
        @Override default void sold(ServerPlayer p){entity().setPersistenceRequired();}
        default void corpse(ServerLevel world) {
            var inv=primitive$inventory();
            if (inv.transferred) return;
            inv.transferred=true;
            if (inv.menu!=null) inv.menu.closeTrade();
            if(entity().isBaby()) {
                // Babies have no trade inventory. Roll once and persist the result with the body.
                int gold=1+entity().getRandom().nextInt(3);
                Carcasses.createHumanoid(world,entity(),List.of(),new ItemStack(Items.GOLD_NUGGET,gold));
            } else if(entity() instanceof net.minecraft.world.entity.monster.piglin.Piglin pig) {
                Carcasses.createHumanoid(world,pig,List.of(pig.getInventory(),stock(),inv.savings),ItemStack.EMPTY);
            } else Carcasses.createHumanoid(world,entity(),List.of(stock(),inv.savings),ItemStack.EMPTY);
        }
    }
}
