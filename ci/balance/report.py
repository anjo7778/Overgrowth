"""Read only the public, aggregate end-of-round evidence. Never read private assets or world data."""
from collections import Counter,defaultdict
import json,math,os,statistics as stats
from pathlib import Path

root=Path('ci/balance')
played={}
jobs={}
errors=[]
queue={}
for line in (root/'batches.txt').read_text().splitlines():
    batch,mode,size,ai,seed,leg,attempt=line.split()
    for side in ('WE' if leg=='both' else leg):
        key=mode,size,ai,seed,side
        queue[key]=attempt
for filename in sorted((root/'evidence').glob('*.jsonl')):
    for line in filename.read_text().splitlines():
        row=json.loads(line)
        job=row['id']
        assert job not in jobs,job
        jobs[job]=row
        _,mode,size,ai,seed,leg=row['name'].split()
        assert len(row['valid'])<=row['expected']
        if row['conclusion']!='success' or len(row['valid'])!=row['expected']:
            errors.append((row['failure'],job,row['expected']-len(row['valid'])))
        for g in row['valid']:
            side=g['blue']
            k=mode,size,ai,seed,side
            assert k in queue and k not in played and (leg=='both' or leg==side)
            assert g['length']==mode and g['brain']==ai and g['size']==size and g['seed']==seed
            assert g['load']=='false' and g['timeout']=='false' and g['outcome'] in ('1','2','3')
            assert g['ownerAG']==('1/2' if side=='W' else '2/1')
            x,y=map(float,g['sides'].split('/'))
            assert (x<0<y if side=='W' else y<0<x)
            assert int(g['control'])+int(g['casualty'])+sum(map(int,g['remaining'].split('/')))==2*int(g['pool'])
            assert sum(json.loads(g['leadTicks2Tie1']))==int(g['ticks'])
            assert sum(map(int,g['takes'].split('/')))==int(g['captures'])
            assert sum(map(int,g['controlBy'].split('/')))==int(g['control'])
            assert sum(map(int,g['kills'].split('/')))+int(g['other'])==sum(map(int,g['deaths'].split('/')))
            played[k]=g

def win(g,s):
    return int(g['outcome']==s)
def sign_p(v):
    n=sum(x!=0 for x in v)
    k=min(sum(x>0 for x in v),sum(x<0 for x in v))
    return min(1.,2*sum(math.comb(n,i) for i in range(k+1))/2**n)
def ci(v):
    if len(v)<15:return 'pending'
    se=stats.stdev(v)/math.sqrt(len(v))
    if not se:return 'constant'
    center=stats.mean(v)
    return '%.1f–%.1f'%(max(0,center-2.144787*se)*100,min(1,center+2.144787*se)*100)
def med(seq):
    return round(stats.median(seq),3) if seq else '-'
def differ(g,k):
    a,b=map(int,g[k].split('/'))
    return a-b
def spread(seq):
    return '/'.join('%.2f'%x for x in (min(seq),stats.median(seq),max(seq))) if seq else '-'
def outcomes(games):
    return '/'.join(str(sum(win(g,n) for g in games)) for n in '123')
def pair_delta(pairs,fn):
    result=[]
    for sign in [1,-1]:
        result.append(round(stats.mean((fn(w)+sign*fn(e))/2 for w,e in pairs),3) if pairs else '-')
    return '/'.join(map(str,result))
def sector(g):
    a=json.loads(g['pointTicks1Then2'])
    return (sum(a[:7])-sum(a[7:]))/int(g['ticks'])

lines=[]
def emit(line):
    lines.append(line)
emit(f'COUNT valid={len(played)} assignedLegs={len(queue)} recordedJobs={len(jobs)} failedJobs={len(errors)} missingFailedLegs={sum(x[2] for x in errors)}')
for reason,j,count in errors:emit(f'ERROR job={j} type={reason} missing={count}')
tests=[]
for ai in ['RC12','COORDINATED']:
    for size in ['50','100']:
        for mode in ['STANDARD','QUICK','EXTENDED','MARATHON']:
            label=ai+' '+size+' '+mode
            cell={(int(seed),side):g for (m,z,a,seed,side),g in played.items() if (m,z,a)==(mode,size,ai) and int(seed)<700000}
            games=list(cell.values())
            if not games:
                emit('PENDING '+label)
                continue
            pairs=[(cell[n,'W'],cell[n,'E']) for n in sorted({x for x,_ in cell}) if (n,'W') in cell and (n,'E') in cell]
            rates=[sum(win(g,side) for g in games)/len(games) for side in '12']
            bands=[ci([(win(w,side)+win(e,side))/2 for w,e in pairs]) for side in '12']
            sets=Counter(w['outcome']+e['outcome'] for w,e in pairs)
            score=lambda g:win(g,'1')-win(g,'2')
            if len(pairs)==15:
                for contrast,sign in [('faction',1),('end',-1)]:
                    tests.append((sign_p([score(w)+sign*score(e) for w,e in pairs]),label,contrast))
            rates_text='/'.join('%.2f'%(v*100) for v in rates)
            target=('inside' if all(.45<=r<=.55 for r in rates) else 'flag') if len(pairs)==15 else 'pending'
            emit(f'CELL {label} valid={len(games)} pairs={len(pairs)} BOD={outcomes(games)} pct={rates_text} ci95={bands[0]}/{bands[1]} target={target}')
            west=[g for (_,s),g in cell.items() if s=='W']
            east=[g for (_,s),g in cell.items() if s=='E']
            swept='/'.join(str(sets[x]) for x in ['11','22','12','21'])
            emit(f'ORIENT {label} blueWestBOD={outcomes(west)} blueEastBOD={outcomes(east)} sweepsBOWE={swept} drawPairs={len(pairs)-sum(sets[x] for x in ["11","22","12","21"])}')
            metrics={key:pair_delta(pairs,lambda g:differ(g,key)) for key in ['kills','takes','reinforcements','waves','rear','controlBy']}
            metrics['territory']=pair_delta(pairs,sector)
            metrics['live']=pair_delta(pairs,lambda g:differ(g,'rosterTicks')/int(g['ticks']))
            metrics['netWin']=pair_delta(pairs,score)
            emit('CONTRAST '+label+' '+' '.join(key+'='+v for key,v in metrics.items()))
            totals={key:'/'.join(str(sum(int(g[key].split('/')[i]) for g in games)) for i in range(2)) for key in ['kills','deaths','takes','reinforcements','waves','rear','controlBy']}
            emit('TOTAL '+label+' '+' '.join(key+'='+v for key,v in totals.items())+' uncredited='+str(sum(int(g['other']) for g in games)))
            ts=[int(g['ticks'])/1200 for g in games]
            control=sum(int(g['control']) for g in games)
            cost=control+sum(int(g['casualty']) for g in games)
            emit('PACE '+label+f' minutes={spread(ts)} control={100*control/cost:.2f} emptyGames={sum(int(g["empty"])>0 for g in games)}')
            detail=[g for g in games if 'mspt' in g]
            def metric(field,i=0):
                return med([float(g[field].split('/')[i]) for g in detail])
            emit('PERF '+label+' n='+str(len(detail))+' '+' '.join(k+'='+'/'.join(str(metric(k,i)) for i in range(m)) for k,m in [('live',1),('visible',1),('tps',1),('mspt',2),('fps',1),('framesMs',3),('heapMiB',3)]))
if len(tests)==32:
    bound=0
    for i,(p,label,contrast) in enumerate(sorted(tests)):
        bound=max(bound,min(1,p*(32-i)))
        emit(f'TEST {label} {contrast} p={p:.7g} holm={bound:.7g} significant={bound<=.05}')
else:
    emit('HOLM pending until all 32 registered contrasts are complete')
for line in lines:print('BAL '+line)
if os.environ.get('GITHUB_STEP_SUMMARY'):
    with open(os.environ['GITHUB_STEP_SUMMARY'],'a') as out:
        out.write(chr(96)*3+'text\n'+'\n'.join(lines)+'\n'+chr(96)*3+'\n')
