import { useEffect, useMemo, useState, useRef } from 'react'
import * as pdfjsLib from 'pdfjs-dist'
import mammoth from 'mammoth'
import { jsPDF } from 'jspdf'
import {
  UploadCloud,
  FileText,
  CheckCircle,
  XCircle,
  LogOut,
  LayoutDashboard,
  ShieldCheck,
  FileCheck,
  User,
  AlertCircle,
  FileDown,
  Clock,
  Loader2
} from 'lucide-react'
import './index.css'

pdfjsLib.GlobalWorkerOptions.workerSrc = new URL('pdfjs-dist/build/pdf.worker.mjs', import.meta.url).toString()

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'

function App() {
  const [etudiantForm, setEtudiantForm] = useState({
    nom: '', prenom: '', dateNaissance: '', email: '', motDePasse: '', ine: '', filiere: 'MIAGE', niveau: 'MASTER',
  })
  const [loginForm, setLoginForm] = useState({ email: '', motDePasse: '' })
  const [isRegistering, setIsRegistering] = useState(false)
  
  const [themeForm, setThemeForm] = useState({ intitule: '' })
  
  const [documentForm, setDocumentForm] = useState({ titre: '', contenuBrut: '' })
  const [selectedFile, setSelectedFile] = useState(null)
  const [isExtracting, setIsExtracting] = useState(false)
  
  const [verificationForm, setVerificationForm] = useState({ typeAnalyse: 'DOCUMENT', themeName: '' })
  const [veriSelectedFile, setVeriSelectedFile] = useState(null)
  const [veriExtractedText, setVeriExtractedText] = useState('')
  const [isVeriExtracting, setIsVeriExtracting] = useState(false)
  
  const [token, setToken] = useState(null)
  const [currentStudent, setCurrentStudent] = useState(null)
  const [currentChef, setCurrentChef] = useState(null)
  const [currentDA, setCurrentDA] = useState(null)
  
  const [chefThemes, setChefThemes] = useState([])
  const [chefDocuments, setChefDocuments] = useState([])
  const [daThemes, setDaThemes] = useState([])
  const [daDocuments, setDaDocuments] = useState([])
  const [studentThemes, setStudentThemes] = useState([])
  const [studentDocuments, setStudentDocuments] = useState([])
  const [log, setLog] = useState([])
  const [verificationModal, setVerificationModal] = useState({ open: false, loading: false, data: null })
  const [analysisProgress, setAnalysisProgress] = useState({ active: false, id: null, progress: 0, message: '', status: '' })
  const [decisionModal, setDecisionModal] = useState({ open: false, endpoint: '', action: '', validateurId: null, refreshFn: null, decisionText: 'Approuvé', description: '' })
  const [submissionDetail, setSubmissionDetail] = useState(null)
  const [activeTab, setActiveTab] = useState('en_attente')

  const fileInputRef = useRef(null)
  const veriFileInputRef = useRef(null)

  useEffect(() => {
    const rawUser = localStorage.getItem('plagiat_user')
    const rawToken = localStorage.getItem('plagiat_token')
    if (rawUser && rawToken) {
      try {
        applyAuth(JSON.parse(rawUser), rawToken)
      } catch {
        clearRoles()
      }
    }
  }, [])

  useEffect(() => {
    if (currentChef) refreshChefWorkspace()
  }, [currentChef])

  useEffect(() => {
    if (currentDA) refreshDaWorkspace()
  }, [currentDA])

  useEffect(() => {
    if (currentStudent) refreshStudentWorkspace()
  }, [currentStudent])

  // Polling for analysis progress
  useEffect(() => {
    let interval;
    if (analysisProgress.active && analysisProgress.id) {
      interval = setInterval(async () => {
        try {
          const res = await fetch(`${API_URL}/api/verifications/${analysisProgress.id}`, { headers: authHeaders() });
          if (res.ok) {
            const data = await res.json();
            setAnalysisProgress(prev => ({
              ...prev,
              progress: data.progression || 0,
              message: data.messageStatus || '',
              status: data.statutAnalyse
            }));

            if (data.statutAnalyse === 'COMPLETED' || data.statutAnalyse === 'FAILED') {
              clearInterval(interval);
              setAnalysisProgress(prev => ({ ...prev, active: false }));
              setVerificationModal({ open: true, loading: false, data: data });
              if (data.statutAnalyse === 'COMPLETED') {
                pushLog('Analyse terminée avec succès.', 'Vérification terminée');
              } else {
                pushLog('L\'analyse a échoué.', 'Erreur Analyse', 'error');
              }
              refreshStudentWorkspace();
            }
          }
        } catch (e) {
          console.error("Polling error:", e);
        }
      }, 2000);
    }
    return () => clearInterval(interval);
  }, [analysisProgress.active, analysisProgress.id]);

  const pushLog = (message, title = 'Notification', type = 'success') => {
    const id = crypto.randomUUID()
    setLog((prev) => [...prev, { id, title, message, type }])
    setTimeout(() => setLog((prev) => prev.filter((item) => item.id !== id)), 4000)
  }

  const authHeaders = () => (token ? { Authorization: `Bearer ${token}` } : {})

  const loadList = async (path) => {
    const response = await fetch(`${API_URL}${path}`, { headers: authHeaders() })
    if (response.status === 401) { clearRoles(); return [] }
    return response.ok ? response.json() : []
  }

  const validateEtudiant = async () => {
    if (!etudiantForm.email || !etudiantForm.ine) return 'Email et INE obligatoires.'
    const params = new URLSearchParams({ email: etudiantForm.email, ine: etudiantForm.ine })
    const response = await fetch(`${API_URL}/api/auth/etudiants/check?${params.toString()}`)
    if (!response.ok) return null
    const data = await response.json()
    if (data.emailUsed) return 'Email déjà utilisé.'
    if (data.ineUsed) return 'INE déjà utilisé.'
    return null
  }

  const handleSubmit = async (path, payload, label, precheck, withAuth = true) => {
    try {
      if (precheck) {
        const message = typeof precheck === 'function' ? await precheck() : precheck
        if (message) {
          pushLog(message, 'Erreur de validation', 'error')
          return null
        }
      }
      const response = await fetch(`${API_URL}${path}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...(withAuth ? authHeaders() : {}) },
        body: JSON.stringify(payload),
      })
      if (response.status === 401) {
        clearRoles()
        pushLog('Session expirée. Veuillez vous reconnecter.', 'Session terminée', 'error')
        return null
      }
      const data = await response.json().catch(() => null)
      if (!response.ok) {
        throw new Error(data?.message || data?.error || `Erreur ${response.status}`)
      }
      return data
    } catch (error) {
      pushLog(error.message, 'Opération échouée', 'error')
      return null
    }
  }

  const clearRoles = () => {
    localStorage.removeItem('plagiat_user')
    localStorage.removeItem('plagiat_token')
    setToken(null); setCurrentStudent(null); setCurrentChef(null); setCurrentDA(null)
    setChefThemes([]); setChefDocuments([]); setDaThemes([]); setDaDocuments([])
  }

  const applyAuth = (user, newToken) => {
    clearRoles()
    localStorage.setItem('plagiat_user', JSON.stringify(user))
    localStorage.setItem('plagiat_token', newToken)
    setToken(newToken)
    if (user.role === 'ETUDIANT') {
      setCurrentStudent(user)
      setActiveTab('nouveau')
    }
    else if (user.role === 'CHEF_DPT') setCurrentChef(user)
    else if (user.role === 'DIRECTEUR_ADJOINT') setCurrentDA(user)
  }

  const handleRegister = async (event) => {
    event.preventDefault()
    const errorMsg = await validateEtudiant()
    if (errorMsg) { pushLog(errorMsg, 'Erreur Inscription', 'error'); return }
    const created = await handleSubmit('/api/auth/register-etudiant', etudiantForm, 'Inscription', null, false)
    if (created) {
      pushLog('Compte créé avec succès !', 'Bienvenue')
      const { token: newToken, ...user } = created
      applyAuth(user, newToken)
    }
  }

  const handleLogin = async (event) => {
    event.preventDefault()
    if (!loginForm.email || !loginForm.motDePasse) { pushLog('Email et mot de passe requis', 'Erreur', 'error'); return }
    const response = await handleSubmit('/api/auth/login', loginForm, 'Connexion', null, false)
    if (response) {
      pushLog('Connecté avec succès', 'Succès')
      const { token: newToken, ...user } = response
      applyAuth(user, newToken)
    }
  }

  const refreshChefWorkspace = async () => {
    if (!currentChef) return
    const [themes, documents] = await Promise.all([
      loadList(`/api/chef-dpt/${currentChef.id}/themes`),
      loadList(`/api/chef-dpt/${currentChef.id}/documents`)
    ])
    setChefThemes(themes); setChefDocuments(documents)
  }

  const refreshDaWorkspace = async () => {
    if (!currentDA) return
    const [themes, documents] = await Promise.all([
      loadList(`/api/da/${currentDA.id}/themes`),
      loadList(`/api/da/${currentDA.id}/documents`)
    ])
    setDaThemes(themes); setDaDocuments(documents)
  }

  const refreshStudentWorkspace = async () => {
    if (!currentStudent) return
    const [allThemes, allDocs] = await Promise.all([
      loadList(`/api/themes`),
      loadList(`/api/documents`)
    ])
    setStudentThemes(allThemes.filter(t => t.etudiant && t.etudiant.id === currentStudent.id))
    setStudentDocuments(allDocs.filter(d => d.etudiant && d.etudiant.id === currentStudent.id))
  }

  const handleDecision = (endpoint, action, validateurId, refreshFn, item = null) => {
    let defaultDecision = (action.includes('valider') || action.includes('approuver') || action.includes('transmettre')) ? 'Approuvé' : 'Rejeté'
    let prefillDescription = '';
    if (action === 'transmettre' && item) {
      prefillDescription = `RAPPORT FINAL BASÉ SUR L'ÉVALUATION DU DA :\n${item.rapportDA || ''}\n\nDécision confirmée par le Chef de Département.`;
    }
    setDecisionModal({ 
      open: true, 
      endpoint, 
      action, 
      validateurId, 
      refreshFn, 
      decisionText: defaultDecision, 
      description: prefillDescription 
    })
  }

  const submitDecision = async (e) => {
    e.preventDefault()
    const { endpoint, action, validateurId, refreshFn, decisionText, description } = decisionModal
    
    const dateStr = new Date().toLocaleDateString('fr-FR', { day: '2-digit', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    const rapport = `RAPPORT D'ÉVALUATION OFFICIEL\nDate : ${dateStr}\nDécision : ${decisionText.toUpperCase()}\n\nCommentaires de vérification :\n${description || "Aucun commentaire supplémentaire"}`

    const res = await handleSubmit(`${endpoint}/${action}`, { validateurId, rapport }, 'Décision')
    if (res) {
      pushLog(`Le statut a été mis à jour avec succès.`, 'Décision enregistrée')
      setDecisionModal({ open: false })
      await refreshFn()
    }
  }

  const handlePlagiarismCheck = async (typeAnalyse, etudiantId, documentId, themeId) => {
    const payload = { typeAnalyse, etudiantId, documentId, themeId }
    try {
      const success = await handleSubmit('/api/verifications', payload, 'Vérification')
      if (success) {
        pushLog('Analyse lancée en arrière-plan.', 'Vérification')
        setAnalysisProgress({ 
          active: true, 
          id: success.id, 
          progress: 0, 
          message: 'Démarrage...', 
          status: 'PROCESSING' 
        });
      }
    } catch (e) {
      pushLog(e.message, 'Erreur Analyse', 'error')
    }
  }

  const handleDownloadDocument = (doc) => {
    if (!doc.contenuBrut) return pushLog('Aucun contenu texte disponible pour ce document.', 'Erreur', 'error')
    
    try {
      const docPdf = new jsPDF()
      const margin = 15
      const pageWidth = docPdf.internal.pageSize.getWidth()
      const maxLineWidth = pageWidth - margin * 2
      
      docPdf.setFontSize(16)
      docPdf.text(doc.titre || 'Extrait Document', margin, margin + 10)
      
      docPdf.setFontSize(11)
      const textLines = docPdf.splitTextToSize(doc.contenuBrut, maxLineWidth)
      
      let cursorY = margin + 25
      const pageHeight = docPdf.internal.pageSize.getHeight()
      
      for (let i = 0; i < textLines.length; i++) {
        if (cursorY > pageHeight - margin) {
          docPdf.addPage()
          cursorY = margin + 10
        }
        docPdf.text(textLines[i], margin, cursorY)
        cursorY += 6
      }

      docPdf.save(`${doc.titre || 'document'}.pdf`)
      pushLog('Document converti et téléchargé en PDF.', 'Succès')
    } catch (e) {
      pushLog('Erreur de génération PDF.', 'Erreur', 'error')
    }
  };

  const handleExportVerificationPDF = (data) => {
    if (!data) return
    try {
      const doc = new jsPDF()
      const margin = 20
      doc.setFontSize(20)
      doc.setTextColor(26, 115, 232)
      doc.text("RAPPORT D'ANALYSE ANTI-PLAGIAT", margin, 30)
      
      doc.setFontSize(10)
      doc.setTextColor(100)
      doc.text(`Généré le : ${new Date().toLocaleString()}`, margin, 38)
      doc.line(margin, 42, 190, 42)

      doc.setFontSize(14)
      doc.setTextColor(0)
      doc.text("Scores de Conformité", margin, 55)
      
      doc.setFontSize(12)
      doc.text(`- Similarité Locale : ${(data.scorePlagiatLocal || 0).toFixed(1)}%`, margin + 5, 65)
      doc.text(`- Similarité Internet : ${(data.scorePlagiatInternet || 0).toFixed(1)}%`, margin + 5, 73)
      doc.text(`- Probabilité IA : ${(data.scorePlagiatIA || 0).toFixed(1)}%`, margin + 5, 81)

      if (data.rapport?.listesSources) {
        const sources = JSON.parse(data.rapport.listesSources)
        if (sources.length > 0) {
          doc.setFontSize(14)
          doc.text("Sources Internet Identifiées", margin, 100)
          doc.setFontSize(10)
          let y = 110
          sources.forEach((s, i) => {
            if (y > 270) { doc.addPage(); y = 20 }
            doc.setTextColor(0)
            doc.text(`${i+1}. ${s.pageTitle}`, margin + 5, y)
            doc.setTextColor(26, 115, 232)
            doc.text(s.url, margin + 10, y + 5)
            y += 15
          })
        }
      }

      doc.save(`Rapport_Plagiat_${new Date().getTime()}.pdf`)
    } catch (e) {
      console.error("PDF Error:", e)
      pushLog("Erreur lors de la génération du PDF", "Erreur", "error")
    }
  };

  const handleDownloadRapportPDF = (rapportText, etudiant, titre) => {
    if (!rapportText) return pushLog("Aucun rapport disponible.", "Info")
    try {
      const doc = new jsPDF()
      const margin = 20
      doc.setFontSize(18)
      doc.setTextColor(26, 115, 232)
      doc.text("RAPPORT D'ÉVALUATION", margin, 30)
      
      doc.setFontSize(10)
      doc.setTextColor(100)
      doc.text(`Document : ${titre || 'N/A'}`, margin, 40)
      doc.text(`Étudiant : ${etudiant || 'N/A'}`, margin, 45)
      doc.text(`Date : ${new Date().toLocaleDateString()}`, margin, 50)
      doc.line(margin, 55, 190, 55)

      doc.setFontSize(12)
      doc.setTextColor(0)
      const splitText = doc.splitTextToSize(rapportText, 170)
      doc.text(splitText, margin, 70)

      doc.save(`Rapport_Dpt_${etudiant?.replace(/\s+/g, '_') || 'eval'}.pdf`)
    } catch (e) {
      console.error("PDF Error:", e)
      pushLog("Erreur PDF", "Erreur", "error")
    }
  }


  // ==== Document Extraction Logic ====
  const handleFileChange = async (event, setFileDest, setExtracting, setOutput) => {
    const file = event.target.files[0]
    if (!file) return
    
    setFileDest(file)
    setExtracting(true)
    
    try {
      const ext = file.name.split('.').pop().toLowerCase()
      let texteExtrait = ''
      
      if (ext === 'txt' || ext === 'md') {
        texteExtrait = await new Promise((resolve, reject) => {
          const reader = new FileReader()
          reader.onload = (e) => resolve(e.target.result)
          reader.onerror = reject
          reader.readAsText(file)
        })
      } else if (ext === 'pdf') {
        const arrayBuffer = await file.arrayBuffer()
        const pdf = await pdfjsLib.getDocument({ data: arrayBuffer }).promise
        for (let i = 1; i <= pdf.numPages; i++) {
          const page = await pdf.getPage(i)
          const textContent = await page.getTextContent()
          texteExtrait += textContent.items.map(item => item.str).join(' ') + '\n'
        }
      } else if (ext === 'docx') {
        const arrayBuffer = await file.arrayBuffer()
        const result = await mammoth.extractRawText({ arrayBuffer })
        texteExtrait = result.value
      } else {
        throw new Error('Format de fichier non pris en charge.')
      }

      setOutput(texteExtrait.trim())
      pushLog(`Texte extrait avec succès (${texteExtrait.length} caractères)`, 'Fichier Analysé')
    } catch (e) {
      setFileDest(null)
      pushLog(e.message || 'Erreur de lecture du fichier', 'Erreur Fichier', 'error')
    } finally {
      setExtracting(false)
    }
  }

  // ==== Submissions with Automatic student ID Injection ====
  const submitTheme = async (e) => {
    e.preventDefault()
    if (!themeForm.intitule) return pushLog('Intitulé obligatoire', 'Erreur', 'error')
    const payload = { intitule: themeForm.intitule, etudiantId: currentStudent.id }
    const success = await handleSubmit('/api/themes', payload, 'Thème')
    if (success) {
      pushLog(`Thème "${success.intitule}" soumis !`, 'Succès')
      setThemeForm({ intitule: '' })
      refreshStudentWorkspace()
    }
  }

  const submitDocument = async (e) => {
    e.preventDefault()
    if (!documentForm.titre || !documentForm.contenuBrut) return pushLog('Titre et document obligatoires', 'Erreur', 'error')
    const payload = { ...documentForm, etudiantId: currentStudent.id }
    const success = await handleSubmit('/api/documents', payload, 'Document')
    if (success) {
      pushLog(`Le document "${success.titre}" a été soumis.`, 'Succès')
      setDocumentForm({ titre: '', contenuBrut: '' })
      setSelectedFile(null)
      if (fileInputRef.current) fileInputRef.current.value = ''
      refreshStudentWorkspace()
    }
  }

  const submitVerification = async (e) => {
    e.preventDefault()
    let finalDocumentId = null;
    let finalThemeId = null;

    if (verificationForm.typeAnalyse === 'DOCUMENT') {
      if (!veriExtractedText || !veriSelectedFile) return pushLog('Veuillez uploader un document à vérifier', 'Erreur', 'error')
      const docPayload = { titre: veriSelectedFile.name, contenuBrut: veriExtractedText, etudiantId: currentStudent.id }
      const docRes = await handleSubmit('/api/documents', docPayload, 'Création Document', null, true)
      if (!docRes || !docRes.id) return pushLog('Erreur création document', 'Erreur', 'error')
      finalDocumentId = docRes.id
    } else {
      if (!verificationForm.themeName) return pushLog('Veuillez renseigner le thème à vérifier', 'Erreur', 'error')
      const themePayload = { intitule: verificationForm.themeName, etudiantId: currentStudent.id }
      const themeRes = await handleSubmit('/api/themes', themePayload, 'Création Thème', null, true)
      if (!themeRes || !themeRes.id) return pushLog('Erreur création thème', 'Erreur', 'error')
      finalThemeId = themeRes.id
    }
    
    const payload = { 
      typeAnalyse: verificationForm.typeAnalyse, 
      etudiantId: currentStudent.id,
      documentId: finalDocumentId,
      themeId: finalThemeId
    }
    const success = await handleSubmit('/api/verifications', payload, 'Vérification')
    if (success) {
      pushLog('Analyse de plagiat lancée en arrière-plan.', 'Vérification en cours')
      setVeriSelectedFile(null)
      setVeriExtractedText('')
      setVerificationForm({...verificationForm, themeName: ''})
      if (veriFileInputRef.current) veriFileInputRef.current.value = ''
      
      // Start polling
      setAnalysisProgress({ 
        active: true, 
        id: success.id, 
        progress: 0, 
        message: 'Démarrage...', 
        status: 'PROCESSING' 
      });
    }
  }

  // ==== Views ====
  if (!currentStudent && !currentChef && !currentDA) {
    return (
      <div className="auth-container">
        <div className="auth-hero">
          <h1>Plateforme de Détection de Plagiat Universitaire</h1>
          <p>Un espace de travail moderne, intuitif et sécurisé conçu pour la fluidité des correspondances entre étudiants, chefs de département et directeurs adjoints.</p>
        </div>
        <div className="auth-form-wrapper">
          {isRegistering ? (
            <>
              <h2>Inscription Étudiant</h2>
              <p className="subtitle">Rejoignez la plateforme pour soumettre vos documents.</p>
              <form onSubmit={handleRegister}>
                <div className="form-group">
                  <div style={{display:'flex', gap:'12px'}}>
                    <div style={{flex:1}}><label>Nom</label><input required value={etudiantForm.nom} onChange={e => setEtudiantForm({...etudiantForm, nom: e.target.value})} /></div>
                    <div style={{flex:1}}><label>Prénom</label><input required value={etudiantForm.prenom} onChange={e => setEtudiantForm({...etudiantForm, prenom: e.target.value})} /></div>
                  </div>
                  <label>Date de Naissance (YYYY-MM-DD)</label>
                  <input required value={etudiantForm.dateNaissance} onChange={e => setEtudiantForm({...etudiantForm, dateNaissance: e.target.value})} />
                  <label>Email Universitaire</label>
                  <input required type="email" value={etudiantForm.email} onChange={e => setEtudiantForm({...etudiantForm, email: e.target.value})} />
                  <label>Mot de passe</label>
                  <input required type="password" value={etudiantForm.motDePasse} onChange={e => setEtudiantForm({...etudiantForm, motDePasse: e.target.value})} />
                  <label>Numéro INE</label>
                  <input required value={etudiantForm.ine} onChange={e => setEtudiantForm({...etudiantForm, ine: e.target.value})} />
                  <div style={{display:'flex', gap:'12px'}}>
                    <div style={{flex:1}}><label>Filière</label>
                      <select value={etudiantForm.filiere} onChange={e => setEtudiantForm({...etudiantForm, filiere: e.target.value})}>
                        <option value="MIAGE">MIAGE</option><option value="ADB">ADB</option>
                        <option value="ABF">ABF</option><option value="MID">MID</option><option value="CCA">CCA</option>
                      </select>
                    </div>
                    <div style={{flex:1}}><label>Niveau</label>
                      <select value={etudiantForm.niveau} onChange={e => setEtudiantForm({...etudiantForm, niveau: e.target.value})}>
                        <option value="LICENCE">Licence</option><option value="MASTER">Master</option>
                      </select>
                    </div>
                  </div>
                </div>
                <button type="submit" className="btn-primary">Créer mon compte</button>
              </form>
              <button className="btn-link" onClick={() => setIsRegistering(false)}>Déjà inscrit ? Connectez-vous ici</button>
            </>
          ) : (
            <>
              <h2>Bienvenue</h2>
              <p className="subtitle">Connectez-vous à votre espace personnel.</p>
              <form onSubmit={handleLogin}>
                <div className="form-group">
                  <label>Email</label>
                  <input required type="email" value={loginForm.email} onChange={e => setLoginForm({...loginForm, email: e.target.value})} />
                  <label>Mot de passe</label>
                  <input required type="password" value={loginForm.motDePasse} onChange={e => setLoginForm({...loginForm, motDePasse: e.target.value})} />
                </div>
                <button type="submit" className="btn-primary">Se Connecter</button>
              </form>
              <button className="btn-link" onClick={() => setIsRegistering(true)}>Je suis étudiant(e) et n'ai pas de compte</button>
            </>
          )}
        </div>
        
        {/* Auth Toasts */}
        <div className="toast-container">
          {log.map(item => (
            <div key={item.id} className={`toast ${item.type}`}>
              <div className="toast-body">
                <div className="toast-icon-wrap">
                  {item.type === 'error' ? <AlertCircle size={18}/> : <CheckCircle size={18}/>}
                </div>
                <div className="toast-content">
                  <span className="toast-title">{item.title}</span>
                  <span className="toast-msg">{item.message}</span>
                </div>
              </div>
              <div className="toast-progress"><div className="toast-progress-bar"/></div>
            </div>
          ))}
        </div>
      </div>
    )
  }

  // Generic render for active user details
  const activeUser = currentStudent || currentChef || currentDA;
  const roleDisplay = currentStudent ? 'Étudiant' : currentChef ? 'Chef de Dept' : 'Directeur Adjoint';

  return (
    <div className="dashboard-layout">
      <aside className="sidebar">
        <div className="sidebar-header">
          <ShieldCheck size={28} />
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
              </div>
              <div className={`sidebar-item ${activeTab === 'valides' ? 'active' : ''}`} onClick={() => setActiveTab('valides')} style={{ cursor: 'pointer' }}>
                <CheckCircle size={18} /> Décisions Finales
              </div>
            </>
          ) : (
            <>
              <div className={`sidebar-item ${activeTab === 'en_attente' ? 'active' : ''}`} onClick={() => setActiveTab('en_attente')} style={{ cursor: 'pointer' }}>
                <Clock size={18} /> En Attente
              </div>
              <div className={`sidebar-item ${activeTab === 'valides' ? 'active' : ''}`} onClick={() => setActiveTab('valides')} style={{ cursor: 'pointer' }}>
                <CheckCircle size={18} /> Validés
              </div>
              <div className={`sidebar-item ${activeTab === 'rejetes' ? 'active' : ''}`} onClick={() => setActiveTab('rejetes')} style={{ cursor: 'pointer' }}>
                <XCircle size={18} /> Rejetés
              </div>
            </>
          )}
        </div>
        <div className="sidebar-footer">
          <div className="user-profile">
            <div className="avatar"><User size={20} /></div>
            <div className="user-info">
              <p>{activeUser.prenom} {activeUser.nom}</p>
              <span>{roleDisplay}</span>
            </div>
          </div>
          <button className="logout-btn" onClick={clearRoles}>
            <LogOut size={16} /> Déconnexion
          </button>
        </div>
      </aside>

      <main className="main-content">
        <div className="page-header">
          <h1>Espace {roleDisplay}</h1>
          <p>{currentStudent ? "Gérez vos soumissions et consultez vos vérifications officielles." : "Supervisez et validez les soumissions des étudiants."}</p>
        </div>


        {currentStudent && activeTab === 'nouveau' && (
          <>
          <div className="grid-cards">
            <div className="glass-card">
              <h3><FileText size={20} className="text-primary"/> Proposer un Web/Thème</h3>
              <form onSubmit={submitTheme}>
                <div className="form-group">
                  <label>Intitulé du Thème</label>
                  <input placeholder="Saisissez votre sujet..." value={themeForm.intitule} onChange={e => setThemeForm({ intitule: e.target.value })} />
                </div>
                <button type="submit" className="btn-primary">Proposer au département</button>
              </form>
            </div>

            <div className="glass-card">
              <h3><UploadCloud size={20} className="text-primary"/> Uploader un Document</h3>
              <form onSubmit={submitDocument}>
                <div className="form-group">
                  <label>Titre du document</label>
                  <input placeholder="Rapport PFE, Mémoire..." value={documentForm.titre} onChange={e => setDocumentForm({...documentForm, titre: e.target.value})} />
                </div>
                
                <div className="form-group">
                  <label>Fichier (.txt, .md, .pdf, .docx)</label>
                  <div className="upload-area">
                    <input type="file" accept=".txt,.md,.pdf,.docx" ref={fileInputRef} onChange={e => handleFileChange(e, setSelectedFile, setIsExtracting, text => setDocumentForm(prev => ({...prev, contenuBrut: text})))} />
                    {isExtracting ? (
                      <p className="upload-text">Extraction en cours...</p>
                    ) : (
                      <>
                        <UploadCloud size={32} className="upload-icon" />
                        <p className="upload-text">Cliquez ou glissez votre fichier ici</p>
                        <p className="upload-hint">Taille max conseillée : 5Mo</p>
                      </>
                    )}
                  </div>
                  {selectedFile && !isExtracting && (
                    <div className="file-selected">
                      <FileCheck size={20} />
                      <span>{selectedFile.name} structuré avec succès</span>
                    </div>
                  )}
                </div>
                <button type="submit" disabled={!documentForm.contenuBrut || isExtracting} className="btn-primary">Soumettre le document</button>
              </form>
            </div>

            <div className="glass-card">
              <h3><CheckCircle size={20} className="text-primary"/> Lancer une Vérification</h3>
              <form onSubmit={submitVerification}>
                <div className="form-group">
                  <label>Que voulez-vous analyser ?</label>
                  <select value={verificationForm.typeAnalyse} onChange={e => setVerificationForm({...verificationForm, typeAnalyse: e.target.value})}>
                    <option value="DOCUMENT">Un Document Uploadé</option>
                    <option value="THEME">Un Thème Renseigné</option>
                  </select>
                </div>
                {verificationForm.typeAnalyse === 'DOCUMENT' ? (
                  <div className="form-group">
                    <label>Fichier du document à vérifier (.pdf, .docx, .txt)</label>
                    <div className="upload-area">
                      <input type="file" accept=".txt,.md,.pdf,.docx" ref={veriFileInputRef} onChange={e => handleFileChange(e, setVeriSelectedFile, setIsVeriExtracting, setVeriExtractedText)} />
                      {isVeriExtracting ? (
                        <p className="upload-text">Extraction du document...</p>
                      ) : (
                        <>
                          <UploadCloud size={32} className="upload-icon" />
                          <p className="upload-text">Glissez ou uploadez le document ici</p>
                        </>
                      )}
                    </div>
                    {veriSelectedFile && !isVeriExtracting && (
                      <div className="file-selected">
                        <FileCheck size={20} />
                        <span>{veriSelectedFile.name} prêt à être vérifié</span>
                      </div>
                    )}
                  </div>
                ) : (
                  <div className="form-group">
                    <label>Nom ou Sujet du Thème</label>
                    <input placeholder="Ex: Informatique embarquée et IA..." 
                      value={verificationForm.themeName}
                      onChange={e => setVerificationForm({...verificationForm, themeName: e.target.value})} 
                    />
                  </div>
                )}
                <button type="submit" disabled={isVeriExtracting || (verificationForm.typeAnalyse === 'DOCUMENT' && !veriExtractedText)} className="btn-primary">Exécuter l'analyse algorithmique</button>
              </form>
            </div>
          </div>
          </>
        )}

        {currentStudent && (activeTab === 'en_attente' || activeTab === 'valides') && (
          <div className="glass-card" style={{ marginTop: '0' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
              <h3><ShieldCheck size={20} className="text-primary"/> {activeTab === 'en_attente' ? 'Vos Soumissions en Cours de Traitement' : 'Décisions Administratives Finales'}</h3>
              <button className="btn-sm" onClick={refreshStudentWorkspace}>Actualiser</button>
            </div>
            
            <table className="data-table">
              <thead><tr><th>Type</th><th>Intitulé</th><th>Date</th><th>Statut</th><th>Détails</th></tr></thead>
              <tbody>
                {[...studentThemes, ...studentDocuments]
                  .filter(item => {
                    const isFinalized = item.statut === 'VALIDE_FINAL' || item.statut === 'REJETE_FINAL';
                    return activeTab === 'en_attente' ? !isFinalized : isFinalized;
                  })
                  .map((item, idx) => (
                    <tr key={idx}>
                      <td>{item.intitule ? 'Thème' : 'Document'}</td>
                      <td>{item.intitule || item.titre}</td>
                      <td>{item.dateCreation ? new Date(item.dateCreation).toLocaleDateString() : '-'}</td>
                      <td>
                        <span className={`badge ${
                          item.statut === 'VALIDE_FINAL' ? 'approved' : 
                          item.statut === 'REJETE_FINAL' ? 'rejected' : 'pending'
                        }`}>
                          {item.statut === 'VALIDE_FINAL' ? 'Accepté' : 
                           item.statut === 'REJETE_FINAL' ? 'Refusé' : 
                           item.statut === 'VALIDE_DA' || item.statut === 'REJETE_DA' ? 'En cours de transmission' :
                           item.statut === 'VALIDE_CHEF' ? 'En attente Direction' : 'Soumis'}
                        </span>
                      </td>
                      <td>
                        <button className="btn-sm" onClick={() => setSubmissionDetail({ type: item.intitule ? 'Thème' : 'Document', data: item })}>Consulter</button>
                      </td>
                    </tr>
                ))}
              </tbody>
            </table>
            {([...studentThemes, ...studentDocuments].filter(item => {
                const isFinalized = item.statut === 'VALIDE_FINAL' || item.statut === 'REJETE_FINAL';
                return activeTab === 'en_attente' ? !isFinalized : isFinalized;
            }).length === 0) && <p className="upload-hint">Aucun élément dans cette catégorie.</p>}
          </div>
        )}

        {currentChef && (
          <div className="grid-cards" style={{ gridTemplateColumns: '1fr' }}>
            <div className="glass-card">
              <h3>Gestion des Thèmes - {activeTab === 'en_attente' ? 'Proposés' : activeTab === 'valides' ? 'Approuvés par vous' : 'Rejetés par vous'}</h3>
              {chefThemes.filter(t => {
                if (activeTab === 'en_attente') return t.statut === 'SOUMIS';
                if (activeTab === 'valides') return t.statut === 'VALIDE_CHEF' || t.statut === 'VALIDE_DA';
                if (activeTab === 'rejetes') return t.statut === 'REJETE_CHEF';
                return false;
              }).length === 0 ? <p className="upload-hint">Aucun thème dans cette catégorie.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Sujet</th><th>Statut</th><th>Action</th></tr></thead>
                  <tbody>
                    {chefThemes.filter(t => {
                      if (activeTab === 'en_attente') return t.statut === 'SOUMIS';
                      if (activeTab === 'valides') return t.statut === 'VALIDE_CHEF' || t.statut === 'VALIDE_DA';
                      if (activeTab === 'rejetes') return t.statut === 'REJETE_CHEF';
                      return false;
                    }).map(t => (
                      <tr key={t.id}>
                        <td>{t.etudiant?.prenom} {t.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{t.etudiant?.filiere}</small></td>
                        <td>{t.intitule}</td>
                        <td><span className={`badge ${t.statut.includes('REJETE') ? 'rejected' : t.statut === 'SOUMIS' ? 'pending' : 'approved'}`}>{t.statut}</span></td>
                        <td>
                           <div className="action-btns">
                             {activeTab === 'en_attente' && (
                               <>
                                 <button className="btn-sm approve" onClick={() => handleDecision(`/api/themes/${t.id}`, 'valider-chef', currentChef.id, refreshChefWorkspace)}>Valider</button>
                                 <button className="btn-sm reject" onClick={() => handleDecision(`/api/themes/${t.id}`, 'rejeter-chef', currentChef.id, refreshChefWorkspace)}>Rejeter</button>
                               </>
                             )}
                             <button className="btn-sm" onClick={() => handlePlagiarismCheck('THEME', t.etudiant.id, null, t.id)}>Plagiat IA</button>
                            {(t.statut === 'VALIDE_DA' || t.statut === 'REJETE_DA') && (
                                <>
                                <button className="btn-sm" style={{ backgroundColor: 'var(--primary)', opacity: 0.8 }} onClick={() => handleDownloadRapportPDF(t.rapportDA, `${t.etudiant?.prenom} ${t.etudiant?.nom}`, t.intitule)}>
                                  <FileText size={14} /> Rapport DA
                                </button>
                                <button className="btn-sm approve" style={{ backgroundColor: 'var(--secondary)' }} onClick={() => handleDecision(`/api/themes/${t.id}`, 'transmettre', currentChef.id, refreshChefWorkspace, t)}>Transmettre (Rapport Final)</button>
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
              <h3>Gestion des Documents - {activeTab === 'en_attente' ? 'Déposés' : activeTab === 'valides' ? 'Validés' : 'Rejetés'}</h3>
              {chefDocuments.filter(d => {
                if (activeTab === 'en_attente') return d.statut === 'SOUMIS';
                if (activeTab === 'valides') return d.statut === 'VALIDE_CHEF' || d.statut === 'VALIDE_DA';
                if (activeTab === 'rejetes') return d.statut === 'REJETE_CHEF';
                return false;
              }).length === 0 ? <p className="upload-hint">Aucun document dans cette catégorie.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Titre</th><th>Statut</th><th>Action</th></tr></thead>
                  <tbody>
                    {chefDocuments.filter(d => {
                        if (activeTab === 'en_attente') return d.statut === 'SOUMIS';
                        if (activeTab === 'valides') return d.statut === 'VALIDE_CHEF' || d.statut === 'VALIDE_DA';
                        if (activeTab === 'rejetes') return d.statut === 'REJETE_CHEF';
                        return false;
                    }).map(d => (
                      <tr key={d.id}>
                        <td>{d.etudiant?.prenom} {d.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{d.etudiant?.filiere}</small></td>
                        <td>{d.titre}</td>
                        <td><span className={`badge ${d.statut.includes('REJETE') ? 'rejected' : d.statut === 'SOUMIS' ? 'pending' : 'approved'}`}>{d.statut}</span></td>
                        <td>
                          <div className="action-btns">
                            <button className="btn-sm" onClick={() => handleDownloadDocument(d)}><FileDown size={14} /></button>
                            {activeTab === 'en_attente' && (
                              <>
                                <button className="btn-sm approve" onClick={() => handleDecision(`/api/documents/${d.id}`, 'valider-chef', currentChef.id, refreshChefWorkspace)}>Valider</button>
                                <button className="btn-sm reject" onClick={() => handleDecision(`/api/documents/${d.id}`, 'rejeter-chef', currentChef.id, refreshChefWorkspace)}>Rejeter</button>
                              </>
                            )}
                            <button className="btn-sm" onClick={() => handlePlagiarismCheck('DOCUMENT', d.etudiant.id, d.id, null)}>Plagiat IA</button>
                            {(d.statut === 'VALIDE_DA' || d.statut === 'REJETE_DA') && (
                                <>
                                <button className="btn-sm" style={{ backgroundColor: 'var(--primary)', opacity: 0.8 }} onClick={() => handleDownloadRapportPDF(d.rapportDA, `${d.etudiant?.prenom} ${d.etudiant?.nom}`, d.titre)}>
                                  <FileText size={14} /> Rapport DA
                                </button>
                                <button className="btn-sm approve" style={{ backgroundColor: 'var(--secondary)' }} onClick={() => handleDecision(`/api/documents/${d.id}`, 'transmettre', currentChef.id, refreshChefWorkspace, d)}>Transmettre (Rapport Final)</button>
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
        )}


        {currentChef && activeTab === 'historique' && (
          <div className="grid-cards" style={{ gridTemplateColumns: '1fr' }}>
            <div className="glass-card">
              <h3>Historique des Thèmes</h3>
              {chefThemes.filter(t => t.statut !== 'SOUMIS').length === 0 ? <p className="upload-hint">Aucun historique.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Sujet</th><th>Statut</th><th>Action</th></tr></thead>
                  <tbody>
                    {chefThemes.filter(t => t.statut !== 'SOUMIS').map(t => (
                      <tr key={t.id}>
                        <td>{t.etudiant?.prenom} {t.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{t.etudiant?.filiere}</small></td>
                        <td>{t.intitule}</td>
                        <td><span className={`badge ${t.statut.includes('REJETE') ? 'rejected' : 'approved'}`}>{t.statut}</span></td>
                        <td><button className="btn-sm" onClick={() => handlePlagiarismCheck('THEME', t.etudiant.id, null, t.id)}>Vérifier Plagiat</button></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
            <div className="glass-card">
              <h3>Historique des Documents</h3>
              {chefDocuments.filter(d => d.statut !== 'SOUMIS').length === 0 ? <p className="upload-hint">Aucun historique de documents.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Titre</th><th>Statut</th><th>Action</th></tr></thead>
                  <tbody>
                    {chefDocuments.filter(d => d.statut !== 'SOUMIS').map(d => (
                      <tr key={d.id}>
                        <td>{d.etudiant?.prenom} {d.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{d.etudiant?.filiere}</small></td>
                        <td>{d.titre}</td>
                        <td><span className={`badge ${d.statut.includes('REJETE') ? 'rejected' : 'approved'}`}>{d.statut}</span></td>
                        <td>
                          <div className="action-btns">
                            <button className="btn-sm" onClick={() => handleDownloadDocument(d)}><FileDown size={14} /></button>
                            <button className="btn-sm" onClick={() => handlePlagiarismCheck('DOCUMENT', d.etudiant.id, d.id, null)}>Vérifier Plagiat</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        )}

        {currentDA && (
          <div className="grid-cards" style={{ gridTemplateColumns: '1fr' }}>
            <div className="glass-card">
              <h3>Gestion Globale Thèmes - {activeTab === 'en_attente' ? 'À Valider' : activeTab === 'valides' ? 'Approuvés' : 'Rejetés'}</h3>
              {daThemes.filter(t => {
                if (activeTab === 'en_attente') return t.statut === 'VALIDE_CHEF' || t.statut === 'REJETE_CHEF';
                if (activeTab === 'valides') return t.statut === 'VALIDE_DA';
                if (activeTab === 'rejetes') return t.statut === 'REJETE_DA';
                return false;
              }).length === 0 ? <p className="upload-hint">Aucun thème dans cette catégorie.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Sujet</th><th>Rapport Chef</th><th>Statut</th><th>Action Finale</th></tr></thead>
                  <tbody>
                    {daThemes.filter(t => {
                      if (activeTab === 'en_attente') return t.statut === 'VALIDE_CHEF' || t.statut === 'REJETE_CHEF';
                      if (activeTab === 'valides') return t.statut === 'VALIDE_DA';
                      if (activeTab === 'rejetes') return t.statut === 'REJETE_DA';
                      return false;
                    }).map(t => (
                      <tr key={t.id}>
                        <td>{t.etudiant?.prenom} {t.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{t.etudiant?.filiere}</small></td>
                        <td>{t.intitule}</td>
                        <td style={{ maxWidth: '200px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }} title={t.rapportChef}>
                          {t.rapportChef ? (
                            <button className="btn-link" onClick={() => handleDownloadRapportPDF(t.rapportChef, `${t.etudiant?.prenom} ${t.etudiant?.nom}`, t.intitule)} style={{ fontSize: '0.85em', display: 'flex', alignItems: 'center', gap: '4px' }}>
                              <FileDown size={14} /> Télécharger
                            </button>
                          ) : '-'}
                        </td>
                        <td><span className={`badge ${t.statut.includes('REJETE') ? 'rejected' : t.statut === 'VALIDE_DA' ? 'approved' : 'pending'}`}>{t.statut}</span></td>
                        <td>
                          <div className="action-btns">
                            {activeTab === 'en_attente' && (
                              <>
                                <button className="btn-sm approve" onClick={() => handleDecision(`/api/themes/${t.id}`, 'valider-da', currentDA.id, refreshDaWorkspace)}>Approuver</button>
                                <button className="btn-sm reject" onClick={() => handleDecision(`/api/themes/${t.id}`, 'rejeter-da', currentDA.id, refreshDaWorkspace)}>Rejeter</button>
                              </>
                            )}
                            <button className="btn-sm" onClick={() => handlePlagiarismCheck('THEME', t.etudiant.id, null, t.id)}>Plagiat IA</button>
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
              {daDocuments.filter(d => {
                if (activeTab === 'en_attente') return d.statut === 'VALIDE_CHEF' || d.statut === 'REJETE_CHEF';
                if (activeTab === 'valides') return d.statut === 'VALIDE_DA';
                if (activeTab === 'rejetes') return d.statut === 'REJETE_DA';
                return false;
              }).length === 0 ? <p className="upload-hint">Aucun document dans cette catégorie.</p> : (
                <table className="data-table">
                  <thead><tr><th>Étudiant</th><th>Titre</th><th>Rapport Chef</th><th>Statut</th><th>Action</th></tr></thead>
                  <tbody>
                    {daDocuments.filter(d => {
                      if (activeTab === 'en_attente') return d.statut === 'VALIDE_CHEF' || d.statut === 'REJETE_CHEF';
                      if (activeTab === 'valides') return d.statut === 'VALIDE_DA';
                      if (activeTab === 'rejetes') return d.statut === 'REJETE_DA';
                      return false;
                    }).map(d => (
                      <tr key={d.id}>
                        <td>{d.etudiant?.prenom} {d.etudiant?.nom} <br/><small style={{color: 'var(--text-muted)'}}>{d.etudiant?.filiere}</small></td>
                        <td>{d.titre}</td>
                        <td style={{ maxWidth: '200px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }} title={d.rapportChef}>
                          {d.rapportChef ? (
                            <button className="btn-link" onClick={() => handleDownloadRapportPDF(d.rapportChef, `${d.etudiant?.prenom} ${d.etudiant?.nom}`, d.titre)} style={{ fontSize: '0.85em', display: 'flex', alignItems: 'center', gap: '4px' }}>
                              <FileDown size={14} /> Télécharger
                            </button>
                          ) : '-'}
                        </td>
                        <td><span className={`badge ${d.statut.includes('REJETE') ? 'rejected' : d.statut === 'VALIDE_DA' ? 'approved' : 'pending'}`}>{d.statut}</span></td>
                        <td>
                          <div className="action-btns">
                            <button className="btn-sm" onClick={() => handleDownloadDocument(d)}><FileDown size={14} /></button>
                            {activeTab === 'en_attente' && (
                              <>
                                <button className="btn-sm approve" onClick={() => handleDecision(`/api/documents/${d.id}`, 'valider-da', currentDA.id, refreshDaWorkspace)}>Approuver</button>
                                <button className="btn-sm reject" onClick={() => handleDecision(`/api/documents/${d.id}`, 'rejeter-da', currentDA.id, refreshDaWorkspace)}>Rejeter</button>
                              </>
                            )}
                            <button className="btn-sm" onClick={() => handlePlagiarismCheck('DOCUMENT', d.etudiant.id, d.id, null)}>Plagiat IA</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        )}

        {/* Modal de Vérification Anti-Plagiat */}
        {verificationModal.open && (
        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <div className="glass-card" style={{ width: '90%', maxWidth: '500px', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px' }}>
              <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}><ShieldCheck className="text-primary"/> Analyse Anti-Plagiat</h3>
              <button className="btn-link" style={{ padding: '4px' }} onClick={() => setVerificationModal({ open: false, loading: false, data: null })}><XCircle size={24} color="var(--text-muted)" /></button>
            </div>
            
            {verificationModal.loading ? (
              <div style={{ textAlign: 'center', padding: '40px 0' }}>
                <div style={{ width: '40px', height: '40px', border: '3px solid var(--border-color)', borderTopColor: 'var(--primary)', borderRadius: '50%', animation: 'spin 1s linear infinite', margin: '0 auto 16px' }}></div>
                <p>Évaluation de la conformité en cours...</p>
              </div>
            ) : verificationModal.data ? (
              <div className="verification-results">
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
                  <span style={{ fontWeight: 500 }}>Base de données Locale :</span>
                  <span className={`badge ${(verificationModal.data.scorePlagiatLocal || 0) > 30 ? 'rejected' : 'approved'}`}>{(verificationModal.data.scorePlagiatLocal || 0).toFixed(1)}% de similarité</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
                  <span style={{ fontWeight: 500 }}>Recherche Internet :</span>
                  <span className={`badge ${(verificationModal.data.scorePlagiatInternet || 0) > 15 ? 'rejected' : 'approved'}`}>{(verificationModal.data.scorePlagiatInternet || 0).toFixed(1)}% trouvé sur le web</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', marginBottom: '8px' }}>
                  <span style={{ fontWeight: 500 }}>Probabilité Génération IA :</span>
                  <span className={`badge ${(verificationModal.data.scorePlagiatIA || 0) > 50 ? 'rejected' : (verificationModal.data.scorePlagiatIA || 0) > 30 ? 'pending' : 'approved'}`}>{(verificationModal.data.scorePlagiatIA || 0).toFixed(1)}% (IA probable)</span>
                </div>

                {verificationModal.data.rapport?.listesSources && (
                  <div style={{ marginTop: '20px' }}>
                    <h4 style={{ fontSize: '0.9em', marginBottom: '10px', color: 'var(--primary)' }}>Sources Internet Identifiées :</h4>
                    <div style={{ maxHeight: '150px', overflowY: 'auto', paddingRight: '4px' }}>
                      {JSON.parse(verificationModal.data.rapport.listesSources || '[]').map((source, idx) => (
                        <div key={idx} style={{ padding: '8px', borderLeft: '2px solid var(--primary)', backgroundColor: 'rgba(255,255,255,0.02)', marginBottom: '6px', fontSize: '0.8em' }}>
                          <div style={{ fontWeight: '500', marginBottom: '2px' }}>{source.pageTitle}</div>
                          <a href={source.url} target="_blank" rel="noopener noreferrer" style={{ color: 'var(--primary)', textDecoration: 'none', wordBreak: 'break-all', opacity: 0.8 }}>{source.url}</a>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                <p style={{ marginTop: '20px', fontSize: '0.8em', color: 'var(--text-muted)', lineHeight: '1.4' }}>
                  * L'analyse complète utilise une combinaison de comparaison N-Grammes (Locale), recherche Web dynamique et modèles RoBERTa/Burstiness pour l'IA.
                </p>
                <div style={{ marginTop: '24px', display: 'flex', justifyContent: 'flex-end', gap: '12px' }}>
                  <button className="btn-sm" onClick={() => handleExportVerificationPDF(verificationModal.data)} style={{ display: 'flex', alignItems: 'center', gap: '8px', backgroundColor: 'rgba(255,255,255,0.05)', color: 'white' }}>
                    <FileDown size={14}/> Exporter PDF
                  </button>
                  <button className="btn-primary" onClick={() => setVerificationModal({ open: false, loading: false, data: null })}>Fermer</button>
                </div>
              </div>
            ) : null}
          </div>
        </div>
        )}

        {/* Modal de Décision & Rapport */}
        {decisionModal.open && (
        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <div className="glass-card" style={{ width: '90%', maxWidth: '500px', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px' }}>
              <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}>
                <FileCheck className="text-primary"/> 
                {decisionModal.action === 'transmettre' ? 'Transmission du Rapport Final' : 'Génération de Rapport'}
              </h3>
              <button className="btn-link" style={{ padding: '4px' }} type="button" onClick={() => setDecisionModal({ open: false })}><XCircle size={24} color="var(--text-muted)" /></button>
            </div>
            
            <form onSubmit={submitDecision}>
              <div className="form-group" style={{ marginBottom: '16px' }}>
                <label>Décision Officielle</label>
                <select 
                  value={decisionModal.decisionText} 
                  onChange={e => setDecisionModal({...decisionModal, decisionText: e.target.value})}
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
                  onChange={e => setDecisionModal({...decisionModal, description: e.target.value})}
                  style={{ fontFamily: 'inherit', width: '100%', padding: '10px', borderRadius: '8px', border: '1px solid var(--border-color)', backgroundColor: 'rgba(255,255,255,0.05)', color: 'inherit', resize: 'vertical' }}
                />
              </div>

              <p style={{ fontSize: '0.85em', color: 'var(--text-muted)', marginBottom: '24px' }}>
                * Le texte sera formaté automatiquement sous la forme d'un <b>Rapport d'Évaluation Officiel</b> horodaté et attaché au profil de l'étudiant de manière irrémédiable.
              </p>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px' }}>
                <button type="button" className="btn-link" onClick={() => setDecisionModal({ open: false })}>Annuler</button>
                <button type="submit" className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                  <CheckCircle size={18}/> 
                  {decisionModal.action === 'transmettre' ? 'Valider & Transmettre' : 'Soumettre & Sceller'}
                </button>
              </div>
            </form>
          </div>
        </div>
        )}

        {/* Modal de Détails de Soumission (Étudiant) */}
        {submissionDetail && (
        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.6)', backdropFilter: 'blur(3px)', zIndex: 9999, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <div className="glass-card" style={{ width: '90%', maxWidth: '600px', backgroundColor: 'var(--card-bg)', border: '1px solid var(--border-color)', borderRadius: '12px', padding: '24px', boxShadow: '0 8px 32px rgba(0,0,0,0.2)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', borderBottom: '1px solid var(--border-color)', paddingBottom: '10px' }}>
              <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}><FileText className="text-primary"/> Détails du {submissionDetail.type}</h3>
              <button className="btn-link" style={{ padding: '4px' }} onClick={() => setSubmissionDetail(null)}><XCircle size={24} color="var(--text-muted)" /></button>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
              <div>
                <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Titre / Intitule</label>
                <p style={{ fontSize: '1.2em', fontWeight: '500' }}>{submissionDetail.data.titre || submissionDetail.data.intitule}</p>
              </div>

              <div style={{ display: 'flex', gap: '24px' }}>
                <div>
                  <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Statut Actuel</label>
                  <div><span className={`badge ${submissionDetail.data.statut === 'SOUMIS' ? 'pending' : submissionDetail.data.statut.includes('REJETE') ? 'rejected' : 'approved'}`}>{submissionDetail.data.statut}</span></div>
                </div>
                <div>
                  <label style={{ fontSize: '0.8em', color: 'var(--text-muted)' }}>Date de Soumission</label>
                  <p>{new Date(submissionDetail.data.dateSoumission || submissionDetail.data.dateCreation).toLocaleDateString('fr-FR')}</p>
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '12px', marginTop: '10px' }}>
                {submissionDetail.data.statut.includes('FINAL') ? (
                  <>
                    <div style={{ padding: '16px', backgroundColor: 'rgba(255,255,255,0.03)', borderRadius: '8px', border: '1px solid var(--border-color)' }}>
                      <h4 style={{ fontSize: '0.9em', marginBottom: '8px', display: 'flex', alignItems: 'center', gap: '6px' }}><ShieldCheck size={16} className="text-primary"/> Rapport de Décision Finale</h4>
                      <p style={{ fontSize: '0.9em', whiteSpace: 'pre-wrap' }}>
                        {submissionDetail.data.rapportFinal || "Aucun commentaire final."}
                      </p>
                      <button className="btn-sm" style={{ marginTop: '10px' }} onClick={() => handleDownloadRapportPDF(submissionDetail.data.rapportFinal, `${submissionDetail.data.etudiant?.prenom} ${submissionDetail.data.etudiant?.nom}`, submissionDetail.data.intitule || submissionDetail.data.titre)}>
                        Télécharger Rapport Officiel
                      </button>
                    </div>

                    <details style={{ marginTop: '10px', cursor: 'pointer' }}>
                      <summary style={{ fontSize: '0.85em', color: 'var(--text-muted)' }}>Historique des évaluations internes</summary>
                      <div style={{ marginTop: '8px', paddingLeft: '12px', borderLeft: '2px solid var(--border-color)', fontSize: '0.85em', color: 'var(--text-muted)' }}>
                        <p><strong>Dpt :</strong> {submissionDetail.data.rapportChef || 'N/A'}</p>
                        <p><strong>DA :</strong> {submissionDetail.data.rapportDA || 'N/A'}</p>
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
              {submissionDetail.type === 'Document' && (
                <button className="btn-sm" onClick={() => handleDownloadDocument(submissionDetail.data)} style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <FileDown size={14}/> Télécharger PDF
                </button>
              )}
              <div style={{ flex: 1 }}></div>
              <button className="btn-primary" onClick={() => setSubmissionDetail(null)}>Fermer</button>
            </div>
          </div>
        </div>
        )}

        {/* Global Toasts */}
        <div className="toast-container">
          {log.map(item => (
            <div key={item.id} className={`toast ${item.type}`}>
              <div className="toast-body">
                <div className="toast-icon-wrap">
                  {item.type === 'error' ? <AlertCircle size={18}/> : <CheckCircle size={18}/>}
                </div>
                <div className="toast-content">
                  <span className="toast-title">{item.title}</span>
                  <span className="toast-msg">{item.message}</span>
                </div>
              </div>
              <div className="toast-progress"><div className="toast-progress-bar"/></div>
            </div>
          ))}
        </div>
        {analysisProgress.active && (
          <div className="modal-overlay" style={{ zIndex: 11000, background: 'rgba(0,0,0,0.7)', backdropFilter: 'blur(8px)' }}>
            <div className="modal-content glass-card" style={{ maxWidth: '600px', padding: '3rem', textAlign: 'center' }}>
              <div className="progress-header" style={{ flexDirection: 'column', gap: '1.5rem' }}>
                <div className="icon-pulse" style={{ background: 'var(--primary)', padding: '1.5rem', borderRadius: '50%', color: 'white' }}>
                  <Loader2 className="spinner" size={48} />
                </div>
                <h2 style={{ fontSize: '1.8rem', fontWeight: '700' }}>Analyse Poly-Algorithmique</h2>
                <p className="subtitle" style={{ color: 'var(--text-muted)' }}>Veuillez patienter pendant que nous sécurisons votre dépôt via Internet, la base locale et les détecteurs d'IA.</p>
                <span className="badge pending" style={{ fontSize: '1.2rem', padding: '8px 20px' }}>{analysisProgress.progress}% terminé</span>
              </div>
              <div className="progress-track" style={{ height: '16px', marginTop: '1rem' }}>
                <div className="progress-fill" style={{ width: `${analysisProgress.progress}%` }}></div>
              </div>
              <p className="progress-message" style={{ marginTop: '1rem', fontWeight: '500', minHeight: '1.4rem' }}>{analysisProgress.message}</p>
              
              <div className="alert-box info" style={{ marginTop: '2rem', padding: '1rem', background: 'rgba(59, 130, 246, 0.1)', borderRadius: '12px', border: '1px solid rgba(59, 130, 246, 0.2)' }}>
                <p style={{ fontSize: '0.85rem', color: 'var(--primary)' }}>
                  <ShieldCheck size={14} style={{ marginRight: '6px' }} />
                  Cette opération peut prendre jusqu'à une minute pour garantir une précision maximale.
                </p>
              </div>
            </div>
          </div>
        )}
      </main>
    </div>
  )
}

export default App
