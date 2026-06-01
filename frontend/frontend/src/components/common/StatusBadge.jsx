import React from 'react'
import { CheckCircle, XCircle, Clock, AlertCircle } from 'lucide-react'

const StatusBadge = ({ statut, label }) => {
  const getBadgeClass = (s) => {
    if (s === 'VALIDE_FINAL' || s === 'VALIDE_DA' || s === 'VALIDE_CHEF' || s === 'COMPLETED') return 'approved'
    if (s === 'REJETE_FINAL' || s === 'REJETE_DA' || s === 'REJETE_CHEF' || s === 'FAILED') return 'rejected'
    return 'pending'
  }

  const getIcon = (s) => {
    if (s === 'VALIDE_FINAL' || s === 'VALIDE_DA' || s === 'VALIDE_CHEF' || s === 'COMPLETED') return <CheckCircle size={14} />
    if (s === 'REJETE_FINAL' || s === 'REJETE_DA' || s === 'REJETE_CHEF' || s === 'FAILED') return <XCircle size={14} />
    if (s === 'PROCESSING') return <Clock size={14} className="spin" />
    return <Clock size={14} />
  }

  const getLabel = (s, l) => {
    if (l) return l
    switch (s) {
      case 'VALIDE_FINAL': return 'Accepté'
      case 'REJETE_FINAL': return 'Refusé'
      case 'VALIDE_DA': return 'Validé DA'
      case 'REJETE_DA': return 'Rejeté DA'
      case 'VALIDE_CHEF': return 'Transmis au DA'
      case 'REJETE_CHEF': return 'Signalé'
      case 'SOUMIS': return 'En attente'
      case 'COMPLETED': return 'Terminé'
      case 'FAILED': return 'Échoué'
      case 'PROCESSING': return 'En cours'
      default: return s || 'Inconnu'
    }
  }

  return (
    <span className={`badge ${getBadgeClass(statut)}`} style={{ display: 'flex', alignItems: 'center', gap: '4px', width: 'fit-content' }}>
      {getIcon(statut)}
      {getLabel(statut, label)}
    </span>
  )
}

export default StatusBadge
