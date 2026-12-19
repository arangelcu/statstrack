import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './i18n'
import './index.css'
import App from './App'
import { applyAccent, applyTheme, currentAccent, currentTheme } from './lib/theme'

applyTheme(currentTheme())
applyAccent(currentAccent())

createRoot(document.getElementById('root')!).render(<StrictMode><App /></StrictMode>)
