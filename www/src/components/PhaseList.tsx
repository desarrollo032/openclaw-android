/**
 * PhaseList
 * Lista de fases con iconos de estado y botón "Saltar" para fases opcionales con error.
 * Alineado con PhaseStateLabel de types.ts: 'pending' | 'running' | 'done' | 'skipped' | 'error'
 */

import {
  Check,
  Loader2,
  Circle,
  XCircle,
  SkipForward,
} from 'lucide-react';
import type { PhaseStateLabel } from '../installer/types';

interface PhaseItem {
  key: string;
  label: string;
  state: PhaseStateLabel;
  message?: string;
  skippable?: boolean;
}

interface PhaseListProps {
  phases: PhaseItem[];
  maxHeight?: string;
  onSkip?: (key: string) => void;
  installing?: boolean;
}

function PhaseRow({ phase, onSkip, installing }: {
  phase: PhaseItem;
  onSkip?: (key: string) => void;
  installing?: boolean;
}) {
  let icon: React.ReactNode;
  let titleClass = 'text-text-muted';

  switch (phase.state) {
    case 'running':
      icon = <Loader2 size={13} className="text-accent animate-spin shrink-0 mt-0.5" />;
      titleClass = 'text-text-primary font-medium';
      break;
    case 'done':
      icon = <Check size={13} className="text-green shrink-0 mt-0.5" />;
      titleClass = 'text-text-secondary';
      break;
    case 'skipped':
      icon = <Check size={13} className="text-text-muted shrink-0 mt-0.5" />;
      titleClass = 'text-text-muted line-through';
      break;
    case 'error':
      icon = <XCircle size={13} className="text-red shrink-0 mt-0.5" />;
      titleClass = 'text-red';
      break;
    default:
      icon = <Circle size={13} className="text-text-dim shrink-0 mt-0.5" />;
      break;
  }

  return (
    <div className={`flex items-start gap-2 px-2 py-1.5 rounded-lg border border-glass-border transition-colors ${
      phase.state === 'running' ? 'bg-accent/5 border-accent/20' :
      phase.state === 'error' ? 'bg-red-soft border-red/20' :
      phase.state === 'done' || phase.state === 'skipped' ? 'bg-glass-bg/50' :
      'bg-transparent'
    }`}>
      {icon}
      <div className="flex-1 min-w-0">
        <div className={`text-[11px] ${titleClass}`}>{phase.label}</div>
        {phase.message && phase.state !== 'pending' && (
          <div className="text-[10px] text-text-muted truncate mt-0.5">{phase.message}</div>
        )}
      </div>
      {phase.state === 'error' && phase.skippable && !installing && onSkip && (
        <button
          onClick={() => onSkip(phase.key)}
          className="shrink-0 flex items-center gap-1 px-2 py-0.5 rounded-md bg-amber-500/20 border border-amber-500/30 text-amber-400 text-[10px] font-medium hover:bg-amber-500/30 transition-colors"
          title="Saltar esta fase y continuar"
        >
          <SkipForward size={10} />
          Saltar
        </button>
      )}
    </div>
  );
}

export function PhaseList({ phases, maxHeight, onSkip, installing }: PhaseListProps) {
  if (phases.length === 0) return null;

  return (
    <div
      className="space-y-1"
      style={maxHeight ? { maxHeight, overflowY: 'auto' } : undefined}
    >
      {phases.map(p => (
        <PhaseRow
          key={p.key}
          phase={p}
          onSkip={onSkip}
          installing={installing}
        />
      ))}
    </div>
  );
}
