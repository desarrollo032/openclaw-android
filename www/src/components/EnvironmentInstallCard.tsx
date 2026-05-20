/**
 * EnvironmentInstallCard
 * Componente autónomo para instalación del entorno (Alpine + Node.js + npm + pnpm).
 *
 * Maneja su propio estado via bridge — no requiere props externas más que onComplete.
 * Diseñado para usarse en Setup.tsx, Dashboard.tsx o cualquier screen que requiera
 * instalación del entorno.
 *
 * Características:
 *   - Progreso global de fases
 *   - Card expandible con GroupCard + PhaseList
 *   - Log viewer en vivo
 *   - Selector de canal (estable/beta)
 *   - Banner de error con skip/bypass
 *   - Banner de espacio insuficiente
 *   - Polling automático mientras instala
 *   - Eventos nativos (progress, complete, error, bypassed)
 *   - Estado "ya instalado" → botón para continuar
 */

import { useState, useEffect, useCallback, useRef } from 'react';
import { bridge, on, off } from '../lib/bridge';
import {
  Check,
  Play,
  RefreshCw,
  SkipForward,
  AlertCircle,
  ChevronRight,
  FileText,
} from 'lucide-react';
import { GroupCard } from './GroupCard';
import { InstallLogViewer, type InstallLogViewerRef } from './InstallLogViewer';
import { ChannelSelector } from './ChannelSelector';
import { InstallErrorBanner } from './InstallErrorBanner';
import { PHASE_LABELS, ENV_PHASES } from '../installer/constants';
import { computeGroupState, buildPhaseList } from '../installer/utils';
import type { PhaseInfo, InstallProgressEvent, SetupStatus } from '../installer/types';

interface EnvironmentInstallCardProps {
  /** Called when the environment is fully installed and ready */
  onComplete: () => void;
}

export function EnvironmentInstallCard({
  onComplete,
}: EnvironmentInstallCardProps) {
  // ── State (datos iniciales sincrónicos) ──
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
  const [installing, setInstalling] = useState(false);
  const [error, setError] = useState('');
  const [errorPhase, setErrorPhase] = useState<string | null>(null);
  const [channel, setChannel] = useState<'estable' | 'beta'>('estable');
  const [hasLogs, setHasLogs] = useState(false);
  const [showLogs, setShowLogs] = useState(false);
  const [confirmBypass, setConfirmBypass] = useState(false);
  const logViewerRef = useRef<InstallLogViewerRef | null>(null);

  const loading = bridge.isAvailable() && setupStatus === null;
  const isReady = setupStatus?.envReady === true || setupStatus?.bootstrapInstalled === true;

  const envPhases = buildPhaseList(ENV_PHASES, phaseStatus);
  const envState = computeGroupState(envPhases);
  const hasPartialProgress = envState.done > 0;
  const hasError = envState.isComplete === 'ERROR';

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
    if (!installing) return;
    const id = setInterval(() => {
      const s = refreshStatus();
      refreshCompletedPhases();
      if (s?.envReady || s?.bootstrapInstalled) {
        setInstalling(false);
        clearInterval(id);
      }
    }, 1500);
    return () => clearInterval(id);
  }, [installing, refreshStatus, refreshCompletedPhases]);

  // ── Native events (estabilizados: ref para onComplete, sin hasLogs en deps) ──
  const onCompleteRef = useRef(onComplete);

  // Sincronizar ref sin causar re-subscripciones en el effect de eventos
  useEffect(() => {
    onCompleteRef.current = onComplete;
  }, [onComplete]);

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
              state = existing.state === 'done' || existing.state === 'skipped'
                ? existing.state
                : 'running';
              break;
            case 'skip':
              state = existing.state === 'done' ? 'done' : 'skipped';
              break;
            case 'ok':
              state = 'done';
              break;
            case 'error':
              state = 'error';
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
        setInstalling(true);
        setHasLogs(true);
      } else {
        setInstalling(true);
        setHasLogs(true);
      }
    };

    const hComplete = () => {
      setInstalling(false);
      setError('');
      setErrorPhase(null);
      refreshStatus();
      refreshCompletedPhases();
    };

    const hError = (data: unknown) => {
      const d = data as { error?: string };
      setInstalling(false);
      setError(d?.error ?? 'Error desconocido durante la instalación');
    };

    const hBypassed = () => {
      setInstalling(false);
      setError('');
      setErrorPhase(null);
      refreshStatus();
      refreshCompletedPhases();
      setTimeout(() => onCompleteRef.current(), 1200);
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
  }, [refreshStatus, refreshCompletedPhases]);

  // ── Actions ──
  const startInstall = useCallback(() => {
    if (!bridge.isAvailable() || installing) return;
    setError('');
    setErrorPhase(null);
    setConfirmBypass(false);
    setPhaseStatus({});
    setHasLogs(true);
    setTimeout(() => logViewerRef.current?.clear(), 0);
    setInstalling(true);
    bridge.call('startSetup', channel);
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
    if (!confirmBypass) {
      setConfirmBypass(true);
      return;
    }
    setConfirmBypass(false);
    if (!bridge.isAvailable()) {
      setInstalling(false);
      setError('');
      setErrorPhase(null);
      setTimeout(() => onComplete(), 1000);
      return;
    }
    bridge.call('bypassInstall');
  }, [confirmBypass, onComplete]);

  // ── Loading state ──
  if (loading && bridge.isAvailable()) {
    return (
      <div className="flex items-center justify-center py-8">
        <div className="flex items-center gap-3">
          <div className="w-5 h-5 rounded-full border-2 border-accent/30 border-t-accent animate-spin" />
          <span className="text-xs text-text-muted">Verificando instalación...</span>
        </div>
      </div>
    );
  }

  return (
    <div className="card p-5 space-y-4">
      {/* ── Global progress bar ── */}
      {(installing || hasPartialProgress) && (
        <div className="space-y-1.5">
          <div className="flex items-center justify-between text-[10px] text-text-muted">
            <span>
              {installing
                ? 'Instalando…'
                : hasError
                  ? 'Error en instalación'
                  : 'Progreso'}
            </span>
            <span className="font-mono">
              {envState.done}/{ENV_PHASES.length} fases · {envState.percent}%
            </span>
          </div>
          <div className="w-full h-1.5 rounded-full bg-glass-bg overflow-hidden">
            <div
              className={`h-full rounded-full transition-all duration-500 ${
                hasError ? 'bg-red' : 'progress-fill'
              }`}
              style={{
                width: `${Math.max(envState.percent > 0 ? 2 : 0, envState.percent)}%`,
              }}
            />
          </div>
        </div>
      )}

      {/* ── Space warning ── */}
      {setupStatus?.hasEnoughSpace === false && (
        <div className="flex items-center gap-2 px-3 py-2 rounded-xl bg-red-soft border border-red/10 text-[11px] text-red">
          <AlertCircle size={12} />
          Espacio insuficiente: {setupStatus.freeSpaceMB} MB libres, se requieren{' '}
          {setupStatus.requiredSpaceMB} MB.
        </div>
      )}

      {/* ── Error banner ── */}
      <InstallErrorBanner
        error={error}
        errorPhase={errorPhase}
        installing={installing}
        onSkipPhase={handleSkipPhase}
        onBypassInstall={handleBypassInstall}
      />

      {/* ── Grupo único: Entorno Alpine + Node.js ── */}
      <GroupCard
        groupId="base"
        title="Entorno Alpine + Node.js"
        description="Alpine Linux · Node 24 · npm · pnpm via APK nativo"
        isOptional={false}
        isComplete={envState.isComplete}
        percent={envState.percent}
        done={envState.done}
        total={envState.total}
        phases={envPhases}
        phaseLabels={PHASE_LABELS}
        phaseSkippable={{
          sys_deps: true, nodejs: true, npm: true,
          pnpm: true, pnpm_env: true, versions: true,
        }}
        installing={installing}
        onSkip={handleSkipPhase}
      >
        {/* Log viewer toggle */}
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
              <InstallLogViewer
                ref={logViewerRef}
                maxHeight="120px"
                placeholder="Esperando salida del instalador…"
              />
            </div>
          </div>
        )}
      </GroupCard>

      {/* ── Success banner ── */}
      {isReady && !installing && (
        <div className="flex items-center gap-2.5 px-3 py-2.5 rounded-xl bg-green-soft border border-green/20 text-[11px] text-green animate-fade-in">
          <Check size={14} className="shrink-0" />
          <span className="font-medium">
            Entorno listo — Alpine, Node.js y npm disponibles
          </span>
        </div>
      )}

      {/* ── Actions: not installed ── */}
      {!installing && !isReady && (
        <div className="space-y-2 pt-1">
          {/* Channel selector */}
          <ChannelSelector
            channel={channel}
            onChange={setChannel}
            disabled={installing}
          />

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
            {hasPartialProgress
              ? 'Continuar instalación'
              : 'Iniciar instalación'}
          </button>

          {/* Refresh + skip */}
          <div className="flex gap-2">
            <button
              onClick={() => {
                refreshStatus();
                refreshCompletedPhases();
              }}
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
              {confirmBypass ? 'Confirmar saltar' : 'Saltar'}
            </button>
          </div>
        </div>
      )}

      {/* ── Already installed: continue button ── */}
      {isReady && !installing && (
        <button
          onClick={onComplete}
          className="w-full btn btn-primary text-xs py-2.5"
        >
          Continuar
          <ChevronRight size={13} />
        </button>
      )}

      {/* ── Installing: no actions needed (auto-polls) ── */}
      {installing && (
        <div className="flex items-center justify-center gap-2 py-1">
          <div className="w-3 h-3 rounded-full border-2 border-accent/30 border-t-accent animate-spin" />
          <span className="text-[10px] text-text-muted">
            Instalando... Esto puede tomar varios minutos.
          </span>
        </div>
      )}
    </div>
  );
}
