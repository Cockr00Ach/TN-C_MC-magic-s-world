"""Render the authored audit and quest design as a filterable local review."""
from html import escape
from pathlib import Path
import json
import re

ROOT=Path(__file__).resolve().parent
MOD_REVIEW=ROOT/"模组接入审核.md"
QUEST_DESIGN=ROOT/"委托设计册.md"

def inline(value):
    safe=escape(value)
    safe=re.sub(r"\[([^\]]+)\]\((https://[^\s)]+)\)",r'<a href="\2">\1</a>',safe)
    return re.sub(r"\*\*([^*]+)\*\*",r"<strong>\1</strong>",safe)

directory=[]
for line in MOD_REVIEW.read_text("utf8").splitlines():
    if line.startswith("| **"):
        title, version, note=(v.strip() for v in line.strip("|").split("|"))
        directory.append((title,version,note))

series={}
for line in QUEST_DESIGN.read_text("utf8").splitlines():
    label=re.match(r"### ([A-T]) · (.+)",line)
    if label:
        name=label[2]
        series[label[1]]={"name":name,"orders":[]}
    row=re.match(r"\| ([A-T])(\d\d) (.+)\|(.+)\|(.+)\|$",line)
    if row:
        group,index,title,task,reward=row.groups()
        series[group]["orders"].append((group+index,title.strip(),task.strip(),reward.strip()))

assert len(directory)==24
assert sum(len(s["orders"]) for s in series.values())==87
lookup={
    0:["D03","D04","D05"], 1:["A"], 2:["C"], 3:["K"], 4:["F"], 5:["G"],
    6:["D01","D02"], 7:["B"], 8:["E"], 9:["H"],
    10:[], 11:["J01","J02","J03","J04"], 12:["I"], 13:[], 14:["J05","J06","J07"],
    15:["R"], 16:["L"], 17:["Q"], 18:["M"], 19:["N"], 20:["O"], 21:["P"],
    22:["S"], 23:["T"],
}
entries=[]
for i,(title,version,note) in enumerate(directory):
    picks=lookup[i]
    matches=[row for letter,s in series.items() for row in s["orders"] if row[0] in picks or letter in picks]
    title_text=re.sub(r"\*\*","",title)
    tiers = {
        "已在正式包": {1, 7},
        "优先候选": {2, 6, 8, 16, 19, 21},
        "版本待处理": {12, 14, 18},
        "体验与渲染": {10, 13, 23},
        "设计参考": {15, 17, 22},
    }
    tier = next((status for status, indices in tiers.items() if i in indices), "后续候选")
    entry=dict(name=title_text,version=inline(version),note=inline(note),status=tier,orders=[[inline(e) for e in row] for row in matches])
    entries.append(entry)

all_orders = {row[0] for series_group in series.values() for row in series_group["orders"]}
assigned_orders = [row[0] for entry in entries for row in entry["orders"]]
assert len(assigned_orders) == len(all_orders) == 87
assert set(assigned_orders) == all_orders

html=(ROOT/"catalog.template.html").read_text("utf8")
payload=json.dumps(entries,ensure_ascii=False).replace("</","<\\/")
(ROOT/"模组与委托对照.html").write_text(html.replace("/* DATA */",payload),encoding="utf8")
print(f"Built {len(entries)} module cards and {sum(len(x['orders']) for x in entries)} quest cards.")

