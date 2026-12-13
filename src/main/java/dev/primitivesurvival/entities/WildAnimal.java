package dev.primitivesurvival.entities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.syncher.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.*;
public final class WildAnimal extends Animal {
    private static final EntityDataAccessor<Boolean> WARNING=SynchedEntityData.defineId(WildAnimal.class,EntityDataSerializers.BOOLEAN);
    private static final int TIGER_CALL_INTERVAL = 240;
    private WildlifeConfig.Profile applied;
    private long nextTigerCall;
    public String behavior="roam";
    public WildAnimal(EntityType<? extends WildAnimal> type,Level level){
        super(type,level);
        applyProfile();
        if (species().equals("bear") || species().equals("tiger")) refreshDimensions();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(WARNING,false);}
    public void behavior(String value){behavior=value;entityData.set(WARNING,value.equals("warn"));}
    public boolean warning(){return entityData.get(WARNING);}
    public String species(){return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();}
    @Override protected Component getTypeName() {
        return FurVariants.coat(this).equals(FurVariants.WHITE_TIGER)
            ? Component.translatable("entity.primitive_survival.white_tiger") : super.getTypeName();
    }
    public WildlifeConfig.Profile profile(){return WildlifeConfig.get(species());}
    @Override protected AABB makeBoundingBox(Vec3 at){
        if(entityData!=null&&species().equals("aurochs"))return AurochsBounds.at(at,getYRot(),getYHeadRot(),getBbHeight()/AurochsBounds.HEIGHT);
        return super.makeBoundingBox(at);
    }
    @Override public void setYRot(float yaw){super.setYRot(yaw);if(entityData!=null&&species().equals("aurochs"))setBoundingBox(makeBoundingBox());}
    @Override public void setYHeadRot(float yaw){super.setYHeadRot(yaw);if(entityData!=null&&species().equals("aurochs"))setBoundingBox(makeBoundingBox());}
    void applyProfile(){
        var p = profile();
        applyCombatProfile(p);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(p.speed());
        applied = p;
    }
    private void applyCombatProfile(WildlifeConfig.Profile p) {
        float ratio = applied == null ? 1 : getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(p.health());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(p.damage());
        var ai = AnimalAIConfig.get(AnimalBrain.id(this));
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(ai == null ? p.detect() : ai.safe());
        setHealth(getMaxHealth() * ratio);
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        FurVariants.fromSpawnEgg(this, components);
    }
    @Override protected void readAdditionalSaveData(ValueInput input){
        super.readAdditionalSaveData(input);
        if (level().isClientSide()) return;
        FurVariants.fromSpawnEgg(this, input);
        switch (species()) {
            case "bear" -> {
                getAttribute(Attributes.SCALE).setBaseValue(Wildlife.GRIZZLY_SCALE);
                applyProfile();
                refreshDimensions();
            }
            case "aurochs" -> {
                applyCombatProfile(profile());
                var speed = getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed.getBaseValue() == .25) speed.setBaseValue(profile().speed());
            }
            case "tiger" -> {
                applyCombatProfile(profile());
                var scale = getAttribute(Attributes.SCALE);
                if (scale.getBaseValue() == 1.0) scale.setBaseValue(Wildlife.TIGER_SCALE);
            }
        }
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(3,new BreedGoal(this,1));goalSelector.addGoal(4,new FollowParentGoal(this,1.1));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(7,new RandomLookAroundGoal(this));
    }
    @Override protected void customServerAiStep(ServerLevel world){if(applied!=profile())applyProfile();super.customServerAiStep(world);}
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  EntitySpawnReason reason, SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        FurVariants.onSpawn(this, reason);
        return result;
    }
    @Override public boolean isFood(ItemStack s){return !species().equals("tiger")&&s.is(switch(species()){case "boar"->Items.CARROT;case "bear"->Items.SALMON;case "wild_wolf"->Items.BEEF;default->Items.WHEAT;});}
    @Override public AgeableMob getBreedOffspring(ServerLevel world,AgeableMob partner){return (AgeableMob)getType().create(world,EntitySpawnReason.BREEDING);}
    public static SoundEvent sound(String species,String event){return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse("minecraft:entity."+species+"."+event));}
    private String voice(){return switch(species()){case "boar"->"pig";case "wild_wolf"->"wolf";case "bear"->"polar_bear";case "mouflon"->"sheep";case "tiger"->"ravager";default->"cow";};}
    @Override public int getAmbientSoundInterval() {
        return species().equals("tiger") ? TIGER_CALL_INTERVAL : super.getAmbientSoundInterval();
    }
    @Override public void playAmbientSound() {
        if (species().equals("tiger")) playTigerCall(SoundEvents.RAVAGER_AMBIENT, getSoundVolume(), getVoicePitch());
        else super.playAmbientSound();
    }
    void playTigerWarning() {
        playTigerCall(SoundEvents.RAVAGER_ROAR, 1F, .65F);
    }
    private void playTigerCall(SoundEvent sound, float volume, float pitch) {
        long now = level().getGameTime();
        if (level().isClientSide() || isSilent() || now < nextTigerCall) return;
        nextTigerCall = now + TIGER_CALL_INTERVAL;
        playSound(sound, volume, pitch);
    }
    @Override protected SoundEvent getAmbientSound(){return species().equals("deer")?null:sound(voice(),"ambient");}
    @Override protected SoundEvent getHurtSound(DamageSource source){return sound(voice(),"hurt");}
    @Override protected SoundEvent getDeathSound(){return sound(voice(),"death");}
}
