from pathlib import Path
import json, math
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/tnc"
DATA = ROOT / "data"
ELEMENTS = {
    "fire": ("ff5828", "magma_block", "blaze_rod"),
    "water": ("33bdff", "kelp", "prismarine_crystals"),
    "lightning": ("ae76ff", "redstone", "lightning_rod"),
    "wind": ("4de6bb", "feather", "phantom_membrane"),
    "earth": ("e89839", "flint", "obsidian"),
    "light": ("ffe46a", "sunflower", "glowstone"),
    "dark": ("925ed9", "ink_sac", "crying_obsidian")
}
SHAPES = {"head":["A A","ABA"," M "], "necklace":["M M","A A"," B "],
          "ring":[" B ","M M"," M "], "wrist":["A M","ABA","M A"],
          "belt":["MMM","ABA","MMM"],"charm":[" M ","ABA"," A "]}
METALS = ["iron_ingot","gold_ingot","amethyst_shard","diamond","netherite_scrap"]
RIMS=["958677","cb9958","97c1d8","ddab61","f2c878"]
def write(path,obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")

def recipe(name,pattern,keys,count=1):
    items={k:{"item":v if ":" in v else "minecraft:"+v} for k,v in keys.items() if k in "".join(pattern)}
    assert set("".join(pattern).strip().replace(" ",""))==items.keys()
    write(DATA/f"tnc/recipes/{name}.json",{"type":"minecraft:crafting_shaped","pattern":pattern,
        "key":items,"result":{"item":"tnc:"+name,"count":count}})
    key=items["B"]["item"]
    write(DATA/f"tnc/advancements/recipes/accessories/{name}.json",{
        "parent":"minecraft:recipes/root","criteria":{"base":{"trigger":"minecraft:inventory_changed",
        "conditions":{"items":[{"items":[key]}]}}},"rewards":{"recipes":["tnc:"+name]}})

def icon(name,slot,element,tier,fate="NORMAL"):
    write(ASSETS/f"models/item/{name}.json",{"parent":"minecraft:item/generated",
        "textures":{"layer0":"tnc:item/accessories/"+name}})
    im=Image.new("RGBA",(32,32))
    d=ImageDraw.Draw(im)
    def tint(c,f):
        return tuple(max(0,min(255,round(n*f+max(0,f-1)*68))) for n in bytes.fromhex(c))
    col=ELEMENTS[element][0]
    rim={"BLESSING":"ffe19a","PACT":"bc4543","GAMBIT":"9bd7e0","CURSE":"665676"}.get(fate,RIMS[tier-1])
    ink="#160f24"
    def line(pts,w=3,c=rim):
        for dy,size,fill in [(0,w+2,ink),(0,w,tint(c,.52)),(-1,max(1,w-2),tint(c,1.16))]:
            d.line([(x,y+dy) for x,y in pts],fill,width=size,joint="curve")
    def gem(x,y,r,c=col):
        d.polygon([(x-r-1,y),(x,y-r-2),(x+r+1,y),(x,y+r+2)],fill=ink)
        for i,(dx,dy) in enumerate([(0,-r-1),(r,0),(0,r+1),(-r,0)]):
            d.polygon([(x,y),(x+dx,y+dy),(x-dy,y+dx)],fill=tint(c,[1.1,.45,.73,1.48][i]))
        d.point((x-1,y-1),fill="white")
    if slot=="grain":
        for x,y,r in [(10,13,4),(20,8,3),(23,18,5),(8,23,2),(16,24,3)]:gem(x,y,r)
    else:
        x,y=16,16
        if slot=="head":
            for sign in [-1,1]:
                line([(16,20),(16+9*sign,16),(16+13*sign,9),(16+11*sign,22),(16,25)],3)
                if tier>=3: line([(16+7*sign,18),(16+6*sign,8),(16+3*sign,13)],2)
            line([(16,18),(16,6)],3)
            y=18
        elif slot=="necklace":
            for i in range(17):
                a=i*math.pi/16
                px,py=round(16-12*math.cos(a)),round(5+15*math.sin(a))
                d.ellipse((px-2,py-2,px+2,py+2),fill=tint(rim,.55),outline=ink)
                d.point((px,py-1),fill=tint(rim,1.5))
            y=21
        elif slot=="ring":
            for box,c in [((4,8,27,30),ink),((5,9,26,29),tint(rim,1.2)),((6,11,25,29),tint(rim,.68)),((9,13,22,26),ink),((10,14,21,25),(0,0,0,0))]:
                d.ellipse(box,fill=c)
            line([(8,14),(12,8),(21,8),(24,14)],2)
            y=9
        elif slot=="wrist":
            for k in [0,5,10]:
                line([(5+k,19+k),(4+k,13+k),(11+k,5+k),(17+k,4+k),(19+k,6+k)],4)
            line([(5,18),(15,28),(27,17)],4)
        elif slot=="belt":
            for k in [-4,0,4]:line([(3,13+k),(16,16+k),(28,12+k)],3)
            line([(9,15),(16,9),(23,15),(16,23),(9,15)],2)
        elif slot=="charm":
            line([(16,9),(12,6),(16,2),(20,6),(16,9)],2)
            for k in [-1,0,1]:line([(16+k*3,20),(16+k*5,28-abs(k)*2)],2,col)
            line([(16,8),(7,16),(16,24),(25,16),(16,8)],3)
        elif slot=="heart":
            for k in range(6):
                a=k*math.pi/3
                gem(round(16+10*math.sin(a)),round(16+10*math.cos(a)),3,rim)
        for sign in (-1,1):
            if tier>=2:gem(x+6*sign,y,1)
            if tier>=4:line([(x+4*sign,y+3),(x+9*sign,y-2),(x+10*sign,y-6)],1)
            if tier>=5:gem(x+10*sign,y-6,1)
        gem(x,y,7 if slot=="heart" else 3+tier//2)
        if tier>=3:
            sigils={"fire":[(1,-3),(-2,0),(0,2),(2,0)],"water":[(-2,1),(0,-2),(2,1),(0,2),(-2,1)],
                "wind":[(-2,1),(2,-1),(1,-2)],"lightning":[(1,-3),(-1,0),(1,0),(-1,3)],
                "earth":[(-2,1),(0,-2),(2,1),(-2,1)],"dark":[(1,-2),(-1,-1),(-1,1),(1,2)],"light":[(-2,0),(2,0),(0,0),(0,-2),(0,2)]}
            d.line([(x+i,y+j) for i,j in sigils[element]],fill="#fff9db")
        if fate!="NORMAL":
            for i in range(4):
                px,py=3+2*i,5+i*2
                d.line([(px,py),(px+3,py-3)],fill=tint(rim,1.35))
            if fate=="CURSE":
                d.line([(14,y-5),(17,y-1),(14,y+1),(17,y+5)],fill=ink,width=2)
                d.line([(15,y-5),(18,y-1),(15,y+1),(18,y+5)],fill="#ff4355")
                gem(25,24,2,"c02638")
            if fate=="BLESSING":
                d.line([(22,5),(25,2),(28,5),(25,8),(22,5)],fill="#fff0a3")
                d.point((25,5),fill="white")
    path=ASSETS/f"textures/item/accessories/{name}.png"
    path.parent.mkdir(exist_ok=True,parents=True)
    im.save(path)
    return im

def main():
    slots={s:[] for s in SHAPES}
    sheet=Image.new("RGBA",(32*12,32*7),"#1d1a29")
    for row,(e,(_,raw,rare)) in enumerate(ELEMENTS.items()):
        grain=f"relic_{e}_grain"
        heart=f"relic_{e}_heart"
        recipe(grain,["ABA"],{"A":raw,"B":"amethyst_shard"},4)
        recipe(heart,["AGA","GBG","AGA"],{"A":rare,"G":"tnc:"+grain,"B":"nether_star"})
        for i,(key,kind) in enumerate([(grain,"grain"),(heart,"heart")]):
            sheet.alpha_composite(icon(key,kind,e,5),(32*i,32*row))
        for i,slot in enumerate(SHAPES):
            for tier,mat in enumerate(METALS,1):
                name=f"elemental_{e}_{slot}_t{tier}"
                slots[slot].append("tnc:"+name)
                if tier==1:
                    recipe(name,SHAPES[slot],{"A":"copper_ingot","B":"tnc:"+grain,"M":mat})
                else:
                    recipe(name,[" G ","MBM"," G "] if tier<=3 else [" G ","MBM"," H "] if tier==4 else [" H ","MBM"," H "],
                        {"G":"tnc:"+grain,"M":mat,"H":"tnc:"+heart,"B":"tnc:"+name[:-1]+str(tier-1)})
                item=icon(name,slot,e,tier)
                if tier==5:sheet.alpha_composite(item,(32*(i+2),32*row))
    for line in (ASSETS/"accessories/fortunes.tsv").read_text(encoding="utf8").splitlines():
        if not line or line.startswith("#"): continue
        slug,e,slot,fate,*_=line.split("|")
        name="adventure_"+slug
        slots[slot].append("tnc:"+name)
        row=list(ELEMENTS).index(e)
        index=["BLESSING","PACT","GAMBIT","CURSE"].index(fate)
        sheet.alpha_composite(icon(name,slot,e,5,fate),(32*(8+index),32*row))
    for slot,ids in slots.items():
        key="elemental_accessories_"+slot
        write(DATA/f"tnc/tags/items/{key}.json",{"replace":False,"values":ids})
        for mod in ("accessories","curios"):
            name="hat" if slot=="head" and mod=="accessories" else slot
            p=DATA/f"{mod}/tags/items/{name}.json"
            tag=json.loads(p.read_text(encoding="utf8")) if p.exists() else {"replace":False,"values":[]}
            if "#tnc:"+key not in tag["values"]:tag["values"].append("#tnc:"+key)
            write(p,tag)
    (ROOT.parents[2]/"build").mkdir(exist_ok=True)
    sheet.resize((1152,672),Image.Resampling.NEAREST).save(ROOT.parents[2]/"build/accessory-preview.png")
if __name__=="__main__":main()
