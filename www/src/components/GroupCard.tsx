/**
 * GroupCard
 * Tarjeta colapsable que muestra un grupo de instalación con su progreso y fases.
 * Estados alineados con el bridge: PENDING | IN_PROGRESS | COMPLETE | ERROR
 * Colores por grupo: base=cyan, frameworks=purple, platforms=accent
 */

import {
  Shield,
  Box,
  Puzzle,
  ChevronDown,
  ChevronUp,
  CheckCircle2,
  XCircle,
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

/** Borde lateral de color por grupo */
const GROUP_BORDER: Record<string, string> = {
  base: 'border-l-cyan-500/50',
  frameworks: 'border-l-purple-500/50',
  platforms: 'border-l-accent/50',
};

/** Color del ícono por grupo */
const GROUP_ICON_BG: Record<string, string> = {
  base: 'bg-cyan-500/10 text-cyan-400',
  frameworks: 'bg-purple-500/10 text-purple-400',
  platforms: 'bg-accent-soft text-accent',
};

interface GroupCardProps {
  groupId: string;
  title: string;
  description: string;
  isOptional: boolean;
  isComplete: string;           // PENDING | IN_PROGRESS | COMPLETE | ERROR
  percent: number;
  done: number;
  total: number;
  phases: PhaseInfo[];
  installing?: boolean;
  onSkip?: (key: string) => void;
  children?: React.ReactNode;
  phaseLabels?: Record<string, string>;
  phaseSkippable?: Record<string, boolean>;
  /** Si se fuerza la expansión desde el exterior */
  forceExpanded?: boolean;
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
  installing,
  onSkip,
  children,
  phaseLabels = {},
  phaseSkippable = {},
  forceExpanded,
}: GroupCardProps) {
  const Icon = GROUP_ICONS[groupId] ?? Box;
  const borderColor = GROUP_BORDER[groupId] ?? 'border-l-accent/30';
  const iconStyle = GROUP_ICON_BG[groupId] ?? 'bg-accent-soft text-accent';

  const isActive = isComplete === 'IN_PROGRESS';
  const isError = isComplete === 'ERROR';
  const isDone = isComplete === 'COMPLETE';

  // Expandir si el grupo está activo, tiene error, o se fuerza
  const isExpanded = forceExpanded ?? (isActive || isError);

  const phaseItems = phases.map(p => ({
    key: p.key,
    label: phaseLabels[p.key] ?? p.key,
    state: p.state as PhaseStateLabel,
    message: p.message,
    skippable: phaseSkippable[p.key],
  }));

  const hasProgress = phases.some(p => p.state !== 'pending');

  return (
    <div className={`rounded-xl border border-l-2 ${borderColor} border-glass-border bg-glass-bg overflow-hidden transition-all duration-300 animate-fade-in`}>
      {/* ── Header ── */}
      <div className="flex items-center gap-3 px-4 py-3">
        {/* Icon */}
        <div className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${iconStyle}`}>
          <Icon size={16} />
        </div>

        {/* Title + desc */}
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-sm font-semibold text-text-primary">{title}</span>
            {isOptional && (
              <span className="text-[9px] px-1.5 py-0.5 rounded-full bg-amber-500/15 text-amber-400 font-medium">
                Opcional
              </span>
            )}
            {isDone && (
              <CheckCircle2 size={13} className="text-green shrink-0" />
            )}
            {isError && (
              <XCircle size={13} className="text-red shrink-0" />
            )}
          </div>
          <p className="text-[11px] text-text-muted mt-0.5 truncate">{description}</p>
        </div>

        {/* Status label + chevron */}
        <div className="flex items-center gap-2 shrink-0">
          <span className={`text-[10px] font-medium ${
            isDone ? 'text-green' :
            isActive ? 'text-accent' :
            isError ? 'text-red' :
            'text-text-dim'
          }`}>
            {isDone ? 'Hecho' : isActive ? 'Activo' : isError ? 'Error' : isOptional ? 'Opcional' : 'Pendiente'}
          </span>
          {hasProgress || isExpanded ? (
            isExpanded ? <ChevronUp size={14} className="text-text-muted" /> : <ChevronDown size={14} className="text-text-muted" />
          ) : null}
        </div>
      </div>

      {/* ── Expanded content ── */}
      {isExpanded && (
        <div className="px-4 pb-4 space-y-3 border-t border-glass-border pt-3">
          {/* Progress bar — only if there's activity */}
          {hasProgress && (
            <GroupProgressBar
              percent={percent}
              done={done}
              total={total}
              state={isComplete}
              isOptional={isOptional}
            />
          )}

          {/* Phase list */}
          {phaseItems.length > 0 && (
            <PhaseList
              phases={phaseItems}
              maxHeight="200px"
              onSkip={onSkip}
              installing={installing}
            />
          )}

          {/* Error banner */}
          {isError && !installing && (
            <div className="px-3 py-2 rounded-lg bg-red-soft border border-red/10 text-[11px] text-red">
              <p className="font-medium">Error en una o más fases</p>
              <p className="opacity-80 mt-0.5">Puedes saltar fases opcionales o reintentar.</p>
            </div>
          )}

          {/* Children (action buttons, log viewer, etc.) */}
          {children && <div className="pt-1">{children}</div>}
        </div>
      )}

      {/* Collapsed progress pill for done state */}
      {!isExpanded && isDone && (
        <div className="px-4 pb-3">
          <div className="h-1 rounded-full bg-green/20 overflow-hidden">
            <div className="h-full rounded-full bg-green" style={{ width: '100%' }} />
          </div>
        </div>
      )}
    </div>
  );
}
