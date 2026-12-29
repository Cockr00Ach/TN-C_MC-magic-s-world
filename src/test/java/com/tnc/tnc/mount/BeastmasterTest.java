package com.tnc.tnc.mount;

import com.google.gson.JsonParser;
import com.tnc.tnc.npc.NpcPlacementSavedData;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.UUID;

import static com.tnc.tnc.mount.StableKind.*;
import static com.tnc.tnc.mount.StableKind.Habitat.*;
import static org.junit.jupiter.api.Assertions.*;

class BeastmasterTest {
    @Test void visitGrantsOnceAndTwoPlayersHaveIndependentStables(){
        var one=new StableData();
        var two=new StableData();
        assertTrue(one.herd.greet());
        assertEquals(EnumSet.of(WOLF),one.herd.owned);
        assertEquals(WOLF,one.herd.selected);
        assertFalse(one.herd.greet());
        assertTrue(two.herd.owned.isEmpty());
        assertTrue(two.herd.greet());
        one.herd.owned.add(WHALE);
        assertTrue(one.herd.select(WHALE));
        assertFalse(two.herd.select(WHALE));
        assertEquals(WOLF,two.herd.selected);
    }

    @Test void exchangeNeedsIntroductionFundsAndAnUnownedSpecies(){
        var herd=new StableKind.Collection();
        assertFalse(herd.canBuy(GOAT,64));
        herd.greet();
        for(var kind:StableKind.values()){
            assertFalse(herd.canBuy(kind,kind.price-1));
            assertEquals(kind!=WOLF,herd.canBuy(kind,kind.price));
            herd.owned.add(kind);
            assertFalse(herd.canBuy(kind,64));
            assertSame(kind,byId(kind.id));
        }
        assertFalse(herd.canBuy(byId("pig"),64));
        assertFalse(herd.select(null));
    }

    @Test void restoreAfterSaveDoesNotRepeatGiftOrLoseCurrentMount(){
        var data=new StableData();
        UUID summoned=UUID.randomUUID();
        data.herd.greet();
        data.herd.owned.add(GRIFFIN);
        data.herd.select(GRIFFIN);
        data.active(summoned);
        var copy=StableData.read(data.save(new CompoundTag()));
        assertFalse(copy.herd.greet());
        assertEquals(EnumSet.of(WOLF,GRIFFIN),copy.herd.owned);
        assertEquals(GRIFFIN,copy.herd.selected);
        assertEquals(summoned,copy.active());
        copy.active(null);
        assertNull(StableData.read(copy.save(new CompoundTag())).active());
    }

    @Test void placementIsSeededOnUpgradeWithoutMovingExistingNpcs(){
        var old=new NpcPlacementSavedData();
        var self=new NpcPlacementSavedData.Placement("self","ORIGIN",18,24,51);
        old.put(self);
        var tag=old.save(new CompoundTag());
        tag.putInt("DefaultsVersion",9);
        var upgraded=NpcPlacementSavedData.load(tag);
        upgraded.seedDefaults();
        assertEquals(self,upgraded.get("self"));
        assertEquals(new NpcPlacementSavedData.Placement("beastmaster","ARRIVAL",-3,-1,-20),upgraded.get("beastmaster"));
        assertEquals(0,upgraded.seedDefaults());
    }

    @Test void oneDropRollPerKillAndWaterIsNotTheFallback(){
        assertEquals(EARTH,habitat(false,false));
        assertEquals(SKY,habitat(false,true));
        assertEquals(OCEAN,habitat(true,false));
        assertEquals(OCEAN,habitat(true,true));
        assertEquals(15,java.util.stream.IntStream.range(0,100).filter(StableKind::drops).count());
        assertTrue(DOLPHIN.needsWater() && WHALE.needsWater());
        assertFalse(CRAB.needsWater());
    }

    @Test void everyMountAndBadgeHasPackResources() throws Exception {
        Path assets=Path.of("src/main/resources/assets/tnc");
        var names=JsonParser.parseString(Files.readString(assets.resolve("lang/zh_cn.json"))).getAsJsonObject();
        for(var h:Habitat.values()){
            assertEquals(3,java.util.Arrays.stream(StableKind.values()).filter(k->k.habitat==h).count());
            assertEquals(32,ImageIO.read(assets.resolve("textures/item/"+h.item+".png").toFile()).getWidth());
            assertTrue(names.has("item.tnc."+h.item));
        }
        for(var k:StableKind.values()){
            assertTrue(names.has("entity.tnc."+k.id));
            assertTrue(Files.exists(assets.resolve("geo/mount/"+k.id+".geo.json")),k.id);
        }
        assertEquals("驭兽师",names.get("entity.tnc.beastmaster").getAsString());
        assertEquals(256,ImageIO.read(assets.resolve("textures/entity/beastmaster.png").toFile()).getWidth());
        assertTrue(names.has("item.tnc.mount_bag"));
    }

    @Test void conversationGesturesReturnToRestAndUseThePortrait() throws Exception {
        Path assets=Path.of("src/main/resources/assets/tnc");
        var portrait=ImageIO.read(assets.resolve("textures/gui/beastmaster.png").toFile());
        assertEquals(142,portrait.getWidth());
        assertEquals(160,portrait.getHeight());
        var anim=JsonParser.parseString(Files.readString(assets.resolve("animations/entity/beastmaster.animation.json")))
                .getAsJsonObject().getAsJsonObject("animations");
        assertTrue(anim.getAsJsonObject("animation.beastmaster.idle").get("loop").getAsBoolean());
        for(String gesture:new String[]{"welcome","offer","point","nod"}){
            var clip=anim.getAsJsonObject("animation.beastmaster."+gesture);
            assertFalse(clip.get("loop").getAsBoolean());
            var end=clip.get("animation_length").getAsString();
            for(String bone:new String[]{"head","armRight","armLeft"}){
                var keys=clip.getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject("rotation");
                assertEquals(keys.getAsJsonArray("0.0"),keys.getAsJsonArray(end));
                for(var axis:keys.getAsJsonArray(end))assertEquals(0,axis.getAsDouble());
                if(bone.startsWith("arm")){
                    // The relaxed arm swings back slightly to balance the greeting.
                    boolean counterSwing=gesture.equals("welcome") && bone.equals("armLeft");
                    double minPitch=0;
                    for(var frame:keys.entrySet()){
                        double pitch=frame.getValue().getAsJsonArray().get(0).getAsDouble();
                        assertTrue(pitch<=(counterSwing ? 5 : 0),gesture+" "+bone);
                        minPitch=Math.min(minPitch,pitch);
                    }
                    if(gesture.equals("offer") && bone.equals("armLeft"))assertTrue(minPitch<=-60);
                    if(gesture.equals("point") && bone.equals("armRight"))assertTrue(minPitch<=-90);
                }
            }
        }
    }
}
