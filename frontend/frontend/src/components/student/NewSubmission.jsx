import React from 'react'
import { FileText, UploadCloud, CheckCircle, FileCheck } from 'lucide-react'

const NewSubmission = ({
  themeForm,
  setThemeForm,
  onSubmitTheme,
  documentForm,
  setDocumentForm,
  selectedFile,
  isExtracting,
  fileInputRef,
  onFileChange,
  onSubmitDocument,
  verificationForm,
  setVerificationForm,
  veriSelectedFile,
  isVeriExtracting,
  setIsVeriExtracting,
  veriFileInputRef,
  onVeriFileChange,
  onSubmitVerification,
  veriExtractedText,
  setSelectedFile,
  setIsExtracting,
  setVeriSelectedFile,
  setVeriExtractedText
}) => {
  return (
    <div className="grid-cards">
      <div className="glass-card">
        <h3><FileText size={20} className="text-primary" /> Proposer un Thème</h3>
        <form onSubmit={onSubmitTheme}>
          <div className="form-group">
            <label>Intitulé du Thème</label>
            <input placeholder="Saisissez votre sujet..." value={themeForm.intitule} onChange={e => setThemeForm({ intitule: e.target.value })} />
          </div>
          <div style={{ display: 'flex', gap: '10px', marginTop: '15px' }}>
            <button type="submit" className="btn-primary">Proposer au département</button>
            <button type="button" className="btn-outline" onClick={() => setThemeForm({ intitule: '' })}>Annuler</button>
          </div>
        </form>
      </div>

      <div className="glass-card">
        <h3><UploadCloud size={20} className="text-primary" /> Uploader un Document</h3>
        <form onSubmit={onSubmitDocument}>
          <div className="form-group">
            <label>Titre du document</label>
            <input placeholder="Rapport, Mémoire..." value={documentForm.titre} onChange={e => setDocumentForm({ ...documentForm, titre: e.target.value })} />
          </div>

          <div className="form-group">
            <label>Fichier (.txt, .md, .pdf, .docx)</label>
            <div className="upload-area">
              <input type="file" accept=".txt,.md,.pdf,.docx" ref={fileInputRef} onChange={e => onFileChange(e, setSelectedFile, setIsExtracting, text => setDocumentForm(prev => ({ ...prev, contenuBrut: text })))} />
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
          <div style={{ display: 'flex', gap: '10px', marginTop: '15px' }}>
            <button type="submit" disabled={!documentForm.contenuBrut || isExtracting} className="btn-primary">Soumettre le document</button>
            <button type="button" className="btn-outline" onClick={() => { setDocumentForm({ titre: '', contenuBrut: '' }); setSelectedFile(null); if (fileInputRef.current) fileInputRef.current.value = ''; }}>Annuler</button>
          </div>
        </form>
      </div>

      <div className="glass-card">
        <h3><CheckCircle size={20} className="text-primary" /> Lancer une Vérification</h3>
        <form onSubmit={onSubmitVerification}>
          <div className="form-group">
            <label>Que voulez-vous analyser ?</label>
            <select value={verificationForm.typeAnalyse} onChange={e => setVerificationForm({ ...verificationForm, typeAnalyse: e.target.value })}>
              <option value="DOCUMENT">Document</option>
              <option value="THEME">Thème</option>
            </select>
          </div>
          {verificationForm.typeAnalyse === 'DOCUMENT' ? (
            <div className="form-group">
              <label>Fichier du document à vérifier (.pdf, .docx, .txt)</label>
              <div className="upload-area">
                <input type="file" accept=".txt,.md,.pdf,.docx" ref={veriFileInputRef} onChange={e => onVeriFileChange(e, setVeriSelectedFile, setIsVeriExtracting, setVeriExtractedText)} />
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
                  <span>{veriSelectedFile.name} prêt à être analysé</span>
                </div>
              )}
            </div>
          ) : (
            <div className="form-group">
              <label>Nom ou Sujet du Thème</label>
              <input placeholder="Ex: Informatique embarquée et IA..."
                value={verificationForm.themeName}
                onChange={e => setVerificationForm({ ...verificationForm, themeName: e.target.value })}
              />
            </div>
          )}
          <div style={{ display: 'flex', gap: '10px', marginTop: '15px' }}>
            <button type="submit" disabled={isVeriExtracting || (verificationForm.typeAnalyse === 'DOCUMENT' && !veriExtractedText)} className="btn-primary">Exécuter l'analyse algorithmique</button>
            <button type="button" className="btn-outline" onClick={() => { setVerificationForm({ typeAnalyse: 'DOCUMENT', documentId: '', themeId: '', themeName: '', contenuBrut: '' }); setVeriSelectedFile(null); setVeriExtractedText(''); if (veriFileInputRef.current) veriFileInputRef.current.value = ''; }}>Annuler</button>
          </div>
        </form>
      </div>
    </div>
  )
}

export default NewSubmission
