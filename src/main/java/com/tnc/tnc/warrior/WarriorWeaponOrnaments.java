package com.tnc.tnc.warrior;

import java.util.ArrayList;
import java.util.List;

/** Animated, weapon-local cuboids, in model pixels. Shared with offline previews. */
public final class WarriorWeaponOrnaments {
    public record Box(double x,double y,double z,double w,double h,double d,int color) {}
    private WarriorWeaponOrnaments() {}
    public static List<Box> build(String id,double ticks,boolean active) {
        return build(id,ticks,active,active?1:0);
    }
    public static List<Box> build(String id,double ticks,boolean active,double draw) {
        draw=Math.max(0,Math.min(1,draw));
        var out=new ArrayList<Box>();
        double t=ticks*.035, spread=active?1.35:1;
        switch(id) {
            case "skyfall_executioner", "frostgrave_wither_jian", "maledictus_blood_dao" -> {
                // Follow the inlaid stones and the curved cutting edge in the relic OBJ.
                boolean blood=id.equals("maledictus_blood_dao"), ice=id.equals("frostgrave_wither_jian");
                int colour=blood?0xFF4357:ice?0x9DEAFF:0x77FFD9;
                for(int face:new int[]{-1,1})for(int i=0;i<9;i++) {
                    double u=(i/9.+ticks*.012)%1;
                    double x=blood?6.7+4.6*Math.pow(u,4):7;
                    double w=(.08+.21*Math.sin(Math.PI*u))*spread;
                    box(out,x,.5+face*(ice?.58:.7),7+14*u,w,.13,w*2,colour);
                }
            }
            case "ignis_solar_maul","netherite_core_hammer" -> {
                boolean solar=id.equals("ignis_solar_maul");
                for(int face:new int[]{-1,1})for(int i=0;i<(solar?12:8);i++) {
                    double a=face*t+i*Math.PI/(solar?6:4);
                    double r=(solar?2.7:1.55)+.16*spread*Math.sin(3*t);
                    box(out,7+r*Math.cos(a),.5+face*(solar?2.04:2.45),
                            (solar?13.75:13.9)+r*Math.sin(a),.25,.18,.25,solar?0xFFE593:0xFF642D);
                }
            }
            case "leviathan_tide_spear","ender_guardian_void_halberd","ancient_remnant_bone_scythe" -> {
                boolean tide=id.equals("leviathan_tide_spear"), bone=id.equals("ancient_remnant_bone_scythe");
                for(int side:new int[]{-1,1})for(int i=0;i<14;i++) {
                    double u=i/13., a=t*3-5*u;
                    double x=bone?7-10.6*u:7+side*(tide?2.1:3.45)*Math.sin(u*Math.PI);
                    double y=.5+(bone?side*.84:spread*.9*Math.cos(a));
                    double z=bone?16.1-10*u*u:12+10*u;
                    double w=.18+.09*Math.sin(a);
                    box(out,x,y,z,w,w,w*1.7,bone?0xFFE6B7:tide?0x61F6EF:0xC384FF);
                }
            }
            case "ashwood_jian","yue_bronze_jian","han_iron_jian","ring_pommel_dao" -> {
                boolean wood=id.equals("ashwood_jian"), jade=id.equals("yue_bronze_jian");
                boolean ring=id.equals("ring_pommel_dao");
                int metal=wood?0x93603A:jade?0xBD8841:ring?0xE5A344:0x92ABBD;
                int enamel=wood?0xC69559:jade?0x127268:ring?0x952D24:0x233554;
                if(ring) {
                    for(int i=0;i<24;i++) {
                        double a=i*Math.PI/12;
                        box(out,7+.93*Math.cos(a),.5,-1.54+.93*Math.sin(a),.29,.62,.29,i%6==0?enamel:metal);
                    }
                } else for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*(wood?.56:jade?.89:.69);
                    for(int side=-1;side<=1;side+=2)for(int j=0;j<5;j++) {
                        double x=7+side*(.29+j*.37), z=4.23+(wood?0:jade?.049:-.044)*j*j;
                        box(out,x,y,z,.43,.24,.93-.12*j,metal);
                        box(out,x,y+face*.14,z,.32,.12,.48-.07*j,enamel);
                    }
                    if(!wood)for(int j=0;j<9;j++) {
                        double w=.23+.18*Math.cos(j*Math.PI/2);
                        box(out,7,.5+face*.49,5.16+j*.91,w,.22,.61,j%2==0?metal:enamel);
                    }
                    box(out,7,y+face*.18,4.26,.6,.24,.78,wood?enamel:jade?0x9CFFDC:0x9FE8FF);
                }
                tassel(out,7,.5,ring?-2.41:-.82,wood?1.45:2.76,t,wood?0x98512A:ring?0xBE3023:enamel);
            }
            case "mythic_zhulong" -> {
                // A solar eye opens between paired flame-shaped brows.
                for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*.49;
                    box(out,7,y,5.84,2.63,.28,1.31,0x331627);
                    for(int side=-1;side<=1;side+=2)for(int i=-6;i<=6;i++) {
                        double u=i/6., z=5.84+side*(.23+.62*(1-u*u));
                        box(out,7+i*.24,y+face*.19,z,.31,.22,.26,i%3==0?0xFFD477:0xD05828);
                    }
                    double open=active?1:.25+.75*Math.pow(Math.sin(t*1.4),2);
                    box(out,7,y+face*.24,5.84,.91,.29,open,0xFF752C);
                    box(out,7,y+face*.44,5.84,.24,.18,open*.95,0xFFF394);
                    for(int side=-1;side<=1;side+=2)for(int i=0;i<8;i++)
                        box(out,7+side*(1.26+i*.29),y,5.8+i*i*.047,.39,.31,.83-.08*i,i<5?0x9E3023:0xFFD477);
                }
            }
            case "ironwood_mallet" -> {
                for(int side=-1;side<=1;side+=2) {
                    double x=7.5+side*3.16;
                    box(out,x,.5,11.16,.57,3.67,3.96,0x43404A);
                    for(int face=-1;face<=1;face+=2)for(int j=-1;j<=1;j++)
                        box(out,x,.5+face*1.85,11.16+1.22*j,.31,.14,.31,0xC88E55);
                }
                tassel(out,7.5,.5,-3.32,1.48,t,0x885436);
            }
            case "iron_jian_mace" -> {
                collar(out,7,4.5,2.05);
                for(int i=0;i<4;i++)for(int j=0;j<14;j++) {
                    double a=i*Math.PI/2, r=.76-j*.023;
                    box(out,7+r*Math.cos(a),.5+r*Math.sin(a),5.18+j*.67,.19,.19,.58,
                            j%4==0?0xDDA858:0x8093AE);
                }
                tassel(out,7,.5,-.81,2.16,t,0x455E91);
            }
            case "mythic_thunder" -> {
                // Three interlocking arcs around the suspended thunder pearl.
                for(int i=0;i<3;i++)for(int j=0;j<32;j++) {
                    double a=j*Math.PI/16+t*(i+1), axis=t+i*Math.PI/3;
                    double r=2.54+.19*i;
                    box(out,7.5+r*Math.cos(a),.5+r*Math.sin(a)*Math.sin(axis),
                            13.24+r*Math.sin(a)*Math.cos(axis),.32,.32,.32,j%4==0?0x77E5FF:0x9A713F);
                }
                box(out,7.5,.5,16.58+.26*Math.sin(3*t),.92,.92,.92,0x77E5FF);
            }
            case "hammer","stone_anvil_maul","greatsword" -> {
                // Legacy handheld models run diagonally across the XY plane.
                boolean sword=id.equals("greatsword"), stone=id.equals("stone_anvil_maul");
                double x=sword?5.85:10.5, y=sword?5.41:10.4;
                for(int face=-1;face<=1;face+=2) {
                    double z=8+face*(sword?.58:1.35);
                    for(int i=0;i<20;i++) {
                        double a=i*Math.PI/10+t, r=sword?.97:stone?1.58:1.24;
                        box(out,x+r*Math.cos(a),y+r*Math.sin(a),z,.33,.33,.22,
                                i%5==0?0xFFE297:stone?0x9E5230:0xAD915C);
                    }
                    box(out,x,y,z,.84,.84,.38,stone?0xFF6223:sword?0x8C2236:0x6993B5);
                    if(sword)for(int i=0;i<9;i++)box(out,7+i*.49,6.61+i*.49,z,.3,.3,.19,i%2==0?0xD5A759:0x693844);
                }
            }
            case "bronze_greatsword","bronze_spear" -> {
                boolean spear=id.equals("bronze_spear");
                double y=spear?14.9:3.36;
                for(int face=-1;face<=1;face+=2) {
                    double z=8+face*1.02;
                    for(int side=-1;side<=1;side+=2)for(int j=0;j<9;j++) {
                        double x=8+side*(.38+j*(spear?.21:.42)), h=y+.032*j*j;
                        box(out,x,h,z,.48,1.46-.11*j,.31,0x956430);
                        box(out,x,h,z+face*.21,.29,.82-.058*j,.17,0x318477);
                    }
                    for(int j=0;j<12;j++) {
                        double u=(j*.083333333+t*.17)%1;
                        box(out,8,y+1+u*(spear?11:19),z,.28,.77,.18,j%3==0?0x9CFFDC:0xCAA461);
                    }
                }
            }
            case "militia_spear","bronze_ge_halberd","field_scythe" -> {
                boolean ge=id.equals("bronze_ge_halberd"), straw=id.equals("field_scythe");
                double z=ge?11.6:straw?10.68:12.85;
                collar(out,7,z,ge?1.29:1.04);
                for(int i=0;i<22;i++) {
                    double a=i*Math.PI/4;
                    box(out,7+.53*Math.cos(a),.5+.53*Math.sin(a),z-.41-i*.089,.41,.41,.23,
                            ge?0x3D7862:straw?0xC49B57:0x805139);
                }
                tassel(out,7.62,.5,z-.12,ge?2.94:2.42,t,ge?0x398671:straw?0xD49D36:0xA2472F);
                if(straw)for(int i=0;i<9;i++)
                    box(out,7.85+i*.14,.5,11.24+i*.31,.44,.26,.42,i%2==0?0xD39139:0xFAD884);
                if(ge)for(int i=0;i<8;i++)
                    box(out,6.26-i*.44,1.21,12.64,.26,.18,.48,i%2==0?0xDFA756:0x236857);
            }
            case "single_crescent_halberd","iron_crescent_scythe" -> {
                boolean scythe=id.equals("iron_crescent_scythe");
                double z=scythe?12.67:14.12;
                collar(out,7,z-2.06,1.37);
                for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*.87;
                    for(int i=-12;i<=12;i++) {
                        double a=i*.158;
                        box(out,7+(scythe?-1:1)*1.24*Math.cos(a),y,z+1.54*Math.sin(a),.39-.02*Math.abs(i),
                                .28,.28,i%4==0?0xFFE297:scythe?0x9BAFC5:0xD49544);
                    }
                    double a=t*2;
                    box(out,7+.56*Math.cos(a),y,z+.56*Math.sin(a),.43,.42,.43,scythe?0x9FE8FF:0xFFF394);
                }
            }
            case "spear" -> {
                for(int sign=-1;sign<=1;sign+=2)for(int i=0;i<32;i++) {
                    double u=i/31., a=t*2+u*6;
                    double r=sign*(.68+1.33*Math.sin(Math.PI*u));
                    box(out,8+r*Math.cos(a),8+r*Math.sin(a),7+u*10,.31,.31,.41,i%5==0?0x9CFFDC:0x4E9F94);
                }
            }
            case "coiled_dragon_spear" -> {
                collar(out,7,13.67,1.57);
                for(int i=0;i<58;i++) {
                    double u=i/57., a=t+u*15, r=.73+.56*u;
                    double x=7+r*Math.cos(a), y=.5+r*Math.sin(a), z=6.5+u*9.7;
                    box(out,x,y,z,.32+.17*u,.32+.17*u,.39,i%4==0?0x975420:0xE9AC3A);
                    if(i%2==0)box(out,x+.24*Math.cos(a),y+.24*Math.sin(a),z,.21,.21,.27,0xFFE297);
                    if(i==57) {
                        box(out,x,y,z,.98,.94,1.16,0xBF7720);
                        for(int side=-1;side<=1;side+=2) {
                            box(out,x+side*.39,y,z+.36,.27,1.02,.24,0x9CFFDC);
                            box(out,x+side*.55,y,z-.63,.21,.31,1.14,0xFFDF81);
                        }
                        box(out,x,y,z+.78,.61,.69,.62,0xFFE297);
                    }
                }
            }
            case "cloudridge_jian", "willow_leaf_dao" -> {
                boolean cloud=id.equals("cloudridge_jian");
                double z=cloud?4.55:4.15;
                for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*.86;
                    for(int side=-1;side<=1;side+=2) {
                        for(int i=0;i<7;i++) {
                            double x=7+side*(.5+.36*i);
                            double rise=cloud?.043*i*i:side*.23*i;
                            box(out,x,y,z+rise,.51,.31,1.12-.12*i,cloud?0x315872:0x235347);
                            box(out,x,y+face*.17,z+rise-.49+.058*i,.46,.14,.15,0xE3B665);
                            if(cloud && i%2==0)box(out,x,y,z+rise+.62,.29,.24,.68,0xC0F2FA);
                        }
                    }
                    box(out,7,y,z,.96,.43,1.35,0xAD793C);
                    box(out,7,y+face*.29,z,.55,.24,.85,cloud?0x9FE8FF:0x9CFFDC);
                }
                // Silk cord and three overlapping feathers on the pommel.
                for(int i=0;i<12;i++) {
                    double u=i/11., x=7+u*.72*Math.sin(t*2-3*u);
                    box(out,x,.5,-.67-.25*i,.19,.19,.29,i==5?0xFFE297:0xA54432);
                    if(i>5)for(int side=-1;side<=1;side+=2)
                        box(out,x+side*(i-5)*.095,.5,-.67-.25*i,.16,.16,.31,cloud?0x70BFD2:0x71AE75);
                }
            }
            case "red_tassel_spear" -> {
                collar(out,7,11.64,1.34);
                for(int i=0;i<10;i++) {
                    double a=i*Math.PI/5;
                    for(int j=0;j<9;j++) {
                        double u=j/8., r=.56+u*(active?1.21:.71), w=.29-.14*u;
                        double x=7+r*Math.cos(a)+u*.57*Math.sin(t*3+a-u*3);
                        double y=.52+r*Math.sin(a)+u*.35*Math.cos(t*3-u*4);
                        box(out,x,y,11.22-u*(3.1+.59*Math.cos(a*3)),w,w,.5,
                                j==8 && i%2==0?0xFFD477:i%3==0?0xFF6334:i%3==1?0x9A1930:0xDE3023);
                    }
                }
            }
            case "silver_hook_spear" -> {
                collar(out,7,12.3,1.27);
                for(int side=-1;side<=1;side+=2) {
                    double x=7;
                    for(int j=0;j<13;j++) {
                        double u=j/12.;
                        x=7+side*(.65+.59*Math.sin(u*Math.PI)+.4*u*Math.cos(t*2+side));
                        box(out,x,.5,12.12-j*.29,j%2==0?.32:.12,j%2==0?.12:.32,.38,
                                j%2==0?0xDCEAF4:0x738DAA);
                    }
                    crystal(out,x,.5,7.54,0x9FE8FF);
                }
            }
            case "fangtian_ji", "black_iron_halberd" -> {
                boolean dark=id.equals("black_iron_halberd");
                int gold=dark?0xA190D0:0xFFC465;
                collar(out,7,11.6,1.55);
                for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*.91;
                    for(int side=-1;side<=1;side+=2) {
                        for(int i=0;i<8;i++) {
                            double x=7+side*(.47+i*(dark?.47:.32)), z=12.15+i*i*.042;
                            box(out,x,y,z,dark?.55:.41,.37,.84-.058*i,dark?0x362C55:0x8A2522);
                            box(out,x,y+face*.2,z+.32-i*.027,dark?.56:.45,.16,.22,gold);
                            if(i%2==1)box(out,x,y,z-.54,.21,.22,.78,gold);
                        }
                    }
                    for(int i=0;i<16;i++) {
                        double a=i*Math.PI/8+t;
                        box(out,7+.84*Math.cos(a),y,13.68+1.13*Math.sin(a),.26,.24,.32,i%4==0?0xFFE297:gold);
                    }
                    box(out,7,y,13.68,.69,.52,1.05,dark?0xD5BDFF:0xFF5729);
                }
            }
            case "white_bone_scythe", "eclipse_scythe" -> {
                boolean bone=id.equals("white_bone_scythe");
                collar(out,7,10.65,1.36);
                for(int face=-1;face<=1;face+=2) {
                    double y=.5+face*.99;
                    if(bone) {
                        box(out,7,y,13.64,2.41,.48,1.83,0xD8C9A6);
                        box(out,7,y,14.63,1.76,.41,.44,0xF2E6CA);
                        for(int side=-1;side<=1;side+=2) {
                            box(out,7+side*.61,y+face*.31,13.52,.74,.22,.67,0x1A2030);
                            double iris=.29+.08*Math.sin(t*3);
                            box(out,7+side*.61,y+face*.47,13.49,iris,.14,iris,0x9CFFDC);
                            for(int j=0;j<6;j++)
                                box(out,7+side*(1.04+j*.21),y,14.02+j*j*.077,.44-j*.05,.39,.74,0xD3BF9C);
                        }
                        for(int j=-2;j<=2;j++)
                            box(out,7+j*.34,y,12.47,.27,.45,.89-.11*Math.abs(j),0xF5E5C2);
                    } else {
                        box(out,7,y,13.5,1.63,.38,1.63,0x29162F);
                        for(int j=0;j<32;j++) {
                            double a=j*Math.PI/16+t, r=1.65+.11*Math.sin(t*2);
                            box(out,7+r*Math.cos(a),y,13.5+r*Math.sin(a),.36,.28,.36,
                                    j%8==0?0xFF82B8:j<23?0xB03460:0x594469);
                        }
                        for(int j=-3;j<=3;j++)
                            box(out,7+j*.22,y+face*.31,13.5,.22,.19,.79-.2*Math.abs(j),j==0?0xFFF394:0xFF4482);
                    }
                }
            }
            case "monk_spade", "ring_flange_hammer" -> {
                boolean monk=id.equals("monk_spade");
                double x=monk?7:7.5, z=monk?12.6:14.8;
                collar(out,x,monk?11.45:10.8,1.44);
                for(int ring=-1;ring<=1;ring+=2)for(int i=0;i<32;i++) {
                    double a=i*Math.PI/16+t*ring;
                    double r=monk?.93:3.04;
                    double X=monk?x+ring*1.4+r*Math.cos(a):x+r*Math.cos(a);
                    double y=monk?.52+.32*Math.sin(a+t):.5+ring*1.42*Math.sin(a);
                    double Z=monk?z+r*Math.sin(a):z+ring*.68+1.42*Math.sin(a);
                    double w=i%8==0?.44:monk?.19:.31;
                    box(out,X,y,Z,w,w,w,i%8==0?(monk?0xFFE297:0xD5BDFF):monk?0xD48B34:0x705898);
                }
            }
            case "dragon_sword" -> {
                dragon(out,ticks,7,6,13,0,true);
            }
            case "mythic_yinglong" -> dragon(out,ticks,7,8,14,0,false);
            case "mythic_sumeru" -> {
                for(int i=0;i<9;i++) {
                    double a=t+i*Math.PI*2/9, w=.54+.21*Math.sin(i*7);
                    double x=7.2+3.1*Math.cos(a), y=.5+1.55*Math.sin(a), z=10+3*Math.sin(a*2-t);
                    box(out,x,y,z,w,w,w*1.5,0x554B56);
                    box(out,x,y,z+w*.56,w*1.04,w*1.04,.14,0xFFD477);
                }
            }
            case "mythic_solar_bow" -> {
                for(int i=0;i<36;i++) {
                    double a=t+i*Math.PI/18, r=(i%3==0?2.45:2.1)*(1+.35*draw);
                    box(out,8+r*Math.cos(a),8+r*Math.sin(a),8+.48*Math.sin(a*3-t),.32,.32,
                            i%3==0?.88:.28,i%3==0?0xFFD477:0xC87528);
                }
            }
            case "thunder_bronze_hammer" -> {
                // Mirrored bronze beast masks. Recess the eyes between brow and cheek.
                for(int side:new int[]{-1,1}) {
                    double y=.5+side*2.18;
                    box(out,7.5,y,13,3.74,.34,3.18,0x413443);
                    box(out,7.5,y+side*.29,12.77,.63,.52,2.28,0xB57935);
                    box(out,7.5,y+side*.58,12.47,1.31,.33,.58,0xF2B957);
                    box(out,7.5,y+side*.44,14.18,.53,.36,.67,0x77E5FF);
                    for(int sign:new int[]{-1,1}) {
                        box(out,7.5+sign*.86,y+side*.29,13.18,.82,.24,.29,0x77E5FF);
                        box(out,7.5+sign*.93,y+side*.36,12.64,1.04,.43,.4,0x815439);
                        box(out,7.5+sign*.94,y+side*.41,12.06,.28,.29,.84,0xFFDF98);
                        for(int j=0;j<6;j++) {
                            double x=7.5+sign*(.56+j*.39);
                            box(out,x,y+side*.35,13.43+j*.19,.54,.48,.38,j%2==0?0xCD8B38:0xFFCE70);
                            box(out,x+sign*1.18,y,14.05+j*.39,.66-.08*j,.53, .54,j<4?0x976037:0xFFE5A2);
                        }
                        for(int j=0;j<4;j++) {
                            double x=7.5+sign*(2.22+j*.62);
                            box(out,x,y,12.7+.25*j,.54,.28,2.4-.18*j,0x694934);
                            box(out,x,y+side*.17,12.65+.25*j,.18,.15,1.81-.18*j,0xDEA952);
                        }
                    }
                }
                double a=t*2;
                box(out,7.5+.32*Math.cos(a),.5+.32*Math.sin(a),16.92+.2*Math.sin(a),.68,.68,.68,0x77E5FF);
            }
            case "frost_katana" -> {
                for(int i=0;i<6;i++) {
                    double a=t+i*Math.PI/3,z=8+i*1.7,x=7.7+Math.cos(a)*1.1*spread,y=.3+Math.sin(a)*1.1*spread;
                    crystal(out,x,y,z,0x9FE8FF);
                }
            }
            case "star_rapier" -> {
                for(int ring=0;ring<2;ring++)for(int i=0;i<16;i++) {
                    double a=(ring==0?t:-t)+i*Math.PI/8,r=(i%4==0?1.15:.75)*spread;
                    box(out,7.3+Math.cos(a)*r,.3+Math.sin(a)*r,6+ring*8,.2,.2,i%4==0?.55:.22,
                            i%4==0?0xFFE9A0:0xB99954);
                }
            }
            case "qimei_staff" -> {
                // Two gilt ferrules and a lotus opening around the upper cap.
                for(double z:new double[]{-8.6,15.7}) {
                    box(out,7,.62,z,1.44,1.44,1.24,0x733C27);
                    for(int side:new int[]{-1,1})
                        box(out,7,.62,z+side*.55,1.56,1.56,.2,0xF1BF66);
                }
                double bloom=.36+.18*Math.sin(t*2)+(active?.56:0);
                for(int petal=0;petal<8;petal++) {
                    double a=petal*Math.PI/4;
                    for(int j=0;j<5;j++) {
                        double r=.7+j*bloom*.32, w=.48-.075*Math.abs(j-2);
                        box(out,7+r*Math.cos(a),.62+r*Math.sin(a),15.7+j*.34,w,w,.43,
                                j==4?0xFFE297:petal%2==0?0xCE8234:0xA7582D);
                    }
                }
                box(out,7,.62,17.66+.16*Math.sin(t*2),.68,.68,.68,0xFFF394);
                // Sandalwood, amber spacers and a larger guru bead on a tilted strand.
                for(int i=0;i<18;i++) {
                    double a=t+i*Math.PI/9, r=1.75*spread;
                    double x=7+r*Math.cos(a), y=.62+r*Math.sin(a), z=12+.8*Math.sin(a+t*.3);
                    double w=i==0?.69:.45;
                    box(out,x,y,z,w,w,w,i==0?0xF7BE53:i%3==0?0xC38742:0x623121);
                    box(out,x,y,z+w*.48,w*.65,w*.65,.09,0xE6B776);
                    if(i==0)for(int j=-1;j<=1;j++)
                        box(out,x+.14*j,y,z-.8,.11,.14,.95-.13*Math.abs(j),0xBE3524);
                }
            }
            case "crescent_guandao" -> {
                // Raised jade dragon mask, paired swept horns and gold-edged scales.
                for(int side:new int[]{-1,1}) {
                    double y=.52+side*.88;
                    box(out,7,y,12.3,1.64,.36,1.55,0x13514C);
                    box(out,7,y+side*.21,13,.84,.27,.75,0xDCAA57);
                    for(int sign:new int[]{-1,1}) {
                        box(out,7+sign*.43,y+side*.22,12.48,.31,.16,.19,0x9CFFDC);
                        for(int j=0;j<6;j++) {
                            box(out,7+sign*(.55+j*.17),y,12.24-j*.23,.34-j*.035,.3,.35,
                                    j<2?0xA47132:0xFFDA85);
                        }
                    }
                    for(int i=0;i<10;i++) {
                        double u=i/9.;
                        double ridge=7.48+.37*Math.sin(4*u)-2.24*Math.pow(u,5);
                        box(out,ridge,.52+side*.47,13.55+i*.87,.32-.17*u,.14,.88,
                                i%3==0?0xDBA74E:0x246B60);
                    }
                }
                dragon(out,ticks,7,9,13.5,-1.85,false);
            }
            case "crimson_warblade" -> {
                for(int sign:new int[]{-1,1})for(int i=0;i<9;i++) {
                    double x=7.2+sign*(.68+i*.31), z=5.7+i*i*.027;
                    box(out,x,.5,z,.38,1.48-i*.09,1.1-.075*i,0x67252A);
                    box(out,x,.5,z+.54-i*.036,.36,1.51-i*.09,.19,0xFFB853);
                }
                for(int i=0;i<4;i++) {
                    double z=8+i*3,y=1.45+Math.sin(t+i)*.15*spread;
                    seal(out,7,y,z,0xAD5740,0xFFB16A);
                }
            }
            case "doom_scythe" -> {
                for(int side:new int[]{-1,1})for(int i=0;i<12;i++) {
                    double a=t*.5+i*.18,x=7.5+side*(1+Math.sin(a)*.25),y=.5+Math.cos(a)*.8;
                    // Alternating link planes create a recognisable articulated chain.
                    box(out,x,y,12-i*.38,i%2==0?.38:.14,i%2==0?.14:.38,.22,0xB897DE);
                }
                for(int i=0;i<3;i++)crystal(out,6.8+i*.45,2+Math.sin(t+i)*.15,13.3,0xC98BFF);
            }
            case "earthshaker_hammer" -> {
                for(int s:new int[]{-1,1})for(int i=0;i<4;i++) {
                    double y=3.85+Math.sin(t+i*.4)*.12*spread;
                    box(out,6+i*.9,y,13+s*.7,.65,.25,.5,0xAD874F);
                    box(out,6+i*.9,y+.17,13+s*.7,.25,.15,.25,0xFFD98A);
                }
            }
            case "sky_halberd" -> {
                for(int s:new int[]{-1,1})for(int i=0;i<12;i++) {
                    double z=10+i*.55,x=7.3+s*(.9+Math.sin(i*.23+t)*.35)*spread;
                    box(out,x,.5+Math.cos(i*.23+t)*.8,z,.3,.22,.65,i%3==0?0xC2F1FF:0x79B6CC);
                }
            }
            case "bow", "laminated_horn_bow", "moon_bow", "storm_bow", "ember_bow" -> {
                int color=id.equals("laminated_horn_bow")?0xD4A764:id.equals("ember_bow")?0xFFAE66:id.equals("moon_bow")?0xD5BDFF:0x9FE8FF;
                // Centred on the arrow rest, aligned with the bow's own model axes.
                for(int i=0;i<12;i++) {
                    double a=t+i*Math.PI/6,r=1.15+.55*draw;
                    box(out,8+Math.cos(a)*r,8+Math.sin(a)*r,8,.22,.22,.32,color);
                }
            }
            default -> {}
        }
        if(draw>0 && (id.equals("bow") || id.endsWith("_bow")) && !out.isEmpty()) {
            int color=switch(id) {
                case "moon_bow" -> 0xD5BDFF;
                case "ember_bow" -> 0xFFAE66;
                case "mythic_solar_bow","laminated_horn_bow" -> 0xFFD477;
                default -> 0x9FE8FF;
            };
            int rays=id.equals("mythic_solar_bow")?8:id.equals("bow")?2:4;
            for(int i=0;i<rays;i++)for(int j=0;j<8;j++) {
                double u=j/7., a=i*2*Math.PI/rays-t*2+u*1.3;
                double r=(1-u)*2.6+.22+(1-draw)*.95;
                double w=(.13+.13*u)*draw;
                box(out,8+r*Math.cos(a),8+r*Math.sin(a),8+u*4*draw,w,w,.48*draw,color);
            }
        }
        return out;
    }
    // The head leads the coil. Sample the same curve with a delay for each vertebra.
    private static void dragon(List<Box> out,double ticks,double cx,double start,double length,double bend,boolean ruby) {
        double phase=ticks%(ruby?86:140);
        for(int i=0;i<40;i++) {
            double u=(phase-i*.58)/55;
            if(u<=0 || u>=1)continue;
            double a=u*10.6+.3, r=(ruby?1.48:2.1)+1.25*Math.sin(Math.PI*u);
            double x=cx+bend*u*u+r*Math.cos(a), y=.52+r*.78*Math.sin(a), z=start+length*u;
            double w=(.92-.018*i)*Math.min(1,Math.min(u,1-u)*12);
            if(w<.045)continue;
            int scale=ruby?0x9F3549:0x08776D, jade=ruby?0xF48A62:0x52DBB4;
            box(out,x,y,z,w,w,w,i%4==0?jade:scale);
            if(i%3==0)box(out,x+w*.49*Math.cos(a),y+w*.49*Math.sin(a),z,w*.48,w*.5,w*.78,
                    i%6==0?0xFFE297:jade);
            if(i!=0)continue;
            box(out,x,y,z,w*1.94,w*1.52,w*1.73,scale);
            box(out,x,y,z+w*1.06,w*1.22,w*1.05,w*.96,jade);
            box(out,x,y,z+w*1.57,w*1.34,w*1.12,w*.29,0x174040);
            box(out,x,y,z+w*2.36,w*.56,w*.56,w*.56,0xFFF394);
            for(int sign:new int[]{-1,1}) {
                double side=sign*w;
                box(out,x+side*.81,y,z+w*.58,w*.45,w*1.63,w*.28,0xFFF394);
                box(out,x+side*.96,y,z+w*.26,w*.66,w*1.65,w*.23,0xD69939);
                box(out,x+side*.39,y,z+w*1.74,w*.19,w*.85,w*.28,0xFFF2CC);
                for(int j=0;j<5;j++) {
                    double size=w*(.34-.04*j);
                    box(out,x+side*(.68+.21*j),y,z-w*(.67+.33*j),size,w*.49,w*.46,0xFFD477);
                    box(out,x+side*(1+.18*j),y,z-w*(.09+.22*j),w*.34,w*.65,w*.46,j%2==0?jade:scale);
                }
                box(out,x+side*1.48,y,z-w*1.22,w*.73,w*.25,w*.18,0xFFE297);
                for(int j=0;j<8;j++) {
                    double h=j*.38;
                    box(out,x+side*(.6+h),y+.14*Math.sin(h+ticks*.12),z+w*(1.32-.52*h+.31*Math.sin(h*2+ticks*.1)),
                            w*.42,w*.13,w*.17,0xFFE9AD);
                }
            }
        }
    }

    private static void tassel(List<Box> out,double x,double y,double z,double length,double t,int color) {
        box(out,x,y,z,.48,.48,.42,0xC58B48);
        for(int strand=-1;strand<=1;strand++)for(int j=1;j<=10;j++) {
            double u=j*.1, sway=.45*Math.sin(t*2.7-u*3);
            box(out,x+u*(sway+strand*.29),y+.18*u*Math.cos(t*2+strand),z-length*u,
                    .17,.17,length*.12,j==8?0xD8AC67:color);
        }
    }

    private static void collar(List<Box> out,double x,double z,double width) {
        box(out,x,.5,z,width,width,.9,0x54383A);
        for(int s=-1;s<=1;s+=2)
            box(out,x,.5,z+s*.38,width+.14,width+.14,.18,0xD9A153);
    }

    private static void box(List<Box> out,double x,double y,double z,double w,double h,double d,int c) {
        out.add(new Box(x-w/2,y-h/2,z-d/2,w,h,d,c));
    }
    private static void crystal(List<Box> out,double x,double y,double z,int c) {
        for(int j=0;j<5;j++) {double w=.16+(2-Math.abs(j-2))*.15;box(out,x,y,z+j*.2,w,w,.2,c);}
        box(out,x-.18,y-.18,z+.3,.18,.18,.35,0x5B7F99);
    }
    private static void seal(List<Box> out,double x,double y,double z,int c,int core) {
        for(int s:new int[]{-1,1})for(int i=-2;i<=2;i++) {
            box(out,x+i*.22,y,z+s*.55,.2,.16,.2,c);
            box(out,x+s*.55,y,z+i*.22,.2,.16,.2,c);
        }
        box(out,x,y+.08,z,.28,.18,.48,core);
    }
}
