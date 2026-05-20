/**
 * InstallErrorBanner
 * Banner de error con acciones contextuales: saltar fase, saltar instalación.
 * Componente reutilizable que maneja la lógica de confirmación de bypass internamente.
 */

import { useState } from 'react';
import { AlertCircle, SkipForward } from 'lucide-react';
import { SKIPPABLE_PHASES, PHASE_LABELS } from '../installer/constants';

interface InstallErrorBannerProps {
  error: string;
  errorPhase: string | null;
  installing: boolean;
  onSkipPhase: (key: string) => void;
  onBypassInstall: () => void;
}

export function InstallErrorBanner({
  error,
  errorPhase,
  installing,
  onSkipPhase,
  onBypassInstall,
}: InstallErrorBannerProps) {
  const [confirmBypass, setConfirmBypass] = useState(false);

  if (!error) return null;

  const handleBypass = () => {
    if (!confirmBypass) {
      setConfirmBypass(true);
      return;
    }
    setConfirmBypass(false);
    onBypassInstall();
  };

  return (
    <div className="px-3 py-2.5 rounded-xl bg-red-soft border border-red/10 text-[11px] text-red space-y-2 animate-fade-in">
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
              onClick={() => onSkipPhase(errorPhase)}
              className="flex items-center gap-1 px-2.5 py-1 rounded-md bg-amber-500/20 border border-amber-500/30 text-amber-300 text-[10px] font-medium hover:bg-amber-500/30 transition-colors"
            >
              <SkipForward size={10} />
              Saltar fase
            </button>
          )}
          <button
            onClick={handleBypass}
            className="flex items-center gap-1 px-2.5 py-1 rounded-md bg-glass-bg border border-glass-border text-text-secondary text-[10px] font-medium hover:bg-bg transition-colors"
          >
            <SkipForward size={10} />
            {confirmBypass ? 'Confirmar: Ir al dashboard' : 'Saltar instalación'}
          </button>
        </div>
      )}
    </div>
  );
}
