package dev.primitivesurvival.tribes;

import dev.primitivesurvival.*;
import dev.primitivesurvival.appearance.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** Normal tribes use the player's five-field preset pipeline; relations belong to camps. */
public final class TribeNpc extends PathfinderMob implements RangedAttackMob,TradePartner {
    @Override public void caught(net.minecraft.server.level.ServerPlayer p){ledger().anger(campId(),p.getUUID());CampLife.alert(this,p);}
    @Override public void sold(net.minecraft.server.level.ServerPlayer p){
        ledger().sold(campId(),"negotiated");
        if (CampMarket.managesStock(this)) marketRefreshAt = level().getGameTime() + CampMarket.STOCK_IDLE_TICKS;
    }
    private static final EntityDataAccessor<String> CULTURE=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> APPEARANCE=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> RANGED=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CROWD_PASS_WITH=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.INT);
    private final TribeCrowding crowding=new TribeCrowding(this);
    private final MossyRockEscape rockEscape=new MossyRockEscape();
    public final NpcNightLight nightLight=new NpcNightLight(this);
    public final NpcNightRest nightRest=new NpcNightRest(this);
    public final PaleVillageRoutine villageRoutine=new PaleVillageRoutine(this);
    private final PaleCombatDrinking medicine=new PaleCombatDrinking(this);
    public boolean drinkingMedicine(){return medicine.active();}
    private static final EntityDataAccessor<String> EMPLOYER=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> COMMAND=SynchedEntityData.defineId(TribeNpc.class,EntityDataSerializers.INT);
    final Mercenaries.Controller mercenary=new Mercenaries.Controller(this);
    private UUID campId;
    private boolean configured,registered,awake=true,anchored;
    private long nextScan,nextAwake,nextReturn;
    private TribeData.Stats applied;
    private String job="legacy";
    private boolean stockReady;
    private long marketRefreshAt;
    private boolean loadoutReady,ammoProvisioned,meleeWeaponExhausted;
    public boolean meleeWeaponExhausted(){return meleeWeaponExhausted;}
    public void markMeleeWeaponExhausted(){meleeWeaponExhausted=true;}
    private UUID trader;
    private Player conversationPlayer;
    public final SimpleContainer cargo=new SimpleContainer(8),personalStock=new SimpleContainer(18);
    private final SimpleContainer mercenaryInventory = new SimpleContainer(MercenaryEquipment.PACK_SIZE);
    public SimpleContainer mercenaryInventory() { return mercenaryInventory; }
    public BlockPos destination;
    public long nextActivity,huntAfter,nextWork,nextMeal;
    public UUID huntVictim,raidTarget;
    boolean escapingFire;
    private long fireAlertUntil;
    public boolean retreating;
    public boolean returningFromCombat;
    public void beginCombatReturn(){if(hired())return;returningFromCombat=true;destination=getHomePosition();behavior="return";}
    public String behavior="roam";
    public TribeNpc(EntityType<? extends TribeNpc> type,Level level){super(type,level);setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.FIRE,-1);ambientSoundTime=-1200-(getUUID().hashCode()&255);setPersistenceRequired();if(!legacy())job(barbarian()?"warrior":"resident");}
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level){return new PenNavigation(this,level);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(CULTURE,"woodland");b.define(APPEARANCE,encode(AppearanceProfile.DEFAULT));b.define(RANGED,false);b.define(CROWD_PASS_WITH,-1);b.define(EMPLOYER,"");b.define(COMMAND,0);}
    public UUID employer(){String v=entityData.get(EMPLOYER);return v.isEmpty()?null:UUID.fromString(v);}
    public boolean hired(){return !entityData.get(EMPLOYER).isEmpty();}
    public int commandMode(){return entityData.get(COMMAND);}
    public void commandMode(int mode){entityData.set(COMMAND,mode==1?1:0);mercenary.reset();setTarget(null);}
    public void employ(UUID owner,int mode){entityData.set(EMPLOYER,owner==null?"":owner.toString());entityData.set(COMMAND,mode==1?1:0);mercenary.reset();setTarget(null);destination=null;huntVictim=raidTarget=null;returningFromCombat=retreating=false;getNavigation().stop();}
    public int crowdPassWith(){return entityData.get(CROWD_PASS_WITH);}
    // Human mesh reaches 2 blocks high and 1 block across its arms; keep native movement clearance.
    @Override public float getPickRadius(){return barbarian()?.24F:.2F;}
    void crowdPassWith(int id){entityData.set(CROWD_PASS_WITH,id);}
    @Override public void tick(){rockEscape.tick(this);nightRest.beforeTick();medicine.beforeTick();super.tick();medicine.afterTick();nightLight.tick();crowding.tick();if(stockReady)updateMarketStock();}
    @Override public void push(Entity other){if(!TribeCrowding.passing(this,other))super.push(other);}
    public String role(){return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();}
    public boolean legacy(){return role().startsWith("tribe_");}
    public boolean pale(){return role().equals("pale_tribesman");}
    public boolean blueEyes(){return (getUUID().getLeastSignificantBits()&1L)==0;}
    public boolean barbarian(){return role().equals("neanderthal");}
    public String culture(){return entityData.get(CULTURE);}
    public boolean ranged(){return !barbarian()&&entityData.get(RANGED);}
    public void archer(boolean value){entityData.set(RANGED,value&&!barbarian());}
    /** Called before native tracking as well as AI; NoAI summons obey the same spawn invariant. */
    private void configureIfNeeded(){if(!configured){configure(UUID.randomUUID(),barbarian()?"neanderthal":"woodland",blockPosition(),getRandom().nextInt(3)==0);anchored=false;}}
    public void prepareEquipment(){if(level().isClientSide())return;configureIfNeeded();var saved=ledger().get(campId());if(saved!=null&&Boolean.FALSE.equals(saved.members().get(getUUID().toString()))){discard();return;}refreshStats();if(!loadoutReady){loadoutReady=true;TribeLoadouts.apply(this);}TribeLoadouts.enforce(this);}
    public ItemStack ammunition(){
        if(hired())for(var stack:mercenaryInventory.getItems())if(stack.getItem() instanceof ArrowItem)return stack;
        for(var bag:List.of(stock(),cargo))for(int i=0;i<bag.getContainerSize();i++)if(bag.getItem(i).getItem() instanceof ArrowItem)return bag.getItem(i);
        return ItemStack.EMPTY;
    }
    public boolean hasArrows(){return !ammunition().isEmpty();}
    public void stowWeapon(){if(!getMainHandItem().isEmpty())putAway(getMainHandItem());setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);}
    public void stowOffhand(){if(!nightLight.equipped()&&!getOffhandItem().isEmpty()){putAway(getOffhandItem());setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);}}
    public void useStoneDagger(){nightLight.suspend();stopUsingItem();stowWeapon();var knife=getOffhandItem().is(ModItems.STONE_KNIFE)?getOffhandItem():new ItemStack(ModItems.STONE_KNIFE);setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);setItemSlot(EquipmentSlot.MAINHAND,knife);archer(false);}
    public UUID campId(){if(campId==null)campId=UUID.randomUUID();return campId;}
    public String job(){return job;}
    public boolean guard(){return job.equals("guard")||job.equals("chief")||job.equals("warrior")||job.equals("leader");}
    public boolean hunter(){return job.equals("hunter");}
    public void job(String value){
        if(!Set.of("legacy","chief","guard","hunter","resident","craftsman","merchant","leader","warrior").contains(value))throw new IllegalArgumentException("Unknown tribal role "+value);
        job=value;entityData.set(RANGED,hunter()&&!barbarian());
        if(barbarian()){
            setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(hunter()||job.equals("warrior")&&(getUUID().getLeastSignificantBits()&1)==0?ModItems.STONE_SPEAR:ModItems.STONE_AXE));
            if(hunter()&&java.util.stream.IntStream.range(0,stock().getContainerSize()).noneMatch(i->dev.primitivesurvival.crafting.ToolFunctions.of(stock().getItem(i)).contains("knife")))dev.primitivesurvival.storage.MaterialPouch.insert(stock(),new ItemStack(ModItems.STONE_KNIFE));
            meleeOnlyArms();return;
        }
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(hunter()?dev.primitivesurvival.combat.Archery.LONGBOW:guard()?ModItems.STONE_SPEAR:job.equals("craftsman")?ModItems.STONE_HAMMER:ModItems.STONE_KNIFE));
        if(hunter()){setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(ModItems.STONE_KNIFE));if(!ammoProvisioned){ammoProvisioned=true;dev.primitivesurvival.storage.MaterialPouch.insert(stock(),new ItemStack(dev.primitivesurvival.combat.Archery.ARROW,6+Math.floorMod(getUUID().hashCode(),11)));}}
    }
    public SimpleContainer stock(){
        if (!stockReady) {
            stockReady = true;
            marketRefreshAt = level().getGameTime() + CampMarket.STOCK_IDLE_TICKS;
            CampMarket.seed(this, personalStock);
        } else updateMarketStock();
        return personalStock;
    }
    private void updateMarketStock() {
        if (level().isClientSide() || trading() || hired() || !isAlive() || drinkingMedicine()) return;
        long now = level().getGameTime();
        if (now < marketRefreshAt || !CampMarket.managesStock(this)) return;
        if (marketRefreshAt == 0) CampMarket.addTablets(this, personalStock);
        else CampMarket.refreshStock(this, personalStock, now);
        marketRefreshAt = now + CampMarket.STOCK_IDLE_TICKS;
    }
    private void putAway(ItemStack stack){var moving=stack.copy();dev.primitivesurvival.storage.MaterialPouch.insert(stock(),moving);if(!moving.isEmpty()&&level() instanceof ServerLevel world)spawnAtLocation(world,moving);}
    private void meleeOnlyArms(){
        if(!barbarian())return;entityData.set(RANGED,false);var main=getMainHandItem();
        if(!main.is(ModItems.STONE_AXE)&&!main.is(ModItems.STONE_SPEAR)&&!(meleeWeaponExhausted&&main.isEmpty())){if(!main.isEmpty())putAway(main);setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.STONE_AXE));}
        if(!nightLight.equipped()&&!getOffhandItem().isEmpty()){putAway(getOffhandItem());setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);}
    }
    public boolean acquireTrader(UUID player){if(trader!=null&&!trader.equals(player))return false;nightRest.wake();trader=player;getNavigation().stop();return true;}
    public boolean acquireTrader(Player p){if(!acquireTrader(p.getUUID()))return false;conversationPlayer=p;return true;}
    public Player conversationPlayer(){return trader!=null&&conversationPlayer!=null&&conversationPlayer.isAlive()&&conversationPlayer.level()==level()&&trader.equals(conversationPlayer.getUUID())?conversationPlayer:null;}
    public void releaseTrader(UUID player){if(player.equals(trader)){trader=null;conversationPlayer=null;nextWork=0;}}
    public boolean trading(){return trader!=null;}
    private static String encode(AppearanceProfile p){return Arrays.toString(p.values()).replace("[","").replace("]","").replace(" ","");}
    public AppearanceProfile appearance(){
        if(pale())return AppearanceProfile.DEFAULT.with(3,0).with(4,0);
        try{var a=Arrays.stream(entityData.get(APPEARANCE).split(",")).mapToInt(Integer::parseInt).toArray();var p=new AppearanceProfile(a[0],a[1],a[2],a[3],a[4],0,0);return AppearanceCatalog.valid(p)?p:AppearanceProfile.DEFAULT;}catch(RuntimeException e){return AppearanceProfile.DEFAULT;}
    }
    public void visualAppearance(AppearanceProfile p,String culture){entityData.set(APPEARANCE,encode(pale()?AppearanceProfile.DEFAULT.with(3,0).with(4,0):p));entityData.set(CULTURE,pale()?"pale":TribeData.CULTURES.contains(culture)?culture:"woodland");}
    public void configure(UUID id,String culture,BlockPos home,boolean ranged){
        if(level() instanceof ServerLevel w){if(campId!=null)CampLife.invalidateRoster(w,campId);CampLife.invalidateRoster(w,id);}
        campId=id;configured=true;anchored=true;registered=false;entityData.set(CULTURE,barbarian()?"neanderthal":pale()?"pale":culture);entityData.set(RANGED,ranged&&!barbarian());setHomeTo(home,32);
        if(!barbarian())entityData.set(APPEARANCE,encode(pale()?AppearanceProfile.DEFAULT.with(3,0).with(4,0):AppearanceCatalog.random(new Random(getRandom().nextLong()))));
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ranged?(barbarian()?ModItems.STONE_SPEAR:Items.BOW):(barbarian()?ModItems.STONE_AXE:ModItems.STONE_SPEAR)));refreshStats();
    }
    public void camp(BlockPos home){configure(UUID.randomUUID(),barbarian()?"neanderthal":"woodland",home,false);}
    private void refreshStats(){
        var s=barbarian()?TribeData.get().neanderthal():TribeData.get().human();if(applied==s)return;float ratio=getHealth()/getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(s.health());getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(s.speed());getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(s.damage());getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(s.resistance());getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(TribeData.get().combatChase());setHealth((float)(getMaxHealth()*ratio));applied=s;
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(-1,new EscapeCampfireGoal(this));
        goalSelector.addGoal(0,new TribeConversationGoal(this));
        goalSelector.addGoal(0,new Goal(){{setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}@Override public boolean canUse(){return drinkingMedicine();}@Override public void tick(){getNavigation().stop();}});
        goalSelector.addGoal(1,new CampDoors(this));
        goalSelector.addGoal(1,new Goal(){
            private Goal actual;
            {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
            private Goal rest(){if(actual==null)actual=nightRest.goal();return actual;}
            @Override public boolean canUse(){return rest().canUse();}
            @Override public void tick(){rest().tick();}
            @Override public void stop(){rest().stop();}
        });
        goalSelector.addGoal(1,((PenNavigation)getNavigation()).exitGoal());
        goalSelector.addGoal(2,CampProperty.warningGoal(this));
        goalSelector.addGoal(2,new TribalMeleeGoal(this));
        goalSelector.addGoal(2,new TribalBowGoal(this));
        goalSelector.addGoal(4,Mercenaries.follow(this));
        goalSelector.addGoal(4,new Goal(){
            {setFlags(EnumSet.of(Flag.MOVE));}
            @Override public boolean canUse(){return !hired()&&configured&&job.equals("legacy")&&getTarget()==null&&getHomePosition().distToCenterSqr(position())>64;}
            @Override public void tick(){if(level().getGameTime()>=nextReturn){nextReturn=level().getGameTime()+TribeData.get().path();getNavigation().moveTo(getHomePosition().getX()+.5,getHomePosition().getY(),getHomePosition().getZ()+.5,1);}}
        });
        goalSelector.addGoal(3,new Goal(){
            long nextPath;
            {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
            @Override public boolean canUse(){return !hired()&&!job.equals("legacy")&&getTarget()==null&&destination!=null&&!trading();}
            @Override public void tick(){
                // LookControl keeps a target for only two ticks. Movement repaths
                // are throttled, but a stationary gaze must be refreshed every tick.
                double arrival=behavior.equals("herd")||behavior.equals("water_refill")||barbarian()?1:villageRoutine.precise()?2.25:4;
                if(!isPassenger()&&destination.distToCenterSqr(position().add(0,.5,0))<=arrival){getNavigation().stop();if(!villageRoutine.look())getLookControl().setLookAt(destination.getX()+.5,getEyeY(),destination.getZ()+.5);return;}
                if(level().getGameTime()<nextPath)return;nextPath=level().getGameTime()+TribeData.get().path();
                // A job or combat return must not pull the survivor right back onto a burning site.
                if(level().hasChunkAt(destination) && (EscapeCampfireGoal.hot(level().getBlockState(destination))
                        || EscapeCampfireGoal.hot(level().getBlockState(destination.above())))){
                    getNavigation().stop();
                    if(returningFromCombat){returningFromCombat=false;destination=null;nextWork=0;}
                    return;
                }
                if(isPassenger()){CampLivestock.steerMount(TribeNpc.this,destination);if(destination.distToCenterSqr(position())<16)stopRiding();return;}
                if(destination.distToCenterSqr(position().add(0,.5,0))>(behavior.equals("herd")||behavior.equals("water_refill")||barbarian()?1:villageRoutine.precise()?2.25:4)){var at=net.minecraft.world.phys.Vec3.atBottomCenterOf(destination);var delta=at.subtract(position());if(delta.lengthSqr()>48*48)at=position().add(delta.normalize().scale(24));if(level().hasChunkAt(BlockPos.containing(at))){double speed=returningFromCombat||behavior.equals("flee")?1.25:.9;if(barbarian()||behavior.equals("water_refill"))getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(at),0),speed);else getNavigation().moveTo(at.x,at.y,at.z,speed);}}
                else {getNavigation().stop();if(!villageRoutine.look())getLookControl().setLookAt(destination.getX()+.5,getEyeY(),destination.getZ()+.5);}
            }
        });
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75){@Override public boolean canUse(){return !hired()&&super.canUse();}});goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,10));goalSelector.addGoal(7,new RandomLookAroundGoal(this));
    }
    /** Keep distant camps idle, except for the local escape from a newly lit fire. */
    public boolean activeCampAi(){
        if(hired() || trading() || escapingFire)return true;
        if(legacy())return false;
        if(returningFromCombat)return true;
        long now=level().getGameTime();
        if(now<fireAlertUntil)return true;
        boolean refresh=now>=nextAwake;
        if(refresh)awake=level().hasNearbyAlivePlayer(getX(),getY(),getZ(),TribeData.get().sleep());
        if(!awake && (refresh || isOnFire() || hurtTime>0 || (tickCount+getId())%6==0)
                && EscapeCampfireGoal.exposed(this)){
            // A fire takes priority over putting distant combatants to sleep and clearing their target.
            fireAlertUntil=now+6;
            return true;
        }
        if(refresh){
            nextAwake=now+40;
            if(!awake){
                boolean combat=getTarget()!=null&&!getTarget().getUUID().equals(huntVictim);
                setTarget(null);
                getNavigation().stop();
                getMoveControl().setWait();
                setZza(0);
                if(combat){beginCombatReturn();return true;}
            }
        }
        return awake;
    }
    private CampLedger ledger(){return CampLedger.get((ServerLevel)level());}
    private void ensure(){ensure(true);}
    private void ensure(boolean equipment){if(!configured){configure(UUID.randomUUID(),barbarian()?"neanderthal":"woodland",blockPosition(),getRandom().nextInt(3)==0);anchored=false;}if(!registered){registered=ledger().register(this);if(!registered){discard();return;}}if(equipment)prepareEquipment();if(isRemoved())return;if(level() instanceof ServerLevel world&&world.getChunkSource().getChunkNow(getHomePosition().getX()>>4,getHomePosition().getZ()>>4)!=null&&world.getBlockEntity(getHomePosition()) instanceof CampStandard.Marker marker){ledger().generated(campId(),world,getHomePosition(),culture(),marker.sites);CampLife.loaded(world,marker);}}
    public boolean hostile(Player player){return !hired()&&(barbarian()||ledger().hostile(campId(),player.getUUID()));}
    public boolean tradeAllowed(Player p){if(hired()||drinkingMedicine())return false;if(level().isClientSide())return !barbarian();ensure();var c=ledger().get(campId());return isAlive()&&!isRemoved()&&!barbarian()&&c!=null&&!c.destroyed()&&!hostile(p);}
    private boolean valid(LivingEntity target){
        if (target==null||target==this||!target.isAlive()||target.isRemoved()||target.level()!=level()) return false;
        if (target instanceof Player p&&(p.isSpectator()||p.hasInfiniteMaterials())) return false;
        if (hired()&&Mercenaries.friendly(this,target)) return false;
        if (!hired()&&target instanceof TribeNpc n&&!n.hired()&&campId().equals(n.campId())) return false;
        return !campId().equals(CampLivestock.owner(target));
    }
    public boolean validTarget(LivingEntity target){return valid(target);}
    @Override public void setTarget(LivingEntity target){
        if(hired()&&target!=null&&!mercenary.permits(target))return;var previous=getTarget();super.setTarget(target);
        if(target!=null){nightRest.wake();returningFromCombat=false;}
        else if(previous!=null&&!previous.getUUID().equals(huntVictim)&&!legacy()&&!hired())beginCombatReturn();
    }
    /** Combat follows the opponent, while food hunts retain their shorter camp leash. */
    public boolean canPursue(LivingEntity target){double range=target!=null&&target.getUUID().equals(huntVictim)?TribeData.get().chase():TribeData.get().combatChase();return valid(target)&&distanceToSqr(target)<=range*range;}
    static double meleeReach(ItemStack weapon) {
        var range = weapon.get(net.minecraft.core.component.DataComponents.ATTACK_RANGE);
        return range == null ? 3 : range.maxReach() + range.hitboxMargin();
    }
    static double meleeMinimum(ItemStack weapon) {
        var range = weapon.get(net.minecraft.core.component.DataComponents.ATTACK_RANGE);
        return range == null ? 0 : range.minReach();
    }
    @Override public boolean isWithinMeleeAttackRange(LivingEntity target){
        if(!barbarian()){
            double maximum=meleeReach(getMainHandItem());
            double minimum=meleeMinimum(getMainHandItem());
            var eye=getEyePosition();var box=target.getBoundingBox();
            if(target.getVehicle()!=null)box=box.setMinY(Math.max(target.getVehicle().getPassengerRidingPosition(target).y,box.minY));
            var closest=new Vec3(Math.clamp(eye.x,box.minX,box.maxX),Math.clamp(eye.y,box.minY,box.maxY),Math.clamp(eye.z,box.minZ,box.maxZ));
            double distance=eye.distanceToSqr(closest);return distance<=maximum*maximum&&distance>=minimum*minimum;
        }
        var a=getBoundingBox();var b=target.getBoundingBox();double dx=Math.max(0,Math.max(a.minX-b.maxX,b.minX-a.maxX)),dz=Math.max(0,Math.max(a.minZ-b.maxZ,b.minZ-a.maxZ));
        return super.isWithinMeleeAttackRange(target)&&a.minY<b.maxY&&a.maxY>b.minY&&dx*dx+dz*dz<=1.25*1.25;
    }
    public void targetedBy(LivingEntity attacker){if(hired()){if(valid(attacker))mercenary.threatened(attacker);return;}if(!legacy()&&isAlive()&&valid(attacker)){ensure();CampLife.alert(this,attacker);}}
    @Override public boolean canAttack(LivingEntity target){return valid(target)&&target.canBeSeenAsEnemy();}
    @Override protected void customServerAiStep(ServerLevel world){
        ensure();if(isRemoved())return;refreshStats();meleeOnlyArms();TribeLoadouts.enforce(this);long now=world.getGameTime();var r=TribeData.get();
        if(getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav)nav.setCanOpenDoors(true);
        if(escapingFire || now<fireAlertUntil){super.customServerAiStep(world);return;}
        if(hired()){mercenary.update(world);super.customServerAiStep(world);return;}
        if(!job.equals("legacy")){CampLife.update(this,world);super.customServerAiStep(world);return;}
        var target=getTarget();if(target!=null&&!canPursue(target)){setTarget(null);getNavigation().stop();getMoveControl().setWait();}
        if(now>=nextScan){nextScan=now+r.scan();
            if(anchored&&world.hasChunkAt(getHomePosition())&&!world.getBlockState(getHomePosition()).is(CampStandard.BLOCK))ledger().destroy(campId());
            if(getTarget()==null){var nearby=world.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(r.detect()),e->valid(e)&&distanceToSqr(e)<=r.detect()*r.detect()&&(e instanceof Player p&&hostile(p)||barbarian()&&e instanceof TribeNpc n&&!n.barbarian()));setTarget(nearby.stream().filter(e->getSensing().hasLineOfSight(e)).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null));}
            if(getTarget()==null){var p=world.getNearestPlayer(this,25);if(p!=null)getLookControl().setLookAt(p);}
        }
        behavior=getTarget()!=null?"attack":getHomePosition().distToCenterSqr(position())>64?"return":"roam";super.customServerAiStep(world);
    }
    @Override public boolean hurtServer(ServerLevel world,DamageSource source,float amount){
        ensure(false);boolean hurt=super.hurtServer(world,source,amount);
        if(hired()){if(hurt&&source.getEntity() instanceof LivingEntity attacker&&valid(attacker))mercenary.threatened(attacker);return hurt;}
        if(hurt&&source.getEntity() instanceof LivingEntity attacker&&valid(attacker)){
            if(attacker instanceof Player player)ledger().anger(campId(),player.getUUID());setTarget(attacker);
            if(!job.equals("legacy"))CampLife.alert(this,attacker);
            else for(var ally:world.getEntitiesOfClass(TribeNpc.class,getBoundingBox().inflate(32),n->n.isAlive()&&n.campId().equals(campId())))ally.setTarget(attacker);
        }return hurt;
    }
    @Override public void die(DamageSource source){if(level() instanceof ServerLevel){ensure(false);for(var p:((ServerLevel)level()).getServer().getPlayerList().getPlayers())if(p.containerMenu instanceof TradeMenu menu&&menu.holds(this))p.closeContainer();MercenaryRoster.get((ServerLevel)level()).release(getUUID());ledger().died(campId(),getUUID());}super.die(source);}
    @Override protected void dropCustomDeathLoot(ServerLevel world,DamageSource source,boolean playerKilled){
        nightLight.drain();
        dev.primitivesurvival.carcass.Carcasses.create(world,this);
    }
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){if(dev.primitivesurvival.combat.WeaponInteractions.held(p))return InteractionResult.PASS;if(p instanceof net.minecraft.server.level.ServerPlayer player){if(hired())MercenaryMenu.open(player,this);else if(tradeAllowed(player))TribeTrade.open(player,this);}return InteractionResult.SUCCESS;}
    @Override public void performRangedAttack(LivingEntity target,float power){
        if(barbarian()||!(level() instanceof ServerLevel world)||!valid(target))return;
        double dx=target.getX()-getX(),dz=target.getZ()-getZ(),dy=target.getY(.333)-getEyeY(),flat=Math.sqrt(dx*dx+dz*dz);
        if(!ranged())return;var ammo=ammunition();if(ammo.isEmpty()){if(hired())MercenaryEquipment.update(this);else useStoneDagger();return;}var weapon=getMainHandItem();var arrow=ammo.copyWithCount(1);var projectile=((ArrowItem)arrow.getItem()).createArrow(world,arrow,this,weapon);projectile.setBaseDamageFromMob(power);dev.primitivesurvival.combat.Archery.damage(projectile,weapon);projectile.pickup=net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.ALLOWED;projectile.shoot(dx,dy+flat*.2,dz,1.6F,4);
        if(world.addFreshEntity(projectile)){ammo.shrink(1);stock().setChanged();cargo.setChanged();mercenaryInventory.setChanged();weapon.hurtAndBreak(1,this,EquipmentSlot.MAINHAND);playSound(net.minecraft.sounds.SoundEvents.ARROW_SHOOT,1,1);if(!hasArrows()||weapon.isEmpty()){if(hired())MercenaryEquipment.update(this);else useStoneDagger();}}
    }
    @Override protected void addAdditionalSaveData(ValueOutput o){super.addAdditionalSaveData(o);nightLight.save(o);medicine.save(o);o.putString("PrimitiveEmployer",hired()?employer().toString():"");o.putInt("PrimitiveMercenaryCommand",commandMode());o.putString("PrimitiveTribeCamp",campId().toString());o.putString("PrimitiveCulture",culture());o.store("PrimitiveTribeAppearance",AppearanceProfile.CODEC,appearance());o.putBoolean("PrimitiveRanged",ranged());o.putBoolean("PrimitiveConfigured",configured);o.putBoolean("PrimitiveAnchored",anchored);
        o.putLong("PrimitiveMarketRefreshAt",marketRefreshAt);
        saveInventory(o,"PrimitiveMercenaryInventory",mercenaryInventory);
        o.putString("PrimitiveCampJob",job);o.putBoolean("PrimitiveLoadoutReady",loadoutReady);o.putBoolean("PrimitiveAmmoProvisioned",ammoProvisioned);o.putBoolean("PrimitiveMeleeWeaponExhausted",meleeWeaponExhausted);o.putBoolean("PrimitiveStockReady",stockReady);o.putBoolean("PrimitiveNativeCropsRemoved",true);saveInventory(o,"PrimitivePersonalStock",personalStock);saveInventory(o,"PrimitiveCampCargo",cargo);o.putLong("PrimitiveHuntAfter",huntAfter);o.putLong("PrimitiveMealAfter",nextMeal);o.putBoolean("PrimitiveRaidRetreat",retreating);o.putBoolean("PrimitiveCombatReturn",returningFromCombat);if(raidTarget!=null)o.putString("PrimitiveRaidTarget",raidTarget.toString());if(huntVictim!=null)o.putString("PrimitiveHuntVictim",huntVictim.toString());
    }
    @Override protected void readAdditionalSaveData(ValueInput i){super.readAdditionalSaveData(i);nightLight.load(i);medicine.load(i);trader=null;conversationPlayer=null;crowding.reset();try{String owner=i.getStringOr("PrimitiveEmployer","");employ(owner.isEmpty()?null:UUID.fromString(owner),i.getIntOr("PrimitiveMercenaryCommand",0));}catch(IllegalArgumentException e){employ(null,0);}try{campId=UUID.fromString(i.getStringOr("PrimitiveTribeCamp",UUID.randomUUID().toString()));}catch(IllegalArgumentException e){campId=UUID.randomUUID();}configured=i.getBooleanOr("PrimitiveConfigured",false);anchored=i.getBooleanOr("PrimitiveAnchored",true);visualAppearance(i.read("PrimitiveTribeAppearance",AppearanceProfile.CODEC).filter(AppearanceCatalog::valid).orElse(AppearanceProfile.DEFAULT),i.getStringOr("PrimitiveCulture",barbarian()?"neanderthal":"woodland"));entityData.set(RANGED,!barbarian()&&i.getBooleanOr("PrimitiveRanged",false));registered=false;refreshStats();
        marketRefreshAt=Math.max(0,i.getLongOr("PrimitiveMarketRefreshAt",0));
        loadInventory(i,"PrimitiveMercenaryInventory",mercenaryInventory);
        loadoutReady=i.getBooleanOr("PrimitiveLoadoutReady",true);ammoProvisioned=i.getBooleanOr("PrimitiveAmmoProvisioned",true);meleeWeaponExhausted=i.getBooleanOr("PrimitiveMeleeWeaponExhausted",false);job=i.getStringOr("PrimitiveCampJob","legacy");if(!legacy()&&job.equals("legacy"))job=ranged()?"hunter":barbarian()?"warrior":"resident";stockReady=i.getBooleanOr("PrimitiveStockReady",false);loadInventory(i,"PrimitivePersonalStock",personalStock);CampMarket.limitCash(personalStock);if(!i.getBooleanOr("PrimitiveNativeCropsRemoved",false))CampMarket.removeLegacyCrops(personalStock);loadInventory(i,"PrimitiveCampCargo",cargo);huntAfter=i.getLongOr("PrimitiveHuntAfter",0);nextMeal=i.getLongOr("PrimitiveMealAfter",0);retreating=i.getBooleanOr("PrimitiveRaidRetreat",false);returningFromCombat=i.getBooleanOr("PrimitiveCombatReturn",false);if(returningFromCombat){destination=getHomePosition();behavior="return";}try{String raid=i.getStringOr("PrimitiveRaidTarget",""),hunt=i.getStringOr("PrimitiveHuntVictim","");raidTarget=raid.isEmpty()?null:UUID.fromString(raid);huntVictim=hunt.isEmpty()?null:UUID.fromString(hunt);}catch(IllegalArgumentException e){raidTarget=huntVictim=null;retreating=false;}
    }
    private static void saveInventory(ValueOutput out,String name,SimpleContainer c){out.store(name,ItemStack.OPTIONAL_CODEC.listOf(),java.util.stream.IntStream.range(0,c.getContainerSize()).mapToObj(c::getItem).toList());}
    private static void loadInventory(ValueInput in,String name,SimpleContainer c){var items=in.read(name,ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());for(int s=0;s<Math.min(c.getContainerSize(),items.size());s++)c.setItem(s,items.get(s));}
    public PaleVoice paleVoice(){return PaleVoice.forId(getUUID());}
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return pale()?paleVoice().ambient:barbarian()?net.minecraft.sounds.SoundEvents.VILLAGER_AMBIENT:net.minecraft.sounds.SoundEvents.WANDERING_TRADER_AMBIENT;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return pale()?paleVoice().hurt:barbarian()?net.minecraft.sounds.SoundEvents.VILLAGER_HURT:net.minecraft.sounds.SoundEvents.WANDERING_TRADER_HURT;}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return pale()?paleVoice().death:barbarian()?net.minecraft.sounds.SoundEvents.VILLAGER_DEATH:net.minecraft.sounds.SoundEvents.WANDERING_TRADER_DEATH;}
}
