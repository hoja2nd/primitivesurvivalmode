package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.carcass.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.*;
import net.minecraft.util.ProblemReporter;

public final class AnimalAIGameTests {
    @GameTest public void territorialAttackInterruptsEveryPredatorBeforeDamage(GameTestHelper h){
        var at=h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2));
        for(var type:java.util.List.of(EntityTypes.WOLF,Wildlife.TYPES.get("bear"),EntityTypes.POLAR_BEAR,EntityTypes.FOX,EntityTypes.OCELOT,EntityTypes.CAT)){
            var defender=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);defender.setPos(at);
            var attacker=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);attacker.setPos(at.add(0,0,12));
            AnimalBrain.attach(defender);
            var memory=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());
            AnimalBrain.get(defender).save(memory);var tag=memory.buildResult();
            tag.putString("PrimitiveAIState","HUNT");tag.putLong("PrimitiveAIRest",h.getLevel().getGameTime()+1200);
            tag.putDouble("PrimitiveAIHomeX",at.x+100);tag.putDouble("PrimitiveAIHomeY",at.y);tag.putDouble("PrimitiveAIHomeZ",at.z);
            AnimalBrain.get(defender).load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));
            attacker.setLastHurtByMob(defender);AnimalBrain.tick(attacker);
            check(h,AnimalBrain.get(defender).state()==AnimalBrain.State.ATTACK&&AnimalBrain.get(defender).focus()==attacker&&defender.getTarget()==attacker,"Territorial intent preempts hunting and hunt rest for "+type);
            check(h,defender.getLastHurtByMob()==null&&defender.getHealth()==defender.getMaxHealth(),"Predator responds before any hit or manufactured hurt memory: "+type);
            AnimalBrain.tick(defender);
            check(h,defender.getTarget()==attacker&&AnimalBrain.get(defender).state()==AnimalBrain.State.ATTACK,"Old distant hunt anchor cannot cancel the new fight: "+type);
            defender.setLastHurtByMob(attacker);AnimalBrain.tick(defender);
            check(h,AnimalBrain.get(defender).state()==AnimalBrain.State.ATTACK,"Even shy predators keep fighting this territorial attacker after its first hit: "+type);
        }h.succeed();
    }
    @GameTest public void mutualTerritorialPredatorsDoNotRecurseAndSittingPetsStayControlled(GameTestHelper h){
        var at=h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2));
        var bear=Wildlife.TYPES.get("bear").create(h.getLevel(),EntitySpawnReason.COMMAND);bear.setPos(at);
        var polar=EntityTypes.POLAR_BEAR.create(h.getLevel(),EntitySpawnReason.COMMAND);polar.setPos(at.add(0,0,12));
        bear.setLastHurtByMob(polar);AnimalBrain.tick(bear);
        check(h,bear.getTarget()==polar&&polar.getTarget()==bear&&AnimalBrain.get(polar).state()==AnimalBrain.State.ATTACK,"Two territorial predators establish one mutual fight without recursive transitions");
        var owner=h.makeMockServerPlayer(GameType.SURVIVAL);var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(at);wolf.setOwner(owner);wolf.setTame(true,true);wolf.setOrderedToSit(true);
        var aurochs=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);aurochs.setPos(at.add(0,0,12));aurochs.setLastHurtByMob(wolf);AnimalBrain.tick(aurochs);
        check(h,wolf.getTarget()==null&&AnimalBrain.get(wolf).state()==AnimalBrain.State.ROAM,"Territorial notifications preserve sitting pet control");
        h.succeed();
    }
    @GameTest public void nativeCombatPredicatesCannotBypassRetaliationOnlyProfiles(GameTestHelper h){
        var p=h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absoluteVec(new net.minecraft.world.phys.Vec3(1,2,1));p.setPos(at);
        for(var type:java.util.List.of(EntityTypes.GOAT,EntityTypes.CAMEL,EntityTypes.BEE)){
            var a=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);a.setPos(at);
            check(h,!a.canAttack(p),"Native brain cannot pick an unprovoking player, even outside Peaceful: "+type);
            a.setLastHurtByMob(p);AnimalBrain.tick(a);check(h,AnimalBrain.get(a).state()==AnimalBrain.State.ATTACK&&a.canAttack(p),"Actual provocation permits native combat against the focused attacker: "+type);
        }h.succeed();
    }
    @GameTest public void landDietIsIndependentOfHumanAggressionAndAquaticAIIsUntouched(GameTestHelper h){
        for(String id:java.util.List.of("fox","ocelot","cat")){var p=AnimalAIConfig.get("minecraft:"+id);check(h,p.has("predator")&&p.has("prey")&&p.players().equals("avoid")&&p.prey().contains("minecraft:chicken")&&!p.attacksInPeaceful(),"Small hunter has separate diet and shy response to humans: "+id);}
        for(String id:java.util.List.of("goat","llama","trader_llama","camel","bee"))check(h,AnimalAIConfig.get("minecraft:"+id).players().equals("retaliate"),"Neutral terrestrial animal cannot initiate player hostility");
        for(String id:java.util.List.of("frog","turtle","axolotl","tadpole","dolphin","squid","glow_squid","cod","salmon","pufferfish","tropical_fish","nautilus"))check(h,AnimalAIConfig.get("minecraft:"+id)==null,"Aquatic and amphibious native behavior remains untouched: "+id);
        h.succeed();
    }
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    @GameTest public void foliageSightKeepsSolidWallsAndOtherTargetsOpaque(GameTestHelper h){
        var p=h.makeMockServerPlayer(GameType.SURVIVAL);var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);
        a.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5,2,1.5)));p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5,2,5.5)));
        for(var block:net.minecraft.core.registries.BuiltInRegistries.BLOCK)if(block instanceof net.minecraft.world.level.block.LeavesBlock){
            for(int x=2;x<=4;x++)for(int y=2;y<=5;y++)h.getLevel().setBlock(h.absolutePos(new net.minecraft.core.BlockPos(x,y,3)),block.defaultBlockState(),2);
            a.getSensing().tick();check(h,a.getSensing().hasLineOfSight(p),"Every native/mod leaf remains transparent to aggressive player sensing: "+block);
        }
        for(int x=2;x<=4;x++)for(int y=2;y<=5;y++)h.getLevel().setBlock(h.absolutePos(new net.minecraft.core.BlockPos(x,y,3)),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
        a.getSensing().tick();check(h,!a.getSensing().hasLineOfSight(p),"Ordinary solid blocks still obstruct player melee sight");h.succeed();
    }
    @GameTest public void aurochsStepHeightIsDataDrivenAndRestoredOnLoad(GameTestHelper h){
        var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);AnimalBrain.attach(a);
        check(h,a.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT)==1,"Aurochs uses one-block step height");
        a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(.6);
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());a.saveWithoutId(out);
        var copy=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,copy.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT)==1&&copy.getBbWidth()==a.getBbWidth(),"Existing saved aurochs gets the new step height without resized body");h.succeed();
    }
    @GameTest public void strongerWolfAndBoarPreserveWoundsAndTamedWolfHealth(GameTestHelper h){
        var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);
        var boar=Wildlife.TYPES.get("boar").create(h.getLevel(),EntitySpawnReason.COMMAND);
        var max=net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH;var damage=net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
        check(h,wolf.getMaxHealth()==20&&wolf.getHealth()==20&&wolf.getAttributeValue(damage)==6,"New native wolf uses20 health and6 base damage");
        check(h,boar.getMaxHealth()==32&&boar.getHealth()==32&&boar.getAttributeValue(damage)==7,"New boar uses32 health and7 base damage");
        wolf.setHealth(5);Wildlife.balanceWolf(wolf);check(h,wolf.getHealth()==5,"Reapplying unchanged profile cannot heal wounds");
        wolf.getAttribute(max).setBaseValue(8);wolf.setHealth(4);Wildlife.balanceWolf(wolf);check(h,wolf.getMaxHealth()==20&&wolf.getHealth()==10,"Legacy wild wolf preserves half-health during migration");
        wolf.setTame(true,true);check(h,wolf.getMaxHealth()==40&&wolf.getHealth()==40&&wolf.getAttributeValue(damage)==6,"Native taming retains40 health and stronger damage");
        wolf.setHealth(17);Wildlife.balanceWolf(wolf);check(h,wolf.getMaxHealth()==40&&wolf.getHealth()==17,"Loading/reloading a wounded tame wolf never heals it");
        h.succeed();
    }
    @GameTest public void pursuitStopsSteeringInReachAndResumesWithoutNativeCooldown(GameTestHelper h){
        var p=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
        for(int x=0;x<8;x++)for(int z=0;z<14;z++)h.getLevel().setBlock(h.absolutePos(new net.minecraft.core.BlockPos(x,0,z)),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
        for(var type:java.util.List.of(EntityTypes.WOLF,Wildlife.TYPES.get("bear"),Wildlife.TYPES.get("boar"),Wildlife.TYPES.get("aurochs"))){
            var mob=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);mob.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5,1,2.5)));mob.setOnGround(true);p.setHealth(p.getMaxHealth());p.setPos(mob.position().add(0,0,1.1));
            mob.setLastHurtByMob(p);AnimalBrain.tick(mob);
            var goal=((AnimalBrainAccess)mob).primitive$goals().getAvailableGoals().stream().map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal).filter(g->g instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal).findFirst().orElseThrow();
            mob.getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),1.2);goal.tick();
            check(h,mob.getTarget()==p&&mob.getNavigation().isDone()&&!mob.getMoveControl().hasWanted(),"Actual reachable target stops both the path and queued steering without losing aggression: "+type);
            p.setPos(mob.position().add(0,0,7));mob.getSensing().tick();goal.tick();
            check(h,!mob.getNavigation().isDone(),"Escaping target resumes a real native path immediately during attack cooldown: "+type);
            goal.stop();mob.discard();
        }h.succeed();
    }
    @GameTest public void stalePursuitPathRecoversBeforeAFullStationaryTurn(GameTestHelper h){
        var p=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
        for(int x=0;x<8;x++)for(int z=0;z<14;z++)h.getLevel().setBlock(h.absolutePos(new net.minecraft.core.BlockPos(x,0,z)),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
        for(var type:java.util.List.of(EntityTypes.WOLF,Wildlife.TYPES.get("bear"))){
            var mob=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);mob.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5,1,2.5)));mob.setOnGround(true);mob.setYRot(0);p.setPos(mob.position().add(0,0,9));mob.setLastHurtByMob(p);AnimalBrain.tick(mob);
            var goal=((AnimalBrainAccess)mob).primitive$goals().getAvailableGoals().stream().map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal).filter(g->g instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal).findFirst().orElseThrow();
            goal.tick();var first=mob.getNavigation().getPath();check(h,first!=null,"Native pursuit has an actual route");
            mob.setYRot(90);goal.tick();mob.setYRot(180);goal.tick();
            check(h,mob.getNavigation().getPath()==first,"Ordinary half-turn keeps its native route");
            mob.setYRot(270);goal.tick();
            check(h,mob.getNavigation().getPath()!=null&&mob.getNavigation().getPath()!=first&&mob.getTarget()==p,"Stationary circling towards the same distant target rebuilds the stale native path before a complete turn");
            goal.stop();mob.discard();
        }h.succeed();
    }
    @GameTest public void aurochsHeadBoundsRotateScaleMoveAndReload(GameTestHelper h){
        var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);var pos=h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2));a.setPos(pos);a.setYRot(0);a.setYHeadRot(0);
        check(h,Math.abs(a.getBoundingBox().maxZ-a.getZ()-2.75)<.001&&Math.abs(a.getBoundingBox().getZsize()-4.15)<.001,"Real bound reaches the rendered nose and rump");
        a.setYRot(90);a.setYHeadRot(90);check(h,Math.abs(a.getX()-a.getBoundingBox().minX-2.75)<.001&&Math.abs(a.getBoundingBox().getXsize()-4.15)<.001,"Body collision rotates immediately");
        a.setBaby(true);check(h,Math.abs(a.getBoundingBox().getXsize()-2.075)<.001&&Math.abs(a.getBoundingBox().getYsize()-1.4)<.001,"Calf head and body bounds scale together");
        a.setPos(pos.add(3,0,0));check(h,Math.abs(a.getX()-pos.x-3)<.001,"Offset bounds never drift the saved entity origin");
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());a.saveWithoutId(out);var copy=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,Math.abs(copy.getBoundingBox().getXsize()-2.075)<.001&&Math.abs(copy.getX()-a.getX())<.001,"Real saved calf/yaw/position reconstruct the same bounds");h.succeed();
    }
    @GameTest public void retiredWolfIsAbsentFromAllActualBiomeSpawnTables(GameTestHelper h){
        var biomes=h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for(var biome:biomes){var settings=biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,net.minecraft.world.level.biome.MobSpawnSettings.EMPTY);
            check(h,settings.getMobsToSpawn(MobCategory.CREATURE).unwrap().stream().noneMatch(row->row.value().type()==Wildlife.TYPES.get("wild_wolf")),"Retired mod wolf absent from every actual biome table");
        }
        h.succeed(); // Positive overworld habitats are tested in the actual Normal client world, not this Void fixture.
    }
    @GameTest public void nativeWolfHasReducedScaleAndLegacyWolfConverts(GameTestHelper h){
        var old=Wildlife.TYPES.get("wild_wolf").create(h.getLevel(),EntitySpawnReason.COMMAND);old.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2)));old.setCustomName(Component.literal("legacy-wolf-migration"));old.setNoAi(true);h.getLevel().addFreshEntity(old);
        var wolves=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.wolf.Wolf.class,old.getBoundingBox().inflate(2),w->Component.literal("legacy-wolf-migration").equals(w.getCustomName()));
        check(h,old.isRemoved()&&wolves.size()==1,"Legacy parsing ID converts once into one real native wolf");var wolf=wolves.getFirst();
        check(h,Math.abs(wolf.getBbWidth()-.96)<.001&&Math.abs(wolf.getBbHeight()-1.36)<.001,"Adult wolf uses 80 percent of its previous double size");
        check(h,wolf.getTexture().getPath().contains("angry")&&!wolf.isAngry(),"Native angry appearance does not manufacture gameplay anger");
        var body=Carcasses.create(h.getLevel(),wolf);check(h,body.clientVisual() instanceof net.minecraft.world.entity.animal.wolf.Wolf&&Math.abs(body.getDefaultDimensions(Pose.STANDING).width()-1.36)<.001,"Fallen wolf renderer and click footprint share reduced size");body.discard();wolf.discard();h.succeed();
    }
    @GameTest public void rolesAndDistancesLoadFromRealServerData(GameTestHelper h){
        check(h,AnimalAIConfig.all().size()==29&&AnimalAIConfig.get("minecraft:armadillo")==null,"Twenty-nine land/native/mod species have profiles; armadillo and aquatic animals keep native AI");
        for(var p:AnimalAIConfig.all().values())check(h,p.flee()==40&&p.safe()==60&&p.warn()==25&&p.attack()==20&&p.hunt()==40&&p.scanTicks()==20,"Exact requested distances and bounded search cadence");
        check(h,AnimalAIConfig.get("primitive_survival:bear").roles().size()==2,"Bear composes territorial and predator roles");
        var tiger = AnimalAIConfig.get("primitive_survival:tiger");
        check(h,tiger.has("territorial")&&tiger.has("predator"),"Tiger is an independent territorial predator");
        check(h,AnimalAIConfig.get("minecraft:wolf").players().equals("hostile")&&AnimalAIConfig.get("primitive_survival:wild_wolf")==null,"Native wolf replaces retired mod species");h.succeed();
    }
    @GameTest public void ownersAndTheirOtherPetsAreNeverHostile(GameTestHelper h){
        var p=h.makeMockServerPlayer(GameType.SURVIVAL);var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setOwner(p);wolf.setTame(true,true);
        var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setOwner(p);horse.setTamed(true);
        wolf.setPersistentAngerTarget(EntityReference.of(p));wolf.setPersistentAngerEndTime(h.getLevel().getGameTime()+1000);AnimalBrain.tick(wolf);
        check(h,wolf.getPersistentAngerTarget()==null&&!wolf.isAngry(),"Saved owner anger is cleared without altering the angry default texture");
        check(h,AnimalBrain.friendly(wolf,p)&&AnimalBrain.friendly(horse,p)&&AnimalBrain.friendly(wolf,horse),"UUID owner protection includes horses and same-owner animals");
        var other=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);check(h,!AnimalBrain.friendly(other,p),"Unowned wolf remains independently neutral");h.succeed();
    }
    @GameTest public void aurochsHasTwiceCowDimensionsAndNativeCarcass(GameTestHelper h){
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);var aurochs=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);
        check(h,Math.abs(aurochs.getBbWidth()-2*cow.getBbWidth())<.001&&Math.abs(aurochs.getBbHeight()-2*cow.getBbHeight())<.001,"Adult physical dimensions are exactly twofold");
        var body=Carcasses.create(h.getLevel(),aurochs);check(h,body.getItem(0).is(Items.BEEF)&&body.getItem(0).getCount()==16&&body.getItem(1).getCount()==6&&body.getItem(2).getCount()==16,"Aurochs yields sixteen beef at its standing body size, six hides, sixteen bone units in existing corpse inventory");
        check(h,body.clientVisual() instanceof WildAnimal a&&a.species().equals("aurochs"),"Existing fallen-body system retains actual species");body.discard();h.succeed();
    }
    @GameTest public void nativeSaveRetainsBrainMemoryAndLegacyHomeMigrates(GameTestHelper h){
        var animal=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);AnimalBrain.attach(animal);animal.setHomeTo(animal.blockPosition(),32);
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());animal.saveWithoutId(out);var tag=out.buildResult();
        tag.putString("PrimitiveAIState","ATTACK");tag.putString("PrimitiveAITarget","00000000-0000-0000-0000-000000000123");tag.putLong("PrimitiveAIRest",h.getLevel().getGameTime()+1200);tag.putDouble("PrimitiveAIHomeX",12);tag.putDouble("PrimitiveAIHomeY",64);tag.putDouble("PrimitiveAIHomeZ",24);
        var loaded=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));
        check(h,AnimalBrain.get(loaded).state()==AnimalBrain.State.ATTACK&&!loaded.hasHome(),"Native load preserves attack state and removes obsolete fixed home");
        var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());loaded.saveWithoutId(saved);var result=saved.buildResult();
        check(h,result.getStringOr("PrimitiveAITarget","").endsWith("123")&&result.getLongOr("PrimitiveAIRest",0)>h.getLevel().getGameTime()&&result.getDoubleOr("PrimitiveAIHomeX",0)==12,"Target UUID, absolute hunt cooldown and anchor persist");h.succeed();
    }
    @GameTest public void domesticLivestockIsExcludedFromAllNaturalSpawnsOnly(GameTestHelper h){
        var types=java.util.List.of(EntityTypes.PIG,EntityTypes.COW,EntityTypes.SHEEP);
        for(var biome:h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME))for(var category:MobCategory.values()){
            var rows=biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).getMobsToSpawn(category).unwrap();
            check(h,rows.stream().noneMatch(row->types.contains(row.value().type())),"No domestic pig/cow/sheep in any biome or natural category");
        }
        for(var type:types)for(var reason:EntitySpawnReason.values()){
            boolean natural=reason==EntitySpawnReason.NATURAL||reason==EntitySpawnReason.CHUNK_GENERATION;
            check(h,Wildlife.naturalSpawnAllowed(type,reason)!=natural,"Only natural and initial chunk spawns are blocked; eggs, breeding and future village placement survive");
            if(natural)check(h,!SpawnPlacements.checkSpawnRules(type,h.getLevel(),reason,h.absolutePos(new net.minecraft.core.BlockPos(1,1,1)),net.minecraft.util.RandomSource.create(42)),"Real native predicate rejects domestic spawn");
        }
        check(h,Wildlife.naturalSpawnAllowed(EntityTypes.MOOSHROOM,EntitySpawnReason.NATURAL),"Unrequested native species keep their spawn rules");h.succeed();
    }
    @GameTest public void wildlifeDimensionsMatchRequestedRatiosAndReload(GameTestHelper h){
        var bear=Wildlife.TYPES.get("bear").create(h.getLevel(),EntitySpawnReason.COMMAND);var polar=EntityTypes.POLAR_BEAR.create(h.getLevel(),EntitySpawnReason.COMMAND);
        check(h,Math.abs(bear.getBbWidth()-1.68)<.001&&Math.abs(bear.getBbHeight()-1.68)<.001,"Grizzly body collision is 120 percent of its original size");
        check(h,Math.abs(polar.getBbWidth()-1.89)<.001&&Math.abs(polar.getBbHeight()-1.89)<.001,"Polar body collision is 135 percent of its original size");
        for(String species:java.util.List.of("deer","boar")){
            var a=Wildlife.TYPES.get(species).create(h.getLevel(),EntitySpawnReason.COMMAND);float height=species.equals("deer")?1.7F:.9F;
            check(h,Math.abs(a.getBbWidth()-.8F*1.15F)<.001&&Math.abs(a.getBbHeight()-height*1.15F)<.001,"Both physical axes grow fifteen percent: "+species);
            a.setBaby(true);check(h,Math.abs(a.getBbHeight()-height*1.15F*.5F)<.001,"Baby collision scales with body");
        }
        var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.LOAD);wolf.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(2);
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());wolf.saveWithoutId(out);var copy=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));copy.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1,3,1)));h.getLevel().addFreshEntity(copy);
        check(h,Math.abs(copy.getScale()-1.6)<.001&&Math.abs(copy.getBbWidth()-.96)<.001,"Old saved scale2 wolf migrates once on actual entity load");copy.discard();h.succeed();
    }
    @GameTest public void bearDefaultsReachDamageAndLegacyHealth(GameTestHelper h){
        var world=h.getLevel();
        var grizzly=Wildlife.TYPES.get("bear").create(world,EntitySpawnReason.COMMAND);
        var polar=EntityTypes.POLAR_BEAR.create(world,EntitySpawnReason.COMMAND);
        var panda=EntityTypes.PANDA.create(world,EntitySpawnReason.COMMAND);
        var aurochs=Wildlife.TYPES.get("aurochs").create(world,EntitySpawnReason.COMMAND);
        var tiger=Wildlife.TYPES.get("tiger").create(world,EntitySpawnReason.COMMAND);
        checkBear(h,aurochs,1,58,13,.30);
        checkBear(h,polar,1.35,52,12,.28);
        checkBear(h,grizzly,1.2,46,11,.30);
        checkBear(h,tiger,1.2,40,10,.34);
        checkBear(h,panda,1,20,6,.15);

        var at=h.absoluteVec(new net.minecraft.world.phys.Vec3(2,150,2));
        var target=Molar2812GameTests.player(h);
        double nativePadding=Math.sqrt(2.04)-.6;
        for (var bear:java.util.List.of(grizzly,polar,panda)){
            bear.setPos(at);
            double limit=bear.getBbWidth()/2+nativePadding*bear.getScale()+target.getBbWidth()/2;
            target.setPos(at.add(0,0,limit-.025));
            check(h,bear.isWithinMeleeAttackRange(target),"Native melee includes the inner edge of the scaled range for "+bear.getType());
            target.setPos(at.add(0,0,limit+.025));
            check(h,!bear.isWithinMeleeAttackRange(target),"Native melee stops beyond the scaled edge for "+bear.getType());
            var prey=EntityTypes.COW.create(world,EntitySpawnReason.COMMAND);
            prey.setPos(at.add(0,0,1));
            prey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            prey.setHealth(100);
            float before=prey.getHealth();
            check(h,bear.doHurtTarget(world,prey)&&Math.abs(before-prey.getHealth()-bear.getAttributeBaseValue(Attributes.ATTACK_DAMAGE))<.001,
                "The default damage reaches the native strike");
        }

        grizzly.getAttribute(Attributes.SCALE).setBaseValue(1);
        grizzly.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        grizzly.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.24);
        grizzly.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8);
        grizzly.setHealth(20);
        var restoredGrizzly=Mercenary288Cases.reload(grizzly);
        checkBear(h,restoredGrizzly,1.2,46,11,.30);
        check(h,Math.abs(restoredGrizzly.getHealth()-23)<.001,"Previously wounded grizzly retains its health fraction");
        aurochs.getAttribute(Attributes.MAX_HEALTH).setBaseValue(42);
        aurochs.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7);
        aurochs.setHealth(21);
        var restoredAurochs = Mercenary288Cases.reload(aurochs);
        checkBear(h,restoredAurochs,1,58,13,.30);
        check(h,Math.abs(restoredAurochs.getHealth()-29)<.001,"A wounded aurochs from 0.29.3 retains its health fraction");
        polar.getAttribute(Attributes.MAX_HEALTH).setBaseValue(48);
        polar.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8);
        polar.setHealth(36);
        var revisionTwoPolar=Mercenary288Cases.save(polar);
        revisionTwoPolar.putInt("PrimitivePolarBearBalanceVersion",2);
        var restoredRevisionTwo=EntityTypes.POLAR_BEAR.create(world,EntitySpawnReason.LOAD);
        restoredRevisionTwo.load(TagValueInput.create(ProblemReporter.DISCARDING,world.registryAccess(),revisionTwoPolar));
        checkBear(h,restoredRevisionTwo,1.35,52,12,.28);
        check(h,Math.abs(restoredRevisionTwo.getHealth()-39)<.001
            && Math.abs(Mercenary288Cases.reload(restoredRevisionTwo).getHealth()-39)<.001,
            "Polar bears saved in 0.29.3 rebalance once at the same health fraction");
        revisionTwoPolar.remove("attributes");
        var restoredRevisionTwoDefault=EntityTypes.POLAR_BEAR.create(world,EntitySpawnReason.LOAD);
        restoredRevisionTwoDefault.load(TagValueInput.create(ProblemReporter.DISCARDING,world.registryAccess(),revisionTwoPolar));
        checkBear(h,restoredRevisionTwoDefault,1.35,52,12,.28);
        check(h,Math.abs(restoredRevisionTwoDefault.getHealth()-39)<.001,
            "Revision-two saves without explicit attributes use the revision-two maximum");
        polar.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
        polar.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(14);
        polar.setHealth(60);
        var oldPolar=Mercenary288Cases.save(polar);
        oldPolar.remove("PrimitivePolarBearBalanceVersion");
        var restoredPolar=EntityTypes.POLAR_BEAR.create(world,EntitySpawnReason.LOAD);
        restoredPolar.load(TagValueInput.create(ProblemReporter.DISCARDING,world.registryAccess(),oldPolar));
        checkBear(h,restoredPolar,1.35,52,12,.28);
        check(h,Math.abs(restoredPolar.getHealth()-39)<.001&&Math.abs(Mercenary288Cases.reload(restoredPolar).getHealth()-39)<.001,
            "Previously balanced polar bears keep their health fraction and apply the new balance once");
        oldPolar.remove("attributes");
        oldPolar.remove("PrimitivePolarBearBalance");
        oldPolar.putFloat("Health",15);
        restoredPolar.load(TagValueInput.create(ProblemReporter.DISCARDING,world.registryAccess(),oldPolar));
        checkBear(h,restoredPolar,1.35,52,12,.28);
        check(h,Math.abs(restoredPolar.getHealth()-26)<.001&&Math.abs(Mercenary288Cases.reload(restoredPolar).getHealth()-26)<.001,
            "Old vanilla save without attributes retains its health fraction and is upgraded only once");
        h.succeed();
    }
    private static void checkBear(GameTestHelper h,Mob bear,double scale,double health,double damage,double speed){
        check(h,Math.abs(bear.getScale()-scale)<.00001&&bear.getAttributeBaseValue(Attributes.MAX_HEALTH)==health
            &&bear.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)==damage&&Math.abs(bear.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)-speed)<.00001,
            "Expected model scale and three base attributes for "+bear.getType());
    }
    @GameTest public void mouflonUsesPreyBreedingMuttonAndPersistentCarcass(GameTestHelper h){
        var a=Wildlife.TYPES.get("mouflon").create(h.getLevel(),EntitySpawnReason.COMMAND);var child=(WildAnimal)a.getBreedOffspring(h.getLevel(),a);child.setBaby(true);
        check(h,child.species().equals("mouflon")&&child.isBaby()&&a.isFood(new net.minecraft.world.item.ItemStack(Items.WHEAT)),"Native breeding creates matching lamb and uses wheat");
        check(h,AnimalAIConfig.get("primitive_survival:mouflon").has("prey")&&AnimalAIConfig.get("minecraft:wolf").prey().contains("primitive_survival:mouflon")&&AnimalAIConfig.get("primitive_survival:bear").prey().contains("primitive_survival:mouflon"),"Mouflon joins bounded prey and predator roles");
        a.setNoAi(true);a.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1,180,1)));h.getLevel().addFreshEntity(a);var body=Carcasses.create(h.getLevel(),a);check(h,body.getItem(0).is(Items.MUTTON)&&body.getItem(0).getCount()==4&&body.getItem(1).is(Items.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN))&&body.getItem(1).getCount()==2&&body.getItem(2).getCount()==3,"Mouflon has mutton, coarse brown wool and bones in existing four slots");
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());body.saveWithoutId(out);var copy=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,copy.species().equals("primitive_survival:mouflon")&&copy.getItem(0).is(Items.MUTTON)&&copy.clientVisual() instanceof WildAnimal visual&&visual.species().equals("mouflon"),"Saved corpse restores species, resources and new model");body.discard();h.succeed();
    }
    @GameTest public void fiveNativeSpawnEggsAreOrderedAndUseTheCorrectEntityComponent(GameTestHelper h){
        check(h,Wildlife.EGGS.size()==6&&!Wildlife.EGGS.containsKey("wild_wolf"),"All six current wild animals, no retired wolf egg");
        var catalog=dev.primitivesurvival.CreativeCatalog.entries();int prior=-1;
        for(String species:java.util.List.of("deer","boar","bear","aurochs","mouflon")){
            var item=Wildlife.EGGS.get(species);var stack=new net.minecraft.world.item.ItemStack(item);
            check(h,item instanceof net.minecraft.world.item.SpawnEggItem&&net.minecraft.world.item.SpawnEggItem.getType(stack)==Wildlife.TYPES.get(species),"Native spawn egg entity data resolves "+species);
            int index=-1;for(int i=0;i<catalog.size();i++)if(catalog.get(i).is(item))index=i;
            check(h,index>prior,"Five eggs appear together in explicit creative order");if(prior>=0)check(h,index==prior+1,"Egg group has no unrelated items between species");prior=index;
        }h.succeed();
    }
}
