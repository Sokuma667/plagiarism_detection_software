import React from 'react'
import { FileDown } from 'lucide-react'
import StatusBadge from '../common/StatusBadge'

const DAWorkspace = ({
  activeTab,
  daThemes,
  daDocuments,
  currentDA,
  onDecision,
  onPlagiarismCheck,
  onDownloadRapport,
  onDownloadDocument,
  refreshDaWorkspace
}) => {
  const themes = daThemes.filter(t => {
    if (t.etudiant?.nom === 'Reference') return false
    if (activeTab === 'en_attente') return t.statut === 'VALIDE_CHEF' || t.statut === 'REJETE_CHEF'
    if (activeTab === 'valides') return t.statut === 'VALIDE_DA' || t.statut === 'VALIDE_FINAL'
    if (activeTab === 'rejetes') return t.statut === 'REJETE_DA' || t.statut === 'REJETE_FINAL'
    return false
  })

  const docs = daDocuments.filter(d => {
    if (d.etudiant?.nom === 'Reference') return false
    if (activeTab === 'en_attente') return d.statut === 'VALIDE_CHEF' || d.statut === 'REJETE_CHEF'
    if (activeTab === 'valides') return d.statut === 'VALIDE_DA' || d.statut === 'VALIDE_FINAL'
    if (activeTab === 'rejetes') return d.statut === 'REJETE_DA' || d.statut === 'REJETE_FINAL'
    return false
  })

  return (
    <div className="grid-cards" style={{ gridTemplateColumns: '1fr' }}>
      <div className="glass-card">
        <h3>Gestion Globale Thèmes - {activeTab === 'en_attente' ? 'À Valider' : activeTab === 'valides' ? 'Approuvés' : 'Rejetés'}</h3>
        {themes.length === 0 ? <p className="upload-hint">Aucun thème dans cette catégorie.</p> : (
          <table className="data-table">
            <thead><tr><th>Étudiant</th><th>Sujet</th><th>Rapport Chef</th><th>Statut</th><th>Action Finale</th></tr></thead>
            <tbody>
              {themes.map(t => (
                <tr key={t.id}>
                  <td>{t.etudiant?.prenom} {t.etudiant?.nom} <br /><small style={{ color: 'var(--text-muted)' }}>{t.etudiant?.filiere}</small></td>
                  <td>{t.intitule}</td>
                  <td style={{ maxWidth: '200px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }} title={t.rapportChef}>
                    {t.rapportChef ? (
                      <button className="btn-link" onClick={() => onDownloadRapport(t.rapportChef, `${t.etudiant?.prenom} ${t.etudiant?.nom}`, t.intitule)} style={{ fontSize: '0.85em', display: 'flex', alignItems: 'center', gap: '4px' }}>
                        <FileDown size={14} /> Télécharger
                      </button>
                    ) : '-'}
                  </td>
                  <td><StatusBadge statut={t.statut} /></td>
                  <td>
                    <div className="action-btns">
                      {activeTab === 'en_attente' && (
                        <>
                          <button className="btn-sm approve" onClick={() => onDecision(`/api/themes/${t.id}`, 'valider-da', currentDA.id, refreshDaWorkspace)}>Approuver</button>
                          <button className="btn-sm reject" onClick={() => onDecision(`/api/themes/${t.id}`, 'rejeter-da', currentDA.id, refreshDaWorkspace)}>Rejeter</button>
                        </>
                      )}
                      <button className="btn-sm" onClick={() => onPlagiarismCheck('THEME', t.etudiant.id, null, t.id)}>Analyser</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <div className="glass-card">
        <h3>Gestion Globale Documents - {activeTab === 'en_attente' ? 'À Valider' : activeTab === 'valides' ? 'Validés' : 'Rejetés'}</h3>
        {docs.length === 0 ? <p className="upload-hint">Aucun document dans cette catégorie.</p> : (
          <table className="data-table">
            <thead><tr><th>Étudiant</th><th>Titre</th><th>Rapport Chef</th><th>Statut</th><th>Action</th></tr></thead>
            <tbody>
              {docs.map(d => (
                <tr key={d.id}>
                  <td>{d.etudiant?.prenom} {d.etudiant?.nom} <br /><small style={{ color: 'var(--text-muted)' }}>{d.etudiant?.filiere}</small></td>
                  <td>{d.titre}</td>
                  <td style={{ maxWidth: '200px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }} title={d.rapportChef}>
                    {d.rapportChef ? (
                      <button className="btn-link" onClick={() => onDownloadRapport(d.rapportChef, `${d.etudiant?.prenom} ${d.etudiant?.nom}`, d.titre)} style={{ fontSize: '0.85em', display: 'flex', alignItems: 'center', gap: '4px' }}>
                        <FileDown size={14} /> Télécharger
                      </button>
                    ) : '-'}
                  </td>
                  <td><StatusBadge statut={d.statut} /></td>
                  <td>
                    <div className="action-btns">
                      <button className="btn-sm" onClick={() => onDownloadDocument(d)}><FileDown size={14} /></button>
                      {activeTab === 'en_attente' && (
                        <>
                          <button className="btn-sm approve" onClick={() => onDecision(`/api/documents/${d.id}`, 'valider-da', currentDA.id, refreshDaWorkspace)}>Approuver</button>
                          <button className="btn-sm reject" onClick={() => onDecision(`/api/documents/${d.id}`, 'rejeter-da', currentDA.id, refreshDaWorkspace)}>Rejeter</button>
                        </>
                      )}
                      <button className="btn-sm" onClick={() => onPlagiarismCheck('DOCUMENT', d.etudiant.id, d.id, null)}>Analyser</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}

export default DAWorkspace
