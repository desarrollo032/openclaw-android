/**
 * GroupCard
 * Tarjeta que muestra un grupo de instalación completo con su progreso, fases y acciones.
 */

import {
  Shield,
  Box,
  Puzzle,
  type LucideIcon,
} from 'lucide-react';
import { GroupProgressBar } from './GroupProgressBar';
import { PhaseList } from './PhaseList';
import type { PhaseInfo, PhaseStateLabel } from '../installer/types';

const GROUP_ICONS: Record<string, LucideIcon> = {
  base: Shield,
  frameworks: Box,
  platforms: Puzzle,
};

const GROUP_ACCENTS: Record<string, string> = {
  base: 'bg-cyan-soft border-cyan/20',
  frameworks: 'bg-purple-500/10 border-purple-500/20',
  platforms: 'bg-accent-soft border-accent/20',
};

const GROUP_ICON_COLORS: Record<string, string> = {
  base: 'text-cyan',
  frameworks: 'text-purple-400',
  platforms: 'text-accent',
};

interface GroupCardProps {
  groupId: string;
  title: string;
  description: string;
  isOptional: boolean;
  isComplete: string;
  percent: number;
  done: number;
  total: number;
  phases: PhaseInfo[];
  logLines?: string[];
  installing?: boolean;
  errorPhase?: string | null;
  onSkip?: (key: string) => void;
  children?: React.ReactNode;
  phaseLabels?: Record<string, string>;
  phaseSkippable?: Record<string, boolean>;
}

export function GroupCard({
  groupId,
  title,
  description,
  isOptional,
  isComplete,
  percent,
  done,
  total,
  phases,
  logLines,
  installing,
  errorPhase,
  onSkip,
  children,
  phaseLabels = {},
  phaseSkippable = {},
}: GroupCardProps) {
  const Icon = GROUP_ICONS[groupId] ?? Box;
  const accentBorder = GROUP_ACCENTS[groupId] ?? 'bg-glass-bg border-glass-border';
  const iconColor = GROUP_ICON_COLORS[groupId] ?? 'text-accent';

  const phaseItems = phases.map(p => ({
    key: p.key,
    label: phaseLabels[p.key] ?? p.key,
    state: p.state as PhaseStateLabel,
    message: p.message,
    skippable: phaseSkippable[p.key],
  }));

  const showProgress = phases.some(p => p.state !== 'pending');
  const isError = isComplete === 'ERROR';

  return (
    <div className={`rounded-xl border p-3.5 space-y-3 ${accentBorder}`}>
      {/* Header */}
      <div className="flex items-start gap-3">
        <div className="w-9 h-9 rounded-xl flex items-center justify-center shrink-0 bg-glass-bg">
          <Icon size={16} className={iconColor} />
        </div>
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2">
            <h4 className="text-sm font-semibold text-text-primary">{title}</h4>
            {isOptional && (
              <span className="text-[9px] px-1.5 py-0.5 rounded-full bg-amber-500/15 text-amber-400 font-medium">
                Opcional
              </span>
            )}
            {isComplete === 'COMPLETED' && (
              <span className="text-[9px] px-1.5 py-0.5 rounded-full bg-green-soft text-green font-medium">
                Hecho
              </span>
            )}
          </div>
          <p className="text-[11px] text-text-muted mt-0.5">{description}</p>
        </div>
      </div>

      {/* Progress bar */}
      {showProgress && (
        <GroupProgressBar
          percent={percent}
          done={done}
          total={total}
          state={isComplete}
          isOptional={isOptional}
        />
      )}

      {/* Phase list */}
      {phaseItems.length > 0 && showProgress && (
        <PhaseList
          phases={phaseItems}
          maxHeight="200px"
          onSkip={onSkip}
          installing={installing}
          errorPhase={errorPhase}
        />
      )}

      {/* Error banner */}
      {isError && !installing && (
        <div className="px-3 py-2 rounded-lg bg-red-soft border border-red/10 text-[11px] text-red">
          <p className="font-medium">Error en una o más fases</p>
          <p className="opacity-80 mt-0.5">Puedes reintentar o saltar fases opcionales.</p>
        </div>
      )}

      {/* Children (action buttons, etc.) */}
      {children && <div className="pt-1">{children}</div>}
    </div>
  );
}
