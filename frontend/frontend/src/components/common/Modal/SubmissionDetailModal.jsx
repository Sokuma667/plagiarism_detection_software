import React from 'react'
import { ShieldCheck, XCircle, Clock, FileDown } from 'lucide-react'

const SubmissionDetailModal = ({ isOpen, onClose, submissionDetail, onDownloadRapport, onDownloadDocument }) => {
  if (!isOpen) return null

  const { data, type } = submissionDetail

  return (
    <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
      <div className="glass-card" style={{ width: '90%', maxWidth: '700px', maxHeight: '90vh', overflowY: 'auto', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)', position: 'relative' }}>
        <div style={{ position: 'sticky', top: '-24px', backgroundColor: 'var(--card-bg)', zIndex: 10, display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px', margin: '-24px -24px 20px -24px', padding: '20px 24px 10px 24px', borderRadius: '12px 12px 0 0' }}>
          <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}><ShieldCheck className="text-primary" /> Détails du {type}</h3>
          <button className="btn-link" style={{ padding: '4px' }} onClick={onClose}><XCircle size={24} color="var(--text-muted)" /></button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          <div>
            <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Titre / Intitule</label>
            <p style={{ fontSize: '1.2em', fontWeight: '500' }}>{data.titre || data.intitule}</p>
          </div>

          <div style={{ display: 'flex', gap: '24px' }}>
            <div>
              <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Statut Actuel</label>
              <div>
                <span className={`badge ${data.statut === 'SOUMIS' ? 'pending' : data.statut.includes('REJETE') ? 'rejected' : 'approved'}`}>
                  {data.statut}
                </span>
              </div>
            </div>
            <div>
              <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Date de Soumission</label>
              <p>{new Date(data.dateSoumission || data.dateCreation).toLocaleDateString('fr-FR')}</p>
            </div>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px', marginTop: '10px' }}>
            {data.statut.includes('FINAL') ? (
              <>
                <div style={{ padding: '16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', border: '1px solid var(--border-color)' }}>
                  <h4 style={{ fontSize: '0.9em', marginBottom: '8px', display: 'flex', alignItems: 'center', gap: '6px' }}><ShieldCheck size={16} className="text-primary" /> Rapport de Décision Finale</h4>
                  <p style={{ fontSize: '0.9em', whiteSpace: 'pre-wrap' }}>
                    {data.rapportFinal || "Aucun commentaire final."}
                  </p>
                  <button className="btn-sm" style={{ marginTop: '10px' }} onClick={() => onDownloadRapport(data.rapportFinal, `${data.etudiant?.prenom} ${data.etudiant?.nom}`, data.intitule || data.titre)}>
                    Télécharger Rapport Officiel
                  </button>
                </div>

                <details style={{ marginTop: '10px', cursor: 'pointer' }}>
                  <summary style={{ fontSize: '0.85em', color: 'var(--text-muted)' }}>Historique des évaluations internes</summary>
                  <div style={{ marginTop: '8px', paddingLeft: '12px', borderLeft: '2px solid var(--border-color)', fontSize: '0.85em', color: 'var(--text-muted)' }}>
                    <p><strong>Dpt :</strong> {data.rapportChef || 'N/A'}</p>
                    <p><strong>DA :</strong> {data.rapportDA || 'N/A'}</p>
                  </div>
                </details>
              </>
            ) : (
              <div style={{ padding: '24px', textAlign: 'center', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', border: '1px dashed var(--border-color)' }}>
                <Clock size={32} style={{ margin: '0 auto 12px', opacity: 0.5 }} />
                <p style={{ color: 'var(--text-muted)' }}>Votre dossier est en cours d'étude par le département et la direction. Les rapports seront disponibles ici après validation finale.</p>
              </div>
            )}
          </div>
        </div>

        <div style={{ marginTop: '24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          {type === 'Document' && (
            <button className="btn-sm" onClick={() => onDownloadDocument(data)} style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <FileDown size={14} /> Télécharger PDF
            </button>
          )}
          <div style={{ flex: 1 }}></div>
          <button className="btn-primary" onClick={onClose}>Fermer</button>
        </div>
      </div>
    </div>
  )
}

export default SubmissionDetailModal
