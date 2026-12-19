import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './i18n'
import './index.css'
import App from './App'
import { applyTheme, currentTheme } from './lib/theme'

applyTheme(currentTheme())

createRoot(document.getElementById('root')!).render(<StrictMode><App /></StrictMode>)
