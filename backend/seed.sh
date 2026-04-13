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

extract_id() {
  python3 - <<'PY'
import json,sys
try:
  data=json.load(sys.stdin)
  print(data.get("id",""))
except Exception:
  print("")
PY
}

is_error_response() {
  python3 - <<'PY'
import json,sys
try:
  data=json.load(sys.stdin)
  if isinstance(data, dict) and data.get("status"):
    print("yes")
  else:
    print("")
except Exception:
  print("")
PY
}

find_id_by_email() {
  EMAIL="$1" python3 - <<'PY'
import json,os,sys
email=os.environ.get("EMAIL")
try:
  data=json.load(sys.stdin)
  if isinstance(data, dict):
    print("")
    raise SystemExit
  for item in data:
    if item.get("email") == email:
      print(item.get("id",""))
      break
except Exception:
  print("")
PY
}

find_departement_id() {
  python3 - <<'PY'
import json,sys
try:
  data=json.load(sys.stdin)
  if isinstance(data, dict):
    print("")
    raise SystemExit
  for item in data:
    if item.get("nomDepartement") == "Informatique":
      print(item.get("id",""))
      break
except Exception:
  print("")
PY
}

ensure_etudiant() {
  local email="awa.kone@example.com"
  local ine="INE12345"
  local check
  check=$(get "/api/auth/etudiants/check?email=$email&ine=$ine")
  if printf '%s' "$check" | grep -q '"emailUsed":true'; then
    echo ""
    return
  fi
  local payload='{"nom":"Kone","prenom":"Awa","dateNaissance":"2000-01-15","email":"awa.kone@example.com","motDePasse":"pass123","ine":"INE12345","filiere":"MIAGE","niveau":"MASTER"}'
  local json
  json=$(post /api/auth/register-etudiant "$payload")
  printf '%s' "$json" | extract_id
}

ensure_chef() {
  local email="moussa.traore@example.com"
  local list
  list=$(get /api/chef-dpt)
  local id
  id=$(printf '%s' "$list" | find_id_by_email "$email")
  if [[ -n "$id" ]]; then
    echo "$id"
    return
  fi
  local payload='{"nom":"Traore","prenom":"Moussa","dateNaissance":"1980-05-10","email":"moussa.traore@example.com","motDePasse":"pass123"}'
  local json
  json=$(post /api/chef-dpt "$payload")
  local err
  err=$(printf '%s' "$json" | is_error_response)
  if [[ -n "$err" ]]; then
    echo "Erreur création chef: $json" >&2
    echo ""
    return
  fi
  local created_id
  created_id=$(printf '%s' "$json" | extract_id)
  if [[ -n "$created_id" ]]; then
    echo "$created_id"
    return
  fi
  list=$(get /api/chef-dpt)
  printf '%s' "$list" | find_id_by_email "$email"
}

ensure_da() {
  local email="aminata.sawadogo@example.com"
  local list
  list=$(get /api/directeurs-adjoints)
  local id
  id=$(printf '%s' "$list" | find_id_by_email "$email")
  if [[ -n "$id" ]]; then
    echo "$id"
    return
  fi
  local payload='{"nom":"Sawadogo","prenom":"Aminata","dateNaissance":"1975-03-20","email":"aminata.sawadogo@example.com","motDePasse":"pass123"}'
  local json
  json=$(post /api/directeurs-adjoints "$payload")
  local err
  err=$(printf '%s' "$json" | is_error_response)
  if [[ -n "$err" ]]; then
    echo "Erreur création DA: $json" >&2
    echo ""
    return
  fi
  local created_id
  created_id=$(printf '%s' "$json" | extract_id)
  if [[ -n "$created_id" ]]; then
    echo "$created_id"
    return
  fi
  list=$(get /api/directeurs-adjoints)
  printf '%s' "$list" | find_id_by_email "$email"
}

ensure_departement() {
  local chef_id="$1"
  local list
  list=$(get /api/departements)
  local id
  id=$(printf '%s' "$list" | find_departement_id)
  if [[ -n "$id" ]]; then
    echo "$id"
    return
  fi
  local json
  json=$(post /api/departements "{\"nomDepartement\":\"Informatique\",\"chefDptId\":$chef_id,\"filieres\":[\"MIAGE\",\"ADB\",\"ABF\",\"MID\",\"CCA\"]}")
  printf '%s' "$json" | extract_id
}

echo "Création ou récupération étudiant..."
ETU_ID=$(ensure_etudiant)

echo "Création ou récupération chef de département..."
CHEF_ID=$(ensure_chef)

echo "Création ou récupération directeur adjoint..."
DA_ID=$(ensure_da)

echo "Création ou récupération departement..."
DEPT_ID=$(ensure_departement "$CHEF_ID")

cat <<OUT
OK
- Etudiant ID: $ETU_ID
- Chef Dpt ID: $CHEF_ID
- Directeur Adjoint ID: $DA_ID
- Departement ID: $DEPT_ID
OUT
