import { useRoute } from '../lib/router';
import { Settings2, Puzzle, Check, Loader2, RefreshCw, Wrench, ArrowLeft } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { usePlatforms } from '../installer/usePlatforms';

export function SettingsPlatforms() {
  const { navigate } = useRoute();
  const {
    platforms,
    installing,
    error,
    installProgress,
    install,
    refresh,
    allInstalled,
    anyInstalled,
  } = usePlatforms();

  return (
    <div className="page-container flex flex-col gap-5 pb-4 animate-fade-in">
      <PageHeader
        title="Plataformas"
        subtitle="Gestionar plataformas instaladas"
        icon={Settings2}
      />

      <div className="card p-4">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2.5">
            <div className={`w-10 h-10 rounded-xl flex items-center justify-center ${
              allInstalled ? 'bg-green-soft' : installing ? 'bg-accent-soft' : 'bg-glass-bg'
            }`}>
              {installing ? (
                <Loader2 size={18} className="text-accent animate-spin" />
              ) : (
                <Puzzle size={18} className={allInstalled ? 'text-green' : 'text-accent'} />
              )}
            </div>
            <div>
              <div className="text-sm font-semibold text-text-primary">
                {allInstalled ? 'Todas instaladas' : anyInstalled ? 'Instalación parcial' : 'Sin instalar'}
              </div>
              <div className="text-[11px] text-text-muted mt-0.5">
                {platforms.length} plataforma(s) disponible(s)
                {anyInstalled && ` · ${platforms.filter(p => p.installed).length} instalada(s)`}
              </div>
            </div>
          </div>
          <button
            onClick={refresh}
            className="p-2 rounded-xl text-text-muted hover:text-text-primary hover:bg-glass-bg transition-all"
            title="Refrescar"
          >
            <RefreshCw size={14} />
          </button>
        </div>

        {/* Progress bar while installing */}
        {installing && installProgress && (
          <div className="space-y-1 mb-4">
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
          <div className="mb-4 px-3 py-2 rounded-lg bg-red-soft border border-red/10 text-[11px] text-red">
            {error}
          </div>
        )}

        {/* Platform list */}
        <div className="space-y-2">
          {platforms.map(p => (
            <div
              key={p.id}
              className={`flex items-center gap-3 px-4 py-3 rounded-xl border transition-all ${
                p.installed
                  ? 'border-green/30 bg-green-soft/30'
                  : 'border-glass-border bg-glass-bg'
              }`}
            >
              <div className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                p.installed ? 'bg-green-soft' : 'bg-accent-soft'
              }`}>
                {p.installed ? (
                  <Check size={18} className="text-green" />
                ) : (
                  <Puzzle size={18} className="text-accent" />
                )}
              </div>
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="text-sm font-semibold text-text-primary">{p.name}</span>
                  {p.recommended && !p.installed && (
                    <span className="text-[9px] px-1.5 py-0.5 rounded-full bg-accent-soft text-accent font-medium">
                      Recomendado
                    </span>
                  )}
                </div>
                {p.description && (
                  <div className="text-[11px] text-text-muted mt-0.5">{p.description}</div>
                )}
              </div>
              <div className="shrink-0">
                {p.installed ? (
                  <div className="w-8 h-8 rounded-full bg-green-soft flex items-center justify-center">
                    <Check size={14} className="text-green" />
                  </div>
                ) : (
                  <button
                    onClick={() => install(p.id)}
                    disabled={!!installing}
                    className="btn btn-primary text-[11px] px-3 py-1.5"
                  >
                    {installing === p.id ? (
                      <Loader2 size={11} className="animate-spin" />
                    ) : (
                      <Wrench size={11} />
                    )}
                    {installing === p.id ? 'Instalando…' : 'Instalar'}
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>

        {/* Empty state */}
        {platforms.length === 0 && (
          <div className="flex flex-col items-center justify-center py-8 text-center">
            <Puzzle size={32} className="text-text-dim mb-3" />
            <p className="text-sm text-text-muted">No hay plataformas disponibles</p>
            <p className="text-[11px] text-text-dim mt-1">
              Instala el entorno primero para ver plataformas disponibles.
            </p>
            <button
              onClick={() => navigate('/setup')}
              className="btn btn-primary text-xs px-4 py-2 mt-4"
            >
              Ir a instalación
            </button>
          </div>
        )}
      </div>

      {/* All installed footer */}
      {allInstalled && (
        <div className="flex items-center justify-center gap-2 py-2 text-xs text-green">
          <Check size={13} />
          Todas las plataformas están instaladas
        </div>
      )}

      {/* Back navigation */}
      <div className="flex justify-center">
        <button
          onClick={() => navigate('/settings')}
          className="flex items-center gap-1.5 text-[11px] text-text-muted hover:text-text-secondary transition-colors"
        >
          <ArrowLeft size={12} />
          Volver a Ajustes
        </button>
      </div>
    </div>
  );
}
