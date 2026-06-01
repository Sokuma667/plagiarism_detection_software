import React from 'react'

const PageHeader = ({ roleDisplay, currentStudent }) => (
  <div className="page-header">
    <h1>Espace {roleDisplay}</h1>
    <p>{currentStudent ? "Gérez vos soumissions et consultez vos vérifications officielles." : "Supervisez et validez les soumissions des étudiants."}</p>
  </div>
)

export default PageHeader
