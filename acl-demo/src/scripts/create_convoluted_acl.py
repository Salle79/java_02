# create_convoluted_acl.py
import json
acls = []
for i in range(2000):
    acls.append({
        "basePath": f"api/items/fakepattern{i}/.*",
        "method": "GET",
        "access": {"path": "dummy", "permission": "None"}
    })
acls.append({
    "basePath": "api/items/real/.*",
    "method": "GET",
    "access": {"path": "super.slow", "permission": "Read"}
})
with open("convoluted-acl.json", "w") as f:
    json.dump({"version": "1.0.0", "module": "convoluted", "acl": acls}, f, indent=2)