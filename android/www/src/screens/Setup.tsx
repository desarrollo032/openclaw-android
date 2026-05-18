/**
 * Setup — Wizard de instalación en 3 pasos.
 *
 * Estructura:
 *   0 → Grupo 1 (Entorno base) + Grupo 2 (Frameworks)
 *   1 → Grupo 3 (Plataformas opcionales)
 *   2 → Listo / Dashboard
 */

import { useState, useEffect, useCallback, useRef } from 'react';
import { bridge, on, off } from '../lib/bridge';
import {
  Check,
  Shield,
  Play,
  RefreshCw,
  SkipForward,
  AlertCircle,
  Terminal as TerminalIcon,
} from 'lucide-react';
import { GroupCard } from '../components/GroupCard';
import { LogViewer } from '../components/LogViewer';
import { PlatformSelector } from '../components/PlatformSelector';
import { usePlatforms } from '../installer/usePlatforms';
import type {
  GroupStatus,
  PhaseInfo,
  InstallProgressEvent,
  SetupStatus,
} from '../installer/types';

interface Props {
  onComplete: () => void;
}

const STEPS = [
  { key: 'install', label: 'Instalación', icon: Shield },
  { key: 'platform', label: 'Plataforma', icon: TerminalIcon },
  { key: 'done', label: 'Listo', icon: Check },
];

const PHASE_LABELS: Record<string, string> = {
  dirs: 'Preparar directorios del entorno',
  alpine: 'Descargar y extraer Alpine Linux',
  arch: 'Detectar arquitectura',
  apk_repos: 'Configurar repositorios apk',
  apk_update: 'Refrescar índice de paquetes',
  sys_deps: 'Dependencias mínimas (libstdc++, ca-certs, bash)',
  nodejs: 'Instalar Node.js',
  npm: 'Configurar npm',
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

const MAX_LOG_LINES = 60;

export function Setup({ onComplete }: Props) {
  const { platforms, installing: platformInstalling, error: platformError, install: installPlatform, skipAll } =
    usePlatforms();

  // ── Initial state from bridge ──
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

  const [group1Status, setGroup1Status] = useState<GroupStatus | null>(null);
  const [group2Status, setGroup2Status] = useState<GroupStatus | null>(null);

  const [stepIdx, setStepIdx] = useState(() => {
    if (!bridge.isAvailable()) return 0;
    const s = bridge.callJson<SetupStatus>('getSetupStatus');
    // Si G1+G2 están listos, el paso "base" está hecho:
    //   - Si además ya hay una plataforma (G3), saltar al final.
    //   - Si no, ir al selector de plataformas (paso 1).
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
  const [activePhase, setActivePhase] = useState<string | null>(null);
  const [logLines, setLogLines] = useState<string[]>([]);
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
  const refreshGroupStatus = useCallback(() => {
    if (!bridge.isAvailable()) return;
    try {
      const g1 = bridge.callJson<GroupStatus>('getGroup1Status');
      if (g1) setGroup1Status(g1);
    } catch { /* */ }
    try {
      const g2 = bridge.callJson<GroupStatus>('getGroup2Status');
      if (g2) setGroup2Status(g2);
    } catch { /* */ }
  }, []);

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

  const appendLog = useCallback((line: string) => {
    if (!line) return;
    setLogLines(prev => {
      const next = [...prev, line];
      return next.length > MAX_LOG_LINES ? next.slice(next.length - MAX_LOG_LINES) : next;
    });
  }, []);

  // ── Poll while installing ──
  useEffect(() => {
    if (stepIdx !== 0) return;
    if (!installing) return;
    const id = setInterval(() => {
      const s = refreshStatus();
      refreshGroupStatus();
      refreshCompletedPhases();
      // G1+G2 listos = pasar a PlatformSelector (G3 lo decide el usuario).
      if (s?.frameworksReady || (s?.bootstrapInstalled && s?.alpineReady)) {
        setInstalling(false);
        setStepIdx(1);
        nextAnim();
        clearInterval(id);
      }
    }, 1500);
    return () => clearInterval(id);
  }, [stepIdx, installing, refreshStatus, refreshGroupStatus, refreshCompletedPhases]);

  // ── Native events ──
  useEffect(() => {
    if (!bridge.isAvailable()) return;

    const hProgress = (data: unknown) => {
      const e = data as Partial<InstallProgressEvent>;
      const line = e.logLine || e.message || '';
      if (line) appendLog(line);

      if (e.phase) {
        setPhaseStatus(prev => {
          const next = { ...prev };
          const existing = prev[e.phase!] ?? { key: e.phase!, state: 'pending' as const, message: '', completed: false };
          let state = existing.state;
          const message = e.message || existing.message;
          switch (e.phaseStatus) {
            case 'start':
            case 'step':
              state = existing.state === 'done' || existing.state === 'skipped' ? existing.state : 'running';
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
          next[e.phase!] = { key: e.phase!, state, message: message || existing.message, completed: state === 'done' };
          return next;
        });
        if (!installing) setInstalling(true);
      } else if (!installing) {
        setInstalling(true);
      }
    };

    const hComplete = () => {
      setInstalling(false);
      setActivePhase(null);
      setError('');
      setErrorPhase(null);
      refreshStatus();
      refreshGroupStatus();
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
  }, [refreshStatus, refreshGroupStatus, refreshCompletedPhases, appendLog, installing, activePhase, onComplete]);

  // ── Actions ──
  const startInstall = useCallback(() => {
    if (!bridge.isAvailable() || installing) return;
    setError('');
    setErrorPhase(null);
    setPhaseStatus(prev => {
      const next: Record<string, PhaseInfo> = {};
      for (const [k, v] of Object.entries(prev)) {
        if (v.state === 'done' || v.state === 'skipped') next[k] = v;
      }
      return next;
    });
    setLogLines([]);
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
  const getPhaseInfo = (keys: string[]): PhaseInfo[] =>
    keys.map(key => phaseStatus[key] ?? { key, state: 'pending' as const, message: '', completed: false });

  const phaseSummary = (() => {
    let done = 0, running = 0, errored = 0;
    for (const ps of Object.values(phaseStatus)) {
      if (ps.state === 'done' || ps.state === 'skipped') done++;
      if (ps.state === 'running') running++;
      if (ps.state === 'error') errored++;
    }
    return { done, running, errored, total: Object.keys(phaseStatus).length || 1 };
  })();

  const overallPercent = Math.round((phaseSummary.done / phaseSummary.total) * 100);
  const hasPartialProgress = phaseSummary.done > 0 || phaseSummary.errored > 0;

  // ── Loading state ──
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
    <div className="min-h-screen bg-bg flex flex-col items-center justify-center p-4">
      <div className="w-full max-w-md mx-auto animate-fade-in" key={animKey}>
        {/* ── Header ── */}
        <div className="text-center mb-8">
          <div className="relative w-16 h-16 mx-auto mb-4">
            <div className="absolute inset-0 rounded-2xl bg-accent-soft animate-pulse" />
            <div className="absolute inset-0 rounded-2xl flex items-center justify-center">
              <Shield size={32} className="text-accent" />
            </div>
          </div>
          <h1 className="text-xl font-bold text-text-primary tracking-tight">OpenClaw</h1>
          <p className="text-[13px] text-text-muted mt-1">Configuración inicial</p>
        </div>

        {/* ── Step dots ── */}
        <div className="flex items-center justify-center gap-3 mb-8">
          {STEPS.map((s, i) => (
            <div key={s.key} className="flex items-center gap-3">
              <div className={`step-dot ${i <= stepIdx ? (i < stepIdx ? 'done' : 'active') : ''}`} />
              {i < STEPS.length - 1 && (
                <div className={`w-8 h-[2px] rounded-full ${i < stepIdx ? 'bg-accent-light' : 'bg-glass-bg'}`} />
              )}
            </div>
          ))}
        </div>

        {/* ── Card content ── */}
        <div className="card p-5">
          <div className="text-center mb-5">
            <div className="w-12 h-12 rounded-xl bg-accent-soft flex items-center justify-center mx-auto mb-3">
              <current.icon size={24} className="text-accent" />
            </div>
            <h3 className="text-base font-bold text-text-primary">{current.label}</h3>
            <p className="text-xs text-text-muted mt-1">
              {stepIdx === 0 && (installing ? 'Instalando entorno base y frameworks...' : 'Prepara Alpine Linux, Node.js y herramientas')}
              {stepIdx === 1 && 'Selecciona plataformas opcionales o salta este paso'}
              {stepIdx === 2 && '¡Todo listo! Redirigiendo...'}
            </p>
          </div>

          {/* ════════════════════════════════════════ */}
          {/* STEP 0 — Installation (Groups 1 & 2) */}
          {/* ════════════════════════════════════════ */}
          {stepIdx === 0 && (
            <div className="space-y-4">
              {/* Free space warning */}
              {setupStatus && setupStatus.hasEnoughSpace === false && (
                <div className="flex items-center gap-2 px-3 py-2 rounded-xl bg-red-soft border border-red/10 text-[11px] text-red">
                  <AlertCircle size={12} />
                  Espacio insuficiente: {setupStatus.freeSpaceMB} MB libres, se requieren {setupStatus.requiredSpaceMB} MB.
                </div>
              )}

              {/* Error banner */}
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
                          Saltar esta fase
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

              {/* Group 1 — Base Environment */}
              <GroupCard
                groupId="base"
                title="Entorno base"
                description="Proot + Alpine Linux + configuración del sistema"
                isOptional={false}
                isComplete={group1Status?.isComplete ?? 'PENDING'}
                percent={group1Status?.percent ?? 0}
                done={group1Status?.done ?? 0}
                total={group1Status?.total ?? 4}
                phases={getPhaseInfo(['arch', 'apk_repos', 'apk_update', 'sys_deps'])}
                phaseLabels={PHASE_LABELS}
                phaseSkippable={{ sys_deps: true }}
                installing={installing}
                onSkip={handleSkipPhase}
              />

              {/* Group 2 — Frameworks */}
              <GroupCard
                groupId="frameworks"
                title="Frameworks y librerías"
                description="Node.js + npm + pnpm"
                isOptional={false}
                isComplete={group2Status?.isComplete ?? 'PENDING'}
                percent={group2Status?.percent ?? 0}
                done={group2Status?.done ?? 0}
                total={group2Status?.total ?? 5}
                phases={getPhaseInfo(['nodejs', 'npm', 'pnpm', 'pnpm_env', 'versions'])}
                phaseLabels={PHASE_LABELS}
                phaseSkippable={{ nodejs: true, npm: true, pnpm: true, pnpm_env: true, versions: true }}
                installing={installing}
                onSkip={handleSkipPhase}
              />

              {/* Overall progress */}
              {(installing || hasPartialProgress) && (
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-[10px] text-text-muted">
                    <span>
                      {installing ? 'Instalando…' : 'Progreso parcial'}
                      {' · '}
                      {phaseSummary.done}/{phaseSummary.total} fases
                    </span>
                    <span>{overallPercent}%</span>
                  </div>
                  <div className="w-full h-1.5 rounded-full bg-glass-bg overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all duration-300 ${
                        phaseSummary.errored > 0 ? 'bg-red' : 'bg-accent'
                      }`}
                      style={{ width: `${Math.max(2, overallPercent)}%` }}
                    />
                  </div>
                </div>
              )}

              {/* Live logs */}
              {(installing || logLines.length > 0) && (
                <LogViewer lines={logLines} maxHeight="120px" />
              )}

              {/* Channel selector + start */}
              {!installing && !isAlreadyInstalled && (
                <div className="space-y-2">
                  <div className="flex items-center justify-between rounded-xl bg-glass-bg border border-glass-border p-3">
                    <div>
                      <div className="text-xs font-semibold text-text-primary">Canal de instalación</div>
                      <div className="text-[10px] text-text-muted mt-0.5">Versión a descargar e instalar</div>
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
                  <button
                    onClick={() => { refreshStatus(); refreshGroupStatus(); refreshCompletedPhases(); }}
                    className="w-full btn btn-ghost text-[11px] px-3 py-1.5"
                  >
                    <RefreshCw size={11} />
                    Revisar de nuevo
                  </button>
                  <div className="mt-3 pt-3 border-t border-glass-border space-y-2">
                    <div className="text-[10px] text-text-muted leading-snug">
                      ¿No quieres esperar la instalación automática? Puedes saltarla y configurar OpenClaw más tarde.
                    </div>
                    <button
                      onClick={handleBypassInstall}
                      className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-300 text-[11px] font-medium hover:bg-amber-500/20 transition-colors"
                    >
                      <SkipForward size={12} />
                      {confirmedBypass ? 'Confirmar: Saltar e ir al dashboard' : 'Saltar instalación'}
                    </button>
                  </div>
                </div>
              )}

              {/* Already installed */}
              {isAlreadyInstalled && (
                <div className="text-center py-4">
                  <div className="w-12 h-12 rounded-2xl bg-green-soft flex items-center justify-center mx-auto mb-3">
                    <Check size={24} className="text-green" />
                  </div>
                  <p className="text-sm text-text-secondary">Entorno ya instalado</p>
                  <button
                    onClick={() => { setStepIdx(1); nextAnim(); }}
                    className="btn btn-primary text-xs mt-3 px-4 py-2"
                  >
                    Continuar
                  </button>
                </div>
              )}
            </div>
          )}

          {/* ════════════════════════════════════════ */}
          {/* STEP 1 — Platform Selection (Group 3) */}
          {/* ════════════════════════════════════════ */}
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

          {/* ════════════════════════════════════════ */}
          {/* STEP 2 — Done */}
          {/* ════════════════════════════════════════ */}
          {stepIdx === 2 && (
            <div className="text-center py-6">
              <div className="w-16 h-16 rounded-2xl bg-green-soft flex items-center justify-center mx-auto mb-4 animate-scale-in">
                <Check size={32} className="text-green" />
              </div>
              <p className="text-sm text-text-secondary">
                OpenClaw está listo para usar
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
