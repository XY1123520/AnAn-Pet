import base64, json, os, urllib.request

log = open('build.log', errors='ignore').read()
keys = ('e: ', 'error:', 'What went wrong', 'Execution failed', 'Caused by', 'FAILURE', '> Task', 'FAILED')
keep = [l for l in log.splitlines() if any(k in l for k in keys)]
body = '\n'.join(keep[-250:]) or log[-5000:]

url = 'https://api.github.com/repos/XY1123520/AnAn-Pet/contents/build-error.log'
data = json.dumps({
    'message': 'ci: build failure log',
    'content': base64.b64encode(body.encode()).decode(),
    'branch': 'main',
}).encode()
req = urllib.request.Request(
    url, data=data,
    headers={
        'Authorization': 'Bearer ' + os.environ['GITHUB_TOKEN'],
        'Content-Type': 'application/json',
    },
    method='PUT',
)
print(urllib.request.urlopen(req).status)
