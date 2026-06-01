import React from 'react'
import { AlertCircle, CheckCircle } from 'lucide-react'

const ToastContainer = ({ log }) => {
  if (!log || log.length === 0) return null

  return (
    <div className="toast-container">
      {log.map(item => (
        <div key={item.id} className={`toast ${item.type}`}>
          <div className="toast-body">
            <div className="toast-icon-wrap">
              {item.type === 'error' ? <AlertCircle size={18} /> : <CheckCircle size={18} />}
            </div>
            <div className="toast-content">
              <span className="toast-title">{item.title}</span>
              <span className="toast-msg">{item.message}</span>
            </div>
          </div>
          <div className="toast-progress"><div className="toast-progress-bar" /></div>
        </div>
      ))}
    </div>
  )
}

export default ToastContainer
