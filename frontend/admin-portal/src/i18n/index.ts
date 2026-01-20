import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import LanguageDetector from 'i18next-browser-languagedetector'

import zhCN from './locales/zh-CN'
import enUS from './locales/en-US'

const resources = {
  'zh-CN': {
    translation: zhCN,
  },
  'en-US': {
    translation: enUS,
  },
}

i18n
  .use(LanguageDetector) // 自动检测用户语言
  .use(initReactI18next) // 传递 i18n 实例给 react-i18next
  .init({
    resources,
    fallbackLng: 'zh-CN', // 默认语言
    debug: import.meta.env.DEV, // 开发环境下开启调试

    interpolation: {
      escapeValue: false, // React 已经安全处理了
    },

    detection: {
      // 检测语言的顺序
      order: ['localStorage', 'navigator'],
      // 缓存到 localStorage
      caches: ['localStorage'],
      // localStorage key
      lookupLocalStorage: 'i18n_language',
    },
  })

export default i18n
