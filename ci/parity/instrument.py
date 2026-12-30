"""Instrument only the disposable field client after dependency conversion."""
from pathlib import Path
import os
assert os.environ['GITHUB_ACTIONS']=='true' and os.environ['GITHUB_REF']=='refs/heads/codex/sectorfall-npc-parity'
def edit(name,*pairs):
    path=Path('src', 'field' if name=='StudyCheck' else 'main','java/dev/sectorfall',name+'.java')
    code=path.read_text()
    for old,new in pairs:
        assert old in code,(name,old)
        code=code.replace(old,new)
    path.write_text(code)

edit('Battle',('Armory.issue(level.registryAccess(),slot.droid)','Armory.issue(level.registryAccess(),false)'))
edit('Conquest',
 ('int serial, cursor;', 'int serial; final int[] cursors=new int[2], ordinal=new int[2];'),
 ('cursor++','cursors[s]++'),('if(reversed)i=SectorfallField.COUNT-1-i;',''),('int stride=reversed?-2:2;', 'int stride=2;'),
 ('r.refill(side,size)','r.refill(side^Parity.first,size)'),
 ('refill(0,settings.waveLimit());refill(1,settings.waveLimit());','refill(Parity.first,settings.waveLimit());refill(1-Parity.first,settings.waveLimit());'),
 ('f.role=Role.valueOf(rules.definition().team(s).botRole(serial++));','f.index=ordinal[s]++; f.role=Role.values()[f.index%3];'),
 ('e.setAmount(e.getAmount()*factor);','Parity.hit((Fighter)from,e.getAmount(),factor); e.setAmount(8f);'))
edit('ConquestTactics',('f.getId()', 'f.index'),('new ConquestTactics(r,s).plan()', 'new ConquestTactics(r,s^Parity.first).plan()'),
 ('private void plan(){','private void plan(){ Parity.plan(r,side);'))
edit('CommandAI',('for(int side=0;side<2;side++){','for(int j=0;j<2;j++){ int side=j^Parity.first;'),('%20!=side*10','%20!=0'))
edit('Fighter',
 ('super.tick();','Parity.normalize(this); super.tick();'),
 ('void repath(){','@Override public void travel(Vec3 motion){Parity.normalize(this); super.travel(motion);} void repath(){'),
 ('int order=3','int index; int order=3'),
 ('var stack = getMainHandItem();','Parity.update(this); var stack = getMainHandItem();'),
 ('if(t!=0)Meter.targeting','Parity.target(this,acquire); if(t!=0)Meter.targeting'),
 ('float x = Mth.clamp(pitch','Parity.aim(this,spread); float x = Mth.clamp(pitch'),
 ('battle.fired.add','Parity.shot(this); battle.fired.add'),
 ('boolean applied = super.hurt(source, amount);','if(source.getEntity() instanceof Fighter)amount=8f; float hp=getHealth(); boolean applied = super.hurt(source, amount); if(source.getEntity() instanceof Fighter attacker && applied)Parity.loss(attacker,hp-getHealth(),hp);'),
 ('step = random.nextBoolean() ? 1 : -1;', 'step=1;'),
 ('void deploymentTimers(){','int delay(){return ready*10000+acquire*100+path;} void deploymentTimers(){'))
edit('StudyCheck',
 ('current=new StudyCheck(b,trials.get(step));','Parity.setup(b,origin); current=new StudyCheck(b,trials.get(step));'),
 ('+side*100003L',''),('f.deploymentTimers();','f.deploymentTimers(); Parity.spawn(f);'),
 ('if(paired)verifyOpening();','if(paired)verifyOpening(); Parity.open(r);'),
 ('int t=b.ticks;', 'int t=b.ticks; Parity.sample(r);'),
 ('String id=tag();','String id=tag(); Parity.finish(r,id);'))
Path('src/main/java/dev/sectorfall/Parity.java').write_text(Path('ci/parity/Parity.java').read_text())
