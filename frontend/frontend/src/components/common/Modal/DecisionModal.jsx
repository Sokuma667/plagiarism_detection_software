import React from 'react'
import { FileCheck, XCircle, CheckCircle } from 'lucide-react'

const DecisionModal = ({ isOpen, onClose, decisionModal, setDecisionModal, onSubmit }) => {
  if (!isOpen) return null

  return (
    <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
      <div className="glass-card" style={{ width: '90%', maxWidth: '500px', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px' }}>
          <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}>
            <FileCheck className="text-primary" />
            {decisionModal.action === 'transmettre' ? 'Transmission du Rapport Final' : 'Génération de Rapport'}
          </h3>
          <button className="btn-link" style={{ padding: '4px' }} type="button" onClick={onClose}><XCircle size={24} color="var(--text-muted)" /></button>
        </div>

        <form onSubmit={onSubmit}>
          <div className="form-group" style={{ marginBottom: '16px' }}>
            <label>Décision Officielle</label>
            <select
              value={decisionModal.decisionText}
              onChange={e => setDecisionModal({ ...decisionModal, decisionText: e.target.value })}
              className="input-field"
              style={{ width: '100%', padding: '10px', borderRadius: '8px', border: '1px solid var(--border-color)', backgroundColor: 'rgba(255,255,255,0.05)', color: 'inherit' }}
            >
              <option value="Approuvé">Valider / Approuver</option>
              <option value="Rejeté">Rejeter le manuscrit / thème</option>
              <option value="À corriger">Renvoyer pour corrections</option>
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: '24px' }}>
            <label>Description des Remarques</label>
            <textarea
              required
              rows="5"
              placeholder="Ex: Le niveau de langage manque de formalités et le plan mériterait d'être d'avantage approfondi. Bonnes recherches cependant."
              value={decisionModal.description}
              onChange={e => setDecisionModal({ ...decisionModal, description: e.target.value })}
              style={{ fontFamily: 'inherit', width: '100%', padding: '10px', borderRadius: '8px', border: '1px solid var(--border-color)', backgroundColor: 'rgba(255,255,255,0.05)', color: 'inherit', resize: 'vertical' }}
            />
          </div>

          <p style={{ fontSize: '0.85em', color: 'var(--text-muted)', marginBottom: '24px' }}>
            * Le texte sera formaté automatiquement sous la forme d'un <b>Rapport d'Évaluation Officiel</b> horodaté et attaché au profil de l'étudiant de manière irrémédiable.
          </p>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px' }}>
            <button type="button" className="btn-outline" onClick={onClose}>Annuler</button>
            <button type="submit" className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <CheckCircle size={18} />
              {decisionModal.action === 'transmettre' ? 'Valider & Transmettre' : 'Soumettre & Sceller'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

export default DecisionModal
