package com.tnc.tnc.mount;

/** One step per server tick. Horizontal and vertical velocities are blocks/tick. */
class VoyageMotion {
    static final int FORWARD=1, BACK=2, LEFT=4, RIGHT=8, UP=16, DOWN=32, ABILITY=64;
    static final int WING=VoyageKind.PTEROSAUR.capacity, AIR=VoyageKind.DOLPHIN.capacity;
    enum Pose {
        REST, WALK, RUN, TAKEOFF, FLIGHT, GLIDE, BANK_LEFT, BANK_RIGHT, DIVE, PULL_UP, LAND,
        FLOAT, SWIM, ASCEND, DESCEND, TURN_LEFT, TURN_RIGHT, LEAP, ENTRY, FLICK_LEFT, FLICK_RIGHT, BEACHED,
        IDLE, POUNCE, HOVER, REVERSE, DART, BLOW, SONG, SOUND_DIVE, SIDESTEP, ATTACH, CLIMB, CREST, RELEASE, TUCKED
    }
    final boolean flyer;
    int reserve, streak, timer, cooldown, jumpTicks, transition, grace, chainTime, contactDelay, previousKeys;
    double speed, vertical, diveExtra, run;
    boolean flying, diving, jumped, validEntry;
    private static final double[] FLICK = {2, 6, 10, 14.5, 14.5, 10, 6, 2};
    double turn, steering;
    boolean dolphinDiving, pitchingUp, wingsTucked;
    private int unfoldTicks;
    Pose pose;
    int side;
    VoyageMotion(boolean flyer) {
        this.flyer=flyer;
        reserve=flyer?WING:AIR;
        pose=flyer?Pose.REST:Pose.FLOAT;
    }
    static double approach(double value, double goal, double step) {
        return value + Math.max(-step,Math.min(goal-value,step));
    }
    static boolean held(int keys,int mask){return (keys&mask)!=0;}
    void clearPilot(){
        previousKeys=0;
        run=0;
        streak=chainTime=contactDelay=0;
        validEntry=false;
        diving=false;
        turn=steering=diveExtra=0;
        dolphinDiving=pitchingUp=wingsTucked=false;
        unfoldTicks=0;
        grace=0;
        timer=0;
    }
    void collision(boolean wall, boolean ceiling){
        if(wall){
            speed=0;
            run=0;
            streak=0;
            diveExtra=0;
            validEntry=false;
        }
        if(ceiling)vertical=Math.min(vertical,0);
    }
    void air(int keys, boolean ground, boolean drop, boolean room, boolean allowed, boolean pilot,
             double pitch, double descent, double moved, int steer) {
        boolean forward=held(keys,FORWARD), up=held(keys,UP), down=held(keys,DOWN);
        boolean brake=held(keys,BACK);
        if(ground&&flying&&vertical<=0){
            flying=diving=pitchingUp=wingsTucked=false;
            unfoldTicks=0;
            grace=0;
            diveExtra=vertical=0;
            transition=12;
            speed=Math.min(speed,.48);
        }
        if(!flying){
            run=ground&&forward&&!brake?Math.min(12,run+moved):0;
            reserve=Math.min(WING,reserve+(ground?4:0));
            speed=approach(speed,forward&&!brake?.57:0,.062);
            vertical=ground?-.08:Math.max(-1.5,vertical-.08);
            if(transition>0)transition--;
            pose=transition>0?Pose.LAND:speed>.36?Pose.RUN:speed>.015?Pose.WALK:Pose.REST;
            if(!pilot||!allowed||!up||!room||!forward||reserve<8
                    || !(drop||(ground&&run>=6&&speed>=.50)))return;
            flying=true;
            run=0;
            transition=12;
            vertical=.32;
            speed=Math.max(.56,speed);
        }
        if(!allowed||!pilot){up=forward=false;down=true;transition=0;}
        // Separate engage/release angles keep small camera movements from toggling the pose.
        boolean tracking = allowed && pilot && forward && !brake && !down && transition == 0;
        boolean dive = tracking && pitch >= (diving ? 8 : 15);
        boolean pull = tracking && pitch <= (pitchingUp ? -8 : -15);
        if ((diving && !dive || pull && !pitchingUp) && allowed && pilot && !down) grace = 8;
        if (dive || down || !pilot || !allowed) grace = 0;
        pitchingUp = pull;
        if(diving) diveExtra=Math.min(.55,diveExtra+Math.min(1,Math.max(0,descent))*.0275);
        diving=dive;
        if(!dive)diveExtra=Math.max(0,diveExtra-.55/40);
        double target=brake?.21:forward?1.15+diveExtra:.94;
        speed=approach(speed,target,brake?.095:.044);
        if(transition>0){
            transition--;pose=Pose.TAKEOFF;
            vertical=approach(vertical,.22,.025);
            reserve=Math.max(0,reserve-1);
        }else{
            boolean climb=(up||pull)&&!down&&reserve>0&&!dive;
            boolean glide=(!forward&&!up||reserve==0&&(up||pull))&&!down&&!brake&&!dive;
            if(climb)reserve--;
            if(glide&&!up&&!pull&&++timer%2==0)reserve=Math.min(WING,reserve+1);
            double vy=dive?-.48-.47*Math.min(1,pitch/85):down?-.31:climb?(pull ? .25 + .10 * Math.min(1, -pitch/75) : .25):
                    brake?-.18:glide?-speed/12:0;
            vertical=approach(vertical,vy,grace>0?.16:.072);
            // The vertical recovery timer also runs when levelling off. Keep the wings
            // tucked through level flight until a climb, without replaying a fold on every climb.
            if (dive) {
                wingsTucked = true;
                unfoldTicks = 0;
            } else if (!pilot || !allowed || down || brake || glide) {
                wingsTucked = false;
                unfoldTicks = 0;
            } else if (wingsTucked && climb) {
                wingsTucked = false;
                unfoldTicks = 8;
            }
            pose = dive ? Pose.DIVE : wingsTucked ? Pose.TUCKED : unfoldTicks > 0 ? Pose.PULL_UP :
                    steer < 0 ? Pose.BANK_LEFT : steer > 0 ? Pose.BANK_RIGHT : glide ? Pose.GLIDE : Pose.FLIGHT;
            if (unfoldTicks > 0) unfoldTicks--;
            if(grace>0)grace--;
        }
    }
    void swim(int keys,boolean wet,boolean surface,boolean open,boolean deep,
              boolean breach, double error, double headingError,int steer) {
        boolean forward=held(keys,FORWARD)&&!held(keys,BACK);
        boolean up=held(keys,UP),down=held(keys,DOWN);
        boolean tapped=up&&!held(previousKeys,UP);
        boolean flick=held(keys,ABILITY)&&!held(previousKeys,ABILITY);
        previousKeys=keys;
        if(cooldown>0)cooldown--;
        if(chainTime>0&&--chainTime==0)streak=0;
        if(flick&&wet&&cooldown==0&&!jumped){
            side=steer!=0?steer:headingError<0?-1:1;
            cooldown=36;
            timer=8;
            streak=Math.max(0,streak-1);
        }
        if (!wet || jumped) timer = 0;
        turn = timer > 0 ? side * FLICK[FLICK.length - timer] : 0;
        if (timer > 0) timer--;
        // A/D is a continuous turn, not a temporary offset toward the old view.
        steering = wet && turn == 0 && !jumped ? approach(steering, steer * 4.5, 1.5) : 0;
        if(wet&&!breach)reserve=Math.max(0,reserve-1);
        else if(breach)reserve=Math.min(AIR,reserve+12);
        if(tapped&&wet&&surface&&breach&&!down&&open&&deep&&speed>=.6&&forward&&!jumped&&contactDelay==0){
            jumped=true;jumpTicks=0;validEntry=true;transition=0;
        }
        if(jumped) {
            if(jumpTicks>=14)validEntry&=forward&&Math.abs(headingError)<=30;
            if((jumpTicks>8&&wet&&vertical<0)||jumpTicks>=30) {
                jumped=false;
                validEntry&=wet&&deep&&jumpTicks>=16;
                contactDelay=4;transition=6;
                vertical=-.18;
            }else{
                vertical=.665-.07*jumpTicks++;
                pose=Pose.LEAP;
                return;
            }
        }
        if(contactDelay>0){
            validEntry&=forward&&deep&&wet&&Math.abs(headingError)<=30;
            if(--contactDelay==0){
                streak=validEntry?Math.min(3,streak+1):0;
                chainTime=validEntry?60:0;
            }
        }
        if(!wet){
            dolphinDiving=false;
            speed=approach(speed,0,.095);
            vertical=Math.max(-1.6,vertical-.08);
            pose=Pose.BEACHED;
            return;
        }
        if (down) dolphinDiving = true;
        else if (breach || up && error <= .03) dolphinDiving = false;
        double cap=surface && !dolphinDiving ?switch(streak){case 1->1;case 2->1.15;case 3->1.25;default->.85;}:.45;
        speed=approach(speed,forward?cap:0,held(keys,BACK)?.12:forward&&speed>cap?.025:.055);
        double surfaceCorrection=Math.max(-.16,Math.min(.24,error*.34));
        double vy=down?-.28:up && !breach?Math.min(.32,Math.max(.04,error*.44)):
                dolphinDiving?0:surfaceCorrection;
        vertical=approach(vertical,vy,.065);
        if(transition>0){pose=Pose.ENTRY;transition--;}
        else pose=turn!=0?(side<0?Pose.FLICK_LEFT:Pose.FLICK_RIGHT):
                vertical < -.06 && down ? Pose.DESCEND : vertical > .06 && up ? Pose.ASCEND :
                steer<0?Pose.TURN_LEFT:steer>0?Pose.TURN_RIGHT: speed>.045?Pose.SWIM:Pose.FLOAT;
    }
}
