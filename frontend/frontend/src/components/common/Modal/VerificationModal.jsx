import React from 'react'
import { ShieldCheck, XCircle, FileDown } from 'lucide-react'

const VerificationModal = ({ isOpen, onClose, loading, data, onExportPDF }) => {
  if (!isOpen) return null

  return (
    <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
      <div className="glass-card" style={{ width: '90%', maxWidth: '500px', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px' }}>
          <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}><ShieldCheck className="text-primary" /> Analyse Anti-Plagiat</h3>
          <button className="btn-link" style={{ padding: '4px' }} onClick={onClose}><XCircle size={24} color="var(--text-muted)" /></button>
        </div>

        {loading ? (
          <div style={{ textAlign: 'center', padding: '40px 0' }}>
            <div style={{ width: '40px', height: '40px', border: '3px solid var(--border-color)', borderTopColor: 'var(--primary)', borderRadius: '50%', animation: 'spin 1s linear infinite', margin: '0 auto 16px' }}></div>
            <p>Évaluation de la conformité en cours...</p>
          </div>
        ) : data ? (
          <div className="verification-results">
            <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
              <span style={{ fontWeight: 500 }}>Base de données Locale :</span>
              <span className={`badge ${(data.scorePlagiatLocal || 0) > 30 ? 'rejected' : 'approved'}`}>{(data.scorePlagiatLocal || 0).toFixed(1)}% de similarité</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
              <span style={{ fontWeight: 500 }}>Recherche Internet :</span>
              <span className={`badge ${(data.scorePlagiatInternet || 0) > 15 ? 'rejected' : 'approved'}`}>{(data.scorePlagiatInternet || 0).toFixed(1)}% trouvé sur le web</span>
            </div>
            {data.typeAnalyse !== 'THEME' && (
              <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
                <span style={{ fontWeight: 500 }}>Probabilité Génération IA :</span>
                <span className={`badge ${(data.scorePlagiatIA || 0) > 50 ? 'rejected' : (data.scorePlagiatIA || 0) > 30 ? 'pending' : 'approved'}`}>{(data.scorePlagiatIA || 0).toFixed(1)}% (IA probable)</span>
              </div>
            )}

            {data.rapport?.listesSources && (
              <div style={{ marginTop: '20px' }}>
                <h4 style={{ fontSize: '0.9em', marginBottom: '10px', color: 'var(--primary)' }}>Sources Internet Identifiées :</h4>
                <div style={{ maxHeight: '150px', overflowY: 'auto', paddingRight: '4px' }}>
                  {JSON.parse(data.rapport.listesSources || '[]').map((source, idx) => (
                    <div key={idx} style={{ padding: '8px', borderLeft: '2px solid var(--primary)', backgroundColor: 'rgba(255,255,255,0.02)', marginBottom: '6px', fontSize: '0.8em' }}>
                      <div style={{ fontWeight: '500', marginBottom: '2px' }}>{source.pageTitle}</div>
                      <a href={source.url} target="_blank" rel="noopener noreferrer" style={{ color: 'var(--primary)', textDecoration: 'none', wordBreak: 'break-all', opacity: 0.8 }}>{source.url}</a>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <p style={{ marginTop: '20px', fontSize: '0.8em', color: 'var(--text-muted)', lineHeight: '1.4', fontStyle: 'italic' }}>
              Merci d’interpréter ces résultats avec précaution et de ne jamais prendre de décisions ayant un impact sur la carrière ou le parcours académique d’une personne en vous basant uniquement sur cet outil.
            </p>
            <div style={{ marginTop: '24px', display: 'flex', justifyContent: 'flex-end', gap: '12px' }}>
              <button className="btn-link" style={{ color: 'var(--text-muted)' }} onClick={onClose}>Fermer</button>
              <button className="btn-primary" onClick={() => onExportPDF(data)} style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '12px 24px', fontSize: '0.95em', boxShadow: '0 4px 15px rgba(44, 62, 80, 0.3)' }}>
                <FileDown size={18} /> Exporter au format PDF
              </button>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  )
}

export default VerificationModal
