package com.tnc.tnc.warrior;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.world.phys.Vec3;

/** Authored choreography shared by server hit frames, camera and blade echoes. */
public final class WarriorUltimates {
    /** Animation packet slots reserved for the two high-rank ultimate variants. */
    public static final int ULTIMATE_SLOT_A=80, ULTIMATE_SLOT_B=81;
    public static final int DURATION=96, INTRO=22, COOLDOWN=0;
    public record Stroke(int tick,String shape,double yaw,double radius,float multiplier) {}
    public record Art(String id,String name,String keys,String description,List<Stroke> strokes) {}
    private static final Map<String,Art> ARTS=load();
    private static Map<String,Art> load(){
        String path="assets/tnc/warrior/ultimates.json";
        try {
            var stream=WarriorUltimates.class.getResourceAsStream("/"+path);
            if(stream==null)stream=java.nio.file.Files.newInputStream(net.minecraftforge.fml.ModList.get().getModContainerById("tnc").orElseThrow().getModInfo().getOwningFile().getFile().findResource(path));
            try(var in=stream){
                Art[] arts=new Gson().fromJson(new String(in.readAllBytes(),StandardCharsets.UTF_8),Art[].class);
                Map<String,Art> out=new LinkedHashMap<>();for(var art:arts)out.put(art.id(),art);return Collections.unmodifiableMap(out);
            }
        }catch(Exception e){throw new IllegalStateException("Cannot load weapon ultimates",e);}
    }
    public static Collection<Art> all(){return ARTS.values();}
    public static Art forId(String id){
        String local=id.startsWith("tnc:")?id.substring(4):id;
        if(ARTS.containsKey(local))return ARTS.get(local);
        var entry=id.startsWith("tnc:")?WarriorWeaponRanks.entry(local):null;
        if(entry!=null)return ARTS.get(switch(entry.branch()) {
            case LONGSWORD -> "longsword";
            case GREATSWORD -> "greatsword";
            case HAMMER -> "hammer";
            case SPEAR -> "spear";
            case HALBERD -> "sky_halberd";
            case SCYTHE -> "doom_scythe";
            case BOW -> "bow";
        });
        if(local.contains("spear"))return ARTS.get("spear");
        if(local.contains("bow"))return ARTS.get("bow");
        return ARTS.get("longsword");
    }

    /** A shared nine-tap lead-in branches only on the last tap. The original art never changes. */
    public static String alternateKeys(String keys) {
        int last=keys.length()-1;
        return keys.substring(0,last)+(keys.charAt(last)=='q'?'e':'q');
    }

    public enum Technique {
        GATE("一剑开天门","万剑引路，纵剑贯穿前方十四格","DRSTH",7,14),
        MOUNTAIN("力劈华山","举刃断岳，沿前方十二格劈落","VDSOH",6,12),
        HAMMER("万钧碎城","震荡蓄势，粉碎周身九格","OHOHO",5,9),
        SPEAR("回马封喉","回身锁线，贯穿前方十六格","TTOTT",9,16),
        HALBERD("乾坤横扫","横戟开阵，扫荡周身十格","DSRHO",7,10),
        SCYTHE("断魂回旋","双镰回旋，收割周身八格","ORORO",6,8),
        BOW("逆羽追魂","五箭连珠，终箭贯穿二十格","BBBBB",16,20);

        public final String title;
        public final double reach;
        private final Map<String,Art> arts=new HashMap<>();
        Technique(String title,String text,String shapes,double range,double reach) {
            this.title=title;
            this.reach=reach;
            int[] ticks={24,40,56,72,86};
            List<Stroke> series=new ArrayList<>();
            for(int i=0;i<ticks.length;i++) {
                boolean last=i==ticks.length-1;
                char shape=shapes.charAt(i);
                double yaw=shape=='D'?-16:shape=='R'?16:0;
                series.add(new Stroke(ticks[i],String.valueOf(shape),yaw,last?reach:range,last?3.35f:.95f));
            }
            for(var base:all()) arts.put(base.id(),new Art(base.id()+"_b",title,alternateKeys(base.keys()),text,List.copyOf(series)));
        }
        public Art art(Art primary){return arts.get(primary.id());}
    }

    public static Technique technique(String id, WarriorWeaponRanks.Branch branch) {
        return switch(branch){
            case LONGSWORD -> id.equals("tnc:frost_katana")?Technique.MOUNTAIN:Technique.GATE;
            case GREATSWORD -> Technique.MOUNTAIN;
            case HAMMER -> Technique.HAMMER;
            case SPEAR -> Technique.SPEAR;
            case HALBERD -> Technique.HALBERD;
            case SCYTHE -> Technique.SCYTHE;
            case BOW -> Technique.BOW;
        };
    }

    /** Use the same rank and family checks for relics, tagged mod weapons and the seven smithy branches. */
    public static Technique secondary(net.minecraft.world.item.ItemStack stack) {
        if(stack==null || stack.isEmpty() || WarriorWeaponRanks.rank(stack)<4)return null;
        var branch=WarriorWeaponRanks.branch(stack);
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        return branch==null || id==null ? null : technique(id.toString(),branch);
    }
    public static Vec3 direction(float yaw,Stroke stroke){return Vec3.directionFromRotation(0,(float)(yaw+stroke.yaw()));}
    public static boolean contains(Stroke s,Vec3 relative,Vec3 forward){
        double along=relative.dot(forward),side=Math.abs(relative.x*forward.z-relative.z*forward.x);
        if(Math.abs(relative.y)>3 || relative.lengthSqr()>s.radius()*s.radius())return false;
        return switch(s.shape()){
            case "T","B" -> along>=0 && side<1.1;
            case "H" -> along>=-.5 && side<2.3;
            case "O" -> true;
            default -> along>=-1.2;
        };
    }
}
