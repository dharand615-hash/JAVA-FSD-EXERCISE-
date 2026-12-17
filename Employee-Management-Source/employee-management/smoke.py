"""Run with Python 3 against a freshly started local demo."""
import json
from urllib.request import Request, build_opener, ProxyHandler
from urllib.error import HTTPError
from pathlib import Path
from datetime import date

client = build_opener(ProxyHandler({}))
def check(method, path, status=200, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = Request('http://127.0.0.1:8080'+path, data, {'Content-Type':'application/json'}, method=method)
    try:
        result = client.open(req, timeout=10)
    except HTTPError as err:
        result = err
    raw = result.read()
    print(method, path, result.code)
    assert result.code == status, raw[:500]
    if 'json' in result.headers.get('Content-Type',''):
        return json.loads(raw)
    assert raw

for path in ['/swagger-ui/index.html','/swagger-ui/swagger-initializer.js','/swagger-ui/swagger-ui-bundle.js','/v3/api-docs/swagger-config','/v3/api-docs']:
    check('GET',path)
base = '/api/employees'
employee = json.loads(Path('employee.json').read_text())
employee['joiningDate'] = date.today().isoformat()
assert check('GET',base)['data'] == []
saved = check('POST',base,201,employee)['data']
item = base+'/'+str(saved['employeeId'])
assert check('GET',item)['data'] == saved
assert check('GET',base)['data'] == [saved]
check('POST',base,409,dict(employee,email='ARUN@example.com',mobileNumber='8888888888'))
check('POST',base,409,dict(employee,email='other@example.com'))
for change in [dict(salary=9999),dict(skills=[]),dict(dateOfBirth='2020-01-01'),dict(joiningDate='2000-01-01'),dict(department='invalid')]:
    check('POST',base,400,dict(employee,**change))
for suffix in ['/department/it','/type/full_time']:
    assert check('GET',base+suffix)['data'] == [saved]
assert check('PUT',item,200,dict(employee,department='HR'))['data']['department']=='HR'
assert check('GET',base+'/department/IT')['data']==[]
check('DELETE',item)
check('GET',item,404)
check('GET',base+'/abc',400)
print('All checks passed')
