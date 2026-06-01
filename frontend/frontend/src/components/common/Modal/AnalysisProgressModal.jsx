import React from 'react'
import { Loader2 } from 'lucide-react'

const AnalysisProgressModal = ({ isOpen, progressData }) => {
  if (!isOpen) return null

  return (
    <div className="modal-overlay" style={{ zIndex: 11000, background: 'rgba(0,0,0,0.7)', backdropFilter: 'blur(8px)' }}>
      <div className="modal-content glass-card" style={{ maxWidth: '600px', padding: '3rem', textAlign: 'center' }}>
        <div className="progress-header" style={{ flexDirection: 'column', gap: '1.5rem' }}>
          <div className="icon-pulse" style={{ background: 'var(--primary)', padding: '1.5rem', borderRadius: '50%', color: 'white' }}>
            <Loader2 className="spinner" size={48} />
          </div>
          <h2 style={{ fontSize: '1.8rem', fontWeight: '700' }}>Analyse en cours</h2>
          <p className="subtitle" style={{ color: 'var(--text-muted)' }}>Veuillez patienter pendant que nous sécurisons votre dépôt via Internet, la base locale et les détecteurs d'IA.</p>
        </div>

        <div className="progress-container" style={{ margin: '2.5rem 0' }}>
          <div className="progress-stats" style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '1rem', fontWeight: '600' }}>
            <span>{progressData.message || 'Traitement...'}</span>
            <span className="text-primary">{progressData.progress || 0}%</span>
          </div>
          <div className="progress-bar-bg" style={{ height: '12px', background: 'rgba(255,255,255,0.05)', borderRadius: '6px', overflow: 'hidden' }}>
            <div
              className="progress-bar-fill"
              style={{
                width: `${progressData.progress || 0}%`,
                height: '100%',
                background: 'linear-gradient(90deg, var(--primary), var(--primary-light))',
                transition: 'width 0.5s cubic-bezier(0.4, 0, 0.2, 1)',
                boxShadow: '0 0 15px var(--primary)'
              }}
            />
          </div>
        </div>

        <div className="analysis-steps" style={{ display: 'grid', gap: '1rem', textAlign: 'left' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', opacity: (progressData.progress || 0) > 20 ? 1 : 0.5 }}>
            <div style={{ width: '8px', height: '8px', borderRadius: '50%', background: (progressData.progress || 0) > 20 ? 'var(--success-color)' : 'var(--text-muted)' }} />
            <span>Extraction du contenu et normalisation</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', opacity: (progressData.progress || 0) > 40 ? 1 : 0.5 }}>
            <div style={{ width: '8px', height: '8px', borderRadius: '50%', background: (progressData.progress || 0) > 40 ? 'var(--success-color)' : 'var(--text-muted)' }} />
            <span>Recherche croisée sur les bases universitaires</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', opacity: (progressData.progress || 0) > 70 ? 1 : 0.5 }}>
            <div style={{ width: '8px', height: '8px', borderRadius: '50%', background: (progressData.progress || 0) > 70 ? 'var(--success-color)' : 'var(--text-muted)' }} />
            <span>Analyse par intelligence artificielle et scraping web</span>
          </div>
        </div>
      </div>
    </div>
  )
}

export default AnalysisProgressModal
