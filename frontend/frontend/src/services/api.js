export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'

export const getAuthHeaders = (token) => (token ? { Authorization: `Bearer ${token}` } : {})

export const EXCLUDED_DOMAINS = [
  "youtube.com", "facebook.com", "twitter.com", "instagram.com",
  "reddit.com", "tiktok.com", "play.google.com", "apps.apple.com",
  "amazon.", "pinterest.", "linkedin.com", "snapchat.com"
]
