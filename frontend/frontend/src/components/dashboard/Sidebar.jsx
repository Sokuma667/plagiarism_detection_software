import React from 'react'
import {
  UploadCloud,
  LayoutDashboard,
  Library,
  Clock,
  CheckCircle,
  XCircle,
  Send,
  User,
  LogOut
} from 'lucide-react'
import logoIbam from '../../assets/logoibam.jpg'

const Sidebar = ({
  currentStudent,
  currentChef,
  currentDA,
  activeTab,
  setActiveTab,
  counts,
  viewedCounts,
  onLogout
}) => {
  const roleDisplay = currentStudent ? 'Étudiant' : currentChef ? 'Chef de département' : 'Directeur Adjoint'
  const activeUser = currentStudent || currentChef || currentDA

  return (
    <aside className="sidebar">
      <div className="sidebar-header">
        <img src={logoIbam} alt="IBAM" style={{ width: '32px', height: '32px', borderRadius: '6px' }} />
        <span>Antiplagiat</span>
      </div>
      <div className="sidebar-section">
        {currentStudent ? (
          <>
            <div className={`sidebar-item ${activeTab === 'nouveau' ? 'active' : ''}`} onClick={() => setActiveTab('nouveau')} style={{ cursor: 'pointer' }}>
              <UploadCloud size={18} /> Nouveau Dépôt
            </div>
            <div className={`sidebar-item ${activeTab === 'en_attente' ? 'active' : ''}`} onClick={() => setActiveTab('en_attente')} style={{ cursor: 'pointer' }}>
              <Clock size={18} /> Suivi des Dépôts
              {counts.studentPending > viewedCounts.studentSuivi && activeTab !== 'en_attente' && (
                <span style={{ background: 'var(--danger-color)', color: 'white', fontSize: '0.75rem', padding: '2px 6px', borderRadius: '10px', marginLeft: 'auto', fontWeight: 'bold' }}>
                  {counts.studentPending - viewedCounts.studentSuivi}
                </span>
              )}
            </div>
          </>
        ) : (
          <>
            <div className={`sidebar-item ${activeTab === 'stats' ? 'active' : ''}`} onClick={() => setActiveTab('stats')} style={{ cursor: 'pointer' }}>
              <LayoutDashboard size={18} /> Statistiques
            </div>
            <div className={`sidebar-item ${activeTab === 'doc_reference' ? 'active' : ''}`} onClick={() => setActiveTab('doc_reference')} style={{ cursor: 'pointer' }}>
              <Library size={18} /> Base de Référence
            </div>
            <div className={`sidebar-item ${activeTab === 'en_attente' ? 'active' : ''}`} onClick={() => setActiveTab('en_attente')} style={{ cursor: 'pointer' }}>
              <Clock size={18} /> En Attente
              {((currentChef && counts.chefAttente > viewedCounts.chefAttente) || (currentDA && counts.daAttente > viewedCounts.daAttente)) && activeTab !== 'en_attente' && (
                <span style={{ background: 'var(--danger-color)', color: 'white', fontSize: '0.75rem', padding: '2px 6px', borderRadius: '10px', marginLeft: 'auto', fontWeight: 'bold' }}>
                  {currentChef ? counts.chefAttente - viewedCounts.chefAttente : counts.daAttente - viewedCounts.daAttente}
                </span>
              )}
            </div>
            <div className={`sidebar-item ${activeTab === 'valides' ? 'active' : ''}`} onClick={() => setActiveTab('valides')} style={{ cursor: 'pointer' }}>
              <CheckCircle size={18} /> Validés
            </div>
            <div className={`sidebar-item ${activeTab === 'rejetes' ? 'active' : ''}`} onClick={() => setActiveTab('rejetes')} style={{ cursor: 'pointer' }}>
              <XCircle size={18} /> Rejetés
            </div>
            {currentChef && (
              <>
                <div className={`sidebar-item ${activeTab === 'retours_da' ? 'active' : ''}`} onClick={() => setActiveTab('retours_da')} style={{ cursor: 'pointer' }}>
                  <Send size={18} /> Retours du DA
                  {counts.chefRetours > viewedCounts.chefRetours && activeTab !== 'retours_da' && (
                    <span style={{ background: 'var(--danger-color)', color: 'white', fontSize: '0.75rem', padding: '2px 6px', borderRadius: '10px', marginLeft: 'auto', fontWeight: 'bold' }}>{counts.chefRetours - viewedCounts.chefRetours}</span>
                  )}
                </div>
                <div className={`sidebar-item ${activeTab === 'etudiants' ? 'active' : ''}`} onClick={() => setActiveTab('etudiants')} style={{ cursor: 'pointer' }}>
                  <User size={18} /> Étudiants
                </div>
              </>
            )}
          </>
        )}
      </div>
      <div className="sidebar-footer">
        <div className="user-profile">
          <div className="avatar"><User size={20} /></div>
          <div className="user-info">
            <p>{activeUser?.prenom} {activeUser?.nom}</p>
            <span>{roleDisplay}</span>
          </div>
        </div>
        <button className="logout-btn" onClick={onLogout}>
          <LogOut size={16} /> Déconnexion
        </button>
      </div>
    </aside>
  )
}

export default Sidebar
