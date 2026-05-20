/**
 * Setup — Wizard de instalación en 3 pasos.
 *
 * Paso 0 → Grupo 1 (Entorno base Alpine) + Grupo 2 (Node.js + npm + pnpm via apk)
 * Paso 1 → Grupo 3 (OpenClaw — opcional)
 * Paso 2 → Listo / Dashboard
 *
 * Rediseño UI: cards colapsables por grupo, barra de progreso global,
 * log viewer integrado, banner de éxito al completar G1+G2.
 */

import { useState, useEffect, useCallback, useRef } from 'react';
import { bridge, on, off } from '../lib/bridge';
import {
  Shield,
  Check,
  Play,
  RefreshCw,
  SkipForward,
  AlertCircle,
  ChevronRight,
  Terminal as TerminalIcon,
  Layers,
  FileText,
} from 'lucide-react';
import { GroupCard } from '../components/GroupCard';
import { LogViewer, type LogViewerRef } from '../components/LogViewer';
import { PlatformSelector } from '../components/PlatformSelector';
import { usePlatforms } from '../installer/usePlatforms';
import type {
  PhaseInfo,
  InstallProgressEvent,
  SetupStatus,
} from '../installer/types';

interface Props {
  onComplete: () => void;
}

/* ── Fase labels: reflejan instalación nativa Alpine 3.23.4 ── */
const PHASE_LABELS: Record<string, string> = {
  dirs: 'Preparar directorios',
  alpine: 'Descargar Alpine Linux',
  arch: 'Detectar arquitectura',
  apk_repos: 'Configurar repositorios apk',
  apk_update: 'Actualizar índice de paquetes',
  sys_deps: 'Instalar dependencias base',
  nodejs: 'Instalar Node.js desde Alpine',
  npm: 'Instalar npm desde Alpine',
  pnpm: 'Instalar pnpm',
  pnpm_env: 'Configurar entorno pnpm',
  versions: 'Verificar versiones',
  openclaw: 'Instalar OpenClaw',
  onboard: 'Configuración inicial',
  verify: 'Verificación final',
};

const SKIPPABLE_PHASES = new Set([
  'sys_deps', 'nodejs', 'npm', 'pnpm', 'pnpm_env',
  'versions', 'openclaw', 'onboard', 'verify',
]);

/* ── Grupos de fases ── */
const G1_PHASES = ['arch', 'apk_repos', 'apk_update', 'sys_deps'];
const G2_PHASES = ['nodejs', 'npm', 'pnpm', 'pnpm_env', 'versions'];

/* ── Steps del wizard ── */
const STEPS = [
  { key: 'install', label: 'Instalación', icon: Shield },
  { key: 'platform', label: 'OpenClaw', icon: Layers },
  { key: 'done', label: 'Listo', icon: Check },
];

/* ── Helper: estado de grupo desde fases ── */
function computeGroupState(phases: PhaseInfo[]): {
  isComplete: string;
  percent: number;
  done: number;
  total: number;
} {
  const total = phases.length;
  if (total === 0) return { isComplete: 'PENDING', percent: 0, done: 0, total: 0 };
  const done = phases.filter(p => p.state === 'done' || p.state === 'skipped').length;
  const hasError = phases.some(p => p.state === 'error');
  const hasRunning = phases.some(p => p.state === 'running');
  const percent = Math.round((done / total) * 100);

  let isComplete = 'PENDING';
  if (hasError) isComplete = 'ERROR';
  else if (done === total) isComplete = 'COMPLETE';
  else if (hasRunning || done > 0) isComplete = 'IN_PROGRESS';

  return { isComplete, percent, done, total };
}

export function Setup({ onComplete }: Props) {
  const {
    platforms,
    installing: platformInstalling,
    error: platformError,
    install: installPlatform,
    skipAll,
  } = usePlatforms();

  // ── Initial state ──
  const [setupStatus, setSetupStatus] = useState<SetupStatus | null>(() => {
    if (!bridge.isAvailable()) return null;
    return bridge.callJson<SetupStatus>('getSetupStatus') ?? null;
  });

  const [phaseStatus, setPhaseStatus] = useState<Record<string, PhaseInfo>>(() => {
    if (!bridge.isAvailable()) return {};
    const r = bridge.callJson<{ phases: string[] }>('getInstallPhases');
    if (!r?.phases) return {};
    const map: Record<string, PhaseInfo> = {};
    for (const k of r.phases) {
      map[k] = { key: k, state: 'done', message: 'Completado', completed: true };
    }
    return map;
  });

  const [stepIdx, setStepIdx] = useState(() => {
    if (!bridge.isAvailable()) return 0;
    const s = bridge.callJson<SetupStatus>('getSetupStatus');
    if (s?.frameworksReady || (s?.bootstrapInstalled && s?.alpineReady)) {
      if (s?.openclawInstalled) return 2;
      return 1;
    }
    return 0;
  });

  const [error, setError] = useState('');
  const [errorPhase, setErrorPhase] = useState<string | null>(null);
  const [animKey, setAnimKey] = useState(0);
  const [installing, setInstalling] = useState(false);
  const logViewerRef = useRef<LogViewerRef | null>(null);
  const [activePhase, setActivePhase] = useState<string | null>(null);
  const [hasLogs, setHasLogs] = useState(false);
  const [showLogs, setShowLogs] = useState(false);
  const [channel, setChannel] = useState<'estable' | 'beta'>('estable');
  const [confirmedBypass, setConfirmedBypass] = useState(false);

  const installingRef = useRef(false);
  useEffect(() => { installingRef.current = installing; }, [installing]);

  const loading = bridge.isAvailable() && setupStatus === null && stepIdx === 0;
  const isAlreadyInstalled =
    setupStatus?.frameworksReady === true ||
    (setupStatus?.bootstrapInstalled === true && setupStatus?.alpineReady === true);
  const current = STEPS[stepIdx];

  const nextAnim = () => setAnimKey(k => k + 1);

  // ── Bridge helpers ──
  const refreshStatus = useCallback((): SetupStatus | null => {
    if (!bridge.isAvailable()) return null;
    const s = bridge.callJson<SetupStatus>('getSetupStatus');
    if (s) setSetupStatus(s);
    return s;
  }, []);

  const refreshCompletedPhases = useCallback(() => {
    if (!bridge.isAvailable()) return;
    const r = bridge.callJson<{ phases: string[] }>('getInstallPhases');
    if (!r?.phases) return;
    setPhaseStatus(prev => {
      const next = { ...prev };
      for (const k of r.phases) {
        if (next[k]?.state === 'error') continue;
        next[k] = { key: k, state: 'done', message: 'Completado', completed: true };
      }
      return next;
    });
  }, []);

  // ── Poll while installing ──
  useEffect(() => {
    if (stepIdx !== 0 || !installing) return;
    const id = setInterval(() => {
      const s = refreshStatus();
      refreshCompletedPhases();
      if (s?.frameworksReady || (s?.bootstrapInstalled && s?.alpineReady)) {
        setInstalling(false);
        setStepIdx(1);
        nextAnim();
        clearInterval(id);
      }
    }, 1500);
    return () => clearInterval(id);
  }, [stepIdx, installing, refreshStatus, refreshCompletedPhases]);

  // ── Native events ──
  useEffect(() => {
    if (!bridge.isAvailable()) return;

    const hProgress = (data: unknown) => {
      const e = data as Partial<InstallProgressEvent>;

      if (e.phase) {
        setPhaseStatus(prev => {
          const next = { ...prev };
          const existing = prev[e.phase!] ?? {
            key: e.phase!,
            state: 'pending' as const,
            message: '',
            completed: false,
          };
          let state = existing.state;
          const message = e.message || existing.message;
          switch (e.phaseStatus) {
            case 'start':
            case 'step':
              state =
                existing.state === 'done' || existing.state === 'skipped'
                  ? existing.state
                  : 'running';
              setActivePhase(e.phase!);
              break;
            case 'skip':
              state = existing.state === 'done' ? 'done' : 'skipped';
              break;
            case 'ok':
              state = 'done';
              if (activePhase === e.phase) setActivePhase(null);
              break;
            case 'error':
              state = 'error';
              setErrorPhase(e.phase!);
              break;
          }
          next[e.phase!] = {
            key: e.phase!,
            state,
            message: message || existing.message,
            completed: state === 'done',
          };
          return next;
        });
        if (!installing) setInstalling(true);
        if (!hasLogs) setHasLogs(true);
      } else {
        if (!installing) setInstalling(true);
        if (!hasLogs) setHasLogs(true);
      }
    };

    const hComplete = () => {
      setInstalling(false);
      setActivePhase(null);
      setError('');
      setErrorPhase(null);
      refreshStatus();
      refreshCompletedPhases();
      setStepIdx(1);
      nextAnim();
    };

    const hError = (data: unknown) => {
      const d = data as { error?: string };
      setInstalling(false);
      setActivePhase(null);
      setError(d?.error ?? 'Error desconocido durante la instalación');
    };

    const hBypassed = () => {
      setInstalling(false);
      setActivePhase(null);
      setError('');
      setErrorPhase(null);
      setStepIdx(2);
      nextAnim();
      setTimeout(() => onComplete(), 1200);
    };

    const r1 = on('onInstallProgress', hProgress);
    const r2 = on('onInstallComplete', hComplete);
    const r3 = on('onInstallError', hError);
    const r4 = on('onInstallBypassed', hBypassed);

    return () => {
      off('onInstallProgress', r1);
      off('onInstallComplete', r2);
      off('onInstallError', r3);
      off('onInstallBypassed', r4);
    };
  }, [refreshStatus, refreshCompletedPhases, installing, hasLogs, activePhase, onComplete]);

  // ── Actions ──
  const startInstall = useCallback(() => {
    if (!bridge.isAvailable() || installing) return;
    setError('');
    setErrorPhase(null);
    setPhaseStatus({});
    setHasLogs(true);
    setTimeout(() => {
      logViewerRef.current?.clear();
    }, 0);
    setInstalling(true);
    bridge.call('startSetupWithChannel', channel);
  }, [installing, channel]);

  const handleSkipPhase = useCallback((key: string) => {
    if (!bridge.isAvailable()) return;
    bridge.call('skipPhase', key);
    setPhaseStatus(prev => ({
      ...prev,
      [key]: { key, state: 'skipped', message: 'Saltado por el usuario', completed: false },
    }));
    if (errorPhase === key) {
      setErrorPhase(null);
      setError('');
    }
  }, [errorPhase]);

  const handleBypassInstall = useCallback(() => {
    if (!bridge.isAvailable()) {
      setInstalling(false);
      setError('');
      setErrorPhase(null);
      setStepIdx(2);
      nextAnim();
      setTimeout(() => onComplete(), 1000);
      return;
    }
    if (!confirmedBypass) {
      setConfirmedBypass(true);
      return;
    }
    setInstalling(false);
    setError('');
    setErrorPhase(null);
    bridge.call('bypassInstall');
  }, [confirmedBypass, onComplete]);

  const handlePlatformSkip = useCallback(() => {
    skipAll();
    setStepIdx(2);
    nextAnim();
    setTimeout(() => onComplete(), 1200);
  }, [skipAll, onComplete]);

  const handlePlatformContinue = useCallback(() => {
    setStepIdx(2);
    nextAnim();
    setTimeout(() => onComplete(), 1200);
  }, [onComplete]);

  // ── Phase helpers ──
  const getPhases = (keys: string[]): PhaseInfo[] =>
    keys.map(key => phaseStatus[key] ?? { key, state: 'pending' as const, message: '', completed: false });

  const g1Phases = getPhases(G1_PHASES);
  const g2Phases = getPhases(G2_PHASES);
  const g1State = computeGroupState(g1Phases);
  const g2State = computeGroupState(g2Phases);

  // Global progress: G1 + G2 combined
  const totalPhases = G1_PHASES.length + G2_PHASES.length;
  const donePhases = g1State.done + g2State.done;
  const globalPercent = Math.round((donePhases / totalPhases) * 100);
  const hasPartialProgress = donePhases > 0;
  const hasError = g1State.isComplete === 'ERROR' || g2State.isComplete === 'ERROR';

  // ── Loading ──
  if (loading && !setupStatus) {
    return (
      <div className="min-h-screen bg-bg flex items-center justify-center">
        <div className="flex items-center gap-3">
          <div className="w-5 h-5 rounded-full border-2 border-accent/30 border-t-accent animate-spin" />
          <span className="text-xs text-text-muted">Verificando instalación...</span>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-bg flex flex-col items-center justify-center p-4 pb-safe">
      <div className="w-full max-w-md mx-auto animate-fade-in" key={animKey}>

        {/* ── Header ── */}
        <div className="text-center mb-6">
          <div className="relative w-14 h-14 mx-auto mb-3">
            <div className="absolute inset-0 rounded-2xl bg-accent-soft animate-breathe" />
            <div className="absolute inset-0 rounded-2xl flex items-center justify-center">
              <Shield size={28} className="text-accent" />
            </div>
          </div>
          <h1 className="text-lg font-bold text-text-primary tracking-tight">OpenClaw</h1>
          <p className="text-[12px] text-text-muted mt-0.5">Instalación del sistema</p>
        </div>

        {/* ── Step dots ── */}
        <div className="flex items-center justify-center gap-3 mb-6">
          {STEPS.map((s, i) => (
            <div key={s.key} className="flex items-center gap-3">
              <div className={`step-dot ${i <= stepIdx ? (i < stepIdx ? 'done' : 'active') : ''}`} />
              {i < STEPS.length - 1 && (
                <div className={`w-8 h-[2px] rounded-full ${i < stepIdx ? 'bg-accent-light' : 'bg-glass-bg'}`} />
              )}
            </div>
          ))}
        </div>

        {/* ── Card ── */}
        <div className="card p-5 space-y-4">

          {/* Step title */}
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-accent-soft flex items-center justify-center shrink-0">
              <current.icon size={20} className="text-accent" />
            </div>
            <div>
              <h2 className="text-sm font-bold text-text-primary">{current.label}</h2>
              <p className="text-[11px] text-text-muted mt-0.5">
                {stepIdx === 0 && (installing ? 'Instalando entorno base y frameworks…' : 'Alpine Linux · Node 24 · pnpm')}
                {stepIdx === 1 && 'Plataforma opcional'}
                {stepIdx === 2 && '¡Todo listo!'}
              </p>
            </div>
          </div>

          {/* ══════════════════════════════════════════ */}
          {/* STEP 0 — Installation (Groups 1 & 2)      */}
          {/* ══════════════════════════════════════════ */}
          {stepIdx === 0 && (
            <div className="space-y-3">
              {/* Space warning */}
              {setupStatus?.hasEnoughSpace === false && (
                <div className="flex items-center gap-2 px-3 py-2 rounded-xl bg-red-soft border border-red/10 text-[11px] text-red">
                  <AlertCircle size={12} />
                  Espacio insuficiente: {setupStatus.freeSpaceMB} MB libres, se requieren {setupStatus.requiredSpaceMB} MB.
                </div>
              )}

              {/* ── Global progress bar ── */}
              {(installing || hasPartialProgress) && (
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-[10px] text-text-muted">
                    <span>{installing ? 'Instalando…' : hasError ? 'Error en instalación' : 'Progreso'}</span>
                    <span className="font-mono">{donePhases}/{totalPhases} fases · {globalPercent}%</span>
                  </div>
                  <div className="w-full h-1.5 rounded-full bg-glass-bg overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all duration-500 ${hasError ? 'bg-red' : 'progress-fill'}`}
                      style={{ width: `${Math.max(globalPercent > 0 ? 2 : 0, globalPercent)}%` }}
                    />
                  </div>
                </div>
              )}

              {/* ── Error banner ── */}
              {error && (
                <div className="px-3 py-2.5 rounded-xl bg-red-soft border border-red/10 text-[11px] text-red space-y-2">
                  <div className="flex items-start gap-2">
                    <AlertCircle size={12} className="mt-[2px] shrink-0" />
                    <div className="flex-1 min-w-0">
                      <div className="font-semibold">
                        {errorPhase
                          ? `Falló en: ${PHASE_LABELS[errorPhase] ?? errorPhase}`
                          : 'Error durante la instalación'}
                      </div>
                      <div className="opacity-80 mt-0.5">{error}</div>
                    </div>
                  </div>
                  {!installing && (
                    <div className="flex flex-wrap gap-2 pt-1">
                      {errorPhase && SKIPPABLE_PHASES.has(errorPhase) && (
                        <button
                          onClick={() => handleSkipPhase(errorPhase)}
                          className="flex items-center gap-1 px-2.5 py-1 rounded-md bg-amber-500/20 border border-amber-500/30 text-amber-300 text-[10px] font-medium hover:bg-amber-500/30 transition-colors"
                        >
                          <SkipForward size={10} />
                          Saltar fase
                        </button>
                      )}
                      <button
                        onClick={handleBypassInstall}
                        className="flex items-center gap-1 px-2.5 py-1 rounded-md bg-glass-bg border border-glass-border text-text-secondary text-[10px] font-medium hover:bg-bg transition-colors"
                      >
                        <SkipForward size={10} />
                        {confirmedBypass ? 'Confirmar: Ir al dashboard' : 'Saltar instalación'}
                      </button>
                    </div>
                  )}
                </div>
              )}

              {/* ── Group 1: Entorno base ── */}
              <GroupCard
                groupId="base"
                title="Entorno base"
                description="Proot · Alpine Linux 3.23.4 · sistema"
                isOptional={false}
                isComplete={g1State.isComplete}
                percent={g1State.percent}
                done={g1State.done}
                total={g1State.total}
                phases={g1Phases}
                phaseLabels={PHASE_LABELS}
                phaseSkippable={{ sys_deps: true }}
                installing={installing}
                onSkip={handleSkipPhase}
              />

              {/* ── Group 2: Frameworks ── */}
              <GroupCard
                groupId="frameworks"
                title="Node.js + npm + pnpm"
                description="Paquetes nativos Alpine · Node 24 · pnpm@latest-11"
                isOptional={false}
                isComplete={g2State.isComplete}
                percent={g2State.percent}
                done={g2State.done}
                total={g2State.total}
                phases={g2Phases}
                phaseLabels={PHASE_LABELS}
                phaseSkippable={{ nodejs: true, npm: true, pnpm: true, pnpm_env: true, versions: true }}
                installing={installing}
                onSkip={handleSkipPhase}
              >
                {/* Log viewer integrado solo en G2 cuando está activo */}
                {(installing || hasLogs) && (
                  <div className="space-y-1.5">
                    <button
                      onClick={() => setShowLogs(v => !v)}
                      className="flex items-center gap-1.5 text-[10px] text-text-muted hover:text-text-secondary transition-colors"
                    >
                      <FileText size={10} />
                      {showLogs ? 'Ocultar logs' : 'Ver logs'}
                    </button>
                    <div style={{ display: showLogs ? 'block' : 'none' }}>
                      <LogViewer
                        ref={logViewerRef}
                        maxHeight="120px"
                        placeholder="Esperando salida del instalador…"
                      />
                    </div>
                  </div>
                )}
              </GroupCard>

              {/* ── Success banner when G1+G2 done ── */}
              {isAlreadyInstalled && !installing && (
                <div className="flex items-center gap-2.5 px-3 py-2.5 rounded-xl bg-green-soft border border-green/20 text-[11px] text-green animate-fade-in">
                  <Check size={14} className="shrink-0" />
                  <span className="font-medium">Entorno listo — Node.js y npm disponibles</span>
                </div>
              )}

              {/* ── Channel selector + Start ── */}
              {!installing && !isAlreadyInstalled && (
                <div className="space-y-2 pt-1">
                  {/* Channel selector */}
                  <div className="flex items-center justify-between rounded-xl bg-glass-bg border border-glass-border px-3 py-2.5">
                    <div>
                      <div className="text-xs font-semibold text-text-primary">Canal de instalación</div>
                      <div className="text-[10px] text-text-muted mt-0.5">Versión de OpenClaw a instalar</div>
                    </div>
                    <select
                      value={channel}
                      onChange={e => setChannel(e.target.value as 'estable' | 'beta')}
                      className="bg-bg border border-glass-border rounded-lg text-xs px-2 py-1 outline-none text-text-primary"
                    >
                      <option value="estable">Estable</option>
                      <option value="beta">Beta</option>
                    </select>
                  </div>

                  {/* Start button */}
                  <button
                    onClick={startInstall}
                    disabled={setupStatus?.hasEnoughSpace === false}
                    className={`w-full btn text-xs py-2.5 ${
                      setupStatus?.hasEnoughSpace === false
                        ? 'bg-glass-bg text-text-dim cursor-not-allowed'
                        : 'btn-primary'
                    }`}
                  >
                    <Play size={13} />
                    {hasPartialProgress ? 'Continuar instalación' : 'Iniciar instalación'}
                  </button>

                  {/* Refresh + skip */}
                  <div className="flex gap-2">
                    <button
                      onClick={() => { refreshStatus(); refreshCompletedPhases(); }}
                      className="flex-1 btn btn-ghost text-[11px] px-3 py-1.5"
                    >
                      <RefreshCw size={11} />
                      Verificar estado
                    </button>
                    <button
                      onClick={handleBypassInstall}
                      className="flex-1 flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-300 text-[11px] font-medium hover:bg-amber-500/20 transition-colors"
                    >
                      <SkipForward size={11} />
                      {confirmedBypass ? 'Confirmar saltar' : 'Saltar'}
                    </button>
                  </div>
                </div>
              )}

              {/* ── Already installed: continue button ── */}
              {isAlreadyInstalled && (
                <button
                  onClick={() => { setStepIdx(1); nextAnim(); }}
                  className="w-full btn btn-primary text-xs py-2.5"
                >
                  Continuar
                  <ChevronRight size={13} />
                </button>
              )}
            </div>
          )}

          {/* ══════════════════════════════════════════ */}
          {/* STEP 1 — Platform Selection (Group 3)     */}
          {/* ══════════════════════════════════════════ */}
          {stepIdx === 1 && (
            <PlatformSelector
              platforms={platforms}
              installing={platformInstalling}
              error={platformError}
              onInstall={installPlatform}
              onSkip={handlePlatformSkip}
              onContinue={handlePlatformContinue}
            />
          )}

          {/* ══════════════════════════════════════════ */}
          {/* STEP 2 — Done                             */}
          {/* ══════════════════════════════════════════ */}
          {stepIdx === 2 && (
            <div className="text-center py-6 animate-scale-in">
              <div className="w-16 h-16 rounded-2xl bg-green-soft flex items-center justify-center mx-auto mb-4">
                <Check size={32} className="text-green" />
              </div>
              <p className="text-sm font-semibold text-text-primary">¡Instalación completa!</p>
              <p className="text-[12px] text-text-muted mt-1">OpenClaw está listo para usar</p>
              <div className="flex items-center justify-center gap-2 mt-4">
                <TerminalIcon size={12} className="text-text-muted" />
                <span className="text-[10px] text-text-muted">Redirigiendo al Dashboard...</span>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
