import { KeyboardEvent, useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useTranslation } from 'react-i18next';
import { dateLocale } from '@/i18n';

interface DateInputProps {
  value: string; // 'YYYY-MM-DD', 미설정이면 ''
  onChange: (value: string) => void;
  className?: string;
  autoFocus?: boolean;
}

const CALENDAR_WIDTH = 280;
const CALENDAR_HEIGHT = 340; // 아래 공간이 이보다 좁으면 달력을 칸 위쪽에 띄운다

// 'YYYY-MM-DD'를 시간대 영향 없이 로컬 날짜로 변환 (형식이 다르면 null)
function parseDate(value: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  return match ? new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3])) : null;
}

function toValue(date: Date) {
  const pad = (number: number) => String(number).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function addDays(date: Date, days: number) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
}

function isSameMonth(date: Date, month: Date) {
  return date.getFullYear() === month.getFullYear() && date.getMonth() === month.getMonth();
}

// 브라우저 기본 날짜 칸(type="date")은 화면 언어가 아니라 브라우저 언어로 그려지므로,
// 칸과 달력을 직접 그려 선택한 화면 언어(ko/ja)로 보여준다
export default function DateInput({ value, onChange, className = '', autoFocus = false }: DateInputProps) {
  const { t, i18n } = useTranslation();
  const triggerRef = useRef<HTMLButtonElement | null>(null);
  const calendarRef = useRef<HTMLDivElement | null>(null);
  const selected = parseDate(value);
  const today = new Date();
  const [isOpen, setIsOpen] = useState(autoFocus);
  const [focusDate, setFocusDate] = useState(() => selected ?? today);
  const [viewMonth, setViewMonth] = useState(() => new Date((selected ?? today).getFullYear(), (selected ?? today).getMonth(), 1));
  const [position, setPosition] = useState<{ left: number; top?: number; bottom?: number }>({ left: 0, top: 0 });

  const formats = useMemo(() => {
    const locale = dateLocale();
    return {
      full: new Intl.DateTimeFormat(locale, { year: 'numeric', month: 'long', day: 'numeric' }),
      month: new Intl.DateTimeFormat(locale, { year: 'numeric', month: 'long' }),
      weekday: new Intl.DateTimeFormat(locale, { weekday: 'short' }),
    };
  }, [i18n.language]);

  // 2026-10-04가 일요일이라 여기서부터 7일을 돌려 일~토 요일 이름을 만든다
  const weekdays = useMemo(() => Array.from({ length: 7 }, (_, index) => formats.weekday.format(new Date(2026, 9, 4 + index))), [formats]);

  // 첫 주 앞쪽 빈칸(null) + 그 달의 날짜들
  const days = useMemo(() => {
    const leading = new Date(viewMonth.getFullYear(), viewMonth.getMonth(), 1).getDay();
    const count = new Date(viewMonth.getFullYear(), viewMonth.getMonth() + 1, 0).getDate();
    return [
      ...Array.from({ length: leading }, () => null),
      ...Array.from({ length: count }, (_, index) => new Date(viewMonth.getFullYear(), viewMonth.getMonth(), index + 1)),
    ];
  }, [viewMonth]);

  // 마감일은 오늘 이전으로 고를 수 없다 ('YYYY-MM-DD'는 문자열 비교로 날짜 순서가 맞다)
  const todayValue = toValue(today);
  const isBeforeToday = (dateValue: string) => dateValue < todayValue;
  const isCurrentMonthOrEarlier = viewMonth.getFullYear() * 12 + viewMonth.getMonth() <= today.getFullYear() * 12 + today.getMonth();

  // 키보드 이동 기준 날짜가 보고 있는 달에 없으면 1일에 포커스를 둔다
  const tabbableValue = toValue(isSameMonth(focusDate, viewMonth) ? focusDate : viewMonth);

  const open = () => {
    const base = selected ?? new Date();
    setFocusDate(base);
    setViewMonth(new Date(base.getFullYear(), base.getMonth(), 1));
    setIsOpen(true);
  };

  const close = (restoreFocus: boolean) => {
    setIsOpen(false);
    if (restoreFocus) triggerRef.current?.focus();
  };

  const select = (next: string) => {
    onChange(next);
    close(true);
  };

  const moveFocus = (next: Date) => {
    if (isBeforeToday(toValue(next))) return;
    setFocusDate(next);
    if (!isSameMonth(next, viewMonth)) setViewMonth(new Date(next.getFullYear(), next.getMonth(), 1));
  };

  const moveMonth = (offset: number) => {
    setViewMonth((current) => new Date(current.getFullYear(), current.getMonth() + offset, 1));
  };

  useEffect(() => {
    if (autoFocus) triggerRef.current?.focus();
  }, [autoFocus]);

  // 달력은 body에 띄우므로 칸 위치를 따라 좌표를 계산하고, 바깥을 누르면 닫는다
  useEffect(() => {
    if (!isOpen) return;
    const updatePosition = () => {
      const rect = triggerRef.current?.getBoundingClientRect();
      if (!rect) return;
      const width = Math.min(CALENDAR_WIDTH, window.innerWidth - 24);
      const left = Math.max(12, Math.min(rect.left, window.innerWidth - width - 12));
      const fitsBelow = rect.bottom + 6 + CALENDAR_HEIGHT <= window.innerHeight || rect.top < CALENDAR_HEIGHT;
      setPosition(fitsBelow ? { left, top: rect.bottom + 6 } : { left, bottom: window.innerHeight - rect.top + 6 });
    };
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as Node;
      if (!calendarRef.current?.contains(target) && !triggerRef.current?.contains(target)) setIsOpen(false);
    };
    updatePosition();
    window.addEventListener('resize', updatePosition);
    window.addEventListener('scroll', updatePosition, true);
    document.addEventListener('pointerdown', onPointerDown);
    return () => {
      window.removeEventListener('resize', updatePosition);
      window.removeEventListener('scroll', updatePosition, true);
      document.removeEventListener('pointerdown', onPointerDown);
    };
  }, [isOpen]);

  // 달력이 열리거나 방향키로 날짜를 옮기면 해당 날짜 버튼으로 포커스를 옮긴다
  useEffect(() => {
    if (!isOpen) return;
    calendarRef.current?.querySelector<HTMLButtonElement>(`[data-date="${tabbableValue}"]`)?.focus({ preventScroll: true });
  }, [isOpen, tabbableValue]);

  // Escape는 달력만 닫고, 바깥 팝업/다이얼로그의 Escape 처리까지 전달되지 않게 막는다
  const handleEscape = (event: KeyboardEvent) => {
    if (event.key !== 'Escape' || !isOpen) return;
    event.stopPropagation();
    close(true);
  };

  const handleGridKeyDown = (event: KeyboardEvent) => {
    const offsets: Record<string, number> = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 };
    if (!(event.key in offsets)) return;
    event.preventDefault();
    moveFocus(addDays(parseDate(tabbableValue) ?? focusDate, offsets[event.key]));
  };

  return (
    <>
      <button
        ref={triggerRef}
        type="button"
        onClick={() => (isOpen ? close(false) : open())}
        onKeyDown={handleEscape}
        aria-haspopup="dialog"
        aria-expanded={isOpen}
        className={`flex items-center justify-between gap-2 text-left ${className}`}
      >
        <span className={selected ? '' : 'text-foreground/40'}>{selected ? formats.full.format(selected) : t('common.datePlaceholder')}</span>
        <svg aria-hidden="true" viewBox="0 0 24 24" className="h-4 w-4 shrink-0 text-foreground/45" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M16 3v4M8 3v4M3 10h18" /></svg>
      </button>
      {isOpen && createPortal(
        // pointerdown을 막아야 이 달력을 품은 팝업(마감일 팝오버 등)이 바깥 클릭으로 오인해 닫히지 않는다
        <div
          ref={calendarRef}
          role="dialog"
          aria-label={t('dateInput.calendar')}
          onPointerDown={(event) => event.stopPropagation()}
          onKeyDown={handleEscape}
          className="fixed z-[130] w-[min(280px,calc(100vw-24px))] rounded-xl border border-foreground/15 bg-popover p-3 text-foreground shadow-2xl shadow-black/40"
          style={position}
        >
          <div className="flex items-center justify-between">
            <button type="button" onClick={() => moveMonth(-1)} disabled={isCurrentMonthOrEarlier} aria-label={t('dateInput.prevMonth')} className="rounded-lg px-2 py-1 text-foreground/60 hover:bg-foreground/10 hover:text-foreground disabled:cursor-not-allowed disabled:opacity-30 disabled:hover:bg-transparent">‹</button>
            <p className="text-sm font-semibold">{formats.month.format(viewMonth)}</p>
            <button type="button" onClick={() => moveMonth(1)} aria-label={t('dateInput.nextMonth')} className="rounded-lg px-2 py-1 text-foreground/60 hover:bg-foreground/10 hover:text-foreground">›</button>
          </div>
          <div className="mt-2 grid grid-cols-7 text-center text-[11px] font-medium text-foreground/45">
            {weekdays.map((weekday) => <span key={weekday} className="py-1">{weekday}</span>)}
          </div>
          <div className="grid grid-cols-7 gap-0.5" onKeyDown={handleGridKeyDown}>
            {days.map((day, index) => {
              if (!day) return <span key={`blank-${index}`} />;
              const dayValue = toValue(day);
              const isSelected = dayValue === value;
              const isToday = dayValue === todayValue;
              // disabled 대신 aria-disabled를 써서, 이미 지난 날짜로 저장된 값도 포커스·표시는 되게 둔다
              const isPast = isBeforeToday(dayValue);
              return (
                <button
                  key={dayValue}
                  type="button"
                  data-date={dayValue}
                  tabIndex={dayValue === tabbableValue ? 0 : -1}
                  onClick={() => { if (!isPast) select(dayValue); }}
                  aria-label={formats.full.format(day)}
                  aria-pressed={isSelected}
                  aria-disabled={isPast}
                  className={`h-8 rounded-lg text-sm outline-none focus-visible:ring-2 focus-visible:ring-sky-300/60 ${isSelected ? 'bg-sky-400 font-semibold text-inverse' : isPast ? 'cursor-not-allowed text-foreground/25' : `hover:bg-foreground/10 ${isToday ? 'font-semibold text-sky-300' : ''}`}`}
                >
                  {day.getDate()}
                </button>
              );
            })}
          </div>
          <div className="mt-2 flex justify-between border-t border-foreground/10 pt-2">
            <button type="button" onClick={() => select(toValue(new Date()))} className="rounded-lg px-2 py-1 text-xs font-semibold text-sky-300 hover:bg-sky-300/10">{t('dateInput.today')}</button>
            <button type="button" onClick={() => select('')} disabled={!value} className="rounded-lg px-2 py-1 text-xs text-foreground/55 hover:bg-foreground/10 disabled:opacity-40">{t('dateInput.clear')}</button>
          </div>
        </div>,
        document.body,
      )}
    </>
  );
}
