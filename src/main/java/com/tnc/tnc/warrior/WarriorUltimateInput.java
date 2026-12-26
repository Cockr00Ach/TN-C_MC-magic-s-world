package com.tnc.tnc.warrior;

/** Independent rolling recognizer: ordinary finishers never consume an ultimate's prefix. */
public final class WarriorUltimateInput {
    private String buffer="", weapon="";
    private long last=Long.MIN_VALUE, first;
    public void clear(){buffer="";weapon="";last=Long.MIN_VALUE;}
    public boolean push(String id,String sequence,char key,long now){
        return pushSlots(id,sequence,null,key,now)==0;
    }

    /**
     * Recognise one of two independent ultimate strings. The return value is the matched
     * slot, or {@code -1} while the rolling prefix is still incomplete. Keeping this
     * recogniser server-owned means the cinematic slot cannot be spoofed by a client packet.
     */
    public int pushSlots(String id,String primary,String secondary,char key,long now){
        if(id==null||primary==null||primary.isEmpty())return -1;
        if(!id.equals(weapon)||last==Long.MIN_VALUE||now-last>18||now-first>120){
            buffer="";first=now;
        }
        if(last!=Long.MIN_VALUE && now-last<2)return -1;
        weapon=id;last=now;buffer+=key;
        while(!buffer.isEmpty()&&!matchesPrefix(buffer,primary,secondary))buffer=buffer.substring(1);
        if(buffer.equals(primary)){clear();return 0;}
        if(secondary!=null&&!secondary.isEmpty()&&buffer.equals(secondary)){clear();return 1;}
        if(buffer.length()==1)first=now;
        return -1;
    }

    private static boolean matchesPrefix(String value,String primary,String secondary){
        return primary.startsWith(value)||(secondary!=null&&!secondary.isEmpty()&&secondary.startsWith(value));
    }
}
