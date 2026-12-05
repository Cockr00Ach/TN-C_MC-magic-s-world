package com.tnc.tnc.warrior;

import net.minecraft.server.level.ServerPlayer;

/** Semantic cues in the optional suffix of the existing warrior animation packet. */
public enum WarriorActionCue {
    CHARGE_RELEASE(64), GUARD_LOWER(65), PARRY_CONTACT(66), PARRY_RIPOSTE(67),
    STEP_DASH(68), STEP_BURST(69), STAGGER(70), GUARD_BROKEN(71), BOW_LOOSE(72);

    public final int id;
    private static final WarriorActionCue[] CUES=values();
    WarriorActionCue(int id){this.id=id;}

    public static WarriorActionCue of(int slot){
        return slot>=64 && slot<64+CUES.length ? CUES[slot-64] : null;
    }

    public boolean accepts(WarriorAnimation animation){
        return switch(this){
            case CHARGE_RELEASE -> switch(animation){
                case SCYTHE_REAP,SPEAR_RETURN,SPEAR_BREAK,GS_SMASH,SWORD_SPIN,HM_CRUSH,SWORD_BREAKER,HM_QUAKE -> true;
                default -> false;
            };
            case PARRY_RIPOSTE -> animation==WarriorAnimation.THRUST_DASH;
            case BOW_LOOSE -> animation==WarriorAnimation.BOW_DRAW;
            default -> animation==WarriorAnimation.EVADE;
        };
    }

    public void play(ServerPlayer player,int ticks){
        WarriorAnimation carrier=switch(this){
            case PARRY_RIPOSTE -> WarriorAnimation.THRUST_DASH;
            case BOW_LOOSE -> WarriorAnimation.BOW_DRAW;
            default -> WarriorAnimation.EVADE;
        };
        WarriorAnimationPacket.broadcast(player,carrier,ticks,WarriorAnimationPacket.START,id);
    }
}
