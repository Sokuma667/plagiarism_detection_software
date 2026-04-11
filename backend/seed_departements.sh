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

echo "Création des départements (un par filière)"

post /api/departements '{"nomDepartement":"MIAGE","filieres":["MIAGE"]}'
echo
post /api/departements '{"nomDepartement":"ADB","filieres":["ADB"]}'
echo
post /api/departements '{"nomDepartement":"ABF","filieres":["ABF"]}'
echo
post /api/departements '{"nomDepartement":"MID","filieres":["MID"]}'
echo
post /api/departements '{"nomDepartement":"CCA","filieres":["CCA"]}'
echo
