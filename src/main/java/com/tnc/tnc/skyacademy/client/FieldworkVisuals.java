package com.tnc.tnc.skyacademy.client;

import com.tnc.tnc.life.botanical.BotanicalBlock;
import com.tnc.tnc.life.routes.RouteKind;
import com.tnc.tnc.life.routes.RouteNodeBlock;
import com.tnc.tnc.life.routes.RouteSources;
import com.tnc.tnc.mana.sight.client.ManaSightClient;
import com.tnc.tnc.skyacademy.FarmExhibits;
import com.tnc.tnc.skyacademy.WorkshopCircuit;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/** Instructional highlights are local to the viewer and cannot inject energy into a network. */
final class FieldworkVisuals {
    private static final int AQUA=0x8CE9E2, WHITE=0xEDFFF7, AMBER=0xFFCE93, VIOLET=0xC58CFF;
    static final int IGNITION_TICKS=28;

    private FieldworkVisuals() {}

    static void fault(RenderLevelStageEvent event, ClientLevel level, BlockPos base, int gap) {
        Vec3 source=Vec3.atCenterOf(base).add(0,.22,0);
        Vec3 broken=source.add(gap,0,0);
        double time=level.getGameTime()%72000+event.getPartialTick();
        WindLessonVisuals.withFrame(event,frame -> {
            Vec3 previous=wire(source,broken,0,time);
            int segments=gap*16;
            for (int i=1;i<=segments;i++) {
                double u=i/(double)segments;
                Vec3 next=wire(source,broken,u,time);
                double crest=phase(time*.079-u*1.9);
                double pulse=Math.pow(Math.sin(Math.PI*crest),10);
                frame.line(previous,next,.087,AQUA,.31+.57*pulse);
                frame.line(previous,next,.022,WHITE,.35+.58*pulse);
                previous=next;
            }
            for (int i=0;i<3;i++) {
                double u=phase(time*.038-i/3.0);
                Vec3 head=wire(source,broken,u,time);
                frame.spark(head,.125,.072,WHITE,.7);
            }
            double flash=Math.pow(Math.sin(Math.PI*phase(time*.13)),8);
            frame.spark(broken,.24+.09*flash,.14+.18*flash,AMBER,.53+.47*flash);
            frame.spark(broken,.104,.092,WHITE,.94);
            for (int i=0;i<17;i++) {
                double u=phase(time*(.04+.003*(i%4))+i*.171);
                double spin=i*2.3999+time*.06;
                double radius=u*(.18+(i%5)*.12);
                var mote=broken.add(-u*.48,Math.sin(spin)*radius+u*.17,Math.cos(spin)*radius);
                frame.spark(mote,.04+.02*(1-u),.028,i%4==0?VIOLET:AMBER,(1-u)*.9);
                if (i<6) frame.line(mote,mote.lerp(broken,.29),.019,AMBER,(1-u)*.68);
            }
        });
    }

    private static Vec3 wire(Vec3 start, Vec3 end, double t, double time) {
        double envelope=Math.sin(Math.PI*t);
        return start.lerp(end,t).add(0,.066*Math.sin(t*18-time*.18)*envelope,.078*Math.cos(t*16-time*.16)*envelope);
    }

    static boolean hasIgnition(ClientLevel level, long[] ignition) {
        for (long started : ignition) {
            if (started!=Long.MIN_VALUE && level.getGameTime()-started<IGNITION_TICKS) return true;
        }
        return false;
    }

    static void lamps(RenderLevelStageEvent event, ClientLevel level, BlockPos base, long[] ignition) {
        WindLessonVisuals.withFrame(event,frame -> {
            int index=0;
            for (var cell : WorkshopCircuit.cells()) {
                if (cell.kind()!=RouteKind.LAMP) continue;
                long started=ignition[index++];
                if (started==Long.MIN_VALUE) continue;
                var at=base.offset(cell.offset());
                var state=level.getBlockState(at);
                if (!state.hasProperty(RouteNodeBlock.LIT) || !state.getValue(RouteNodeBlock.LIT)) continue;
                double age=level.getGameTime()-started+event.getPartialTick();
                if (age<0 || age>=IGNITION_TICKS) continue;
                double u=age/IGNITION_TICKS;
                double bloom=Math.pow(1-u,3);
                var wick=Vec3.atBottomCenterOf(at).add(0,.6,0);
                frame.spark(wick,.2+.23*u,.27+.11*u,AMBER,.84*bloom);
                for (int i=0;i<9;i++) {
                    double angle=i*2.39996+cell.offset().getX();
                    double radius=(.14+.40*u)*(.65+.35*Math.sin(i*1.4)*Math.sin(i*1.4));
                    var ember=wick.add(radius*Math.cos(angle),.08+.85*u-.32*u*u, radius*Math.sin(angle));
                    frame.spark(ember,.035,.066,i%3==0?WHITE:AMBER,.9*(1-u)*(1-u));
                }
            }
        });
    }

    static void garden(RenderLevelStageEvent event, ClientLevel level, BlockPos base) {
        double time=level.getGameTime()%72000+event.getPartialTick();
        WindLessonVisuals.withFrame(event,frame -> {
            if (level.getBlockState(base).getBlock() instanceof BotanicalBlock && escapes(level,base)) {
                var leaf=Vec3.atBottomCenterOf(base).add(0,.76,0);
                for (int i=0;i<19;i++) {
                    double u=phase(time*.025+i*.087);
                    var mote=leaf.add((u-.5)*1.7,.16*Math.sin(i*1.8+u*5),.35*Math.sin(i*2.4+u*3));
                    frame.line(mote,mote.add(.15,.022,.025),.028,i%4==0?WHITE:AQUA,Math.sin(Math.PI*u)*.67);
                }
            }
            for (var bed : FarmExhibits.BEDS) {
                var at=base.offset(bed.offset());
                if (!(level.getBlockState(at).getBlock() instanceof BotanicalBlock plant) || plant.species!=bed.species()
                        || !escapes(level,at)) continue;
                var flower=Vec3.atBottomCenterOf(at).add(0,.65,0);
                switch (bed.species()) {
                    case ECHO_BEAN -> {
                        for (int beat=0;beat<3;beat++) {
                            double u=phase(time*.027-beat*.14);
                            if (u>.55) continue;
                            ring(frame,flower.add(0,.18+u*.37,0),.12+u*1.28,1-u/.55,beat%2==0?VIOLET:0xADDFFF);
                        }
                    }
                    case HONEY_CLUSTER -> {
                        for (int i=0;i<18;i++) {
                            double u=phase(time*.018+i*.073), angle=time*.08+i*2.4;
                            double radius=.13+.46*u;
                            var mote=flower.add(radius*Math.cos(angle),.65*u,radius*Math.sin(angle));
                            frame.spark(mote,.043,.063,i%4==0?WHITE:AMBER,Math.sin(Math.PI*u)*.8);
                        }
                    }
                    default -> {}
                }
            }
        });
    }

    private static boolean escapes(ClientLevel level, BlockPos root) {
        return ManaSightClient.emittingAt(root) && !RouteSources.hasPlantCollector(level,root);
    }

    private static void ring(WindLessonVisuals.Frame frame, Vec3 center, double radius, double alpha, int color) {
        for (int i=0;i<24;i++) {
            if (i%8>5) continue;
            double a=i*Math.PI/12,b=(i+1)*Math.PI/12;
            frame.line(center.add(radius*Math.cos(a),0,radius*Math.sin(a)),
                    center.add(radius*Math.cos(b),0,radius*Math.sin(b)),.025,color,alpha*.78);
        }
    }

    private static double phase(double value) { return value-Math.floor(value); }
}
