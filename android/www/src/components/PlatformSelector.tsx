/**
 * PlatformSelector
 * Selector de plataformas para el Grupo 3 (opcional).
 * Muestra tarjetas individuales con botón Instalar / Skip.
 */

import { useState } from 'react';
import {
  Check,
  Loader2,
  SkipForward,
  Star,
  Wrench,
  ArrowRight,
  Package,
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
      <div className="text-center mb-2">
        <p className="text-[12px] text-text-muted">
          Selecciona las plataformas que deseas instalar sobre el entorno preparado.
          Esta fase es opcional — puedes omitirla e instalar más tarde.
        </p>
      </div>

      {/* Platform cards */}
      <div className="space-y-2">
        {platforms.map(p => {
          const Icon = PLATFORM_ICONS[p.id] ?? Package;
          const isInstalling = installing === p.id;

          return (
            <div
              key={p.id}
              className="flex items-center gap-3 px-4 py-3 rounded-xl bg-glass-bg border border-glass-border"
            >
              <div className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                p.installed ? 'bg-green-soft' : 'bg-accent-soft'
              }`}>
                <Icon size={18} className={p.installed ? 'text-green' : 'text-accent'} />
              </div>
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-text-primary">{p.name}</span>
                  {p.recommended && (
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
      <div className="flex gap-2 pt-2">
        <button
          onClick={allInstalled ? onContinue : () => {
            if (!confirmSkip && !anyInstalled) {
              setConfirmSkip(true);
            } else {
              onSkip();
            }
          }}
          className={`flex-1 btn text-xs py-2 ${
            allInstalled ? 'btn-primary' : 'btn-ghost'
          }`}
        >
          {allInstalled ? (
            <>
              <Check size={13} />
              Continuar al Dashboard
            </>
          ) : confirmSkip ? (
            <>
              <SkipForward size={13} />
              Confirmar y saltar
            </>
          ) : (
            <>
              <SkipForward size={13} />
              Saltar esta fase
            </>
          )}
        </button>
        {anyInstalled && !allInstalled && (
          <button
            onClick={onContinue}
            className="flex-1 btn btn-primary text-xs py-2"
          >
            <ArrowRight size={13} />
            Continuar
          </button>
        )}
      </div>
    </div>
  );
}
