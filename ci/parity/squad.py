from instrument import edit, Path, os
assert os.environ['SF_PARITY_SQUAD_ONLY']=='1' and os.environ['SF_FACTION']=='COORDINATED'
Path('src/main/java/dev/sectorfall/LocalSquads.java').write_text(Path('ci/parity/LocalSquads.java').read_text())
command=Path('src/main/java/dev/sectorfall/CommandAI.java')
prefix,marker,tail=command.read_text().partition('    void loss(int side,Vec3 position){')
assert marker and 'void tick(boolean urgent)' in tail and tail.strip().endswith('}')
command.write_text(prefix+'''    void loss(int side,Vec3 position){}
    void tick(boolean urgent){LocalSquads.tick(r,urgent);}
}
''')
edit('CommandAI',
    ('updates++;','throwIfCommanded(); updates++;'),
    ('void assess(', 'void throwIfCommanded(){throw new IllegalStateException("Commander enabled");} void assess('),
    ('LivingEntity contact(Fighter f){','LivingEntity contact(Fighter f){ if(Parity.live)LocalSquads.contacts[LocalSquads.side(f)]++;'))
edit('ConquestTactics',('private void plan(){','private void plan(){ if(Parity.live)throw new IllegalStateException("Global assignment");'))
edit('GuardCover',('f.getId()', 'f.index'),('Vec3 center=r.points[f.order];','if(Parity.live)LocalSquads.coverChecks[LocalSquads.side(f)]++; Vec3 center=r.points[f.order];'))
edit('Parity',
    ('var a=stat(f);\n        if(tick!=','LocalSquads.observe(f); var a=stat(f);\n        if(tick!='),
    ('live=false;', 'LocalSquads.verify(r); live=false;'),
    ('mode="+r.brain','mode=SQUAD_ONLY"'))
if os.environ['SF_FIXTURE']=='drill':
    edit('Parity',
    ('geometry(b,o,false);','''for(int x:new int[]{-3,3})for(int z=-1;z<=1;z++)for(int y=0;y<2;y++)
                require(b.level.setBlockAndUpdate(o.offset(x,y,z),Blocks.STONE.defaultBlockState()),"ring wall");
            geometry(b,o,false);'''),
    ('solid==50','solid==62'))
edit('StudyCheck',('+" brain="+job.brain','+" brain=SQUAD_ONLY"'))
