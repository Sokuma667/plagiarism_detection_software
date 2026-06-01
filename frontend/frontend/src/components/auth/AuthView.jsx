import React from 'react'
import logoIbam from '../../assets/logoibam.jpg'
import LoginForm from './LoginForm'
import RegisterForm from './RegisterForm'
import ToastContainer from '../common/ToastContainer'

const AuthView = ({
  isRegistering,
  setIsRegistering,
  etudiantForm,
  setEtudiantForm,
  loginForm,
  setLoginForm,
  onRegister,
  onLogin,
  log
}) => {
  return (
    <div className="auth-container">
      <div className="auth-hero">
        <div style={{ display: 'flex', alignItems: 'center', gap: '20px', marginBottom: '2rem', zIndex: 10 }}>
          <img src={logoIbam} alt="IBAM Logo" style={{ width: '80px', height: '80px', borderRadius: '12px', objectFit: 'cover' }} />
          <h2 style={{ fontSize: '2.5rem', fontWeight: 'bold', letterSpacing: '2px', color: '#fff' }}>IBAM</h2>
        </div>
        <h1>Plateforme de Détection de Plagiat Universitaire</h1>
        <p>Un espace de travail moderne, intuitif et sécurisé conçu pour la fluidité des correspondances entre étudiants, chefs de département et directeurs adjoints.</p>
      </div>
      <div className="auth-form-wrapper">
        {isRegistering ? (
          <RegisterForm
            etudiantForm={etudiantForm}
            setEtudiantForm={setEtudiantForm}
            onSubmit={onRegister}
            onToggleLogin={() => setIsRegistering(false)}
          />
        ) : (
          <LoginForm
            loginForm={loginForm}
            setLoginForm={setLoginForm}
            onSubmit={onLogin}
            onToggleRegister={() => setIsRegistering(true)}
          />
        )}
      </div>

      <ToastContainer log={log} />
    </div>
  )
}

export default AuthView
