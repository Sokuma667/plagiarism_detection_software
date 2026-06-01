import React from 'react'
import { FileText, FileDown } from 'lucide-react'
import StatusBadge from '../common/StatusBadge'

const ChefWorkspace = ({
  activeTab,
  chefThemes,
  chefDocuments,
  currentChef,
  onDecision,
  onPlagiarismCheck,
  onDownloadRapport,
  onDownloadDocument,
  refreshChefWorkspace
}) => {
  const filterThemes = (themes) => {
    return themes.filter(t => {
      if (t.etudiant?.nom === 'Reference') return false
      if (activeTab === 'en_attente') return t.statut === 'SOUMIS'
      if (activeTab === 'valides') return t.statut === 'VALIDE_CHEF' || t.statut === 'VALIDE_FINAL'
      if (activeTab === 'rejetes') return t.statut === 'REJETE_CHEF' || t.statut === 'REJETE_FINAL'
      if (activeTab === 'retours_da') return t.statut === 'VALIDE_DA' || t.statut === 'REJETE_DA'
      return false
    })
  }

  const filterDocs = (docs) => {
    return docs.filter(d => {
      if (d.etudiant?.nom === 'Reference') return false
      if (activeTab === 'en_attente') return d.statut === 'SOUMIS'
      if (activeTab === 'valides') return d.statut === 'VALIDE_CHEF' || d.statut === 'VALIDE_FINAL'
      if (activeTab === 'rejetes') return d.statut === 'REJETE_CHEF' || d.statut === 'REJETE_FINAL'
      if (activeTab === 'retours_da') return d.statut === 'VALIDE_DA' || d.statut === 'REJETE_DA'
      return false
    })
  }

  const themes = filterThemes(chefThemes)
  const docs = filterDocs(chefDocuments)

  return (
    <div className="grid-cards" style={{ gridTemplateColumns: '1fr' }}>
      <div className="glass-card">
        <h3>Gestion des Thèmes - {activeTab === 'en_attente' ? 'Proposés' : activeTab === 'valides' ? 'Approuvés par vous' : activeTab === 'retours_da' ? 'Retours du DA (à transmettre)' : 'Rejetés par vous'}</h3>
        {themes.length === 0 ? <p className="upload-hint">Aucun thème dans cette catégorie.</p> : (
          <table className="data-table">
            <thead><tr><th>Étudiant</th><th>Sujet</th><th>Statut</th><th>Action</th></tr></thead>
            <tbody>
              {themes.map(t => (
                <tr key={t.id}>
                  <td>{t.etudiant?.prenom} {t.etudiant?.nom} <br /><small style={{ color: 'var(--text-muted)' }}>{t.etudiant?.filiere}</small></td>
                  <td>{t.intitule}</td>
                  <td><StatusBadge statut={t.statut} /></td>
                  <td>
                    <div className="action-btns">
                      {activeTab === 'en_attente' && (
                        <>
                          <button className="btn-sm approve" onClick={() => onDecision(`/api/themes/${t.id}`, 'valider-chef', currentChef.id, refreshChefWorkspace)}>Valider</button>
                          <button className="btn-sm reject" onClick={() => onDecision(`/api/themes/${t.id}`, 'rejeter-chef', currentChef.id, refreshChefWorkspace)}>Rejeter</button>
                        </>
                      )}
                      {activeTab !== 'retours_da' && (
                        <button className="btn-sm" onClick={() => onPlagiarismCheck('THEME', t.etudiant.id, null, t.id)}>Analyser</button>
                      )}
                      {(t.statut === 'VALIDE_DA' || t.statut === 'REJETE_DA') && (
                        <>
                          <button className="btn-sm" style={{ backgroundColor: '#6366f1', color: 'white', border: 'none', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }} onClick={() => onDownloadRapport(t.rapportDA, `${t.etudiant?.prenom} ${t.etudiant?.nom}`, t.intitule)}>
                            <FileText size={14} /> Rapport DA
                          </button>
                          <button 
                            className="btn-sm" 
                            style={{ 
                              backgroundColor: t.statut === 'VALIDE_DA' ? 'var(--success)' : 'var(--danger)', 
                              color: 'white', 
                              border: 'none',
                              boxShadow: '0 2px 4px rgba(0,0,0,0.1)' 
                            }} 
                            onClick={() => onDecision(`/api/themes/${t.id}`, 'transmettre', currentChef.id, refreshChefWorkspace, t)}
                          >
                            {t.statut === 'VALIDE_DA' ? 'Transmettre (Approbation)' : 'Transmettre (Rejet)'}
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <div className="glass-card">
        <h3>Gestion des Documents - {activeTab === 'en_attente' ? 'Déposés' : activeTab === 'valides' ? 'Validés' : activeTab === 'retours_da' ? 'Retours du DA (à transmettre)' : 'Rejetés'}</h3>
        {docs.length === 0 ? <p className="upload-hint">Aucun document dans cette catégorie.</p> : (
          <table className="data-table">
            <thead><tr><th>Étudiant</th><th>Titre</th><th>Statut</th><th>Action</th></tr></thead>
            <tbody>
              {docs.map(d => (
                <tr key={d.id}>
                  <td>{d.etudiant?.prenom} {d.etudiant?.nom} <br /><small style={{ color: 'var(--text-muted)' }}>{d.etudiant?.filiere}</small></td>
                  <td>{d.titre}</td>
                  <td><StatusBadge statut={d.statut} /></td>
                  <td>
                    <div className="action-btns">
                      <button className="btn-sm" onClick={() => onDownloadDocument(d)}><FileDown size={14} /></button>
                      {activeTab === 'en_attente' && (
                        <>
                          <button className="btn-sm approve" onClick={() => onDecision(`/api/documents/${d.id}`, 'valider-chef', currentChef.id, refreshChefWorkspace)}>Valider</button>
                          <button className="btn-sm reject" onClick={() => onDecision(`/api/documents/${d.id}`, 'rejeter-chef', currentChef.id, refreshChefWorkspace)}>Rejeter</button>
                        </>
                      )}
                      {activeTab !== 'retours_da' && (
                        <button className="btn-sm" onClick={() => onPlagiarismCheck('DOCUMENT', d.etudiant.id, d.id, null)}>Analyser</button>
                      )}
                      {(d.statut === 'VALIDE_DA' || d.statut === 'REJETE_DA') && (
                        <>
                          <button className="btn-sm" style={{ backgroundColor: '#6366f1', color: 'white', border: 'none', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }} onClick={() => onDownloadRapport(d.rapportDA, `${d.etudiant?.prenom} ${d.etudiant?.nom}`, d.titre)}>
                            <FileText size={14} /> Rapport DA
                          </button>
                          <button 
                            className="btn-sm" 
                            style={{ 
                              backgroundColor: d.statut === 'VALIDE_DA' ? 'var(--success)' : 'var(--danger)', 
                              color: 'white', 
                              border: 'none',
                              boxShadow: '0 2px 4px rgba(0,0,0,0.1)' 
                            }} 
                            onClick={() => onDecision(`/api/documents/${d.id}`, 'transmettre', currentChef.id, refreshChefWorkspace, d)}
                          >
                            {d.statut === 'VALIDE_DA' ? 'Transmettre (Approbation)' : 'Transmettre (Rejet)'}
                          </button>
                        </>
                      )}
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

export default ChefWorkspace
