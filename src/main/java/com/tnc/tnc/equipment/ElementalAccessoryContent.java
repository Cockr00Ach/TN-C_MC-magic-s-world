package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import java.util.*;

import java.io.*;
import java.nio.charset.StandardCharsets;

public final class ElementalAccessoryContent {
    public enum Slot {
        HEAD("head","头饰"), NECKLACE("necklace","项链"), RING("ring","戒指"),
        WRIST("wrist","腕饰"), BELT("belt","腰饰"), CHARM("charm","护符");
        private final String key,cn;
        Slot(String key,String cn){this.key=key;this.cn=cn;}
        public String key(){return key;}
        public String container(){return this==HEAD?"hat":key;}
        public String cn(){return cn;}
    }
    public enum Fate {
        NORMAL("常规"), BLESSING("天赐"), PACT("血契"), GAMBIT("绝境"), CURSE("凶物");
        public final String cn;
        Fate(String cn){this.cn=cn;}
    }
    public record Definition(String id, Element element, int tier, Slot slot,
            String name, int damagePercent, int penetrationPercent, int resistancePercent,
            float toughness, boolean immunity, int colour, Fate fate, String lore) {
        public boolean adventure(){return fate!=Fate.NORMAL;}
        private static void stat(List<String> out,String label,int value){
            if(value!=0)out.add(label+(value>0?" +":" ")+value+"%");
        }
        public String detail(){
            var lines=new ArrayList<String>();
            stat(lines,element.cn()+"系伤害",damagePercent);
            stat(lines,element.cn()+"系抗性穿透",penetrationPercent);
            stat(lines,element.cn()+"系减伤",resistancePercent);
            stat(lines,"韧性（抗击退）",Math.round(toughness*100));
            if(immunity)lines.add("免疫"+switch(element){
                case FIRE -> "持续着火伤害"; case WATER -> "湿润"; case LIGHTNING -> "滞电";
                case WIND -> "漂浮"; case EARTH -> "缓慢"; case LIGHT -> "失明"; case DARK -> "黑暗与凋零";
            });
            return String.join(" · ",lines);
        }
    }
    public static final List<Definition> ALL,NORMAL,ADVENTURES;
    private static final Map<String,Definition> BY_ID=new LinkedHashMap<>();
    private static final int[] COLOURS={0x57c6ff,0xff7045,0xbc88ff,0x68edd1,0xeeb356,0xffec96,0xb994de};
    private static void add(Definition def){
        if(BY_ID.putIfAbsent(def.id,def)!=null)throw new IllegalStateException(def.id);
    }
    public static String epithet(Element e){
        return switch(e){
            case WATER -> "沉渊";case FIRE -> "熔日";case LIGHTNING -> "晦雷";
            case WIND -> "苍岚";case EARTH -> "镇岳";case LIGHT -> "曙辉";case DARK -> "蚀夜";
        };
    }
    static {
        for(Element e:Element.values())for(Slot slot:Slot.values())for(int t=1;t<=5;t++){
            int v=new int[]{0,2,4,7,11,16}[t];
            int dmg=switch(slot){case HEAD -> v*2; case RING -> v; case WRIST -> v/2; default -> 0;};
            int pen=switch(slot){case NECKLACE -> v+t;case WRIST -> v/2;default -> 0;};
            int res=switch(slot){case CHARM -> v*2;case BELT -> v;case NECKLACE -> t;default -> 0;};
            int poise=switch(slot){case BELT -> v*2;case WRIST -> v;default -> 0;};
            add(new Definition("elemental_"+e.id()+"_"+slot.key()+"_t"+t,e,t,slot,
                e.cn()+"·"+Element.tierName(t)+elementAccessoryName(e,slot),dmg,pen,res,poise/100f,
                t==5&&slot==Slot.RING,COLOURS[e.ordinal()],Fate.NORMAL,""));
        }
        NORMAL=List.copyOf(BY_ID.values());
        try(var reader=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                ElementalAccessoryContent.class.getResourceAsStream("/assets/tnc/accessories/fortunes.tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=reader.readLine())!=null;){
                if(line.isBlank()||line.startsWith("#"))continue;
                String[] c=line.split("[|]",-1);
                Element e=Objects.requireNonNull(Element.byId(c[1]));
                add(new Definition("adventure_"+c[0],e,0,Slot.valueOf(c[2].toUpperCase(Locale.ROOT)),c[4],
                    Integer.parseInt(c[5]),Integer.parseInt(c[6]),Integer.parseInt(c[7]),
                    Integer.parseInt(c[8])/100f,Boolean.parseBoolean(c[9]),COLOURS[e.ordinal()],Fate.valueOf(c[3]),c[10]));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        ALL=List.copyOf(BY_ID.values());
        ADVENTURES=ALL.stream().filter(Definition::adventure).toList();
    }
    public static Definition regular(Element e,int tier,Slot slot){
        return Objects.requireNonNull(byId("elemental_"+e.id()+"_"+slot.key()+"_t"+tier));
    }
    public static Definition adventure(Element e,Fate fate){
        return ADVENTURES.stream().filter(d->d.element==e&&d.fate==fate).findFirst().orElseThrow();
    }
    private static String elementAccessoryName(Element element, Slot slot) {
        return switch (slot) {
            case WRIST -> epithet(element)+"腕轮";
            case BELT -> epithet(element)+"束带";
            case CHARM -> epithet(element)+"护符";
            case HEAD -> switch (element) {
                case FIRE -> "焰冠"; case WATER -> "潮冕"; case LIGHTNING -> "天雷冠";
                case WIND -> "岚羽冠"; case EARTH -> "山岳冠"; case LIGHT -> "晨辉冠"; case DARK -> "蚀夜冠";
            };
            case NECKLACE -> switch (element) {
                case FIRE -> "赤烬项链"; case WATER -> "深潮项链"; case LIGHTNING -> "雷纹项链";
                case WIND -> "回风项链"; case EARTH -> "玄岩项链"; case LIGHT -> "日轮项链"; case DARK -> "噬光项链";
            };
            case RING -> switch (element) {
                case FIRE -> "灼脉戒"; case WATER -> "澜心戒"; case LIGHTNING -> "落雷戒";
                case WIND -> "逐风戒"; case EARTH -> "磐石戒"; case LIGHT -> "圣痕戒"; case DARK -> "幽冕戒";
            };
        };
    }

    public static Definition byId(String id) { return BY_ID.get(id); }
    public static boolean isElemental(String id) { return BY_ID.containsKey(id); }
    private ElementalAccessoryContent() {}
}
