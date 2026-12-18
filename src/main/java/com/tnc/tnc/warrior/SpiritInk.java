package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;
import com.tnc.tnc.warrior.WarriorLineMotifs.Model;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import java.util.EnumMap;
import static java.lang.Math.*;

/** Open brush paths, authored in joint space. No enclosed solids or skin panels. */
public final class SpiritInk {
    private static final EnumMap<Motif,Model> CACHE=new EnumMap<>(Motif.class);
    static {
        for(Motif m:Motif.values())if(m!=Motif.GUAN_YU)CACHE.put(m,new SpiritInk(m).build());
    }
    static Model of(Motif m){return CACHE.get(m);}
    private final Builder pen=new Builder();
    private final Motif kind;
    private final int tint;
    private SpiritInk(Motif m){kind=m;tint=SpiritMotion.light(m);}
    private void path(int joint,double width,double... points){
        pen.curve(joint,abs(width),width<0?0xfff6dd:tint,points);
    }
    private Model build(){
        switch(kind){
            case DRAGON -> dragon();
            case PHOENIX,CRANE,FALCON -> bird();
            case TIGER,FOX,STAG -> beast();
            case MANTIS -> mantis();
            case TORTOISE -> turtle();
            case LUNA -> luna();
            default -> throw new IllegalArgumentException();
        }
        // Leave the middle hollow. A few broken streamers carry the silhouette past the hips.
        if(kind!=Motif.FOX && kind!=Motif.PHOENIX && kind!=Motif.LUNA){
            double y=kind==Motif.TORTOISE?.58:kind==Motif.DRAGON?1.15:1.02;
            for(int s:new int[]{-1,1}){
                path(0,.036,s*.31,y,-.51,s*.49,y+.21,-1.39,s*.35,y-.12,-2.26,s*.55,y+.14,-3.21);
                path(0,.017,s*.26,y+.04,-1.53,s*.27,y-.17,-2.61,s*.49,y+.25,-3.64);
            }
        }
        return pen.build();
    }
    private void dragon(){
        path(0,.048,0,1.23,1.5, 0,1.6,.4, 0,1.35,-.7, 0,1.05,-1.75, 0,1.23,-3.9);
        for(int s:new int[]{-1,1}){
            // Horns split before the brow. Leave a dark gap between the upper jaw and chin.
            path(1,-.041,s*.08,1.36,1.73,s*.29,1.6,1.18,s*.39,1.94,.83,s*.68,2.12,.35);
            path(1,-.022,s*.37,1.9,.88,s*.48,2.24,.8,s*.61,2.35,.61);
            path(1,.08,s*.06,1.25,1.88,s*.19,1.34,1.65,s*.34,1.46,1.26,s*.55,1.34,.84);
            path(1,-.046,s*.21,1.34,1.55,s*.285,1.38,1.44,s*.34,1.41,1.32);
            path(1,.044,s*.1,1.01,1.83,s*.2,.98,1.47,s*.35,1.18,1.1);
            path(1,-.016,s*.15,1.23,1.78,s*.66,1.14,1.71,s*1.05,1.54,1.13,s*1.2,1.29,.48,s*.86,1.18,.26);
            for(int k=0;k<4;k++){
                double y=1.53-.14*k;
                path(1,.057-k*.006,s*.27,y,1.27,s*(.68-.05*k),y+.16,.66,s*.51,y+.22,.12,s*.81,y+.5,-.52-.16*k);
            }
            path(0,.076,s*.28,1.4,1.12,s*.37,1.48,.22,s*.28,1.29,-.8,s*.21,.99,-1.7,s*.07,1.1,-3.45);
            path(0,.035,s*.19,1.16,.8,s*.28,1.18,.05,s*.17,.86,-1.45,s*.02,1.19,-3.86);
            for(int k=0;k<6;k++){
                double z=.47-k*.43;
                path(0,-.022,s*.22,1.53-k*.066,z,s*.29,1.35-k*.06,z-.18,s*.23,1.19-k*.06,z-.54);
            }
            path(0,.061,s*.19,1.33,.28,s*.62,1,.08,s*.8,.77,.57);
            for(int i=0;i<3;i++)path(0,-.024,s*.76,.8,.49,s*(.71+.11*i),.73,.79,s*(.68+.14*i),.51,.84);
        }
    }
    private void bird(){
        boolean crane=kind==Motif.CRANE, fire=kind==Motif.PHOENIX;
        double neck=crane?1.68:.91,y=crane?1.62:1.46;
        path(0,.078,0,1.27,-.63,0,1.46,.28,0,y,neck,0,y-.11,neck+(crane?.61:.31));
        for(int s:new int[]{-1,1}){
            int wing=s<0?1:2;
            path(0,.048,s*.07,y-.11,neck+.14,s*.14,y-.16,neck-.26,s*.26,1.08,.16,s*.09,1.26,-.81);
            path(0,-.035,s*.08,y,neck+.1,s*.135,y+.035,neck,s*.11,y+.04,neck-.11);
            if(fire)path(0,-.026,s*.09,y,neck,s*.25,1.83,.59,s*.21,2.06,.14,s*.4,2.12,-.34);
            double span=fire?2.44:crane?2.2:1.93;
            path(wing,.078,0,1.36,.32,s*.64,1.46,.57,s*1.2,1.59,.46,s*span,1.76,fire?.08:-.6);
            for(int i=0;i<8;i++){
                double f=i/7.,x=.18+.98*f,z=.1+.35*f;
                double tip=span*(.29+.78*f),end=-1.37+f*(fire?1.37:crane?.94:.54);
                path(wing,i%3==0?-.036:.059,s*x,1.37+.16*f,z,s*(x+.33),1.41+.18*f,z-.46,
                    s*(tip-.13),1.34+.36*f,end+.19,s*tip,1.46+.4*f,end);
            }
            for(int j=0;j<(fire?3:1);j++){
                double a=.23+j*.26;
                path(3+j,.045,0,1.32,-.29,s*a,1.17,-1.05,s*(a+.16),1.58-j*.27,-1.8,
                        s*(a+.38),1.25+j*.28,fire?-3.36+j*.38:-2.15);
            }
        }
    }
    private void beast(){
        boolean fox=kind==Motif.FOX,stag=kind==Motif.STAG;
        double y=stag?1.86:fox?1.04:1.14,w=fox?.25:stag?.23:.36;
        for(int s:new int[]{-1,1}){
            path(1,.064,0,y-.11,1.55,s*w,y+.16,1.15,s*w,y+.08,.86,s*.22,1.18,.37);
            path(1,-.037,s*w*.41,y+.01,1.4,s*w*.8,y+.062,1.28,s*w,y+.12,1.17);
            path(1,.052,s*.04,y-.16,1.51,s*w,y-.24,1.14,s*w*1.53,y-.09,.79);
            path(1,.043,s*w*.38,y+.17,1.06,s*w*1.43,y+(fox?.57:.39),.79,s*w,y+.04,.84);
            if(stag){
                path(1,-.048,s*.12,y+.11,1.05,s*.39,2.32,.85,s*.81,2.64,.49,s*1.08,2.96,.24);
                for(int j=0;j<3;j++)path(1,-.024,s*(.35+.2*j),2.27+j*.15,.88-j*.17,
                        s*(.35+.18*j),2.58+j*.13,1-j*.16,s*(.47+.15*j),2.79+j*.11,1.17-j*.21);
            }
            path(0,.071,s*.2,y,.82,s*.37,1.36,.32,s*.28,1.25,-.25,s*.34,1.29,-.75,s*.18,1,-1.22);
            path(0,.04,s*.23,y-.23,.64,s*.32,.72,.34,s*.23,.76,-.43,s*.29,.91,-.93);
            if(!stag&&!fox){
                path(1,.091,0,1.47,1.17,s*.34,1.42,1.02,s*.54,1.18,.74,s*.63,1.26,.42);
                path(1,.056,s*.21,1.15,1.33,s*.43,.93,1.14,s*.56,.94,.78);
                for(int j=0;j<3;j++)path(1,-.026,0,1.35+j*.055,1.31-j*.089,
                        s*.095,1.35+j*.045,1.28-j*.091,s*(.17+.035*j),1.31+j*.04,1.26-j*.091);
                path(0,.098,s*.21,1.31,.53,s*.54,1.41,.21,s*.58,1.15,-.17,s*.34,.93,-.55);
                path(0,.065,s*.39,1.28,.47,s*.57,.93,.38,s*.44,.55,.82);
            }
            if(!stag&&!fox)for(int i=0;i<4;i++){
                double z=.6-i*.28;
                path(0,-.029,s*.2,1.35,z,s*.42,1.06,z-.09,s*.31,.87,z+.04);
            }
            int leg=s<0?2:3;
            path(leg,.069,s*.28,1.25,.45,s*.42,.86,.25,s*.4,.46,.86,s*.4,.37,1.21);
            path(leg+2,.061,s*.27,1.22,-.66,s*.37,.69,-.58,s*.39,.54,-1.15,s*.34,.26,-1.4);
            if(!stag&&!fox)for(int j=0;j<3;j++)path(leg,-.023,s*(.3+.09*j),.46,.98,
                    s*(.31+.09*j),.39,1.22,s*(.31+.09*j),.23,1.33);
        }
        for(int i=fox?-4:0;i<=(fox?4:0);i++){
            double a=i*.345,h=fox?1.95-abs(i)*.22:1.15;
            path(fox?10+i:6,fox?.085:.042,0,1.13,-.72,a*.44,1,-1.34,a*.83,h,-1.95,
                    a,h+.29,-2.48,a*.84+.26,h+.68,-2.9);
        }
    }
    private void turtle(){
        for(int s:new int[]{-1,1}){
            path(0,.08,0,.72,1,s*.78,.64,.64,s*.97,.58,-.14,s*.63,.58,-.82,0,.8,-1.33);
            path(1,.061,0,.61,1.57,s*.23,.81,1.31,s*.2,.72,.86);
            path(1,-.038,s*.13,.75,1.45,s*.2,.79,1.35,s*.22,.77,1.26);
            for(int k=0;k<3;k++){
                double z=.68-k*.61;
                path(0,.044,0,1.28-.14*abs(k-1),z,s*.48,1.08,z-.14,s*.82,.75,z-.12);
            }
            for(int f:new int[]{-1,1})
                path(0,.065,s*.47,.65,f*.56,s*.93,.34,f*.72,s*1.16,.12,f*.49,s*1.43,.2,f*.16);
        }
        path(0,-.036,0,.73,1.07,0,1.26,.18,0,1.19,-.54,0,.8,-1.33);
    }
    private void mantis(){
        path(0,.071,0,1.94,.62,0,1.18,.13,0,.91,-.64,0,1.22,-1.57);
        for(int s:new int[]{-1,1}){
            int claw=s<0?1:2;
            path(0,.047,0,1.72,.81,s*.29,1.98,.62,s*.08,1.93,.4);
            path(0,-.045,s*.11,1.87,.72,s*.27,1.98,.66,s*.28,1.95,.54);
            path(0,.018,s*.12,1.91,.57,s*.26,2.37,.72,s*.61,2.53,1.22);
            path(claw,.085,s*.27,1.65,.3,s*.84,1.17,.68,s*1.06,2.06,1.04,s*.83,2.52,1.35);
            path(claw,-.045,s*.84,2.49,1.34,s*.69,1.98,1.72,s*.52,1.24,1.86);
            for(int i=0;i<2;i++)path(0,.038,0,1.16,-i*.51,s*.85,1.42,-.58*i,s*1.14,.29,-.86*i-.27);
        }
    }
    private void luna(){
        path(0,-.043,0,1.4,.54,0,1.36,0,0,1.2,-.69);
        for(int s:new int[]{-1,1}){
            int wing=s<0?1:2;
            path(0,.018,0,1.42,.48,s*.21,1.74,.76,s*.54,1.75,.89);
            path(wing,.072,0,1.36,.24,s*.73,2.12,.42,s*1.71,2.42,.06,s*1.44,1.54,-.14,s*.43,1.35,0);
            path(wing,.061,0,1.32,0,s*1.28,1.27,-.16,s*1.18,.68,-.41,s*.68,.69,-.79,s*1.13,.54,-1.94);
            for(int k=0;k<2;k++){
                double y=k==0?1.82:1;
                path(wing,-.024,s*.42,1.33,0,s*.72,y+.12,.07,s*1.14,y,.04,s*.89,y-.15,0,s*.75,y-.04,.02);
            }
        }
    }
}
