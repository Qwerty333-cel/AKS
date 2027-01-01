"""Проверка на тестовой базе. Журнал сохраняет события после удаления записей."""
import json
import sys
import time
import uuid
from urllib import error, request
from xml.etree import ElementTree as ET

url = (sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8090").rstrip("/") + "/api/"


def call(path, method="GET", data=None, status=200, xml=False):
    fmt = "application/xml" if xml else "application/json"
    body = None if data is None else (data if xml else json.dumps(data)).encode()
    req = request.Request(url + path, data=body, method=method,
                          headers={"Content-Type": fmt, "Accept": fmt})
    try:
        response = request.urlopen(req, timeout=15)
    except error.HTTPError as exc:
        response = exc
    with response:
        raw = response.read()
        assert response.status == status, (method, path, response.status, raw.decode()[:800])
    if xml:
        assert b'<?xml-stylesheet' in raw and b'/catalog.xsl' in raw
        return ET.fromstring(raw)
    return json.loads(raw) if raw else None


events = call("info")["events"]
destination = call("groups")[0]["id"]
key = uuid.uuid4().hex[:8].upper()
group = dict(code="TEST-" + key, program="Тест", course=1, curator="Тестовый Куратор")
g = call("groups", "POST", group, 201)
gp = "groups/" + str(g["id"])
group["course"] = 2
call(gp, "PUT", group)
assert call(gp)["course"] == 2
call("groups", "POST", group, 409)

s = dict(name="Тестовый Студент", email=key + "@example.org",
         age=20, funding="BUDGET", groupId=g["id"])
call("students", "POST", dict(s, age=7), 400)
student = call("students", "POST", s, 201)
sp = "students/" + str(student["id"])
call("students", "POST", s, 409)
call(gp, "DELETE", status=409)

if events:
    members = "students?groupId=" + str(g["id"])
    assert len(call(members, xml=True)) == 1
    node = call(sp, xml=True)
    node.find("groupId").text = str(destination)
    call(sp, "PUT", ET.tostring(node, encoding="unicode"), xml=True)
    assert call(members) == []
else:
    call(sp, "PUT", dict(s, groupId=destination))
assert call(sp)["groupId"] == destination
call(gp, "DELETE", status=204)
call(gp, status=404)
call(sp, "DELETE", status=204)
call(sp, status=404)

if events:
    for _ in range(30):
        changes = [a for a in call("audit") if key.lower() in a["details"].lower()]
        mail = [n for n in call("notices") if key.lower() in n["body"].lower()]
        if len(changes) == 6 and len(mail) == 2:
            break
        time.sleep(.5)
    assert len(changes) == 6 and len(mail) == 2, (changes, mail)
    assert {(a["kind"], a["action"]) for a in changes} == {
        (kind, action) for kind in ("group", "student") for action in ("CREATE", "UPDATE", "DELETE")
    }
    assert {n["id"] for n in mail} == {a["id"] for a in changes if a["action"] == "DELETE"}
    print("JMS OK")
print(url, "OK")
