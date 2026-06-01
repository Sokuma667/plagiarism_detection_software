import React from 'react'

const LoginForm = ({ loginForm, setLoginForm, onSubmit, onToggleRegister }) => (
  <>
    <h2>Bienvenue</h2>
    <p className="subtitle">Connectez-vous à votre espace personnel.</p>
    <form onSubmit={onSubmit}>
      <div className="form-group">
        <label>Email</label>
        <input required type="email" value={loginForm.email} onChange={e => setLoginForm({ ...loginForm, email: e.target.value })} />
        <label>Mot de passe</label>
        <input required type="password" value={loginForm.motDePasse} onChange={e => setLoginForm({ ...loginForm, motDePasse: e.target.value })} />
      </div>
      <button type="submit" className="btn-primary">Se Connecter</button>
    </form>
    <button className="btn-link" onClick={onToggleRegister}>Je suis étudiant(e) et n'ai pas de compte</button>
  </>
)

export default LoginForm
