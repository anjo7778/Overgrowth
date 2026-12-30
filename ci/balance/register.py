"""Only newly appended, previously unassigned pairs may enter this matrix."""
import json, os, pathlib, subprocess

root = pathlib.Path('ci/balance')
queue = root/'batches.txt'
def committed(path):
    ref = os.environ['BASE']+':'+str(path)
    if subprocess.run(['git','cat-file','-e',ref],capture_output=True).returncode:
        return []
    return subprocess.check_output(['git','show',ref],text=True).splitlines()
old = committed(queue)
lines = queue.read_text().splitlines()
assert lines[:len(old)] == old and len(lines)>len(old)
jobs = []
seen = set()
assigned = set()
for i,line in enumerate(lines):
    batch,mode,size,brain,seed,leg,attempt = line.split()
    assert mode in ['STANDARD','QUICK','EXTENDED','MARATHON']
    assert size in ['50','100'] and brain in ['RC12','COORDINATED']
    assert leg in ['W','E','both'] and seed.isdigit() and attempt.isdigit()
    assert 614101<=int(seed)<=614145 or 714101<=int(seed)<=714145
    assert batch.isalnum()
    for side in ('WE' if leg=='both' else leg):
        key = (mode,size,brain,seed,side)
        assert (key,attempt) not in seen
        if int(attempt):
            assert (key,str(int(attempt)-1)) in seen and i>=1
            if i>=len(old):
                closed = committed(root/'incomplete.txt')
                assert ' '.join((*key,str(int(attempt)-1))) in closed
        else:
            assert key not in assigned
        assigned.add(key)
        seen.add((key,attempt))
    if i>=len(old):
        jobs.append(dict(mode=mode,size=size,brain=brain,seed=seed,leg=leg))
assert 1<=len(jobs)<=60
with open(os.environ['GITHUB_OUTPUT'],'a') as fh:
    print('matrix='+json.dumps({'include':jobs}),file=fh)
print('Assigned legs',len(assigned),'new jobs',len(jobs))
