#!/bin/bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/register-etudiant -H "Content-Type: application/json" -d '{"nom":"Bot2","prenom":"AI2","dateNaissance":"2000-01-01","email":"bot2@miage.com","motDePasse":"password","ine":"123456790","filiere":"MIAGE","niveau":"MASTER"}' | grep -o '"token":"[^"]*' | cut -d'"' -f4)
if [ -z "$TOKEN" ]; then
  TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"email":"bot2@miage.com","motDePasse":"password"}' | grep -o '"token":"[^"]*' | cut -d'"' -f4)
fi
TEXT="L'intelligence artificielle est un domaine en pleine expansion. Elle permet de résoudre des problèmes complexes grâce à des algorithmes de plus en plus sophistiqués. La révolution de l'intelligence artificielle générative a ouvert des perspectives considérables dans tous les secteurs. Par exemple, la capacité à générer du texte, des images et du code avec des modèles comme ChatGPT ou Midjourney modifie profondément la façon dont nous travaillons."
DOC_ID=$(curl -s -X POST http://localhost:8080/api/documents -H "Content-Type: application/json" -H "Authorization: Bearer $TOKEN" -d "{\"titre\":\"test-ai.txt\", \"contenuBrut\":\"$TEXT\", \"etudiantId\":1}" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
echo "Doc ID: $DOC_ID"
VERIF_ID=$(curl -s -X POST http://localhost:8080/api/verifications -H "Content-Type: application/json" -H "Authorization: Bearer $TOKEN" -d "{\"typeAnalyse\":\"DOCUMENT\", \"etudiantId\":1, \"documentId\":$DOC_ID}" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
echo "Verif ID: $VERIF_ID"
sleep 5
for i in {1..12}; do
  curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/verifications/$VERIF_ID" | grep -o '"scorePlagiatInternet":[0-9.]*'
  sleep 5
done
