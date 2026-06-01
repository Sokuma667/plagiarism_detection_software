import React from 'react'
import { ShieldCheck } from 'lucide-react'
import StatusBadge from '../common/StatusBadge'

const SubmissionsFollowUp = ({
  studentDocuments,
  studentThemes,
  onRefresh,
  onViewDetail
}) => {
  const getStatusLabel = (item) => {
    if (item.statut === 'VALIDE_FINAL') return 'Accepté'
    if (item.statut === 'REJETE_FINAL') return 'Refusé'
    if (item.statut === 'VALIDE_DA' || item.statut === 'REJETE_DA') return 'En transmission'
    if (item.statut === 'VALIDE_CHEF') return 'En attente Direction'
    return 'Soumis'
  }

  return (
    <div className="glass-card" style={{ marginTop: '0' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <h3><ShieldCheck size={20} className="text-primary" /> Suivi Global de vos Dépôts</h3>
        <button className="btn-sm" onClick={onRefresh}>Actualiser</button>
      </div>

      <div style={{ overflowX: 'auto' }}>
        <h4 style={{ marginBottom: '10px', marginTop: '10px', color: 'var(--text-main)' }}>Vos Documents</h4>
        <table className="data-table">
          <thead><tr><th>Titre</th><th>Date</th><th>Statut</th><th>Détails</th></tr></thead>
          <tbody>
            {studentDocuments.map((item, idx) => (
              <tr key={idx}>
                <td>{item.titre}</td>
                <td>{item.dateSoumission ? new Date(item.dateSoumission).toLocaleDateString('fr-FR') : '-'}</td>
                <td>
                  <StatusBadge statut={item.statut} label={getStatusLabel(item)} />
                </td>
                <td>
                  <button className="btn-sm" onClick={() => onViewDetail({ type: 'Document', data: item })}>Consulter</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        <h4 style={{ marginBottom: '10px', marginTop: '2rem', color: 'var(--text-main)' }}>Vos Thèmes</h4>
        <table className="data-table">
          <thead><tr><th>Sujet</th><th>Date</th><th>Statut</th><th>Détails</th></tr></thead>
          <tbody>
            {studentThemes.map((item, idx) => (
              <tr key={idx}>
                <td>{item.intitule}</td>
                <td>{item.dateSoumission ? new Date(item.dateSoumission).toLocaleDateString('fr-FR') : '-'}</td>
                <td>
                  <StatusBadge statut={item.statut} label={getStatusLabel(item)} />
                </td>
                <td>
                  <button className="btn-sm" onClick={() => onViewDetail({ type: 'Thème', data: item })}>Consulter</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {([...studentThemes, ...studentDocuments].length === 0) && (
        <p className="upload-hint" style={{ marginTop: '1rem' }}>Aucun élément dans cette catégorie.</p>
      )}
    </div>
  )
}

export default SubmissionsFollowUp
