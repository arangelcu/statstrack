import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import es from './es.json'
import en from './en.json'

void i18n.use(initReactI18next).init({
  resources: { es: { translation: es }, en: { translation: en } },
  lng: localStorage.getItem('statstrack.lang') ?? (navigator.language.startsWith('en') ? 'en' : 'es'),
  fallbackLng: 'es',
  interpolation: { escapeValue: false },
})
i18n.on('languageChanged', (l) => localStorage.setItem('statstrack.lang', l))

export default i18n
