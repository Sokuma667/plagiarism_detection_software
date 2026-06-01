import React from 'react'

const RegisterForm = ({ etudiantForm, setEtudiantForm, onSubmit, onToggleLogin }) => (
  <>
    <h2>Inscription Étudiant</h2>
    <p className="subtitle">Rejoignez la plateforme pour soumettre vos documents.</p>
    <form onSubmit={onSubmit}>
      <div className="form-group">
        <div style={{ display: 'flex', gap: '12px' }}>
          <div style={{ flex: 1 }}><label>Nom</label><input required value={etudiantForm.nom} onChange={e => setEtudiantForm({ ...etudiantForm, nom: e.target.value })} /></div>
          <div style={{ flex: 1 }}><label>Prénom</label><input required value={etudiantForm.prenom} onChange={e => setEtudiantForm({ ...etudiantForm, prenom: e.target.value })} /></div>
        </div>
        <label>Date de Naissance (YYYY-MM-DD)</label>
        <input required value={etudiantForm.dateNaissance} onChange={e => setEtudiantForm({ ...etudiantForm, dateNaissance: e.target.value })} />
        <label>Email Universitaire</label>
        <input required type="email" value={etudiantForm.email} onChange={e => setEtudiantForm({ ...etudiantForm, email: e.target.value })} />
        <label>Mot de passe</label>
        <input required type="password" value={etudiantForm.motDePasse} onChange={e => setEtudiantForm({ ...etudiantForm, motDePasse: e.target.value })} />
        <label>Numéro INE</label>
        <input required value={etudiantForm.ine} onChange={e => setEtudiantForm({ ...etudiantForm, ine: e.target.value })} />
        <div style={{ display: 'flex', gap: '12px' }}>
          <div style={{ flex: 1 }}><label>Filière</label>
            <select value={etudiantForm.filiere} onChange={e => setEtudiantForm({ ...etudiantForm, filiere: e.target.value })}>
              <option value="MIAGE">MIAGE</option><option value="ADB">ADB</option>
              <option value="ABF">ABF</option><option value="MID">MID</option><option value="CCA">CCA</option>
            </select>
          </div>
          <div style={{ flex: 1 }}><label>Niveau</label>
            <select value={etudiantForm.niveau} onChange={e => setEtudiantForm({ ...etudiantForm, niveau: e.target.value })}>
              <option value="LICENCE">Licence</option><option value="MASTER">Master</option>
            </select>
          </div>
        </div>
      </div>
      <button type="submit" className="btn-primary">Créer mon compte</button>
    </form>
    <button className="btn-link" onClick={onToggleLogin}>Déjà inscrit ? Connectez-vous ici</button>
  </>
)

export default RegisterForm
