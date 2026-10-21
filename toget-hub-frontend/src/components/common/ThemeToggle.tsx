import { useTranslation } from 'react-i18next';
import { useTheme } from './ThemeProvider';

export default function ThemeToggle() {
  const { t } = useTranslation();
  const { theme, toggleTheme } = useTheme();
  return (<button type="button" role="switch" aria-checked={theme === 'light'} aria-label={t('common.lightThemeSwitch')} title={t(theme === 'dark' ? 'common.switchToLight' : 'common.switchToDark')} className="login-theme-toggle" onClick={toggleTheme}>
            <span className="login-theme-thumb">
              {theme === 'dark' ? <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor"><path d="M20.5 14.4A8.7 8.7 0 0 1 9.6 3.5a9 9 0 1 0 10.9 10.9Z" /></svg> : <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round"><circle cx="12" cy="12" r="4" fill="currentColor" stroke="none" /><path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5" /></svg>}
            </span>
          </button>);
}
