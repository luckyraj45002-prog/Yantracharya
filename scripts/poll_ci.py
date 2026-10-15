#!/usr/bin/env python3
"""
Poll GitHub Actions workflow runs for commit 1bdf71a until completed.
"""

import json
import subprocess
import time
import urllib.request
import urllib.error
import sys

def get_github_token():
    try:
        p = subprocess.Popen(['git', 'credential', 'fill'], stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True)
        out, _ = p.communicate('protocol=https\nhost=github.com\n\n')
        for line in out.splitlines():
            if line.startswith('password='):
                return line.split('=', 1)[1]
    except Exception as e:
        print(f"Warning: could not get token from git credential: {e}")
    return None

def poll_ci(target_sha=None):
    token = get_github_token()
    headers = {
        'User-Agent': 'Yantracharya-CI-Poller',
        'Accept': 'application/vnd.github.v3+json',
    }
    if token:
        headers['Authorization'] = f'Bearer {token}'

    api_url = 'https://api.github.com/repos/luckyraj45002-prog/Yantracharya/actions/runs?branch=main&per_page=5'

    print(f"Starting GitHub Actions CI polling (Target SHA: {target_sha or 'latest'})...")

    while True:
        try:
            req = urllib.request.Request(api_url, headers=headers)
            with urllib.request.urlopen(req, timeout=10) as resp:
                data = json.loads(resp.read().decode('utf-8'))
                runs = data.get('workflow_runs', [])
                if not runs:
                    print("No workflow runs found. Waiting 10s...")
                    time.sleep(10)
                    continue

                matched_run = None
                if target_sha:
                    for r in runs:
                        if r.get('head_sha', '').startswith(target_sha):
                            matched_run = r
                            break
                if not matched_run:
                    matched_run = runs[0]

                run_id = matched_run.get('id')
                status = matched_run.get('status')
                conclusion = matched_run.get('conclusion')
                head_sha = matched_run.get('head_sha')[:7]
                run_number = matched_run.get('run_number')
                name = matched_run.get('name')

                print(f"[Run #{run_number} - {name} ({head_sha})] Status: {status} | Conclusion: {conclusion}")

                if status == 'completed':
                    if conclusion == 'success':
                        print(f"\nSUCCESS: Workflow run {run_id} completed successfully for commit {head_sha}!")
                        sys.exit(0)
                    else:
                        print(f"\nFAILURE: Workflow run {run_id} finished with conclusion: '{conclusion}'")
                        sys.exit(1)

        except Exception as e:
            print(f"HTTP/Network error while polling: {e}. Retrying in 10s...")

        time.sleep(10)

class NoAuthRedirectHandler(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        new_req = super().redirect_request(req, fp, code, msg, headers, newurl)
        if new_req and 'blob.core.windows.net' in newurl:
            if 'Authorization' in new_req.headers:
                del new_req.headers['Authorization']
            if 'authorization' in new_req.headers:
                del new_req.headers['authorization']
        return new_req

def fetch_failed_job_logs(run_id):
    token = get_github_token()
    headers = {
        'User-Agent': 'Yantracharya-CI-Poller',
        'Accept': 'application/vnd.github.v3+json',
    }
    if token:
        headers['Authorization'] = f'Bearer {token}'

    api_url = f'https://api.github.com/repos/luckyraj45002-prog/Yantracharya/actions/runs/{run_id}/jobs'
    try:
        req = urllib.request.Request(api_url, headers=headers)
        with urllib.request.urlopen(req, timeout=10) as resp:
            data = json.loads(resp.read().decode('utf-8'))
            for j in data.get('jobs', []):
                job_id = j.get('id')
                name = j.get('name')
                conclusion = j.get('conclusion')
                print(f"Job: {name} (ID: {job_id}) -> {conclusion}")
                if conclusion != 'success':
                    # fetch raw log
                    log_url = f'https://api.github.com/repos/luckyraj45002-prog/Yantracharya/actions/jobs/{job_id}/logs'
                    log_req = urllib.request.Request(log_url, headers=headers)
                    opener = urllib.request.build_opener(NoAuthRedirectHandler())
                    try:
                        with opener.open(log_req, timeout=20) as log_resp:
                            raw_log = log_resp.read().decode('utf-8', errors='replace')
                            print(f"\n--- FAILED LOG SNIPPET FOR JOB {job_id} ---")
                            for line in raw_log.splitlines():
                                if any(x in line for x in ['error:', 'Error', 'FAILED', 'FAILURE', '.java:']):
                                    print(line)
                    except Exception as le:
                        print(f"Could not fetch log: {le}")
    except Exception as e:
        print(f"Error fetching jobs: {e}")

if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == '--log':
        fetch_failed_job_logs(sys.argv[2] if len(sys.argv) > 2 else "38721102122")
    else:
        target = sys.argv[1] if len(sys.argv) > 1 else "1bdf71a"
        poll_ci(target)
