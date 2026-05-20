/**
 * InstallationCard
 * Muestra el estado de las plataformas instalables (Grupo 3) en el dashboard.
 * Usa usePlatforms hook para estado, eventos reales y progreso en vivo.
 */

import { usePlatforms } from '../installer/usePlatforms';
import {
  Puzzle,
  Check,
  RefreshCw,
  Play,
  Loader2,
} from 'lucide-react';

export function InstallationCard() {
  const {
    platforms,
    installing,
    error,
    groupStatus,
    installProgress,
    install,
    refresh,
    allInstalled,
    anyInstalled,
  } = usePlatforms();

  const isComplete = groupStatus?.isComplete === 'COMPLETE' || allInstalled;
  const loading = platforms.length === 0;

  return (
    <div className="card p-4">
      <div className="flex items-center justify-between mb-3">
        <div className="flex items-center gap-2.5">
          <div className={`w-9 h-9 rounded-xl flex items-center justify-center ${
            isComplete ? 'bg-green-soft' : installing ? 'bg-accent-soft' : 'bg-glass-bg'
          }`}>
            {installing ? (
              <Loader2 size={15} className="text-accent animate-spin" />
            ) : (
              <Puzzle size={17} className={isComplete ? 'text-green' : 'text-accent'} />
            )}
          </div>
          <div>
            <div className="text-sm font-semibold text-text-primary">Plataformas</div>
            <div className="text-[10px] text-text-muted mt-0.5">
              {installing
                ? `Instalando ${platforms.find(p => p.id === installing)?.name ?? '…'}`
                : isComplete
                  ? `${platforms.length} instalada(s)`
                  : anyInstalled
                    ? `${platforms.filter(p => p.installed).length}/${platforms.length}`
                    : loading
                      ? 'Verificando…'
                      : 'No instaladas'}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={refresh}
            className="p-1.5 rounded-lg text-text-muted hover:text-text-primary hover:bg-glass-bg transition-all"
            title="Refrescar"
          >
            <RefreshCw size={13} className={loading && platforms.length === 0 ? 'animate-spin' : ''} />
          </button>
        </div>
      </div>

      {/* Progress bar during installation */}
      {installing && installProgress && (
        <div className="space-y-1 mb-3">
          <div className="flex items-center justify-between text-[10px] text-text-muted">
            <span className="truncate">{installProgress.message}</span>
            <span className="font-mono shrink-0 ml-2">
              {Math.round(installProgress.progress * 100)}%
            </span>
          </div>
          <div className="w-full h-1 rounded-full bg-glass-bg overflow-hidden">
            <div
              className="h-full rounded-full bg-accent transition-all duration-300"
              style={{ width: `${Math.max(2, installProgress.progress * 100)}%` }}
            />
          </div>
        </div>
      )}

      {/* Error */}
      {error && (
        <div className="mb-3 px-3 py-2 rounded-lg bg-red-soft border border-red/10 text-[11px] text-red">
          {error}
        </div>
      )}

      {/* Platform list */}
      {platforms.length > 0 && (
        <div className="space-y-1.5">
          {platforms.map(p => (
            <div key={p.id} className="flex items-center justify-between px-2.5 py-2 rounded-lg bg-glass-bg border border-glass-border">
              <div className="flex items-center gap-2 min-w-0">
                <div className={`w-5 h-5 rounded-md flex items-center justify-center shrink-0 ${
                  p.installed ? 'bg-green-soft' : 'bg-glass-bg'
                }`}>
                  {p.installed
                    ? <Check size={11} className="text-green" />
                    : <Puzzle size={11} className="text-text-dim" />
                  }
                </div>
                <div className="min-w-0">
                  <span className={`text-xs font-medium ${p.installed ? 'text-text-secondary' : 'text-text-muted'}`}>
                    {p.name}
                  </span>
                  {p.recommended && !p.installed && (
                    <span className="ml-1.5 text-[9px] px-1 py-0.5 rounded-full bg-accent-soft text-accent">
                      Recomendado
                    </span>
                  )}
                </div>
              </div>
              {!p.installed && (
                <button
                  onClick={() => install(p.id)}
                  disabled={!!installing}
                  className="btn btn-primary text-[10px] px-2 py-1"
                >
                  {installing === p.id ? (
                    <Loader2 size={9} className="animate-spin" />
                  ) : (
                    <Play size={9} />
                  )}
                  {installing === p.id ? 'Instalando…' : 'Instalar'}
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {/* All done state */}
      {allInstalled && (
        <div className="flex items-center justify-center gap-1.5 mt-3 text-xs text-green">
          <Check size={12} />
          Todas las plataformas instaladas
        </div>
      )}
    </div>
  );
}
