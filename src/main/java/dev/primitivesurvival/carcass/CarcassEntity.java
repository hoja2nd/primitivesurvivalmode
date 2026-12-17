package dev.primitivesurvival.carcass;
import dev.primitivesurvival.entities.Wildlife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
public final class CarcassEntity extends Mob implements Container {
    private static final EntityDataAccessor<String> SPECIES=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> BABY=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> WOOL_COLOR=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHEARED=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> APPEARANCE=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<ItemStack> HELD_MAIN=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> HELD_OFF=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> TOOTH_TAKEN=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> SOURCE=SynchedEntityData.defineId(CarcassEntity.class,EntityDataSerializers.STRING);
    private NonNullList<ItemStack> items=NonNullList.withSize(36,ItemStack.EMPTY);
    public long expires;
    private Vec3 lastClearPosition;
    private java.util.UUID source;
    public java.util.UUID source(){
        if(!level().isClientSide())return source;
        String id=entityData.get(SOURCE);
        return id.isEmpty()?null:java.util.UUID.fromString(id);
    }
    public void source(java.util.UUID value){source=value;entityData.set(SOURCE,value==null?"":value.toString());}
    public CarcassEntity(EntityType<? extends CarcassEntity> type,Level level){super(type,level);setNoAi(true);setPermanentlyInvulnerable(true);setPersistenceRequired();refreshDimensions();}
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(SPECIES,"minecraft:cow");builder.define(BABY,false);builder.define(WOOL_COLOR,0);builder.define(SHEARED,false);builder.define(APPEARANCE,"");builder.define(HELD_MAIN,ItemStack.EMPTY);builder.define(HELD_OFF,ItemStack.EMPTY);builder.define(TOOTH_TAKEN,false);builder.define(SOURCE,"");}
    public void appearance(net.minecraft.world.entity.LivingEntity animal){entityData.set(APPEARANCE,CarcassAppearance.capture(animal));}
    public void appearance(net.minecraft.world.entity.animal.Animal animal){appearance((net.minecraft.world.entity.LivingEntity)animal);}
    public void appearance(dev.primitivesurvival.tribes.TribeNpc npc){entityData.set(APPEARANCE,CarcassAppearance.capture(npc));}
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){super.onSyncedDataUpdated(key);if(key==SPECIES||key==BABY)refreshDimensions();}
    @Override public EntityDimensions getDefaultDimensions(Pose pose){
        String visual=species().equals("primitive_survival:wild_wolf")?"minecraft:wolf":species();
        var type=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.parse(visual)).orElse(getType());
        float speciesScale=(float)switch(visual){
            case "minecraft:wolf"->Wildlife.WOLF_SCALE;
            case "primitive_survival:bear"->Wildlife.GRIZZLY_SCALE;
            case "primitive_survival:tiger"->Wildlife.TIGER_SCALE;
            case "minecraft:polar_bear"->Wildlife.POLAR_BEAR_SCALE;
            default->1;
        };
        float scale=(baby()?.5F:1F)*speciesScale;
        if(supineBat())return EntityDimensions.scalable(1.25F,.2F);
        if(squid())return EntityDimensions.scalable(2.08F*.7F*(baby()?.5F:1),.76F*.7F*(baby()?.5F:1)+.04F);
        if(upright()){float turtleScale=baby()?.3F:1;return EntityDimensions.scalable(type.getWidth()*turtleScale,type.getHeight()*turtleScale+.04F);}
        return EntityDimensions.scalable(type.getHeight()*scale,type.getWidth()*scale+.04F);
    }
    @Override protected AABB makeBoundingBox(Vec3 at){
        if(entityData==null)return super.makeBoundingBox(at);
        var dimensions=getDefaultDimensions(Pose.STANDING);double length=dimensions.width(),breadth=dimensions.height()-.04;
        if(upright())return dimensions.makeBoundingBox(at);
        if(squid()){
            double scale=.7*(baby()?.5:1),angle=Math.toRadians(getYRot()+90),cos=Math.cos(angle),sin=Math.sin(angle);
            double cx=at.x+cos*.73*scale,cz=at.z+sin*.73*scale;
            double hx=(Math.abs(cos)*2.08+Math.abs(sin)*.76)*scale*.5,hz=(Math.abs(sin)*2.08+Math.abs(cos)*.76)*scale*.5;
            return new AABB(cx-hx,at.y,cz-hz,cx+hx,at.y+dimensions.height(),cz+hz);
        }
        if(supineBat()){
            double angle=Math.toRadians(getYRot()),c=Math.abs(Math.cos(angle)),s=Math.abs(Math.sin(angle));
            double x=(c*1.25+s*.9)/2,z=(s*1.25+c*.9)/2;
            return new AABB(at.x-x,at.y,at.z-z,at.x+x,at.y+.2,at.z+z);
        }
        // Native death rendering rotates the standing height onto +X, then around body yaw.
        // Bound that one-sided footprint, rather than a square extending a full body in every direction.
        double angle=Math.toRadians(getYRot()),cos=Math.cos(angle),sin=Math.sin(angle);
        double cx=at.x+cos*length*.5,cz=at.z+sin*length*.5;
        double halfX=(Math.abs(cos)*length+Math.abs(sin)*breadth)*.5;
        double halfZ=(Math.abs(sin)*length+Math.abs(cos)*breadth)*.5;
        return new AABB(cx-halfX,at.y,cz-halfZ,cx+halfX,at.y+dimensions.height(),cz+halfZ);
    }
    @Override public void setYRot(float yaw){super.setYRot(yaw);if(entityData!=null)setBoundingBox(makeBoundingBox());}
    @Override public float getPickRadius(){return 0;}
    public void sheepAppearance(net.minecraft.world.item.DyeColor color,boolean sheared){entityData.set(WOOL_COLOR,color.getId());entityData.set(SHEARED,sheared);}
    public net.minecraft.world.item.DyeColor woolColor(){return net.minecraft.world.item.DyeColor.byId(entityData.get(WOOL_COLOR));}
    public boolean sheared(){return entityData.get(SHEARED);}
    public void woolTaken(){if(species().equals("minecraft:sheep"))entityData.set(SHEARED,true);}
    public String species(){return entityData.get(SPECIES);}public void species(String value){entityData.set(SPECIES,value.equals("primitive_survival:wild_wolf")?"minecraft:wolf":value);if(humanoid()&&items.size()==4){var old=items;items=NonNullList.withSize(36,ItemStack.EMPTY);for(int i=0;i<4;i++)items.set(i,old.get(i));}}
    public boolean humanoid(){return species().equals("minecraft:piglin")||species().equals("minecraft:piglin_brute")||species().equals("minecraft:wandering_trader")||(species().equals("primitive_survival:tribesman")||species().equals("primitive_survival:pale_tribesman"))||species().equals("primitive_survival:neanderthal")||species().startsWith("primitive_survival:tribe_");}
    public boolean toothAvailable(){return species().equals("primitive_survival:neanderthal")&&!entityData.get(TOOTH_TAKEN);}
    public boolean collectTooth(ServerPlayer player){
        if(!toothAvailable()||!getItem(35).isEmpty()||!stillValid(player)||!player.isAlive()||player.isSpectator()||player.level()!=level()||!(player.containerMenu instanceof CorpseInventoryMenu menu)||!menu.holds(this))return false;
        var hammer=dev.primitivesurvival.tribes.MolarReputation.hammer(player);
        if(hammer.isEmpty()||!dev.primitivesurvival.tribes.MolarReputation.award(player))return false;
        entityData.set(TOOTH_TAKEN,true);
        dev.primitivesurvival.tribes.MolarReputation.wear(player,hammer);
        playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT,1,1);return true;
    }
    public boolean baby(){return entityData.get(BABY);}public void baby(boolean value){entityData.set(BABY,value);}
    public boolean supineBat(){return species().equals("minecraft:bat");}
    public boolean squid(){return species().equals("minecraft:squid")||species().equals("minecraft:glow_squid");}
    public boolean upright(){return species().equals("minecraft:turtle");}
    @Override public boolean isPushable(){return isInWater()&&!isInLava();}
    @Override protected void pushEntities(){if(level() instanceof ServerLevel&&isPushable())super.pushEntities();}
    @Override public void push(Entity other){if(isPushable()){var before=getDeltaMovement();super.push(other);setDeltaMovement(before.add(getDeltaMovement().subtract(before).scale(.2)));}}
    @Override protected double getDefaultGravity(){return .04;}
    @Override public void travel(Vec3 input){} // Server-owned carcass movement below; no living-mob swimming.
    @Override public void lavaIgnite(){
        super.lavaIgnite();
        // Reuse the persisted expiry; repeated contact must not postpone destruction.
        if(level() instanceof ServerLevel world)expires=Math.min(expires,world.getGameTime()+200);
    }
    @Override public void tick(){
        var previousMotion=getDeltaMovement();
        if(level() instanceof ServerLevel world)clearSolidOverlap(world);
        super.tick();
        if(level() instanceof ServerLevel world){
            if(world.getGameTime()>=expires){discard();return;}
            if(isInWater()&&!isInLava()){
                var motion=getDeltaMovement();
                // Half the lying body's height stays submerged. A heavily damped spring follows
                // a tiny ten-second wave instead of repeatedly crossing the water/air threshold.
                double draft=getBoundingBox().getYsize()*.5;
                double depth=getFluidHeight(net.minecraft.tags.FluidTags.WATER);
                double wave=Math.sin((world.getGameTime()+Math.floorMod(getUUID().hashCode(),200))*Math.PI/100)*.0125;
                double lift=net.minecraft.util.Mth.clamp((depth-draft+wave)*.02,-.02,.02);
                // LivingEntity zeros sub-.003 velocities; retain our own slow buoyancy velocity.
                double vertical=Math.abs(motion.y)<.003?previousMotion.y:motion.y;
                var horizontal=new Vec3(motion.x*.8,0,motion.z*.8);if(horizontal.horizontalDistance()>.03)horizontal=horizontal.normalize().scale(.03);
                setDeltaMovement(horizontal.x,net.minecraft.util.Mth.clamp(vertical*.75+lift,-.08,.08),horizontal.z);
                move(MoverType.SELF,getDeltaMovement());
            }else{
                applyGravity();move(MoverType.SELF,getDeltaMovement());
                setDeltaMovement(onGround()?getDeltaMovement().multiply(.7,0,.7):getDeltaMovement().scale(getAirDrag()));
            }
            clearSolidOverlap(world);
        }
    }
    private boolean clearAt(ServerLevel world,Vec3 at){return !world.getBlockCollisions(this,makeBoundingBox(at).deflate(.0001)).iterator().hasNext();}
    private void clearSolidOverlap(ServerLevel world){
        var at=position();if(clearAt(world,at)){lastClearPosition=at;return;}
        // A newly rotated corpse can extend sideways into a bank, and Native movement
        // only clips entry into solids, not a box already embedded when it was created.
        if(lastClearPosition!=null&&lastClearPosition.distanceToSqr(at)<16&&clearAt(world,lastClearPosition)){setPos(lastClearPosition);setDeltaMovement(Vec3.ZERO);return;}
        var box=makeBoundingBox(at).deflate(.0001);
        for(double rise=.125;rise<=Math.ceil(getBbHeight()+2);rise+=.125){
            var candidate=at.add(0,rise,0);
            if(!clearAt(world,candidate))continue;
            // Keep escaping banks upward, but avoid moving through a trunk or branch above the body.
            if(treeBlocksRise(world,box.expandTowards(0,rise,0))){
                clearBesideTree(world,at);
            }else moveToClearPosition(candidate);
            return;
        }
        if(treeBlocksRise(world,box))clearBesideTree(world,at);
    }
    private boolean treeBlocksRise(ServerLevel world,AABB path){
        var swept=Shapes.create(path);
        var collision=CollisionContext.of(this);
        for(var pos:BlockPos.betweenClosed(path)){
            var state=world.getBlockState(pos);
            if(!state.is(BlockTags.LOGS)&&!state.is(BlockTags.LEAVES))continue;
            var shape=state.getCollisionShape(world,pos,collision).move(pos.getX(),pos.getY(),pos.getZ());
            if(Shapes.joinIsNotEmpty(swept,shape,BooleanOp.AND))return true;
        }
        return false;
    }
    private void clearBesideTree(ServerLevel world,Vec3 at){
        for(double distance=.125;distance<=getBbWidth()+.5;distance+=.125){
            for(Direction direction:Direction.Plane.HORIZONTAL){
                var candidate=at.add(direction.getStepX()*distance,0,direction.getStepZ()*distance);
                if(clearAt(world,candidate)){moveToClearPosition(candidate);return;}
            }
        }
    }
    private void moveToClearPosition(Vec3 position){
        setPos(position);
        setDeltaMovement(Vec3.ZERO);
        lastClearPosition=position;
    }
    public void dropRemaining(ServerLevel world){for(int i=0;i<getContainerSize();i++){var item=getItem(i);if(!item.isEmpty())spawnAtLocation(world,item.copy());setItem(i,ItemStack.EMPTY);}}
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p){var id=net.minecraft.resources.Identifier.parse(species());
            if(humanoid()){p.openMenu(new SimpleMenuProvider((menuId,inventory,owner)->new CorpseInventoryMenu(menuId,inventory,this),Component.translatable("primitive.corpse.inventory")));return InteractionResult.SUCCESS;}
            if(Carcasses.knife(p).isEmpty()){
                p.sendOverlayMessage(Component.translatable("primitive.carcass.need_knife"));
                return InteractionResult.FAIL;
            }
            p.openMenu(new SimpleMenuProvider((menuId,inventory,owner)->new CarcassMenu(menuId,inventory,this),Component.translatable("primitive.carcass.animal")));}
        return InteractionResult.SUCCESS;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putString("PrimitiveSpecies",species());out.putString("PrimitiveAppearance",entityData.get(APPEARANCE));out.putBoolean("PrimitiveBaby",baby());out.putInt("PrimitiveWoolColor",entityData.get(WOOL_COLOR));out.putBoolean("PrimitiveSheared",sheared());out.putBoolean("PrimitiveToothTaken",entityData.get(TOOTH_TAKEN));out.putLong("PrimitiveExpires",expires);if(source!=null)out.putString("PrimitiveSource",source.toString());ContainerHelper.saveAllItems(out,items);}
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);species(in.getStringOr("PrimitiveSpecies","minecraft:cow"));baby(in.getBooleanOr("PrimitiveBaby",false));
        entityData.set(TOOTH_TAKEN,in.getBooleanOr("PrimitiveToothTaken",false));
        try{String id=in.getStringOr("PrimitiveSource","");source(id.isEmpty()?null:java.util.UUID.fromString(id));}catch(IllegalArgumentException e){source(null);}
        String appearance=in.getStringOr("PrimitiveAppearance","");entityData.set(APPEARANCE,appearance.length()<=8192?appearance:"");
        entityData.set(WOOL_COLOR,in.getIntOr("PrimitiveWoolColor",0));entityData.set(SHEARED,in.getBooleanOr("PrimitiveSheared",false));expires=in.getLongOr("PrimitiveExpires",0);
        items=NonNullList.withSize(36,ItemStack.EMPTY);ContainerHelper.loadAllItems(in,items);
        if(species().equals("minecraft:sheep")&&in.getInt("PrimitiveWoolColor").isEmpty()){
            for(var color:net.minecraft.world.item.DyeColor.values())if(items.get(1).is(net.minecraft.world.item.Items.WOOL.pick(color)))entityData.set(WOOL_COLOR,color.getId());
            entityData.set(SHEARED,items.get(1).isEmpty());
        }
        syncHeld();setNoAi(true);setPermanentlyInvulnerable(true);
    }
    private Entity clientVisual;
    private String appliedAppearance;
    public Entity clientVisual(){
        if(clientVisual==null||!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(clientVisual.getType()).toString().equals(species())){
            var type=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.parse(species())).orElse(null);
            clientVisual=type==null||type==getType()?null:type.create(level(),EntitySpawnReason.LOAD);
            appliedAppearance=null;
        }
        if(clientVisual!=null){clientVisual.setId(getId());clientVisual.setPos(position());clientVisual.setYRot(getYRot());clientVisual.yRotO=getYRot();
            if(!entityData.get(APPEARANCE).equals(appliedAppearance)){appliedAppearance=entityData.get(APPEARANCE);CarcassAppearance.apply(clientVisual,appliedAppearance);}
            if(humanoid()&&clientVisual instanceof LivingEntity npc){
                var main=entityData.get(HELD_MAIN);var off=entityData.get(HELD_OFF);
                if(!ItemStack.matches(npc.getMainHandItem(),main))npc.setItemSlot(EquipmentSlot.MAINHAND,main.copy());
                if(!ItemStack.matches(npc.getOffhandItem(),off))npc.setItemSlot(EquipmentSlot.OFFHAND,off.copy());
                for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET})if(!ItemStack.matches(npc.getItemBySlot(slot),getItemBySlot(slot)))npc.setItemSlot(slot,getItemBySlot(slot).copy());
            }
            if(clientVisual instanceof AgeableMob ageable)ageable.setBaby(baby());
            else if(clientVisual instanceof net.minecraft.world.entity.monster.piglin.Piglin pig && pig.isBaby()!=baby())pig.setBaby(baby());
            if(clientVisual instanceof net.minecraft.world.entity.animal.squid.Squid squid)dev.primitivesurvival.entities.Wildlife.balanceSquid(squid);
            if(clientVisual instanceof net.minecraft.world.entity.animal.sheep.Sheep sheep){sheep.setColor(woolColor());sheep.setSheared(sheared());}}
        return clientVisual;
    }
    private void syncHeld(){
        if(level().isClientSide()||items==null||!humanoid())return;
        if(!ItemStack.matches(entityData.get(HELD_MAIN),items.get(0)))entityData.set(HELD_MAIN,items.get(0).copy());
        if(!ItemStack.matches(entityData.get(HELD_OFF),items.get(3)))entityData.set(HELD_OFF,items.get(3).copy());
        var armor=new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        for(int i=0;i<armor.length;i++)if(!ItemStack.matches(getItemBySlot(armor[i]),items.get(i+4)))setItemSlot(armor[i],items.get(i+4).copy());
    }
    @Override public int getContainerSize(){return items.size();}@Override public boolean isEmpty(){return items.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getItem(int i){return items.get(i);}@Override public ItemStack removeItem(int i,int amount){var taken=ContainerHelper.removeItem(items,i,amount);if(i==1&&!taken.isEmpty())woolTaken();syncHeld();return taken;}
    @Override public ItemStack removeItemNoUpdate(int i){var taken=ContainerHelper.takeItem(items,i);if(i==1&&!taken.isEmpty())woolTaken();syncHeld();return taken;}@Override public void setItem(int i,ItemStack item){if(dev.primitivesurvival.difficulty.EraContent.denied(level(),item))return;if(i==1&&item.getCount()<items.get(i).getCount())woolTaken();items.set(i,item);syncHeld();}
    @Override public void setChanged(){syncHeld();}@Override public boolean stillValid(Player p){return isAlive()&&!isRemoved()&&p.distanceToSqr(this)<64;}
    @Override public boolean canPlaceItem(int i,ItemStack item){return false;}@Override public void clearContent(){items.clear();syncHeld();}
}
