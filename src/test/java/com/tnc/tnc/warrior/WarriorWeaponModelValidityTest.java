package com.tnc.tnc.warrior;

import com.google.gson.JsonParser;
import java.io.StringReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Checks the vanilla fallback for existing weapons and the source meshes for the OBJ-only weapons. */
class WarriorWeaponModelValidityTest {
    private static final Set<String> MYTHIC = Set.of("mythic_zhulong.json", "mythic_sumeru.json",
            "mythic_thunder.json", "mythic_yinglong.json", "mythic_solar_bow.json");

    @Test void everyAuthoredWarriorWeaponHasLoadableGeometry() throws Exception {
        Path models=Path.of("src/main/resources/assets/tnc/models/item");
        Set<String> checked=new HashSet<>();
        try(var paths=Files.list(models)){
            for(var path:paths.filter(p->p.toString().endsWith(".json")).toList()){
                var raw=JsonParser.parseString(Files.readString(path,StandardCharsets.UTF_8)).getAsJsonObject();
                if(!raw.has("tnc_grip"))continue;
                String name = path.getFileName().toString();
                Path namespace = models.getParent().getParent();
                Path mesh = null;
                if(raw.has("loader")){
                    assertEquals("forge:obj",raw.remove("loader").getAsString(),path.toString());
                    var obj=raw.get("model").getAsString();
                    assertTrue(obj.startsWith("tnc:models/"),obj);
                    mesh = namespace.resolve(obj.substring(4));
                    assertTrue(Files.isRegularFile(mesh),obj);
                }
                var model=BlockModel.fromStream(new StringReader(raw.toString()));
                String weapon = name.substring(0, name.length() - ".json".length());
                if (MYTHIC.contains(name) || BossRelicWeapons.isBossOnly(weapon)) {
                    assertNotNull(mesh,path.toString());
                    checkObj(mesh);
                    var grip = raw.getAsJsonArray("tnc_grip");
                    assertEquals(3,grip.size(),path.toString());
                    grip.forEach(value -> assertTrue(Double.isFinite(value.getAsDouble()), path.toString()));
                    if ("mythic_solar_bow.json".equals(name)) {
                        var stages = raw.getAsJsonArray("overrides");
                        assertEquals(3,stages.size());
                        for (var stage : stages) {
                            var id = ResourceLocation.parse(stage.getAsJsonObject().get("model").getAsString());
                            var file = namespace.resolve("models").resolve(id.getPath()+".json");
                            var spec = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                            assertEquals("forge:obj",spec.get("loader").getAsString(),file.toString());
                            checkObj(namespace.resolve(ResourceLocation.parse(spec.get("model").getAsString()).getPath()));
                        }
                    } else {
                        var tip = raw.getAsJsonArray("tnc_blade_tip");
                        assertEquals(3,tip.size(),path.toString());
                        tip.forEach(value -> assertTrue(Double.isFinite(value.getAsDouble()), path.toString()));
                        assertTrue(tip.get(2).getAsDouble() > grip.get(2).getAsDouble(),path.toString());
                    }
                    checked.add(name);
                    continue;
                }
                if (model.getElements().isEmpty() && raw.has("parent")) {
                    Path assets=models.getParent().getParent().getParent();
                    model.resolveParents(id->parent(assets,id));
                }
                assertFalse(model.getElements().isEmpty(),path+" has no grip fallback geometry");
                for(var element:model.getElements())
                    assertTrue(element.faces.size()>=1&&element.faces.size()<=6,
                            path+" contains an element rejected by vanilla");
                checked.add(path.getFileName().toString());
            }
        }
        assertTrue(checked.containsAll(Set.of("dragon_sword.json","crimson_warblade.json",
                "doom_scythe.json","sky_halberd.json")),"All four previously missing weapons must be validated");
        assertTrue(checked.size()>=7,"Validate the complete authored warrior batch");
        for (String id : BossRelicWeapons.profiles().keySet())
            assertTrue(checked.contains(id + ".json"), "Missing boss relic OBJ or grip: " + id);
        assertTrue(checked.containsAll(MYTHIC),"All five mythic weapons must be validated");
    }

    private static void checkObj(Path mesh) throws IOException {
        var lines = Files.readAllLines(mesh, StandardCharsets.US_ASCII);
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("v ")),mesh.toString());
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("f ")),mesh.toString());
        var material = lines.stream().filter(line -> line.startsWith("mtllib ")).findFirst().orElseThrow();
        assertTrue(Files.isRegularFile(mesh.resolveSibling(material.substring("mtllib ".length()))),mesh.toString());
    }

    private static BlockModel parent(Path assets, ResourceLocation id) {
        Path path=assets.resolve(id.getNamespace()).resolve("models").resolve(id.getPath()+".json");
        try (var reader=Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            var model=BlockModel.fromStream(reader);
            model.name=id.toString();
            return model;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
