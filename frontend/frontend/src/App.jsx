import { useEffect, useMemo, useState, useRef } from 'react'
import * as pdfjsLib from 'pdfjs-dist'
import mammoth from 'mammoth'
import { jsPDF } from 'jspdf'
import './index.css'

// Services & Constants
import { API_URL, getAuthHeaders } from './services/api'

// Components
import AuthView from './components/auth/AuthView'
import Sidebar from './components/dashboard/Sidebar'
import PageHeader from './components/dashboard/PageHeader'
import ToastContainer from './components/common/ToastContainer'
import VerificationModal from './components/common/Modal/VerificationModal'
import DecisionModal from './components/common/Modal/DecisionModal'
import SubmissionDetailModal from './components/common/Modal/SubmissionDetailModal'
import AnalysisProgressModal from './components/common/Modal/AnalysisProgressModal'
import NewSubmission from './components/student/NewSubmission'
import SubmissionsFollowUp from './components/student/SubmissionsFollowUp'
import StatsWorkspace from './components/common/StatsWorkspace'
import ReferenceLibrary from './components/chef/ReferenceLibrary'
import EtudiantList from './components/chef/EtudiantList'
import ChefWorkspace from './components/chef/ChefWorkspace'
import DAWorkspace from './components/da/DAWorkspace'

pdfjsLib.GlobalWorkerOptions.workerSrc = new URL('pdfjs-dist/build/pdf.worker.mjs', import.meta.url).toString()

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
  const [referenceDocs, setReferenceDocs] = useState([])
  const [studentThemes, setStudentThemes] = useState([])
  const [studentDocuments, setStudentDocuments] = useState([])
  const [log, setLog] = useState([])
  const [etudiantsList, setEtudiantsList] = useState([])
  const [verificationModal, setVerificationModal] = useState({ open: false, loading: false, data: null })
  const [analysisProgress, setAnalysisProgress] = useState({ active: false, id: null, progress: 0, message: '', status: '' })
  const [decisionModal, setDecisionModal] = useState({ open: false, endpoint: '', action: '', validateurId: null, refreshFn: null, decisionText: 'Approuvé', description: '' })
  const [submissionDetail, setSubmissionDetail] = useState(null)
  const [activeTab, setActiveTab] = useState('en_attente')
  const [viewedCounts, setViewedCounts] = useState({ studentSuivi: 0, chefAttente: 0, chefRetours: 0, daAttente: 0 })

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

  const refreshReferenceLibrary = async () => {
    if (!token) return;
    const data = await loadList('/api/documents/reference');
    setReferenceDocs(data);
  }

  useEffect(() => {
    if (token && (currentChef || currentDA)) {
      refreshChefWorkspace()
      refreshDaWorkspace()
      refreshReferenceLibrary()
    }
  }, [token, currentChef, currentDA])

  useEffect(() => {
    if (currentStudent) refreshStudentWorkspace()
  }, [currentStudent])

  // Polling for analysis progress
  useEffect(() => {
    let interval;
    if (analysisProgress.active && analysisProgress.id) {
      interval = setInterval(async () => {
        try {
          const res = await fetch(`${API_URL}/api/verifications/${analysisProgress.id}`, { headers: getAuthHeaders(token) });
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

  const loadList = async (path) => {
    const response = await fetch(`${API_URL}${path}`, { headers: getAuthHeaders(token) })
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
        headers: { 'Content-Type': 'application/json', ...(withAuth ? getAuthHeaders(token) : {}) },
        body: JSON.stringify(payload),
      })
      if (response.status === 401) {
        if (path === '/api/auth/login') {
          pushLog('Email ou mot de passe incorrect. Veuillez vérifier vos identifiants.', 'Échec de connexion', 'error')
        } else {
          clearRoles()
          pushLog('Session expirée. Veuillez vous reconnecter.', 'Session terminée', 'error')
        }
        return null
      }

      if (response.status === 403) {
        pushLog('Accès refusé. Vous n\'avez pas les permissions nécessaires pour cette action ou cette ressource.', 'Accès Refusé', 'error')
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
    else if (user.role === 'CHEF_DPT') {
      setCurrentChef(user)
      setActiveTab('stats')
    }
    else if (user.role === 'DIRECTEUR_ADJOINT') {
      setCurrentDA(user)
      setActiveTab('stats')
    }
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
    const [themes, documents, etudiants] = await Promise.all([
      loadList(`/api/chef-dpt/${currentChef.id}/themes`),
      loadList(`/api/chef-dpt/${currentChef.id}/documents`),
      loadList(`/api/etudiants`)
    ])
    setChefThemes(themes); setChefDocuments(documents); setEtudiantsList(etudiants)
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
    setStudentThemes(allThemes.filter(t => t.etudiant && t.etudiant.id === currentStudent.id && (!t.intitule || !t.intitule.startsWith('[VERIF]'))))
    setStudentDocuments(allDocs.filter(d => d.etudiant && d.etudiant.id === currentStudent.id && (!d.titre || !d.titre.startsWith('[VERIF]'))))
  }

  const handleDecision = (endpoint, action, validateurId, refreshFn, item = null) => {
    let defaultDecision = 'Approuvé'
    let prefillDescription = ''

    if (action === 'transmettre' && item) {
      // Logic for transmission: respect the DA's decision
      const isApprovedByDA = item.statut === 'VALIDE_DA'
      defaultDecision = isApprovedByDA ? 'Approuvé' : 'Rejeté'
      
      const decisionVerbe = isApprovedByDA ? 'APPROBATION' : 'REJET'
      const decisionAction = isApprovedByDA ? 'confirmée' : 'confirmé'
      
      prefillDescription = `RAPPORT FINAL BASÉ SUR L'ÉVALUATION DU DA :\n${item.rapportDA || ''}\n\n${decisionVerbe} ${decisionAction} par le Chef de Département.`
    } else {
      // Standard validation logic
      defaultDecision = (action.includes('valider') || action.includes('approuver')) ? 'Approuvé' : 'Rejeté'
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
      doc.text(`Identifiant Analyse : ${data.id?.toString().substring(0, 8) || 'N/A'}`, margin, 38)
      doc.text(`Document/Thème analysé : ${data.document?.titre || data.theme?.intitule || 'Consultation Externe'}`, margin, 44)
      doc.text(`Généré le : ${new Date().toLocaleString()}`, margin, 50)
      doc.line(margin, 54, 190, 54)

      doc.setFontSize(14)
      doc.setTextColor(0)
      doc.text("Scores de Conformité", margin, 65)

      doc.setFontSize(12)
      doc.text(`- Similarité Locale (Base de données) : ${(data.scorePlagiatLocal || 0).toFixed(1)}%`, margin + 5, 75)
      doc.text(`- Similarité Internet : ${(data.scorePlagiatInternet || 0).toFixed(1)}%`, margin + 5, 83)
      doc.text(`- Probabilité Génération IA : ${(data.scorePlagiatIA || 0).toFixed(1)}%`, margin + 5, 91)

      if (data.rapport?.listesSources) {
        let sources = []
        try { sources = JSON.parse(data.rapport.listesSources) } catch (e) { }

        if (sources.length > 0) {
          doc.setFontSize(14)
          doc.text("Détail des Sources Plagiées", margin, 110)
          doc.setFontSize(10)
          let y = 120
          sources.forEach((s, i) => {
            if (y > 260) { doc.addPage(); y = 20 }
            doc.setTextColor(0)
            doc.setFont("helvetica", "bold")
            doc.text(`Source ${i + 1}: ${s.pageTitle}`, margin + 5, y)
            doc.setFont("helvetica", "normal")
            doc.setTextColor(26, 115, 232)
            doc.text(s.url, margin + 5, y + 5)

            doc.setTextColor(80)
            const matchedContent = s.matchedText ? `Extrait plagié : "${s.matchedText}"` : "Aucun extrait disponible"
            const lines = doc.splitTextToSize(matchedContent, 160)
            doc.text(lines, margin + 5, y + 11)
            y += 18 + (lines.length * 4)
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
    let payload = {
      typeAnalyse: verificationForm.typeAnalyse,
      etudiantId: currentStudent.id
    };

    if (verificationForm.typeAnalyse === 'DOCUMENT') {
      if (!veriExtractedText || !veriSelectedFile) return pushLog('Veuillez uploader un document à vérifier', 'Erreur', 'error')
      payload.titre = veriSelectedFile.name;
      payload.contenuBrut = veriExtractedText;
    } else {
      if (!verificationForm.themeName) return pushLog('Veuillez renseigner le thème à vérifier', 'Erreur', 'error')
      payload.titre = verificationForm.themeName;
      payload.contenuBrut = verificationForm.themeName;
    }
    const success = await handleSubmit('/api/verifications', payload, 'Vérification')
    if (success) {
      pushLog('Analyse de plagiat lancée en arrière-plan.', 'Vérification en cours')
      setVeriSelectedFile(null)
      setVeriExtractedText('')
      setVerificationForm({ ...verificationForm, themeName: '' })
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

  // ==== Counts for Badges ====
  const studentPendingCount = currentStudent ? studentThemes.filter(t => t.statut === 'VALIDE_FINAL' || t.statut === 'REJETE_FINAL').length + studentDocuments.filter(d => d.statut === 'VALIDE_FINAL' || d.statut === 'REJETE_FINAL').length : 0;
  const chefAttenteCount = currentChef ? chefThemes.filter(t => t.statut === 'SOUMIS' && t.etudiant?.nom !== 'Reference').length + chefDocuments.filter(d => d.statut === 'SOUMIS' && d.etudiant?.nom !== 'Reference').length : 0;
  const chefRetoursCount = currentChef ? chefThemes.filter(t => (t.statut === 'VALIDE_DA' || t.statut === 'REJETE_DA') && t.etudiant?.nom !== 'Reference').length + chefDocuments.filter(d => (d.statut === 'VALIDE_DA' || d.statut === 'REJETE_DA') && d.etudiant?.nom !== 'Reference').length : 0;
  const daAttenteCount = currentDA ? daThemes.filter(t => (t.statut === 'VALIDE_CHEF' || t.statut === 'REJETE_CHEF') && t.etudiant?.nom !== 'Reference').length + daDocuments.filter(d => (d.statut === 'VALIDE_CHEF' || d.statut === 'REJETE_CHEF') && d.etudiant?.nom !== 'Reference').length : 0;

  const themeTotal = currentChef ? chefThemes.filter(t => t.etudiant?.nom !== 'Reference').length : daThemes.filter(t => t.etudiant?.nom !== 'Reference').length;
  const themeValid = currentChef ? chefThemes.filter(t => t.statut.includes('VALIDE') && t.etudiant?.nom !== 'Reference').length : daThemes.filter(t => (t.statut === 'VALIDE_DA' || t.statut === 'VALIDE_FINAL') && t.etudiant?.nom !== 'Reference').length;
  const themeReject = currentChef ? chefThemes.filter(t => t.statut.includes('REJETE') && t.etudiant?.nom !== 'Reference').length : daThemes.filter(t => (t.statut === 'REJETE_DA' || t.statut === 'REJETE_FINAL') && t.etudiant?.nom !== 'Reference').length;
  const themePending = themeTotal - themeValid - themeReject;

  const docTotal = currentChef ? chefDocuments.filter(d => d.etudiant?.nom !== 'Reference').length : daDocuments.filter(d => d.etudiant?.nom !== 'Reference').length;
  const docValid = currentChef ? chefDocuments.filter(d => d.statut.includes('VALIDE') && d.etudiant?.nom !== 'Reference').length : daDocuments.filter(d => (d.statut === 'VALIDE_DA' || d.statut === 'VALIDE_FINAL') && d.etudiant?.nom !== 'Reference').length;
  const docReject = currentChef ? chefDocuments.filter(d => d.statut.includes('REJETE') && d.etudiant?.nom !== 'Reference').length : daDocuments.filter(d => (d.statut === 'REJETE_DA' || d.statut === 'REJETE_FINAL') && d.etudiant?.nom !== 'Reference').length;
  const docPending = docTotal - docValid - docReject;

  useEffect(() => {
    if (activeTab === 'en_attente') {
      if (currentStudent) setViewedCounts(p => ({ ...p, studentSuivi: studentPendingCount }));
      if (currentChef) setViewedCounts(p => ({ ...p, chefAttente: chefAttenteCount }));
      if (currentDA) setViewedCounts(p => ({ ...p, daAttente: daAttenteCount }));
    } else if (activeTab === 'retours_da') {
      if (currentChef) setViewedCounts(p => ({ ...p, chefRetours: chefRetoursCount }));
    }
  }, [activeTab, currentStudent, currentChef, currentDA, studentPendingCount, chefAttenteCount, chefRetoursCount, daAttenteCount]);

  // ==== Views ====
  if (!currentStudent && !currentChef && !currentDA) {
    return (
      <AuthView
        isRegistering={isRegistering}
        setIsRegistering={setIsRegistering}
        etudiantForm={etudiantForm}
        setEtudiantForm={setEtudiantForm}
        loginForm={loginForm}
        setLoginForm={setLoginForm}
        onRegister={handleRegister}
        onLogin={handleLogin}
        log={log}
      />
    )
  }

  const activeUser = currentStudent || currentChef || currentDA;
  const roleDisplay = currentStudent ? 'Étudiant' : currentChef ? 'Chef de département' : 'Directeur Adjoint';

  return (
    <div className="dashboard-layout">
      <Sidebar
        currentStudent={currentStudent}
        currentChef={currentChef}
        currentDA={currentDA}
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        counts={{
          studentPending: studentPendingCount,
          chefAttente: chefAttenteCount,
          chefRetours: chefRetoursCount,
          daAttente: daAttenteCount
        }}
        viewedCounts={viewedCounts}
        onLogout={clearRoles}
      />

      <main className="main-content">
        <PageHeader roleDisplay={roleDisplay} currentStudent={currentStudent} />

        {/* Views Switching */}
        {(currentChef || currentDA) && activeTab === 'doc_reference' && (
          <ReferenceLibrary
            referenceDocs={referenceDocs}
            onRefresh={refreshReferenceLibrary}
            onDownload={handleDownloadDocument}
          />
        )}

        {(currentChef || currentDA) && activeTab === 'stats' && (
          <StatsWorkspace
            currentChef={currentChef}
            currentDA={currentDA}
            themes={currentChef ? chefThemes : daThemes}
            documents={currentChef ? chefDocuments : daDocuments}
            stats={{
              themeTotal, themeValid, themeReject, themePending,
              docTotal, docValid, docReject, docPending
            }}
          />
        )}

        {currentStudent && activeTab === 'nouveau' && (
          <NewSubmission
            themeForm={themeForm}
            setThemeForm={setThemeForm}
            onSubmitTheme={submitTheme}
            documentForm={documentForm}
            setDocumentForm={setDocumentForm}
            selectedFile={selectedFile}
            isExtracting={isExtracting}
            fileInputRef={fileInputRef}
            onFileChange={handleFileChange}
            onSubmitDocument={submitDocument}
            verificationForm={verificationForm}
            setVerificationForm={setVerificationForm}
            veriSelectedFile={veriSelectedFile}
            isVeriExtracting={isVeriExtracting}
            setIsVeriExtracting={setIsVeriExtracting}
            veriFileInputRef={veriFileInputRef}
            onVeriFileChange={handleFileChange}
            onSubmitVerification={submitVerification}
            veriExtractedText={veriExtractedText}
            setSelectedFile={setSelectedFile}
            setIsExtracting={setIsExtracting}
            setVeriSelectedFile={setVeriSelectedFile}
            setVeriExtractedText={setVeriExtractedText}
          />
        )}

        {currentStudent && activeTab === 'en_attente' && (
          <SubmissionsFollowUp
            studentDocuments={studentDocuments}
            studentThemes={studentThemes}
            onRefresh={refreshStudentWorkspace}
            onViewDetail={setSubmissionDetail}
          />
        )}

        {currentChef && activeTab === 'etudiants' && (
          <EtudiantList etudiantsList={etudiantsList} />
        )}

        {currentChef && activeTab !== 'etudiants' && activeTab !== 'stats' && activeTab !== 'doc_reference' && (
          <ChefWorkspace
            activeTab={activeTab}
            chefThemes={chefThemes}
            chefDocuments={chefDocuments}
            currentChef={currentChef}
            onDecision={handleDecision}
            onPlagiarismCheck={handlePlagiarismCheck}
            onDownloadRapport={handleDownloadRapportPDF}
            onDownloadDocument={handleDownloadDocument}
            refreshChefWorkspace={refreshChefWorkspace}
          />
        )}

        {currentDA && activeTab !== 'stats' && activeTab !== 'doc_reference' && (
          <DAWorkspace
            activeTab={activeTab}
            daThemes={daThemes}
            daDocuments={daDocuments}
            currentDA={currentDA}
            onDecision={handleDecision}
            onPlagiarismCheck={handlePlagiarismCheck}
            onDownloadRapport={handleDownloadRapportPDF}
            onDownloadDocument={handleDownloadDocument}
            refreshDaWorkspace={refreshDaWorkspace}
          />
        )}

        {/* Modals */}
        <VerificationModal
          isOpen={verificationModal.open}
          onClose={() => setVerificationModal({ open: false, loading: false, data: null })}
          loading={verificationModal.loading}
          data={verificationModal.data}
          onExportPDF={handleExportVerificationPDF}
        />

        <DecisionModal
          isOpen={decisionModal.open}
          onClose={() => setDecisionModal({ open: false })}
          decisionModal={decisionModal}
          setDecisionModal={setDecisionModal}
          onSubmit={submitDecision}
        />

        <SubmissionDetailModal
          isOpen={!!submissionDetail}
          onClose={() => setSubmissionDetail(null)}
          submissionDetail={submissionDetail}
          onDownloadRapport={handleDownloadRapportPDF}
          onDownloadDocument={handleDownloadDocument}
        />

        <AnalysisProgressModal
          isOpen={analysisProgress.active}
          progressData={analysisProgress}
        />

        <ToastContainer log={log} />
      </main>
    </div>
  )
}

export default App
