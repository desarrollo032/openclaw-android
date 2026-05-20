/**
 * InstallCompleteStep
 * Pantalla de finalización de instalación — "¡Entorno listo!"
 * Componente reutilizable para mostrar que la instalación del entorno terminó.
 */

import { Check, Terminal as TerminalIcon, ChevronRight } from 'lucide-react';

interface InstallCompleteStepProps {
  onComplete: () => void;
  /** Tiempo en ms antes de redirigir automáticamente (0 = sin auto-redirección) */
  autoRedirectMs?: number;
}

export function InstallCompleteStep({ onComplete, autoRedirectMs = 1200 }: InstallCompleteStepProps) {
  return (
    <div className="text-center py-6 animate-scale-in">
      <div className="w-16 h-16 rounded-2xl bg-green-soft flex items-center justify-center mx-auto mb-4">
        <Check size={32} className="text-green" />
      </div>
      <p className="text-sm font-semibold text-text-primary">¡Entorno listo!</p>
      <p className="text-[12px] text-text-muted mt-1">Alpine + Node.js + npm + pnpm instalados</p>
      <p className="text-[11px] text-text-muted mt-1">OpenClaw se instala desde el panel de control</p>

      <div className="flex items-center justify-center gap-2 mt-4 mb-4">
        <TerminalIcon size={12} className="text-text-muted" />
        <span className="text-[10px] text-text-muted">
          {autoRedirectMs > 0 ? 'Redirigiendo al Dashboard...' : 'Puedes ir al Dashboard'}
        </span>
      </div>

      <button
        onClick={onComplete}
        className="btn btn-primary text-xs py-2 px-5"
      >
        Ir al Dashboard
        <ChevronRight size={13} />
      </button>
    </div>
  );
}
