// Verify both personal entrances against the real files, including WhisperingQuests 3.2's AND rule.
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path')
const root=path.resolve(__dirname,'../..')
const pack=process.argv[2] || path.join(root,'modpack/元素觉醒1.4.3-魔改版-20260915/kubejs')
const base=path.join(pack,'data/tnc/whisperingquests/tasks/main')
const quests=Object.fromEntries(fs.readdirSync(base).filter(n=>n.endsWith('.json')).map(n=>[n.slice(0,-5),JSON.parse(fs.readFileSync(path.join(base,n),'utf8'))]))
const steps='02 03 rank_2 04 05 rank_3 06 07 rank_4 08 09 10 11 12 13 14 15 16 17'.split(' ').map(n=>'s2_'+n)
const opening=['s2_cup','s2_clasp','s2_index','s2_permit']
const gates=['s2_gate_magic','s2_gate_warrior']
for(const old of 's1_self s1_guild s1_zhuang s1_shield s1_leave s2_bell s2_wall s2_mountain s2_see s2_door s3_gate s3_him s3_account s3_stone s4_hand s4_lynn s4_ge s4_stones self_talk'.split(' '))assert(!quests[old],old)
assert(quests.casino_first)
assert(!quests.casino_first.next?.length)
for(const gate of gates) {
    assert.deepEqual(quests[gate].next,[])
    let done=new Set()
    for(const id of [...opening,gate,...steps]){
        const q=quests[id]
        assert(q && q.enabled && !q.sync_with_team && !q.repeatable && q.refresh_pool==='triggered',id)
        assert.equal(q.id,'tnc:main/'+id)
        for(const [req,other] of Object.entries(quests))if(other.next?.includes(q.id))assert(done.has(req),id+' requires '+req)
        if(!gates.includes(id)){
            const path=opening.includes(id)?opening:steps
            const next=path[path.indexOf(id)+1]
            assert.deepEqual(q.next,next?['tnc:main/'+next]:[])
        }
        done.add(id)
    }
    assert.equal(done.size,24)
}
const paper=quests.s2_06.objectives[0]
assert.equal(paper.amount,3)
assert.equal(paper.consume,false)
assert.equal(paper.item,'minecraft:paper')
const scripts=path.join(root,'src/main/resources/data/tnc/dialogues')
for(const name of fs.readdirSync(scripts).filter(n=>n.endsWith('.txt'))){
    const text=fs.readFileSync(path.join(scripts,name),'utf8')
    for(const match of text.matchAll(/^@\w+ tnc:main\/(\w+)/gm))assert(quests[match[1]],name)
    if(name==='self.txt')assert(!/^@(quest|activate|requires|excludes)/m.test(text))
}
console.log('Three opening clues, promotion, both routes + 2 Ink objectives, no legacy quests, personal gates, paper and casino OK')

