package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;
import com.tnc.tnc.warrior.WarriorLineMotifs.Model;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import net.minecraft.world.phys.Vec3;

/** Group 0 is the spine, 1 the neck, 2-5 the legs, and 6 onward the individual tails. */
final class WarriorForestMotifs {
    private static final int GOLD = 0xFFD079, IVORY = 0xFFF4DA, INK = 0x20233B;
    private final Builder mesh = new Builder();
    private final boolean stag, fox;
    private final int coat, shadow, light;

    private WarriorForestMotifs(Motif kind) {
        stag = kind == Motif.STAG;
        fox = kind == Motif.FOX;
        coat = stag ? 0x45BBA1 : fox ? 0xB4A3F9 : 0xE7F4FF;
        shadow = stag ? 0x145066 : fox ? 0x593788 : 0x55738E;
        light = stag ? GOLD : fox ? 0xFF9ADB : 0x88E9FF;
    }

    static Model build(Motif kind) {
        var builder = new WarriorForestMotifs(kind);
        return switch (kind) {
            case PHOENIX, LUNA -> builder.wings(kind == Motif.LUNA);
            default -> builder.sculpt();
        };
    }

    private static Vec3 p(double x, double y, double z) { return new Vec3(x,y,z); }

    private void face(int g, int tint, Vec3 a, Vec3 b, Vec3 c) {
        mesh.plate(g,tint,.91,a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z);
    }

    private void line(int g, int tint, double width, Vec3 a, Vec3 b, Vec3 c) {
        mesh.curve(g,width,tint,a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z);
    }

    // Tapered volumes with a ridge perpendicular to the long axis.
    private void spindle(int g, Vec3 a, Vec3 b, double r, double h, int top, int low) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) > .91 ? p(0,0,1) : p(0,1,0)).normalize();
        Vec3 up = side.cross(axis).scale(h);
        Vec3 mid = a.lerp(b,.47);
        Vec3[] ring = {mid.add(up),mid.add(side.scale(r)),mid.subtract(up),mid.subtract(side.scale(r))};
        for (int i=0;i<4;i++) {
            Vec3 u=ring[i], v=ring[(i+1)%4];
            int color=i==0 || i==3 ? top : low;
            face(g,color,a,u,v);
            face(g,color,b,v,u);
        }
        line(g,top,.014,a,ring[0],b);
    }

    // The two wings share their hinge with the thorax. Tail streamers have
    // independent phases so their tips lag during the downward beat.
    private Model wings(boolean luna) {
        Vec3 root=p(0,1.35,0);
        if (luna) {
            spindle(0,p(0,.48,-.43),p(0,1.78,.21),.12,.12,0x749FE9,INK);
            spindle(0,p(0,1.26,0),p(0,1.71,.12),.17,.17,0x91FBFE,0x6337AB);
        } else {
            spindle(0,p(0,1.17,-.85),p(0,1.48,.84),.34,.36,0xFA5735,0xA61747);
            spindle(0,p(0,1.18,.31),p(0,1.91,.84),.22,.21,0xFF8D35,0xDC3347);
            spindle(0,p(0,1.79,.48),p(0,1.73,1.17),.21,.21,0xFF7A34,0xCF1C41);
            spindle(0,p(0,1.78,.96),p(0,1.56,1.34),.11,.105,GOLD,0xCB5030);
            for(int j=-3;j<=3;j++) {
                Vec3 base=p(0,1.24,-.51), bend=p(j*.27,.82+.057*j*j,-1.48);
                Vec3 end=p(j*.51,1.31+.23*Math.cos(j*2),-3.12+.16*j*j);
                spindle(6+j,base,bend.lerp(end,.19),.15,.11,0xF74635,0xB21257);
                spindle(6+j,base.lerp(bend,.69),end,.17,.11,j%2==0?GOLD:0xFF7634,0xE23149);
                line(6+j,GOLD,.021,base,bend,end);
            }
        }
        for(int side:new int[]{-1,1}) {
            int g=side<0?1:2;
            if (luna) {
                line(0,GOLD,.016,p(0,1.63,.16),p(side*.23,2,.23),p(side*.43,2.08,.22));
                Vec3 previous=p(side*.16,2.18,-.17);
                for(int i=0;i<18;i++) {
                    double a=i*Math.PI/17;
                    double radius=i<9?1.83:1.42;
                    double lobe=.70+.31*Math.abs(Math.cos(a*1.79-1.09));
                    Vec3 tip=p(side*(.19+radius*lobe*Math.sin(a)),1.32+1.31*Math.cos(a),
                            -.23-.37*Math.sin(a)+.09*Math.cos(3*a));
                    Vec3 u=root.lerp(previous,.81), v=root.lerp(tip,.81);
                    face(g,i%2==0?0x5450CF:0x914DDE,root,u,v);
                    face(g,0x272556,u,previous,tip);
                    face(g,0x292353,u,tip,v);
                    if (i%2==0) line(g,0x82EAFF,.012,root,v,tip);
                    line(g,0x88BFFF,.016,previous,previous.lerp(tip,.5),tip);
                    if(i==5 || i==12) {
                        Vec3 c=v.lerp(root,.24).add(0,0,.07);
                        for(int j=0;j<12;j++) {
                            double b=j*Math.PI/6, d=(j+1)*Math.PI/6;
                            Vec3 outer=c.add(.24*Math.cos(b),.26*Math.sin(b),0);
                            Vec3 next=c.add(.24*Math.cos(d),.26*Math.sin(d),0);
                            face(g,0x132E64,c,outer,next);
                            face(g,0x78FFEB,c.add(0,0,.035),outer.lerp(c,.51).add(0,0,.035),
                                    next.lerp(c,.51).add(0,0,.035));
                            mesh.path(g,.019,GOLD,outer.x,outer.y,outer.z,next.x,next.y,next.z);
                        }
                    }
                    previous=tip;
                }
                spindle(g,p(side*.61,.45,-.31),p(side*.95,-.23,-.52),.086,.073,0x7CEEFF,0x963AF0);
            } else {
                line(0,INK,.034,p(side*.13,1.81,1),p(side*.18,1.85,.86),p(side*.21,1.91,.71));
                line(0,IVORY,.016,p(side*.15,1.82,.97),p(side*.19,1.85,.86),p(side*.22,1.88,.80));
                for(int i=0;i<3;i++)
                    spindle(0,p(0,1.88,.78),p(side*(.13+i*.09),2.36-i*.115,.24-i*.17),
                            .072,.075,i==0?GOLD:0xFF4943,0xCC2849);
                Vec3 elbow=p(side*.94,1.82,.11);
                spindle(g,root,elbow.add(side*.37,.09,-.19),.34,.23,0xFFA13A,0xDF2841);
                for(int i=0;i<12;i++) {
                    double u=i/11.;
                    Vec3 start=root.lerp(elbow,.31+.76*u);
                    Vec3 tip=p(side*(.65+1.69*Math.sin(u*1.93)),.81+1.93*u,-1.11+.96*u);
                    Vec3 ridge=start.lerp(tip,.65).add(0,.13,.09);
                    spindle(g,start,tip,.16,.16,i%3==0?0xFFAC34:0xFF5136,0xAC134B);
                    spindle(g,start,ridge,.13,.12,i%2==0?GOLD:0xFF9230,0xDF2945);
                    line(g,GOLD,.014,start,ridge,tip);
                }
            }
        }
        return mesh.build();
    }

    static Vec3 flight(Motif kind, int group, Vec3 v, double t, double load, double hit) {
        boolean luna=kind==Motif.LUNA;
        if(group==1 || group==2) {
            double lag=.05*Math.abs(v.x);
            double beat=Math.sin((t-lag)*(luna?5:3)*Math.PI-1.1);
            double a=(group==1?-1:1)*(luna?.79*beat:.48*beat-.24*hit);
            double y=v.y-1.35;
            v=luna?p(v.x*Math.cos(a)-v.z*Math.sin(a),v.y,v.z*Math.cos(a)+v.x*Math.sin(a))
                    :p(v.x*Math.cos(a)-y*Math.sin(a),1.35+y*Math.cos(a)+v.x*Math.sin(a),v.z);
        } else if(group>=3) {
            double w=WarriorLineMotifs.smooth((-v.z-.51)/1.62);
            v=v.add(.23*w*Math.sin(8*t+v.z),.38*w*Math.cos(9*t+group*.61+v.z),0);
        }
        return v.add(luna?.37*Math.sin(6*t):0,.38*load-.18*hit+.13*Math.sin(10*t),hit*(luna?.52:.87));
    }

    private Model sculpt() {
        double y = stag ? 1.31 : fox ? .87 : .99;
        double girth = stag ? .33 : fox ? .30 : .46;
        Vec3 rump=p(0,y,-.76), chest=p(0,y+.04,.54);
        spindle(0,rump.add(0,0,-.22),chest.add(0,0,.36),girth,girth,coat,shadow);
        spindle(0,rump.add(0,-.24,-.04),chest.add(0,-.18,.13),girth*.81,.22,IVORY,shadow);
        Vec3 skull=p(0,stag?2.09:fox?1.27:1.36,.91);
        spindle(1,chest.add(0,-.23,-.18),skull.add(0,.12,.04),girth*.88,girth,coat,shadow);
        spindle(1,skull.add(0,.05,-.34),skull.add(0,-.09,.49),stag?.24:.38,fox?.30:.35,coat,shadow);
        Vec3 nose=skull.add(0,stag?-.25:-.13,fox?.63:.54);
        spindle(1,skull.add(0,-.12,.05),nose,stag?.14:fox?.17:.26,.14,IVORY,coat);
        spindle(1,nose.add(-.085,0,0),nose.add(.085,0,0),.066,.053,INK,INK);
        if (!fox && !stag) {
            spindle(0,p(0,.68,-.51),p(0,1.32,-.89),.35,.34,coat,shadow);
            spindle(0,p(0,.58,.27),p(0,1.51,.47),.41,.44,coat,shadow);
            spindle(1,skull.add(0,-.28,.02),skull.add(0,.34,.09),.36,.31,coat,shadow);
            for (int i=0;i<3;i++) {
                double z=.09+i*.068;
                line(1,INK,.019,skull.add(-.15,.29-i*.051,z),skull.add(0,.27-i*.051,z+.08),
                        skull.add(.15,.29-i*.051,z));
            }
        }
        for (int s : new int[]{-1,1}) {
            Vec3 eye=skull.add(s*(stag?.163:.235),.03,.24);
            spindle(1,eye.add(-s*.088,-.04,.067),eye.add(s*.12,.08,-.10),.063,.064,INK,INK);
            line(1,light,.026,eye.add(-s*.05,0,.06),eye.add(0,.028,.036),eye.add(s*.07,.063,-.02));
            Vec3 ear=skull.add(s*.16,.14,-.14);
            Vec3 tip=ear.add(s*(stag?.39:.23),fox?.57:stag?.19:.29,-.14);
            spindle(1,ear.add(0,-.10,.03),tip,.14,.14,coat,shadow);
            face(1,fox?light:GOLD,ear.add(-s*.04,0,.13),ear.add(s*.16,0,.12),tip);
            if (stag) {
                Vec3 root=skull.add(s*.12,.19,-.12);
                Vec3 fork=root.add(s*.37,.39,-.33);
                line(1,GOLD,.044,root,fork,fork.add(s*.36,.43,-.49));
                for(int i=0;i<4;i++) {
                    Vec3 base=i<2?root.lerp(fork,.46+i*.36):fork.add(s*.36,.43,-.49).lerp(fork,i==2?.71:.31);
                    Vec3 end=base.add(s*(.06+i*.02),.30+.11*(i%2),.19-.04*i);
                    spindle(1,base,end,.042,.042,IVORY,GOLD);
                    line(1,GOLD,.019,base,base.lerp(end,.5),end);
                }
                for(int i=0;i<5;i++) {
                    Vec3 spot=p(s*.28,y+.07+.06*(i%2),-.51+.19*i);
                    spindle(0,spot,spot.add(0,.07,.09),.038,.041,GOLD,IVORY);
                }
            } else {
                for(int i=0;i<3;i++) {
                    Vec3 cheek=skull.add(s*.17,.09-.10*i,.14);
                    spindle(1,cheek,cheek.add(s*(.39-.05*i),-.04-.10*i,-.31),
                            .11,.10,IVORY,fox?light:shadow);
                    line(1,IVORY,.009,nose.add(s*.09,-.04,0),nose.add(s*.32,-.03*i,-.04),
                            nose.add(s*.57,.08-.09*i,-.15));
                }
                if (!fox) {
                    for(int i=0;i<6;i++) {
                        double z=-.54+i*.18, k=1-Math.abs(z)*.88;
                        face(0,INK,p(0,y+.46*k,z),p(s*.45*k,y-.11,z+.16),p(s*.12,y+.41*k,z+.13));
                        line(0,INK,.032,p(0,y+.46*k,z),p(s*.25*k,y+.24*k,z+.05),p(s*.43*k,y,z+.14));
                    }
                    line(1,INK,.031,skull.add(0,.34,0),skull.add(s*.13,.23,.16),eye.add(0,.10,0));
                }
            }
            leg(s<0?2:3,chest,s,true);
            leg(s<0?4:5,rump,s,false);
        }
        if (fox) {
            for(int i=0;i<9;i++) {
                double a=(i-4)*.39;
                Vec3 bend=rump.add(.91*Math.sin(a),.37+.54*Math.cos(a),-.58);
                Vec3 end=rump.add(1.58*Math.sin(a),.58+1.28*Math.cos(a),-1.14+.26*Math.cos(3*a));
                spindle(6+i,rump,bend.lerp(end,.26),.19,.19,coat,shadow);
                spindle(6+i,rump.lerp(bend,.69),end,.245,.22,i%2==0?IVORY:coat,shadow);
                line(6+i,light,.024,rump,bend.add(0,.16,0),end);
            }
        } else if (stag) {
            spindle(6,rump,rump.add(0,.21,-.39),.13,.12,IVORY,GOLD);
        } else {
            line(6,coat,.049,rump,p(.24,1.34,-1.19),p(.53,1.63,-1.62));
            line(6,shadow,.047,p(.53,1.63,-1.62),p(.79,1.49,-1.89),p(.69,1.24,-1.84));
        }
        return mesh.build();
    }

    private void leg(int g, Vec3 origin, int side, boolean front) {
        Vec3 root=origin.add(side*.18,.11,0);
        Vec3 knee=p(side*.33,stag?.74:.51,origin.z+(front?-.06:-.15));
        Vec3 foot=p(side*.36,.12,origin.z+(front?.52:.12)+side*.09);
        double r=stag?.094:fox?.13:.265;
        spindle(g,root,knee.lerp(foot,.17),r,r*1.25,coat,shadow);
        spindle(g,root.lerp(knee,.76),foot,r*.69,r*.7,coat,shadow);
        spindle(g,foot.add(0,.06,-.11),foot.add(0,-.04,stag?.12:.26),r*.83,.095,stag?GOLD:IVORY,shadow);
        if (!fox && !stag) {
            spindle(g,knee.add(0,.09,0),foot.add(0,0,.14),.14,.145,coat,shadow);
            for (int i=-1;i<=1;i++) {
                Vec3 toe=foot.add(i*.081,0,.105);
                spindle(g,toe,toe.add(0,-.08,.21),.059,.069,IVORY,light);
            }
        }
        line(g,light,.016,root,knee,foot);
    }

    static Vec3 pose(Motif kind, int group, Vec3 v, double t, double load, double hit) {
        boolean fox=kind==Motif.FOX, stag=kind==Motif.STAG;
        double lift=Math.sin(Math.PI*t);
        if (group>=6) {
            double weight=WarriorLineMotifs.smooth((-v.z-.76)/1.08);
            double wave=t*8+group*.71;
            v=v.add(weight*(.24*Math.cos(wave)+(fox?(group-10)*.095*(hit-load):0)),
                    weight*.28*Math.sin(wave),weight*.16*Math.cos(wave));
        } else if (group>=2) {
            double weight=WarriorLineMotifs.smooth(1-v.y/(stag?1.31:fox?.87:.99));
            double stride=(group<4?1:-1)*(hit-.66*load);
            double stagger=group%2==0?1:-1;
            v=v.add(0,weight*(.32*lift+.12*stagger*hit),weight*(.53*stride+.19*stagger*lift));
        } else if (group==1) {
            double angle=(stag?.61:fox?-.26:.28)*hit-.18*load;
            double y=stag?1.35:fox?.91:1.03;
            double dy=v.y-y, dz=v.z-.54;
            v=p(v.x,y+dy*Math.cos(angle)-dz*Math.sin(angle),.54+dy*Math.sin(angle)+dz*Math.cos(angle));
        }
        return v.add(fox?.52*hit:0,(stag?.51:fox?.34:.22)*hit-.105*load,
                (stag?.69:fox?.53:.94)*hit-.21*load);
    }
}
