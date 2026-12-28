"""Run from repo root after processResources or pass a complete TN-C jar to verify packaging."""
from pathlib import Path
import json,sys,zipfile
lens=Path("lensflower/src/main/resources")
required={p.relative_to(lens).as_posix():p.read_bytes() for group in ("assets","data") for p in (lens/group/"tnclens").rglob("*") if p.is_file()}
if len(required)<8:raise RuntimeError("missing lens sources")
classes=["tnc/lens/"+n+".class" for n in ("Lens","Lens$Signal","Lens$Root","Lens$Flower","BloomView")]
routes="com/tnc/tnc/life/routes/"
classes.extend(routes+n+".class" for n in ("RouteContent","TreeLedger","JawWinch","TreeSeal","RootPort","RootWorks","RelicChamber"))
classes.append("com/tnc/tnc/arcana/MotherCase.class")
if len(sys.argv)>1:
 z=zipfile.ZipFile(sys.argv[1])
 read=z.read
 if len(z.namelist())!=len(set(z.namelist())):raise RuntimeError("duplicate jar paths")
else:
 def read(path):
  base=Path("build/classes/java/main" if path.endswith(".class") else "build/resources/main")
  return (base/path).read_bytes()
for f in classes:
 if not read(f).startswith(bytes.fromhex("cafebabe")):raise RuntimeError(f)
if b"tnc/lens/Lens" not in read(routes+"RouteContent.class"):raise RuntimeError("missing registration")
for f,src in required.items():
 actual=read(f)
 if f.endswith(".json"):
  if json.loads(actual)!=json.loads(src):raise RuntimeError(f)
 elif actual!=src:raise RuntimeError(f)
for item in ("tree_desk","tree_seal","root_port","mother_case","mutant_thorn","jaw_winch","pod_bud","thorn_mortar","guard_nest"):
 model=json.loads(read("assets/tnc/models/item/"+item+".json"))
 if model.get("parent")=="tnc:block/"+item:model=json.loads(read("assets/tnc/models/block/"+item+".json"))
 if not model.get("elements"):raise RuntimeError(item)
 if item!="mutant_thorn":
  recipe=json.loads(read("data/tnc/recipes/hearth/"+item+".json"))
  if recipe["result"]["item"]!="tnc:"+item:raise RuntimeError(item)
if not read("assets/tnc/textures/block/rootworks.png").startswith(b"\x89PNG"):raise RuntimeError("atlas")
print("OK",len(classes),"classes,",len(required),"lens resources, 9 item meshes, 8 recipes")
