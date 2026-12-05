package com.tnc.tnc.magic.free.client;

import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/** Piecewise linear authoring curves; callers supply the event clock specified by the motion sheet. */
final class SpellMotion {
    private record Curve(double[] time,double[] values){
        double sample(double t){
            for(int n=1;n<time.length;n++)if(t<=time[n]){
                double fraction=Math.max(0,(t-time[n-1])/(time[n]-time[n-1]));
                return values[n-1]+(values[n]-values[n-1])*fraction;
            }
            return values[values.length-1];
        }
    }
    private static final Map<String,Map<String,Curve>> sheets=new HashMap<>();
    static void clear(){sheets.clear();}
    static double sample(String element,String spell,double clock){
        return sheets.computeIfAbsent(element,SpellMotion::load).get(spell).sample(clock);
    }
    private static Map<String,Curve> load(String element){
        var id=ResourceLocation.fromNamespaceAndPath("tnc","free_magic_motion/"+element+".json");
        try(var reader=Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()){
            var curves=new HashMap<String,Curve>();
            var spells=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("spells");
            for(var row:spells.entrySet()){
                var keys=row.getValue().getAsJsonObject().getAsJsonArray("keys");
                double[] t=new double[keys.size()],v=new double[keys.size()];
                for(int n=0;n<keys.size();n++){
                    var key=keys.get(n).getAsJsonArray();t[n]=key.get(0).getAsDouble();v[n]=key.get(1).getAsDouble();
                }
                curves.put(row.getKey(),new Curve(t,v));
            }
            return curves;
        }catch(IOException ex){throw new UncheckedIOException("Missing motion sheet "+id,ex);}
    }
    private SpellMotion(){}
}
