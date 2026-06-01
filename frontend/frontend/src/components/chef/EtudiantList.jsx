import React from 'react'
import { User } from 'lucide-react'

const EtudiantList = ({ etudiantsList }) => (
  <div className="glass-card">
    <h3><User size={20} className="text-primary" /> Étudiants inscrits</h3>
    {etudiantsList.length === 0 ? <p className="upload-hint">Aucun étudiant inscrit.</p> : (
      <table className="data-table">
        <thead><tr><th>Matricule / INE</th><th>Nom complet</th><th>Email</th><th>Filière</th><th>Niveau</th></tr></thead>
        <tbody>
          {etudiantsList.map(etud => (
            <tr key={etud.id}>
              <td><span className="badge pending">{etud.ine || 'N/A'}</span></td>
              <td><strong>{etud.nom}</strong> {etud.prenom}</td>
              <td>{etud.email}</td>
              <td><span className="badge approved">{etud.filiere}</span></td>
              <td>{etud.niveau}</td>
            </tr>
          ))}
        </tbody>
      </table>
    )}
  </div>
)

export default EtudiantList
