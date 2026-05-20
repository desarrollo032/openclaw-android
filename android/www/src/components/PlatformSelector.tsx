/**
 * PlatformSelector
 * Selector de plataformas para el Grupo 3 (opcional).
 * Usa PlatformInfo de types.ts: { id, name, description?, installed, recommended? }
 * onInstall recibe el id (string) — compatible con usePlatforms.install(id)
 */

import { useState } from 'react';
import {
  Check,
  Loader2,
  SkipForward,
  Star,
  Package,
  ArrowRight,
  Wrench,
} from 'lucide-react';
import type { PlatformInfo } from '../installer/types';

interface PlatformSelectorProps {
  platforms: PlatformInfo[];
  installing: string | null;
  error: string | null;
  onInstall: (id: string) => void;
  onSkip: () => void;
  onContinue: () => void;
}

const PLATFORM_ICONS: Record<string, React.ElementType> = {
  openclaw: Star,
};

export function PlatformSelector({
  platforms,
  installing,
  error,
  onInstall,
  onSkip,
  onContinue,
}: PlatformSelectorProps) {
  const [confirmSkip, setConfirmSkip] = useState(false);
  const anyInstalled = platforms.some(p => p.installed);
  const allInstalled = platforms.length > 0 && platforms.every(p => p.installed);

  return (
    <div className="space-y-3">
      <p className="text-[12px] text-text-muted leading-relaxed text-center">
        Selecciona las plataformas que deseas instalar sobre el entorno preparado.
        Esta fase es <span className="text-amber-400 font-medium">opcional</span> — puedes omitirla e instalar más tarde.
      </p>

      {/* Platform cards */}
      <div className="space-y-2">
        {platforms.map(p => {
          const Icon = PLATFORM_ICONS[p.id] ?? Package;
          const isInstalling = installing === p.id;

          return (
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
                <Icon size={18} className={p.installed ? 'text-green' : 'text-accent'} />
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
                ) : isInstalling ? (
                  <Loader2 size={16} className="text-accent animate-spin" />
                ) : (
                  <button
                    onClick={() => onInstall(p.id)}
                    disabled={!!installing}
                    className="btn btn-primary text-[11px] px-3 py-1.5"
                  >
                    <Wrench size={11} />
                    Instalar
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {/* Error */}
      {error && (
        <div className="px-3 py-2 rounded-lg bg-red-soft border border-red/10 text-[11px] text-red">
          {error}
        </div>
      )}

      {/* Actions */}
      <div className="flex gap-2 pt-1">
        {allInstalled ? (
          <button onClick={onContinue} className="flex-1 btn btn-primary text-xs py-2.5">
            <ArrowRight size={13} />
            Continuar al Dashboard
          </button>
        ) : (
          <>
            <button
              onClick={() => {
                if (!confirmSkip && !anyInstalled) {
                  setConfirmSkip(true);
                } else {
                  onSkip();
                }
              }}
              className="flex-1 btn btn-ghost text-xs py-2"
            >
              <SkipForward size={13} />
              {confirmSkip ? 'Confirmar y saltar' : 'Saltar esta fase'}
            </button>
            {anyInstalled && (
              <button onClick={onContinue} className="flex-1 btn btn-primary text-xs py-2">
                <ArrowRight size={13} />
                Continuar
              </button>
            )}
          </>
        )}
      </div>
    </div>
  );
}
