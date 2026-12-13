package dev.primitivesurvival.test;

import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.appearance.*;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public final class AppearanceGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){
        var player=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),player,net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(),false));
        return player;
    }
    @GameTest public void serverOwnsAppearanceAndRejectsEveryOutOfRangeField(GameTestHelper h){
        var p=player(h);var other=player(h);
        check(h,PlayerAppearance.get(p)==null,"Missing profile remains absent: first join must offer customization");
        for(int field=0;field<AppearanceCatalog.EDITABLE_FIELDS;field++)for(int bad:new int[]{-1,AppearanceCatalog.count(field),Integer.MAX_VALUE}){
            check(h,!PlayerAppearance.accept(p,AppearanceProfile.DEFAULT.with(field,bad)),"Server rejects invalid preset before persistence");
            check(h,PlayerAppearance.get(p)==null&&PlayerAppearance.get(other)==null,"Rejected packet cannot modify either player");
        }
        check(h,PlayerAppearance.accept(p,AppearanceProfile.DEFAULT),"Valid seven-field profile is committed");
        check(h,PlayerAppearance.get(p).equals(AppearanceProfile.DEFAULT)&&PlayerAppearance.get(other)==null,"Only submitting player's own data changes");
        check(h,!PlayerAppearance.accept(p,AppearanceProfile.DEFAULT.with(0,0)),"Same-tick submissions are bounded");
        check(h,PlayerAppearance.get(p).equals(AppearanceProfile.DEFAULT),"Throttled submission cannot alter saved choices");h.succeed();
    }
    @GameTest public void immutableChoicesSurviveCodecAndRandomSelectionsAreBounded(GameTestHelper h){
        var random=new Random(42);
        for(int n=0;n<1000;n++){
            var p=AppearanceCatalog.random(random);check(h,AppearanceCatalog.valid(p),"Every random dimension stays within its declared presets");
            check(h,p.bodyHair()==0&&p.eyeShape()==0,"Random combinations always have no body hair and square eyes");
            var encoded=AppearanceProfile.CODEC.encodeStart(JsonOps.INSTANCE,p).getOrThrow();var decoded=AppearanceProfile.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow();
            check(h,p.equals(decoded),"Persistence codec preserves exact eye, skin, hair and beard choices");
        }
        h.succeed();
    }
    @GameTest public void oldAppearanceFieldsNormalizeWithoutLosingOtherChoices(GameTestHelper h){
        var old=com.google.gson.JsonParser.parseString("{\"skin\":5,\"eyes\":3,\"hair\":6,\"hairstyle\":4,\"beard\":4,\"body_hair\":2,\"eye_shape\":2}");
        var p=AppearanceProfile.CODEC.parse(JsonOps.INSTANCE,old).getOrThrow();
        check(h,p.equals(new AppearanceProfile(5,3,6,4,4,0,0))&&p.bodyHair()==0&&p.eyeShape()==0,"Old saved choices normalize only the two removed fields");
        check(h,p.with(5,99).equals(p)&&p.with(6,-1).equals(p),"Network or preset edits cannot restore removed options");h.succeed();
    }
    @GameTest public void nativeRespawnCopyKeepsCommittedAppearance(GameTestHelper h){
        var original=player(h);
        var replacement=player(h);
        var choice=new AppearanceProfile(5,3,6,4,4,2,2);original.setAttached(PlayerAppearance.TYPE,choice);
        replacement.restoreFrom(original,false);
        // Fabric 26.3 transfers attachments at AFTER_RESPAWN, after native restoreFrom.
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(original,replacement,false);
        check(h,choice.equals(PlayerAppearance.get(replacement)),"Native death/respawn copy preserves the immutable seven-field attachment");h.succeed();
    }
}
