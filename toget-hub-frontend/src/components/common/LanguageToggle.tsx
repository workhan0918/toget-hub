import { useTranslation } from 'react-i18next';
import { changeLanguage } from '@/i18n';

export default function LanguageToggle({ className = '' }: { className?: string }) {
  const { t, i18n } = useTranslation();
  const next = i18n.language === 'ja' ? 'ko' : 'ja';

  return (
    <button
      type="button"
      onClick={() => changeLanguage(next)}
      aria-label={t('common.languageToggleLabel')}
      className={`rounded-xl border border-foreground/10 px-3 py-1.5 text-sm text-foreground/70 transition hover:bg-foreground/5 hover:text-foreground focus:outline-none focus:ring-2 focus:ring-sky-300/60 ${className}`}
    >
      {t('common.languageToggle')}
    </button>
  );
}
