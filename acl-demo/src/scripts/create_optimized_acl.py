import json

NUM_RULES = 5000  # You can adjust this number for larger or smaller schemas

acls = []
for i in range(NUM_RULES):
    acls.append({
        "basePath": f"api/good/{i}",
        "method": "GET",
        "access": {
            "path": f"good.resource.{i}",
            "permission": "Read"
        }
    })

# Add a single "real" rule that you will check in your profiler/main
acls.append({
    "basePath": "api/good/real",
    "method": "GET",
    "access": {
        "path": "good.resource.real",
        "permission": "Read"
    }
})

schema = {
    "version": "1.0.0",
    "module": "good-large",
    "acl": acls
}

with open("good-large-acl.json", "w") as f:
    json.dump(schema, f, indent=2)

print("Wrote good-large-acl.json with", len(acls), "rules.")