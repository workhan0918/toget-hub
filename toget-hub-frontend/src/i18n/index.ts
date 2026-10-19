import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import ko from './ko.json';
import ja from './ja.json';

export const SUPPORTED_LANGUAGES = ['ko', 'ja'] as const;
export type Language = (typeof SUPPORTED_LANGUAGES)[number];

const STORAGE_KEY = 'lang';

// 마지막으로 고른 언어를 기억해 새로고침해도 유지 (저장소 접근 실패 시 한국어)
function readSavedLanguage(): Language {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return SUPPORTED_LANGUAGES.includes(saved as Language) ? (saved as Language) : 'ko';
  } catch {
    return 'ko';
  }
}

// 날짜 표시용 로케일 (toLocaleDateString 인자)
export function dateLocale() {
  return i18n.language === 'ja' ? 'ja-JP' : 'ko-KR';
}

export function changeLanguage(language: Language) {
  void i18n.changeLanguage(language);
  try {
    localStorage.setItem(STORAGE_KEY, language);
  } catch {
    // 저장 실패해도 현재 화면 전환은 유지
  }
}

i18n.on('languageChanged', (language) => {
  document.documentElement.lang = language;
});

void i18n.use(initReactI18next).init({
  resources: { ko: { translation: ko }, ja: { translation: ja } },
  lng: readSavedLanguage(),
  fallbackLng: 'ko', // 일본어 번역이 없는 문구는 한국어로 표시
  interpolation: { escapeValue: false },
});

document.documentElement.lang = i18n.language;

export default i18n;
