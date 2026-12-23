package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.combat.Sharpening;
import dev.primitivesurvival.tribes.Tribes;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.dimensions.PiglinMarket;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.records.ClayTablets;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class NetheriteGameTests {
    @GameTest
    public void goldTabletsKeepTheirOwnContinuousGlyphs(GameTestHelper h) {
        var pages=new HashSet<String>();
        for(int i=0;i<64;i++){
            var tablet=i%2==0 ? RecipeLessons.NETHERITE.tablet() : new ItemStack(ClayTablets.GOLD);
            ClayTablets.refresh(tablet,h.getLevel());
            String page=tablet.get(DataComponents.WRITABLE_BOOK_CONTENT).getPages(false).findFirst().orElseThrow();
            check(page.matches("[A-Z]{72}") && ClayTablets.goldPage(page).equals(page),"Full Piglin page");
            for(int j=1;j<page.length();j++){
                check(page.charAt(j)!=page.charAt(j-1),"Repeated adjacent symbol");
                if(j>=9)check(page.charAt(j)!=page.charAt(j-9),"Repeated symbol above");
            }
            var copy=tablet.copy();
            ClayTablets.refresh(tablet,h.getLevel());
            check(ItemStack.matches(copy,tablet),"Stable on inventory ticks");
            pages.add(page);
        }
        check(pages.size()>1 && ClayTablets.goldPage("CCCC NNNN").matches("[A-Z]{72}"),"Random and legacy pages");
        h.succeed();
    }
    private static final String SCRAP="primitive_survival:netherite_scrap", INGOT="primitive_survival:netherite_ingot";
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static FacilityBlockEntity hearth(GameTestHelper h,ServerPlayer p,int station,int x, Item fuel){
        var pos=h.absolutePos(new BlockPos(x,2,1));
        var level=h.getLevel();
        level.setBlock(pos,Facilities.BLOCKS[station].defaultBlockState(),3);
        var be=(FacilityBlockEntity)level.getBlockEntity(pos);
        be.bind(p);
        be.setItem(10,new ItemStack(ModItems.EMBER));
        be.setItem(11,new ItemStack(fuel));
        return be;
    }
    private static void tick(GameTestHelper h,FacilityBlockEntity be,int n){
        for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
    }
    @GameTest public void castingUsesConsumedFuelAndLesson(GameTestHelper h){
        var p=player(h);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1,2,2))));
        var small=hearth(h,p,Facilities.SMALL,0,Items.BLAZE_POWDER);
        var charcoal=hearth(h,p,Facilities.LARGE,1,Items.CHARCOAL);
        var blaze=hearth(h,p,Facilities.LARGE,2,Items.BLAZE_POWDER);
        check(!small.fuel(new ItemStack(Items.BLAZE_POWDER)),"No small hearth blaze fuel");
        for(var be:List.of(small,charcoal,blaze)){
            be.setItem(4,new ItemStack(Items.ANCIENT_DEBRIS));
            be.selected=SCRAP;
            tick(h,be,1);
            check(be.progress==0 && be.plan()==null,"No casting before reading");
        }
        check(small.burn==0 && charcoal.totalBurn>0 && charcoal.burn==blaze.burn && blaze.getItem(11).isEmpty(),
            "Charcoal and powder duration "+charcoal.totalBurn+" / "+blaze.totalBurn);
        System.out.println("CAST duration "+charcoal.totalBurn+" = "+blaze.totalBurn);
        var gold=RecipeLessons.NETHERITE.tablet();
        check(ClayTablets.locked(gold,p.level()) && PiglinMarket.price(gold)==30,"Sealed gold tablet");
        check(!RecipeKnowledge.bookVisible(p,SCRAP)&&!RecipeKnowledge.bookVisible(p,INGOT),"Cards locked");
        p.setItemInHand(InteractionHand.MAIN_HAND,gold);
        gold.getItem().use(p.level(),p,InteractionHand.MAIN_HAND);
        check(RecipeKnowledge.bookVisible(p,SCRAP)&&RecipeKnowledge.bookVisible(p,INGOT),"Both taught on read");
        check(!small.supports(RecipeCatalog.all().get(SCRAP))&&!small.supports(RecipeCatalog.all().get(INGOT)),"Large only");
        charcoal.setItem(11,new ItemStack(Items.BLAZE_POWDER));
        blaze.setItem(11,new ItemStack(Items.CHARCOAL));
        // Restore the actual saved heat with charcoal waiting in the next slot.
        var registry=h.getLevel().registryAccess();
        var saved=blaze.saveWithFullMetadata(registry);
        var pos=blaze.getBlockPos();
        h.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        blaze=hearth(h,p,Facilities.LARGE,2,Items.CHARCOAL);
        blaze.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING,registry,saved));
        blaze.bind(p);
        for(var be:List.of(small,charcoal,blaze))tick(h,be,201);
        check(small.getItem(9).isEmpty() && charcoal.getItem(9).isEmpty() && charcoal.progress==0,"Queued powder cannot enable charcoal");
        check(blaze.getItem(9).is(Items.NETHERITE_SCRAP)&&blaze.getItem(9).getCount()==1&&blaze.getItem(4).isEmpty(),"1 debris to 1 scrap");
        for(var be:List.of(charcoal,blaze)){
            be.clearContent();
            be.selected=INGOT;
            be.setItem(0,new ItemStack(Items.NETHERITE_SCRAP,4));
            for(var substitute:List.of(Items.GOLD_NUGGET,RecipeCatalog.item("primitive_survival:gold_plate"))){
                be.setItem(1,new ItemStack(substitute,4));
                check(be.plan()==null,"No gold substitute");
            }
            be.setItem(1,new ItemStack(Items.GOLD_INGOT,3));
            check(be.plan()==null,"Three ingots insufficient");
            be.setItem(1,new ItemStack(Items.GOLD_INGOT,4));
            tick(h,be,201);
        }
        check(charcoal.getItem(9).isEmpty() && charcoal.getItem(0).getCount()==4 && charcoal.getItem(1).getCount()==4,"No alloy on ordinary heat");
        check(blaze.getItem(9).is(Items.NETHERITE_INGOT)&&blaze.getItem(9).getCount()==1&&blaze.getItem(0).isEmpty()&&blaze.getItem(1).isEmpty(),"4+4 exact");
        check(h.getLevel().getServer().getRecipeManager().getRecipes().stream().noneMatch(holder->
            holder.id().identifier().toString().matches("minecraft:netherite_(ingot|scrap.*|(axe|pickaxe|shovel|hoe|sword|spear)_smithing)")),"Native tool and casting routes removed");
        check(h.getLevel().getServer().getRecipeManager().getRecipes().stream().anyMatch(holder->
            holder.id().identifier().toString().equals("minecraft:netherite_helmet_smithing")),"Armor remains unchanged");
        h.succeed();
    }
    @GameTest public void debrisRejectsOtherToolsBeforeBreaking(GameTestHelper h){
        var p=player(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        var w=h.getLevel();
        var state=Blocks.ANCIENT_DEBRIS.defaultBlockState();
        p.setPos(Vec3.atBottomCenterOf(at.south()));
        for(var tool:List.of(Items.AIR,Items.DIAMOND_PICKAXE,Items.IRON_PICKAXE,ModItems.IRON_HAMMER,
                Items.NETHERITE_AXE,Items.NETHERITE_PICKAXE,ModItems.NETHERITE_HAMMER)){
            w.setBlock(at,state,3);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tool));
            boolean allowed=tool==Items.NETHERITE_PICKAXE||tool==ModItems.NETHERITE_HAMMER;
            check((state.getDestroyProgress(p,w,at)>0)==allowed,"Prediction "+tool);
            check(p.gameMode.destroyBlock(at)==allowed&&w.getBlockState(at).isAir()==allowed,"Server break "+tool);
            if(allowed)check(p.getMainHandItem().isCorrectToolForDrops(state),"Harvest "+tool);
        }
        h.succeed();
    }

    @GameTest public void bothSourcesBootstrapTheFirstHammer(GameTestHelper h){
        var w=h.getLevel();
        var p=player(h);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1,2,2))));
        var pig=EntityTypes.PIGLIN.create(w,EntitySpawnReason.COMMAND);
        pig.setBaby(false);
        int tablets=0, scraps=0, debris=0;
        var random=new Random(318);
        for(int i=0;i<1024;i++){
            pig.setUUID(new UUID(random.nextLong(),random.nextLong()));
            var stock=new PiglinMarket.Inventory(pig).stock;
            tablets+=stock.countItem(ClayTablets.GOLD);
            scraps+=stock.countItem(Items.NETHERITE_SCRAP);
            debris+=stock.countItem(Items.ANCIENT_DEBRIS);
        }
        System.out.println("CAST 1024 vendors tablets="+tablets+" scrap="+scraps+" debris="+debris);
        check(Math.abs(tablets-51)<28 && Math.abs(scraps-51)<28 && Math.abs(debris-51)<28,"Independent rare stock");
        var params=new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN,p.position()).create(LootContextParamSets.CHEST);
        for(String type:List.of("bridge","hoglin_stable","other","treasure")){
            var table=w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.parse("minecraft:chests/bastion_"+type)));
            tablets=scraps=debris=0;
            for(long seed=1;seed<=1024;seed++)for(var stack:table.getRandomItems(params,seed*12377)){
                if(stack.is(ClayTablets.GOLD)){
                    check(RecipeLessons.onTablet(stack)==RecipeLessons.NETHERITE,"Chest tablet retains lesson");
                    tablets++;
                }
                if(stack.is(Items.NETHERITE_SCRAP))scraps++;
                if(stack.is(Items.ANCIENT_DEBRIS))debris++;
            }
            System.out.println("CAST 1024 "+type+" tablets="+tablets+" scrap="+scraps+" debris="+debris);
            check(Math.abs(tablets-102)<45 && scraps>0 && debris>0,"Both materials and tablet "+type);
        }
        var be=hearth(h,p,Facilities.LARGE,1,Items.BLAZE_POWDER);
        var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
        p.getInventory().add(new ItemStack(Items.NETHERITE_SCRAP,8));
        p.getInventory().add(new ItemStack(Items.GOLD_INGOT,8));
        check(FacilityCrafting.select(p,menu,INGOT).equals("locked_recipe"),"Cannot select before reading");
        RecipeLessons.read(p,RecipeLessons.NETHERITE.tablet());
        for(int i=0;i<2;i++){
            check(FacilityCrafting.select(p,menu,INGOT).isEmpty(),"Book loads alloy");
            tick(h,be,200);
            check(be.getItem(9).is(Items.NETHERITE_INGOT),"Cast ingot from book");
            p.getInventory().add(be.removeItemNoUpdate(9));
        }
        p.getInventory().add(new ItemStack(ModItems.IRON_HAMMER));
        check(FacilityCrafting.select(p,menu,"primitive_survival:netherite_hammer_head").isEmpty(),"Book loads hammer head");
        tick(h,be,200);
        check(be.getItem(9).is(RecipeCatalog.item("primitive_survival:netherite_hammer_head")),"First head uses two ingots");
        p.getInventory().add(be.removeItemNoUpdate(9));p.containerMenu=p.inventoryMenu;
        p.getInventory().add(new ItemStack(Items.BAMBOO));
        String hammer="primitive_survival:netherite_hammer";
        RecipeKnowledge.discover(p);
        check(HandCrafting.select(p,hammer).isEmpty() && HandCrafting.craft(p,hammer,1,Map.of(),false).equals("crafted:1")
            && p.inventoryMenu.getCarried().is(ModItems.NETHERITE_HAMMER),"Direct first hammer without diamond upgrades");
        h.succeed();
    }

    public static boolean strike(Piglin pig,ServerPlayer p){
        var brain=pig.getBrain();
        var world=p.level();
        brain.setMemory(MemoryModuleType.ATTACK_TARGET,p);
        brain.setMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,new NearestVisibleLivingEntities(world,pig,List.of(p)));
        return MeleeAttack.<Piglin>create(20).tryStart(world,pig,world.getGameTime());
    }
    @GameTest public void retiredNetheriteHookRefundsOneNugget(GameTestHelper h){
        var hook=ModItems.RETIRED_NETHERITE_HOOK;
        var rod=RecipeCatalog.all().get("primitive_survival:fishing_rod");
        check(!RecipeCatalog.all().containsKey("primitive_survival:netherite_fishing_hook")
            && !rod.toString().contains("netherite") && rod.getAsJsonObject("durability_by_material").size()==3,"Only three hooks");
        check(CreativeCatalog.entries().stream().noneMatch(stack->stack.is(hook)),"Retired hook hidden");
        var refund=dev.primitivesurvival.world.VanillaReplacements.convert(new ItemStack(hook));
        check(refund.is(dev.primitivesurvival.equipment.PlateArmor.ITEMS.get("netherite_nugget"))&&refund.getCount()==1&&!refund.isDamageableItem(),"Old hook refund");
        var oldRod=new ItemStack(Items.FISHING_ROD);
        oldRod.set(DataComponents.MAX_DAMAGE,128);
        oldRod.setDamageValue(47);
        check(ItemStack.matches(dev.primitivesurvival.world.VanillaReplacements.convert(oldRod.copy()),oldRod),"Completed rod kept");
        h.succeed();
    }

    @GameTest public void netheriteCannotUseWhetstones(GameTestHelper h){
        checkWhetstone(player(h));
        h.succeed();
    }

    static void checkWhetstone(ServerPlayer p){
        var grid=p.inventoryMenu.getCraftSlots();
        var root="primitive_survival:sharpening/primitive_survival/iron_knife";
        var variants=RecipeCatalog.bookVariants(root);
        check(variants.size()==10&&variants.stream().noneMatch(id->id.contains("netherite")),"No Netherite on the sharpening card");
        for(String item:List.of("primitive_survival:netherite_knife","primitive_survival:netherite_longsword",
                "minecraft:netherite_axe","minecraft:netherite_spear")){
            var id="primitive_survival:sharpening/"+item.replace(':','/');
            var weapon=new ItemStack(RecipeCatalog.item(item));
            weapon.setDamageValue(7);
            var stone=new ItemStack(Minerals.WHETSTONE);
            stone.set(ModComponents.POLISH_WEAR,2);
            check(!RecipeCatalog.all().containsKey(id)&&!HandCrafting.select(p,id).isEmpty(),"Retired recipe "+id);
            grid.setItem(2,weapon.copy());
            grid.setItem(6,stone.copy());
            HandCrafting.refresh(p);
            check(!Sharpening.canSharpen(weapon)&&Sharpening.finish(weapon).isEmpty()
                &&p.inventoryMenu.getResultSlot().getItem().isEmpty(),"No preview "+item);
            for(boolean quick:new boolean[]{true,false}){
                check(!Sharpening.craft(p,quick).startsWith("crafted")&&!HandCrafting.craft(p,id,1,Map.of(),quick).startsWith("crafted")
                    &&ItemStack.matches(grid.getItem(2),weapon)&&ItemStack.matches(grid.getItem(6),stone)
                    &&p.inventoryMenu.getCarried().isEmpty(),"Rejected without wear "+item);
            }
            grid.clearContent();
        }
        HandCrafting.refresh(p);
    }

    @GameTest public void humanoidWeaponsRespectSurvivalReachAndBarbarianOffset(GameTestHelper h){
        var p=player(h);
        var world=h.getLevel();
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,180,2)));
        var dummy=EntityTypes.PIGLIN.create(world,EntitySpawnReason.COMMAND);
        dummy.setBaby(false);
        dummy.setNoAi(true);
        dummy.setPos(at);
        world.addFreshEntity(dummy);
        // The same 0.6-wide target is used for every player ray, including wide attackers.
        var mobs=List.<Mob>of(dummy,EntityTypes.PIGLIN_BRUTE.create(world,EntitySpawnReason.COMMAND),
            EntityTypes.WANDERING_TRADER.create(world,EntitySpawnReason.COMMAND),
            Tribes.TYPES.get("tribesman").create(world,EntitySpawnReason.COMMAND),
            Tribes.TYPES.get("pale_tribesman").create(world,EntitySpawnReason.COMMAND),
            Tribes.TYPES.get("neanderthal").create(world,EntitySpawnReason.COMMAND));
        for(var weapon:List.of(Items.STICK,ModItems.IRON_KNIFE,MetalWeapons.goldAxe(),MetalWeapons.goldSword(),Items.IRON_SPEAR)){
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));
            var range=p.getAttackRangeWith(p.getMainHandItem());
            for(var mob:mobs){
                mob.setPos(at);
                mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));
                for(double angle:new double[]{0,Math.PI/4,Math.PI/2,-Math.PI/4}){
                    double dx=Math.cos(angle),dz=Math.sin(angle);
                    double limit=range.maxReach()+.30/Math.max(Math.abs(dx),Math.abs(dz));
                    double penalty=mob instanceof dev.primitivesurvival.tribes.TribeNpc npc && npc.barbarian()?.30:0;
                    for(double delta:new double[]{-.31,-.29,-.01,.01,1.5}){
                        p.setPos(at.add(dx*(limit+delta),0,dz*(limit+delta)));
                        p.setXRot(0);p.setYRot((float)Math.toDegrees(Math.atan2(dx,-dz)));p.setYHeadRot(p.getYRot());
                        boolean ray=range.getClosesetHit(p,1,e->e==dummy) instanceof EntityHitResult;
                        check(ray==(delta<0)&&mob.isWithinMeleeAttackRange(p)==(delta < -penalty),
                            "Ray mismatch "+mob.getType()+" "+weapon+" angle="+angle+" delta="+delta+" ray="+ray);
                    }
                }
            }
        }
        dummy.discard();
        h.succeed();
    }

    @GameTest public void flatGoldLongswordBoundaries(GameTestHelper h){
        var p=player(h);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        var w=h.getLevel();
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,1)));
        for(int z=0;z<=6;z++)w.setBlock(BlockPos.containing(at).below().south(z),Blocks.STONE.defaultBlockState(),3);
        var pig=EntityTypes.PIGLIN.create(w,EntitySpawnReason.COMMAND);
        pig.setNoAi(true);pig.setBaby(false);pig.setPos(at.add(0,0,5));w.addFreshEntity(pig);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
        pig.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
        p.setPos(at);p.setXRot(0);p.setYRot(0);p.setYHeadRot(0);
        var range=p.getMainHandItem().get(DataComponents.ATTACK_RANGE);
        var brute=EntityTypes.PIGLIN_BRUTE.create(w,EntitySpawnReason.COMMAND);
        brute.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldAxe()));
        brute.setPos(at.add(0,0,3.79));check(brute.isWithinMeleeAttackRange(p),"Brute axe inside");
        brute.setPos(at.add(0,0,3.81));check(!brute.isWithinMeleeAttackRange(p),"Brute axe outside");
        System.out.println("CAST brute width="+brute.getBbWidth()+" follow="+brute.getAttributeValue(Attributes.FOLLOW_RANGE));
        System.out.println("CAST pig width="+pig.getBbWidth()+" follow="+pig.getAttributeValue(Attributes.FOLLOW_RANGE)+" player="+p.getBbWidth());
        for(int cm:new int[]{461,459,431,430,429}){
            pig.setPos(at.add(0,0,cm/100.0));
            boolean hit=range.getClosesetHit(p,1,e->e==pig) instanceof EntityHitResult;
            boolean reaches=pig.isWithinMeleeAttackRange(p);
            System.out.println("CAST range "+cm+" player="+hit+" pig="+reaches);
            check(hit==(cm<=430)&&reaches==hit,"Gold reach at "+cm);
        }
        pig.setPos(at.add(0,0,4.31));
        check(!strike(pig,p),"Outside attack");
        float before=pig.getHealth();
        p.connection.handleAttack(new net.minecraft.network.protocol.game.ServerboundAttackPacket(pig.getId()));
        check(pig.getHealth()==before,"Packet tolerance cannot deal melee damage at 4.31");
        pig.setPos(at.add(0,0,4.29));float hp=p.getHealth();
        boolean attacked=strike(pig,p);
        check(attacked&&p.getHealth()<hp,"Native same tick damage "+attacked+" "+hp+" -> "+p.getHealth()+" sight="+pig.hasLineOfSight(p));
        check(!strike(pig,p),"Cooldown");
        pig.discard();h.succeed();
    }
}
