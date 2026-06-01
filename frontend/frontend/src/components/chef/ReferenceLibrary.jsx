import React from 'react'
import { Library, CheckCircle, FileDown } from 'lucide-react'

const ReferenceLibrary = ({ referenceDocs, onRefresh, onDownload }) => {
  return (
    <div className="glass-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <h3><Library size={20} className="text-primary" /> Bibliothèque de Référence locale</h3>
        <button className="btn-sm" onClick={onRefresh}>Actualiser la base</button>
      </div>
      <p style={{ marginBottom: '1.5rem', color: 'var(--text-muted)', fontSize: '0.9em' }}>
        Voici la liste exhaustive des documents utilisés comme base de comparaison pour la détection de plagiat locale.
        Cela inclut les travaux validés par la direction et les documents de référence système.
      </p>
      {referenceDocs.length === 0 ? <p className="upload-hint">La bibliothèque est vide ou en cours de chargement.</p> : (
        <table className="data-table">
          <thead>
            <tr>
              <th>Type / Origine</th>
              <th>Titre du Document</th>
              <th>Date d'indexation</th>
              <th>Statut</th>
              <th style={{ textAlign: 'center' }}>Action</th>
            </tr>
          </thead>
          <tbody>
            {referenceDocs.map((doc) => (
              <tr key={doc.id}>
                <td>
                  {doc.etudiant ? (
                    <>
                      <span style={{ fontWeight: '600' }}>{doc.etudiant.prenom} {doc.etudiant.nom}</span>
                      <br /><small style={{ color: 'var(--text-muted)' }}>Étudiant ({doc.etudiant.filiere})</small>
                    </>
                  ) : (
                    <span className="badge pending" style={{ padding: '4px 8px' }}>Référence Système</span>
                  )}
                </td>
                <td style={{ fontWeight: '500' }}>{doc.titre}</td>
                <td>{new Date(doc.dateSoumission).toLocaleDateString('fr-FR')}</td>
                <td>
                  <span className="badge approved" style={{ display: 'flex', alignItems: 'center', gap: '4px', width: 'fit-content' }}>
                    <CheckCircle size={12} /> Indexé
                  </span>
                </td>
                <td style={{ textAlign: 'center' }}>
                  <button className="btn-sm" onClick={() => onDownload(doc)} title="Télécharger le document">
                    <FileDown size={14} />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  )
}

export default ReferenceLibrary
