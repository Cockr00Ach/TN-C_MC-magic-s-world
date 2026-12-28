from pathlib import Path
o=Path('questbook/dawn/vineway')
lib=Path('art/dawn-machines/index.html').read_text(encoding='utf8').split('<script>',1)[1].split('\nconst models=')[0]
s=(o/'scene.html').read_text(encoding='utf8')
(o/'index.html').write_text(s.replace('/*LIB*/',lib),encoding='utf8')
test=s[s.index('let held,'):s.index('feed.onclick')]
Path('build/check-vine.cjs').write_text("""let power={};let assert=require('assert');"""+test+"""
init();function step(n){for(let i=0;i<n*60;i++)tick(1/60)}
run=false;step(15);assert.equal(energy,0);run=true;A=0;step(30);assert.equal(crystals,0);A=2;step(100);assert.equal(box,3);assert.equal(belt[2],1);assert.equal(energy,144);assert.equal(G,2);
takeBatch();step(1);assert.equal(box,3);assert.equal(held,3);chargeForge();run=false;step(10);assert.equal(forging,0);run=true;step(9);assert(finished);unload();unload();takeBatch();step(1);assert.equal(alloy,2);assert.equal(held,4);assert.equal(energy,264);assert.equal(slag,2);console.log('OK')""",encoding='utf8')

