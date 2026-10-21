import { FormEvent, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import type { User } from '@/types';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';

export default function ProfilePage() {
  const { t } = useTranslation();
  const [user, setUser] = useState<User | null>(null);
  const [name, setName] = useState('');
  const [nickname, setNickname] = useState('');
  const [phone, setPhone] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => { void (async () => { try { const { data } = await cachedGet<User>('/users/me'); setUser(data); setName(data.name); setNickname(data.nickname ?? ''); setPhone(data.phone); } catch (requestError) { setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? t('profile.loadFailed') : t('profile.loadFailed')); } finally { setIsLoading(false); } })(); }, []);
  const handleSubmit = async (event: FormEvent) => { event.preventDefault(); if (!name.trim() || !phone.trim()) return; setIsSubmitting(true); setError(null); try { const { data } = await axiosInstance.put<User>('/users/me', { name: name.trim(), nickname: nickname.trim() || null, phone: phone.trim() }); setUser(data); setNotice(t('profile.updated')); } catch (requestError) { setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? t('profile.updateFailed') : t('profile.updateFailed')); } finally { setIsSubmitting(false); } };
  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('profile.loading')}</main>;
  return <div className="min-h-screen bg-canvas text-foreground"><header className="flex h-20 items-center justify-between border-b border-foreground/10 px-6 lg:px-8"><Link to="/dashboard"><img src="/brand/togethub-logo.svg" alt={t('common.homeAlt')} className="h-auto w-44" /></Link><div className="flex items-center gap-2"><ThemeToggle /><LanguageToggle /><Link to="/dashboard" className="rounded-xl px-4 py-2 text-sm text-foreground/60 hover:bg-foreground/5 hover:text-foreground">{t('common.home')}</Link></div></header><main className="mx-auto max-w-2xl px-6 py-10 seed-page-enter"><div className="rounded-2xl border border-foreground/10 bg-surface/70 p-7 shadow-xl shadow-black/10 lg:p-9"><div className="flex items-center gap-4"><span className="flex h-16 w-16 items-center justify-center rounded-full bg-sky-400/10 text-2xl font-semibold text-sky-300">{user?.name.slice(0, 1)}</span><div><p className="text-xs font-semibold tracking-wide text-sky-300">MY PROFILE</p><h1 className="mt-1 text-2xl font-semibold">{t('profile.title')}</h1></div></div>{error && <p className="mt-5 rounded-xl bg-red-400/10 px-4 py-3 text-sm text-red-200">{error}</p>}{notice && <p className="mt-5 rounded-xl bg-sky-400/10 px-4 py-3 text-sm text-sky-100">{notice}</p>}<form onSubmit={handleSubmit} className="mt-8 space-y-5"><label><span className="mb-1.5 block text-sm text-foreground/55">{t('common.email')}</span><input value={user?.email ?? ''} disabled className="h-11 w-full rounded-xl border border-foreground/5 bg-foreground/[0.03] px-3 text-sm text-foreground/35" /></label><label><span className="mb-1.5 block text-sm text-foreground/55">{t('common.name')}</span><input value={name} onChange={(event) => setName(event.target.value)} maxLength={100} required className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label><label><span className="mb-1.5 block text-sm text-foreground/55">{t('common.nickname')}</span><input value={nickname} onChange={(event) => setNickname(event.target.value)} maxLength={100} className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label><label><span className="mb-1.5 block text-sm text-foreground/55">{t('profile.phone')}</span><input type="tel" placeholder="010-1234-5678" value={phone} onChange={(event) => setPhone(event.target.value)} maxLength={13} pattern="[0-9]{2,3}-[0-9]{3,4}-[0-9]{4}" title={t('profile.phoneTitle')} required className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label><button type="submit" disabled={isSubmitting} className="h-11 w-full rounded-xl bg-sky-400 text-sm font-semibold text-inverse hover:bg-sky-300 disabled:opacity-50">{isSubmitting ? t('profile.saving') : t('profile.save')}</button></form></div></main></div>;
}
