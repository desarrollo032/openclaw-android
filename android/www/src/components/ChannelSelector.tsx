/**
 * ChannelSelector
 * Selector de canal de instalación (Estable / Beta).
 * Componente reutilizable para elegir la versión de OpenClaw a instalar.
 */

import { Radio } from 'lucide-react';

interface ChannelSelectorProps {
  channel: 'estable' | 'beta';
  onChange: (channel: 'estable' | 'beta') => void;
  disabled?: boolean;
}

export function ChannelSelector({ channel, onChange, disabled }: ChannelSelectorProps) {
  return (
    <div className="flex items-center justify-between rounded-xl bg-glass-bg border border-glass-border px-3 py-2.5">
      <div className="flex items-center gap-2.5">
        <div className="w-7 h-7 rounded-lg bg-accent-soft flex items-center justify-center shrink-0">
          <Radio size={13} className="text-accent" />
        </div>
        <div>
          <div className="text-xs font-semibold text-text-primary">Canal de instalación</div>
          <div className="text-[10px] text-text-muted mt-0.5">Versión de OpenClaw a instalar</div>
        </div>
      </div>
      <div className="flex rounded-lg border border-glass-border overflow-hidden">
        <button
          onClick={() => onChange('estable')}
          disabled={disabled}
          className={`px-3 py-1 text-[11px] font-medium transition-colors ${
            channel === 'estable'
              ? 'bg-accent text-white'
              : 'bg-bg text-text-muted hover:text-text-primary'
          }`}
        >
          Estable
        </button>
        <button
          onClick={() => onChange('beta')}
          disabled={disabled}
          className={`px-3 py-1 text-[11px] font-medium transition-colors ${
            channel === 'beta'
              ? 'bg-accent text-white'
              : 'bg-bg text-text-muted hover:text-text-primary'
          }`}
        >
          Beta
        </button>
      </div>
    </div>
  );
}
