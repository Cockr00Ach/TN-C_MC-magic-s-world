package com.tnc.tnc.guide;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.nio.file.*;
import com.google.gson.*;
import static org.junit.jupiter.api.Assertions.*;

class GuidebookTest {
    @Test void revisionChaptersHaveUniqueIdsValidDependenciesAndRealAssets() throws IOException {
        var chapters=new ArrayList<JsonObject>();var ids=new HashSet<String>();var quests=new HashSet<String>();int real=0,atlas=0,smithy=0;
        try(var paths=Files.list(Path.of("questbook/ftbquests/chapters"))){
            for(var file:paths.filter(p->p.getFileName().toString().startsWith("tnc_")&&!p.getFileName().toString().equals("tnc_dungeons.snbt")).toList()){
                var chapter=JsonParser.parseString(Files.readString(file)).getAsJsonObject();chapters.add(chapter);assertTrue(ids.add(chapter.get("id").getAsString()));
                for(var v:chapter.getAsJsonArray("quests")){var q=v.getAsJsonObject();assertTrue(ids.add(q.get("id").getAsString()));quests.add(q.get("id").getAsString());boolean life=chapter.has("group")&&chapter.get("group").getAsString().equals("544E434C49464531");
                    if(q.has("rewards"))for(var reward:q.getAsJsonArray("rewards")){
                        assertTrue(life,"Legacy chapters must not duplicate money rewards");var r=reward.getAsJsonObject();assertTrue(ids.add(r.get("id").getAsString()));
                        assertEquals("item",r.get("type").getAsString());assertTrue(Set.of("tnc:season_handbook","tnc:magic_garden_book","tnc:beast_ranch_book","tnc:mana_workshop_book").contains(r.get("item").getAsString()));assertEquals(1,r.get("count").getAsInt());
                    }
                    for(var value:q.getAsJsonArray("tasks")){var t=value.getAsJsonObject();assertTrue(ids.add(t.get("id").getAsString()));
                        if(file.getFileName().toString().startsWith("tnc_play_")){real++;var type=t.get("type").getAsString();assertTrue(Set.of("advancement","item").contains(type));
                            if(type.equals("advancement"))assertNotNull(getClass().getResource("/data/tnc/advancements/"+t.get("advancement").getAsString().split(":")[1]+".json"));
                            else assertFalse(t.get("consume_items").getAsBoolean());
                        }else if(file.getFileName().toString().equals("tnc_smithy.snbt")){
                            smithy++;
                            assertEquals("advancement", t.get("type").getAsString());
                            String goal=t.get("advancement").getAsString();
                            assertTrue(goal.startsWith("tnc:smithy/"),goal);
                            assertNotNull(getClass().getResource("/data/tnc/advancements/"+goal.substring(4)+".json"),goal);
                        }else if(file.getFileName().toString().contains("10_atlas"))atlas++;
                    }
                }
                for(var value:chapter.getAsJsonArray("images")){var tex=value.getAsJsonObject().get("image").getAsString();assertNotNull(getClass().getResource("/assets/"+tex.replace(":","/")),tex);}
            }
        }
        // The client sync supports packs that use the Smithy advancements without an FTB chapter.
        boolean hasSmithy = Files.isRegularFile(Path.of("questbook/ftbquests/chapters/tnc_smithy.snbt"));
        assertEquals(hasSmithy ? 29 : 28, chapters.size());
        assertEquals(hasSmithy ? 13 : 0, smithy);
        assertEquals(195, real);
        assertEquals(41, atlas);
        for(var chapter:chapters)for(var value:chapter.getAsJsonArray("quests"))for(var d:value.getAsJsonObject().getAsJsonArray("dependencies"))assertTrue(quests.contains(d.getAsString()),d.toString());
        for(String e:List.of("water","fire","lightning","wind","earth","light","dark"))for(int tier=1;tier<=5;tier++){
            String name=e+"_wand_"+tier;assertNotNull(getClass().getResource("/assets/tnc/models/item/"+name+".json"));
            try(var stream=getClass().getResourceAsStream("/assets/tnc/textures/item/wands/"+name+".png")){assertNotNull(stream);var image=javax.imageio.ImageIO.read(stream);assertNotNull(image,name+" must decode as an image");int iconSize=((e.equals("lightning") && tier==5) || (e.equals("fire") && tier<=4)) ? 64 : 32;assertEquals(iconSize,image.getWidth(),name);assertEquals(iconSize,image.getHeight(),name);assertTrue(image.getColorModel().hasAlpha());}
        }
    }
    @Test void lifeRouteIdsLoadWithInstalledFtbSignedHexParser() throws IOException {
        var ids=new HashSet<String>();var questIds=new HashSet<String>();var references=new ArrayList<String>();
        for(String name:List.of("tnc_field_02_botany","tnc_field_03_pasture","tnc_field_04_workshop","tnc_field_05_seasons","tnc_magic_progression","tnc_leyline_dungeons")){
            var chapter=JsonParser.parseString(Files.readString(Path.of("questbook/ftbquests/chapters/"+name+".snbt"))).getAsJsonObject();
            String chapterId=chapter.get("id").getAsString();assertTrue(Long.parseLong(chapterId,16)>0);assertTrue(ids.add(chapterId));
            for(var value:chapter.getAsJsonArray("quests")){
                var q=value.getAsJsonObject();String id=q.get("id").getAsString();assertTrue(Long.parseLong(id,16)>0,id);assertTrue(ids.add(id));questIds.add(id);
                for(var t:q.getAsJsonArray("tasks")){String tid=t.getAsJsonObject().get("id").getAsString();assertTrue(Long.parseLong(tid,16)>0,tid);assertTrue(ids.add(tid));}
                if(q.has("rewards"))for(var t:q.getAsJsonArray("rewards")){String tid=t.getAsJsonObject().get("id").getAsString();assertTrue(Long.parseLong(tid,16)>0,tid);assertTrue(ids.add(tid));}
                for(var dependency:q.getAsJsonArray("dependencies"))references.add(dependency.getAsString());
            }
            if(chapter.has("quest_links"))for(var value:chapter.getAsJsonArray("quest_links")){
                var link=value.getAsJsonObject();String id=link.get("id").getAsString();assertTrue(Long.parseLong(id,16)>0,id);assertTrue(ids.add(id));
                // FTB Quests 2001.4.22 QuestLink.readData calls this exact signed parser.
                String target=link.get("linked_quest").getAsString();assertTrue(Long.parseLong(target,16)>0,target);references.add(target);
            }
        }
        assertEquals(506,questIds.size());assertTrue(questIds.containsAll(references));
    }
    @Test void alchemyChapterUsesSafeSignedIdsAndHasEveryPotionRoute() throws IOException {
        var chapter=JsonParser.parseString(Files.readString(Path.of("questbook/ftbquests/chapters/tnc_alchemy.snbt"))).getAsJsonObject();
        assertTrue(Long.parseLong(chapter.get("id").getAsString(),16)>0);
        Set<String> quests=new HashSet<>();Set<String> icons=new HashSet<>();
        for(var entry:chapter.getAsJsonArray("quests")){var q=entry.getAsJsonObject();String id=q.get("id").getAsString();assertTrue(Long.parseLong(id,16)>0);assertTrue(quests.add(id));icons.add(q.get("icon").getAsString());for(var t:q.getAsJsonArray("tasks"))assertTrue(Long.parseLong(t.getAsJsonObject().get("id").getAsString(),16)>0);}
        assertEquals(29,quests.size());
        for(var e:com.tnc.tnc.alchemy.Elixir.values())assertTrue(icons.contains("tnc:"+e.outputId()));
        for(var entry:chapter.getAsJsonArray("quests"))for(var dep:entry.getAsJsonObject().getAsJsonArray("dependencies"))assertTrue(quests.contains(dep.getAsString()));
    }
    private GuidebookContent content() throws IOException {
        var stream=getClass().getResourceAsStream("/assets/tnc/guide/gameplay.json");
        assertNotNull(stream);
        try(var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){return GuidebookContent.read(reader);}
    }
    @Test void firstFivePagesPreserveTheRequestedOrderAndAllNineArePresent() throws IOException {
        assertEquals(List.of("world","weapons","growth","ranks","contracts","money","food","home","first_steps"),
                content().pages().stream().map(GuidebookContent.Page::id).toList());
    }
    @Test void conceptsHaveRealTransparentThirtyTwoPixelAssets() throws IOException {
        var images=content().pages().get(1).illustrations();assertEquals(5,images.size());
        assertEquals("傲慢的水龙王",images.get(4).title());
        for(var image:images) {
            String resource="/assets/"+image.texture().replace(":","/");
            try(var stream=getClass().getResourceAsStream(resource)) {
                assertNotNull(stream,resource);var pixels=javax.imageio.ImageIO.read(stream);
                assertEquals(32,pixels.getWidth());assertEquals(32,pixels.getHeight());
                assertEquals(0,pixels.getRGB(0,0)>>>24);
                int visible=0;for(int x=0;x<32;x++)for(int y=0;y<32;y++)if((pixels.getRGB(x,y)>>>24)>0)visible++;
                assertTrue(visible>40&&visible<800,"Recognizable silhouette on a transparent background");
            }
        }
    }
    @Test void guideDescribesImplementedSystemsAndExplicitFutureScope() throws IOException {
        for(var page:content().pages()) {
            assertFalse(page.status().isBlank());
            assertTrue(page.status().contains("开放")||page.status().contains("检测"));
        }
        String home=content().pages().get(7).sections().toString();
        assertTrue(home.contains("住宅必须由玩家购买"));assertTrue(home.contains("移除标注家具"));
        assertTrue(home.contains("5银"));
    }
    @Test void realGameplayChaptersUseExistingAdvancementsWithoutDuplicateMoneyRewards() throws IOException {
        Set<String> ids=new HashSet<>();int goals=0;
        for(String name:List.of("tnc_play_01_onboarding","tnc_play_02_home")) {
            var chapter=JsonParser.parseString(Files.readString(Path.of("questbook/ftbquests/chapters/"+name+".snbt"))).getAsJsonObject();
            assertTrue(ids.add(chapter.get("id").getAsString()));
            Set<String> questIds=new HashSet<>();for(var v:chapter.getAsJsonArray("quests"))questIds.add(v.getAsJsonObject().get("id").getAsString());
            for(var v:chapter.getAsJsonArray("quests")){
                var q=v.getAsJsonObject();assertTrue(ids.add(q.get("id").getAsString()));assertEquals(0,q.getAsJsonArray("rewards").size());
                for(var d:q.getAsJsonArray("dependencies"))assertTrue(questIds.contains(d.getAsString()));
                for(var t:q.getAsJsonArray("tasks")){var task=t.getAsJsonObject();assertTrue(ids.add(task.get("id").getAsString()));assertEquals("advancement",task.get("type").getAsString());assertNotNull(getClass().getResource("/data/tnc/advancements/"+task.get("advancement").getAsString().split(":")[1]+".json"));goals++;}
            }
        }assertEquals(19,goals);
    }
    @Test void duplicatePageIdentifiersAreRejected() {
        String page="{\"id\":\"same\",\"title\":\"t\",\"subtitle\":\"s\",\"status\":\"planned\",\"sections\":[{\"heading\":\"h\",\"text\":\"x\"}]}";
        assertThrows(IllegalArgumentException.class,()->GuidebookContent.read(new StringReader("{\"pages\":["+page+","+page+"]}")));
    }
    @Test void nativeFtbChaptersContainEverySectionAndNoFakeGameplayRewards() throws IOException {
        Set<String> ids=new HashSet<>();
        var pages=content().pages();
        for(int i=0;i<pages.size();i++) {
            var page=pages.get(i);
            Path file=Path.of("questbook","ftbquests","chapters",String.format("tnc_guide_%02d_%s.snbt",i+1,page.id()));
            var chapter=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertEquals("544E434755494445",chapter.get("group").getAsString());
            assertEquals(i==0?-200:-100+i,chapter.get("order_index").getAsInt());
            assertTrue(ids.add(chapter.get("id").getAsString()));
            var nodes=chapter.getAsJsonArray("quests");
            assertEquals(1+page.sections().size()+page.illustrations().size(),nodes.size());
            Set<String> titles=new HashSet<>();
            for(var value:nodes) {
                var node=value.getAsJsonObject();titles.add(node.get("title").getAsString());
                assertTrue(ids.add(node.get("id").getAsString()));
                assertEquals(0,node.getAsJsonArray("rewards").size());
                assertEquals(0,node.getAsJsonArray("dependencies").size());
                for(var t:node.getAsJsonArray("tasks")) {
                    var task=t.getAsJsonObject();assertEquals("checkmark",task.get("type").getAsString());
                    assertTrue(ids.add(task.get("id").getAsString()));
                    assertTrue(task.get("title").getAsString().contains("阅读"));
                }
            }
            for(var section:page.sections())assertTrue(titles.contains(section.heading()));
            assertEquals(page.illustrations().size()+(i==0?1:0),chapter.getAsJsonArray("images").size());
        }
    }
    @Test void rejectedStandaloneGuideDoesNotInterceptTheStoryOrRegisterAKey() throws IOException {
        Path client=Path.of("src","main","java","com","tnc","tnc","client");
        assertFalse(Files.exists(client.resolve("GuidebookScreen.java")));
        assertFalse(Files.exists(client.resolve("GuidebookClientEvents.java")));
        assertFalse(Files.readString(Path.of("src/main/java/com/tnc/tnc/TNMod.java")).contains("GuidebookClientEvents"));
    }
}
