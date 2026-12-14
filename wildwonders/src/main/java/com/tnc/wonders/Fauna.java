package com.tnc.wonders;
import java.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.level.Level;

enum Fauna {
 CRYSTAL_MOLE("矿晶鼹鼠",.84f),LIGHT_LIZARD("食光蜥",1.1f),STALACTITE_BAT("钟乳眠兽",1.55f),MOON_SNAIL("月髓巨蜗",9),
 TREASURE_CAT("拟宝狸",1),CANOPY_GIANT("树冠长颈兽",12),CHIME_FINCH("风铃团雀",.48f),CLOUD_SHEEP("云绒兽",1.8f),BLOSSOM_RABBIT("藏花兔",.72f),
 OASIS_TURTLE("行走绿洲",36),MIRAGE_FOX("镜砂狐",1.3f),SPRING_CAMEL("寻水驼",2.6f),MOON_FISH("抱月鱼",.76f),ISLAND_WHALE("浮岛鲸",72),
 SNOW_SPRITE("雪团灵",.65f),SNOW_STAG("雪冠巨鹿",7),STORM_RAY("风暴鳐",49),ELDER_STAG("森林古鹿",32),CLOUD_SERPENT("云海长兽",96);
 final String label,id;final float length;
 RegistryObject<EntityType<Wildling>> type;
 Fauna(String n,float scale){label=n;length=scale;id=name().toLowerCase(Locale.ROOT);}
 boolean giant(){return length>=9;}
 boolean flying(){return this==STORM_RAY||this==CLOUD_SERPENT||this==STALACTITE_BAT||this==CHIME_FINCH;}
 boolean swimming(){return this==ISLAND_WHALE||this==MOON_FISH;}
 static void register(){
  for(var k:values())k.type=Wonders.E.register(k.id,()->EntityType.Builder.<Wildling>of((t,w)->new Wildling(t,w,k),MobCategory.CREATURE)
   .sized(Math.min(4,k.length*.55f),Math.min(9,k.length*(k.swimming()?.25f:.66f))).clientTrackingRange(k.giant()?16:6).updateInterval(2).build("tncwonders:"+k.id));
 }
 static void attributes(EntityAttributeCreationEvent e){for(var k:values())e.put(k.type.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,k.giant()?160:12).add(Attributes.MOVEMENT_SPEED,.27).add(Attributes.FOLLOW_RANGE,32).build());}
}
