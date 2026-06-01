USE plagiat_db;
SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM verifications;
DELETE FROM rapports;
DELETE FROM documents;
DELETE FROM themes;
DELETE FROM etudiants;
DELETE FROM utilisateurs WHERE dtype = 'Etudiant';
-- Mettre à jour le Chef de Département Informatique
UPDATE utilisateurs SET nom = 'Ouattara', prenom = 'Yacouba', email = 'yacOuatt@gmail.com' WHERE dtype = 'ChefDepartement' OR id = 3; 
SET FOREIGN_KEY_CHECKS = 1;
