import java.nio.file.*;
import java.util.*;
public class Check {
 public static void main(String[] args)throws Exception{
  var root=Path.of(args[0]);
  var groups=new HashSet<Object>();
  for(var e:(List<?>)((Map<?,?>)SnbtCheck.parse(Files.readString(root.resolve("chapter_groups.snbt")))).get("chapter_groups"))groups.add(((Map<?,?>)e).get("id"));
  var ids=new HashSet<>();var refs=new HashSet<>();int n=0,cs=0;
  try(var list=Files.list(root.resolve("chapters"))){
   for(var f:list.filter(x->x.toString().endsWith(".snbt")).toList()){
    try{
    var c=(Map<?,?>)SnbtCheck.parse(Files.readString(f));
    if(!groups.contains(c.get("group")))throw new Exception("group");
    cs++;
    for(var elem:(List<?>)c.get("quests")){
     var a=(Map<?,?>)elem;
     if(!ids.add(a.get("id")))throw new Exception("duplicate "+a.get("id"));
     if(a.get("dependencies") instanceof List<?> ds)refs.addAll(ds);
     n++;
    }
    }catch(Exception e){System.out.println(f.getFileName()+" "+e.getMessage());throw e;}
   }
  }
  refs.removeAll(ids);System.out.println("groups="+groups.size()+" chapters="+cs+" quests="+n+" unresolved="+refs);
  if(!refs.isEmpty())throw new Exception("dependencies");
 }
}
