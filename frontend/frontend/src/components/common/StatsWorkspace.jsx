import React from 'react'
import { Clock, CheckCircle, XCircle, LayoutDashboard } from 'lucide-react'

const StatsWorkspace = ({
  currentChef,
  currentDA,
  themes,
  documents,
  stats
}) => {
  const {
    themeTotal, themeValid, themeReject, themePending,
    docTotal, docValid, docReject, docPending
  } = stats

  const pendingCount = currentChef ?
    themes.filter(t => t.statut === 'SOUMIS').length + documents.filter(d => d.statut === 'SOUMIS').length :
    themes.filter(t => t.statut === 'VALIDE_CHEF' || t.statut === 'REJETE_CHEF').length + documents.filter(d => d.statut === 'VALIDE_CHEF' || d.statut === 'REJETE_CHEF').length

  const validCount = currentChef ?
    themes.filter(t => t.statut.includes('VALIDE')).length + documents.filter(d => d.statut.includes('VALIDE')).length :
    themes.filter(t => t.statut === 'VALIDE_DA' || t.statut === 'VALIDE_FINAL').length + documents.filter(d => d.statut === 'VALIDE_DA' || d.statut === 'VALIDE_FINAL').length

  const rejectCount = currentChef ?
    themes.filter(t => t.statut.includes('REJETE')).length + documents.filter(d => d.statut.includes('REJETE')).length :
    themes.filter(t => t.statut === 'REJETE_DA' || t.statut === 'REJETE_FINAL').length + documents.filter(d => d.statut === 'REJETE_DA' || d.statut === 'REJETE_FINAL').length

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '2rem' }}>
      <div className="grid-cards" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))' }}>
        <div className="glass-card" style={{ borderLeft: '4px solid var(--primary)' }}>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9em', fontWeight: '500' }}>TOTAL À TRAITER</p>
          <h2 style={{ fontSize: '2.5em', margin: '10px 0' }}>{pendingCount}</h2>
          <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--primary)', fontSize: '0.85em' }}>
            <Clock size={14} /> Attention Requise
          </div>
        </div>

        <div className="glass-card" style={{ borderLeft: '4px solid var(--success-color)' }}>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9em', fontWeight: '500' }}>VALIDÉS / APPROUVÉS</p>
          <h2 style={{ fontSize: '2.5em', margin: '10px 0' }}>{validCount}</h2>
          <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--success-color)', fontSize: '0.85em' }}>
            <CheckCircle size={14} /> Dossiers Positifs
          </div>
        </div>

        <div className="glass-card" style={{ borderLeft: '4px solid var(--danger-color)' }}>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9em', fontWeight: '500' }}>REJETÉS</p>
          <h2 style={{ fontSize: '2.5em', margin: '10px 0' }}>{rejectCount}</h2>
          <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--danger-color)', fontSize: '0.85em' }}>
            <XCircle size={14} /> Dossiers Refusés
          </div>
        </div>
      </div>

      <div className="glass-card">
        <h3><LayoutDashboard size={20} className="text-primary" /> État d'avancement des analyses</h3>
        <div style={{ marginTop: '2rem', display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px', fontSize: '0.9em' }}>
              <span>Gestion des Thèmes</span>
              <span>{themeTotal} au total</span>
            </div>
            <div style={{ height: '10px', backgroundColor: 'rgba(255,255,255,0.05)', borderRadius: '5px', overflow: 'hidden', display: 'flex' }}>
              <div style={{ width: `${(themeValid / (themeTotal || 1)) * 100}%`, backgroundColor: 'var(--success-color)' }} />
              <div style={{ width: `${(themePending / (themeTotal || 1)) * 100}%`, backgroundColor: '#f59e0b' }} />
              <div style={{ width: `${(themeReject / (themeTotal || 1)) * 100}%`, backgroundColor: 'var(--danger-color)' }} />
            </div>
            <div style={{ display: 'flex', gap: '15px', fontSize: '0.8em', color: 'var(--text-muted)', marginTop: '6px' }}>
              <span><span style={{ color: 'var(--success-color)' }}>●</span> {themeValid} Validés</span>
              <span><span style={{ color: '#f59e0b' }}>●</span> {themePending} En attente</span>
              <span><span style={{ color: 'var(--danger-color)' }}>●</span> {themeReject} Rejetés</span>
            </div>
          </div>

          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px', fontSize: '0.9em' }}>
              <span>Gestion des Documents</span>
              <span>{docTotal} au total</span>
            </div>
            <div style={{ height: '10px', backgroundColor: 'rgba(255,255,255,0.05)', borderRadius: '5px', overflow: 'hidden', display: 'flex' }}>
              <div style={{ width: `${(docValid / (docTotal || 1)) * 100}%`, backgroundColor: 'var(--success-color)' }} />
              <div style={{ width: `${(docPending / (docTotal || 1)) * 100}%`, backgroundColor: '#f59e0b' }} />
              <div style={{ width: `${(docReject / (docTotal || 1)) * 100}%`, backgroundColor: 'var(--danger-color)' }} />
            </div>
            <div style={{ display: 'flex', gap: '15px', fontSize: '0.8em', color: 'var(--text-muted)', marginTop: '6px' }}>
              <span><span style={{ color: 'var(--success-color)' }}>●</span> {docValid} Validés</span>
              <span><span style={{ color: '#f59e0b' }}>●</span> {docPending} En attente</span>
              <span><span style={{ color: 'var(--danger-color)' }}>●</span> {docReject} Rejetés</span>
            </div>
          </div>
        </div>
        <p style={{ marginTop: '2rem', fontSize: '0.85em', color: 'var(--text-muted)', fontStyle: 'italic' }}>
          * Les statistiques sont basées sur les documents et thèmes {currentChef ? 'de votre département' : 'de l\'ensemble des facultés'}.
        </p>
      </div>
    </div>
  )
}

export default StatsWorkspace
