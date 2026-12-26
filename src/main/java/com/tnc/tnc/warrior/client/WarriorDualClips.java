package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorUltimates.Technique;
import com.tnc.tnc.warrior.client.WarriorComboAnimations.Clip;
import com.tnc.tnc.warrior.client.WarriorComboAnimations.Track;
import java.util.EnumMap;
import java.util.Map;

/** Body mechanics for alternate finishers. The shared pose layer mirrors these for left-handed players. */
final class WarriorDualClips {
    private static final Map<Technique,Clip> CLIPS=new EnumMap<>(Technique.class);
    static { for(var tech:Technique.values())CLIPS.put(tech,build(tech)); }
    static Clip clip(Technique tech){return CLIPS.get(tech);}

    private static Clip build(Technique tech){
        int[] frames={0,10,18,24,34,40,50,56,66,72,81,86,90,96};
        float[] seconds=new float[frames.length];
        float[][] body=new float[frames.length][3],head=new float[frames.length][3];
        float[][] main=new float[frames.length][3],free=new float[frames.length][3];
        float[][] lead=new float[frames.length][3],back=new float[frames.length][3];
        boolean heavy=tech==Technique.MOUNTAIN || tech==Technique.HAMMER;
        boolean spin=tech==Technique.HALBERD || tech==Technique.SCYTHE;
        boolean bow=tech==Technique.BOW;
        boolean pierce=tech==Technique.SPEAR;
        for(int i=0;i<frames.length;i++){
            seconds[i]=frames[i]/20f;
            if(i==0 || i==frames.length-1)continue;
            boolean prep=i%2==0;
            int side=(i/2)%2==0?-1:1;
            float yaw=prep?side*35:-side*21;
            float pitch=prep?-7:14;
            if(i==1){yaw=-12;pitch=1;}
            body[i]=new float[]{pitch,yaw,side*(prep?5:-6)};
            head[i]=new float[]{-pitch*.45f,-yaw*.56f,0};
            lead[i]=new float[]{prep?-13:-29,8,2};
            back[i]=new float[]{prep?18:31,-7,-3};
            main[i]=new float[]{prep?-132:-73,side*(prep?-38:42),side*23};
            free[i]=new float[]{prep?-38:-63,12,-28};
            if(heavy){
                main[i]=new float[]{prep?-161:-54,prep?-6:12,16};
                free[i]=new float[]{prep?-144:-52,21,-8};
            }else if(spin){
                body[i][1]=i<=1?0:(i-2)*180;
                head[i][1]=prep?24:-22;
                main[i]=new float[]{-83,-53,prep?-34:17};
                free[i]=new float[]{-59,29,-18};
            }else if(pierce || bow){
                main[i]=new float[]{prep?-84:-94,bow?(prep?-67:-19):(prep?-33:10),0};
                free[i]=new float[]{bow?-92:-65,bow?-13:26,-6};
                body[i][1]=prep?-34:4;
            }
        }
        if(heavy || tech==Technique.GATE){
            // Lift through the gate or plant the blade into the earth on the fifth hit.
            main[10]=new float[]{heavy?-174:-22,-14,15};
            main[11]=new float[]{heavy?-42:-164,6,8};
            main[12]=new float[]{heavy?-32:-149,5,8};
            free[10]=new float[]{heavy?-166:-84,24,-12};
            free[11]=new float[]{heavy?-46:-38,17,-22};
            body[10]=new float[]{heavy?-18:22,-17,6};
            body[11]=new float[]{heavy?29:-10,3,-4};
            head[10]=new float[]{heavy?-22:15,4,0};
            head[11]=new float[]{heavy?19:-27,0,0};
            body[12]=new float[]{heavy?20:-5,4,0};
        }
        if(spin)body[frames.length-1][1]=1800; // complete turns, no reverse rotation during recovery
        return new Clip("secondary_"+tech.name(),4.8f,Map.of(
                "bone",new Track(seconds,body),"head",new Track(seconds,head),
                "armRight",new Track(seconds,main),"armLeft",new Track(seconds,free),
                "legRight",new Track(seconds,back),"legLeft",new Track(seconds,lead)));
    }
}
