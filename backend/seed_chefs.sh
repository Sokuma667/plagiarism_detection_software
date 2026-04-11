#!/usr/bin/env bash
set -euo pipefail

API_URL=${API_URL:-http://localhost:8080}

post() {
  local path="$1"
  local body="$2"
  curl -s -X POST "$API_URL$path" \
    -H 'Content-Type: application/json' \
    -d "$body"
}

get() {
  local path="$1"
  curl -s "$API_URL$path"
}

find_dept_id() {
  NOM="$1" python3 - <<'PY'
import json,os,sys
nom=os.environ.get("NOM")
try:
  data=json.load(sys.stdin)
  for item in data:
    if item.get("nomDepartement") == nom:
      print(item.get("id",""))
      break
except Exception:
  print("")
PY
}

find_chef_id_by_email() {
  EMAIL="$1" python3 - <<'PY'
import json,os,sys
email=os.environ.get("EMAIL")
try:
  data=json.load(sys.stdin)
  for item in data:
    if item.get("email") == email:
      print(item.get("id",""))
      break
except Exception:
  print("")
PY
}

ensure_chef() {
  local nom="$1"
  local prenom="$2"
  local email="$3"
  local payload
  payload=$(printf '{"nom":"%s","prenom":"%s","email":"%s","motDePasse":"pass123"}' "$nom" "$prenom" "$email")
  local list
  list=$(get /api/chef-dpt)
  local id
  id=$(printf '%s' "$list" | find_chef_id_by_email "$email")
  if [[ -n "$id" ]]; then
    echo "$id"
    return
  fi
  local json
  json=$(post /api/chef-dpt "$payload")
  python3 - <<'PY'
import json,sys
try:
  data=json.load(sys.stdin)
  print(data.get("id",""))
except Exception:
  print("")
PY
  <<< "$json"
}

assign_chef() {
  local dept_id="$1"
  local chef_id="$2"
  post "/api/departements/$dept_id/chef" "{\"chefDptId\":$chef_id}" > /dev/null
}

DEPTS=$(get /api/departements)

MIAGE_ID=$(printf '%s' "$DEPTS" | find_dept_id MIAGE)
ADB_ID=$(printf '%s' "$DEPTS" | find_dept_id ADB)
ABF_ID=$(printf '%s' "$DEPTS" | find_dept_id ABF)
MID_ID=$(printf '%s' "$DEPTS" | find_dept_id MID)
CCA_ID=$(printf '%s' "$DEPTS" | find_dept_id CCA)

CHEF_MIAGE=$(ensure_chef "Ouattara" "Dr Yacouba" "yacouba.ouattara@univ.bf")
CHEF_ADB=$(ensure_chef "Kabore" "Clarisse" "clarisse.kabore@univ.bf")
CHEF_ABF=$(ensure_chef "Zongo" "Seydou" "seydou.zongo@univ.bf")
CHEF_MID=$(ensure_chef "Sawadogo" "Fatou" "fatou.sawadogo@univ.bf")
CHEF_CCA=$(ensure_chef "Traore" "Issa" "issa.traore@univ.bf")

if [[ -n "$MIAGE_ID" && -n "$CHEF_MIAGE" ]]; then assign_chef "$MIAGE_ID" "$CHEF_MIAGE"; fi
if [[ -n "$ADB_ID" && -n "$CHEF_ADB" ]]; then assign_chef "$ADB_ID" "$CHEF_ADB"; fi
if [[ -n "$ABF_ID" && -n "$CHEF_ABF" ]]; then assign_chef "$ABF_ID" "$CHEF_ABF"; fi
if [[ -n "$MID_ID" && -n "$CHEF_MID" ]]; then assign_chef "$MID_ID" "$CHEF_MID"; fi
if [[ -n "$CCA_ID" && -n "$CHEF_CCA" ]]; then assign_chef "$CCA_ID" "$CHEF_CCA"; fi

cat <<OUT
OK
- Departements: MIAGE=$MIAGE_ID ADB=$ADB_ID ABF=$ABF_ID MID=$MID_ID CCA=$CCA_ID
- Chefs: MIAGE=$CHEF_MIAGE ADB=$CHEF_ADB ABF=$CHEF_ABF MID=$CHEF_MID CCA=$CHEF_CCA
OUT
