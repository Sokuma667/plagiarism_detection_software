#!/usr/bin/env bash
set -euo pipefail

API_URL=${API_URL:-http://localhost:8080}

echo "--- Seeding Reference Themes with Auth ---"

# Function to login and get both token and userId
login_info() {
  local email="$1"
  local pass="$2"
  curl -s -X POST "$API_URL/api/auth/login" \
    -H 'Content-Type: application/json' \
    -d "{\"email\":\"$email\", \"motDePasse\":\"$pass\"}"
}

# 1. Login or Register Student
STU_EMAIL="ref.student@example.com"
STU_PASS="pass123"
echo "Logging in student..."
STU_AUTH=$(login_info "$STU_EMAIL" "$STU_PASS")
STU_TOKEN=$(echo "$STU_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('token', ''))")
STU_ID=$(echo "$STU_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('id', ''))")

if [ -z "$STU_TOKEN" ]; then
    echo "Student login failed, trying to register..."
    STU_PAYLOAD="{\"nom\":\"Reference\",\"prenom\":\"Student\",\"dateNaissance\":\"2000-01-01\",\"email\":\"$STU_EMAIL\",\"motDePasse\":\"$STU_PASS\",\"ine\":\"REF001\",\"filiere\":\"MIAGE\",\"niveau\":\"MASTER\"}"
    STU_AUTH=$(curl -s -X POST "$API_URL/api/auth/register-etudiant" -H 'Content-Type: application/json' -d "$STU_PAYLOAD")
    STU_TOKEN=$(echo "$STU_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('token', ''))")
    STU_ID=$(echo "$STU_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('id', ''))")
fi

# 2. Login Chef and DA
CHEF_EMAIL="yacOuatt@gmail.com"
DA_EMAIL="aminata.sawadogo@example.com"

echo "Logging in Chef..."
CHEF_AUTH=$(login_info "$CHEF_EMAIL" "pass123")
CHEF_TOKEN=$(echo "$CHEF_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('token', ''))")
CHEF_ID=$(echo "$CHEF_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('id', ''))")

echo "Logging in DA..."
DA_AUTH=$(login_info "$DA_EMAIL" "pass123")
DA_TOKEN=$(echo "$DA_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('token', ''))")
DA_ID=$(echo "$DA_AUTH" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('id', ''))")

echo "Using Student: $STU_ID, Chef: $CHEF_ID, DA: $DA_ID"

if [ -z "$CHEF_TOKEN" ] || [ -z "$DA_TOKEN" ] || [ -z "$STU_ID" ]; then
    echo "Error: Authentication failed."
    exit 1
fi

THEMES=(
    "conception, développement et intégration d'un module de gestion des expressions de besoins dans l'ERP DOLIBARR, cas de l'URCN"
    "Développement d'une plateforme de modernisation et de traçabilité des services de sécurité privée"
    ".Mise en place d'un outil de prospection mobile, du CRM pour l'analyse géomarketing et l'exploitation des données commerciales"
    ".développement d'une plateforme de gestion des réclamations de notes"
    "Conception et développement d'une application de collaboration et de planification de tâches"
    "Mise en place d'une application de gestion des événements scolaires"
)

for THEME_TEXT in "${THEMES[@]}"; do
    echo "Adding theme: ${THEME_TEXT:0:40}..."
    
    # Submit as Student
    SUBMIT_JSON=$(curl -s -X POST "$API_URL/api/themes" \
      -H 'Content-Type: application/json' \
      -H "Authorization: Bearer $STU_TOKEN" \
      -d "{\"etudiantId\":$STU_ID, \"intitule\":\"$THEME_TEXT\"}")
    
    TID=$(echo "$SUBMIT_JSON" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('id', ''))")
    
    if [ -n "$TID" ]; then
        # Validate by Chef
        curl -s -X POST "$API_URL/api/themes/$TID/valider-chef" \
          -H 'Content-Type: application/json' \
          -H "Authorization: Bearer $CHEF_TOKEN" \
          -d "{\"validateurId\":$CHEF_ID, \"rapport\":\"Approuvé par le système de référence\"}" > /dev/null
        
        # Validate by DA
        curl -s -X POST "$API_URL/api/themes/$TID/valider-da" \
          -H 'Content-Type: application/json' \
          -H "Authorization: Bearer $DA_TOKEN" \
          -d "{\"validateurId\":$DA_ID, \"rapport\":\"Ajouté à la base de référence locale\"}" > /dev/null
        
        echo "✅ Theme $TID validated and added to reference base."
    else
        echo "❌ Failed to submit theme: $THEME_TEXT. Response: $SUBMIT_JSON"
    fi
done

echo "--- Seed Completed ---"
