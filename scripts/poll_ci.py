import subprocess
import urllib.request
import json
import time
import sys

def get_token():
    proc = subprocess.Popen(['git', 'credential', 'fill'], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    out, _ = proc.communicate('protocol=https\nhost=github.com\n\n')
    for line in out.splitlines():
        if line.startswith('password='):
            return line.split('=', 1)[1]
    return None

token = get_token()
headers = {'Authorization': f'Bearer {token}', 'Accept': 'application/vnd.github.v3+json'}

proc = subprocess.run(['git', 'rev-parse', '--short', 'HEAD'], stdout=subprocess.PIPE, text=True)
target_sha = proc.stdout.strip()
print(f'Starting closed-loop polling on GitHub Actions for target commit {target_sha}...')
completed = False

for attempt in range(60): # up to 10 minutes
    try:
        url = 'https://api.github.com/repos/luckyraj45002-prog/Yantracharya/actions/runs?branch=main&per_page=1'
        req = urllib.request.Request(url, headers=headers)
        with urllib.request.urlopen(req) as resp:
            data = json.loads(resp.read().decode('utf-8'))
        
        runs = data.get('workflow_runs', [])
        if runs:
            r = runs[0]
            run_id = r.get('id')
            head_sha = r.get('head_sha', '')[:7]
            status = r.get('status')
            conclusion = r.get('conclusion')
            cur_time = time.strftime('%H:%M:%S')
            print(f'[{cur_time}] Run ID: {run_id} | SHA: {head_sha} | Status: {status} | Conclusion: {conclusion}')
            
            if head_sha.startswith(target_sha) or target_sha in head_sha:
                if status == 'completed':
                    if conclusion == 'success':
                        print(f'SUCCESS! Run {run_id} on {head_sha} succeeded!')
                        completed = True
                        break
                    else:
                        print(f'FAILED: Run {run_id} on {head_sha} finished with conclusion: {conclusion}')
                        sys.exit(1)
        else:
            print('No workflow runs found yet...')
    except Exception as e:
        print('Polling error:', e)
    time.sleep(10)

if not completed:
    print('Timed out waiting for run to complete.')
    sys.exit(2)

# Check release asset
print('\nVerifying release asset in latest-debug...')
rel_url = 'https://api.github.com/repos/luckyraj45002-prog/Yantracharya/releases/tags/latest-debug'
try:
    req = urllib.request.Request(rel_url, headers=headers)
    with urllib.request.urlopen(req) as resp:
        rel_data = json.loads(resp.read().decode('utf-8'))
    print(f'Release Name: {rel_data.get("name")}')
    print(f'Published At: {rel_data.get("published_at")}')
    for asset in rel_data.get('assets', []):
        print(f'  Asset: {asset.get("name")} | Size: {asset.get("size")} bytes | Updated: {asset.get("updated_at")}')
except Exception as e:
    print('Release check error:', e)
