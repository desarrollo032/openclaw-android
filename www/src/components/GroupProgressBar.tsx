/**
 * GroupProgressBar
 * Barra de progreso con etiquetas de grupo, porcentaje y estado visual.
 * Estados válidos: PENDING | IN_PROGRESS | COMPLETE | ERROR
 */

interface GroupProgressBarProps {
  percent: number;
  done: number;
  total: number;
  state?: string;
  isOptional?: boolean;
  size?: 'sm' | 'md';
  className?: string;
}

const STATE_COLORS: Record<string, string> = {
  COMPLETE: 'bg-green',
  IN_PROGRESS: 'bg-accent',
  PARTIAL: 'bg-accent-light',
  PENDING: 'bg-text-dim',
  ERROR: 'bg-red',
};

const STATE_LABELS: Record<string, string> = {
  COMPLETE: 'Completado',
  IN_PROGRESS: 'Instalando...',
  PARTIAL: 'Progreso parcial',
  PENDING: 'Pendiente',
  ERROR: 'Error',
};

export function GroupProgressBar({
  percent,
  done,
  total,
  state = 'PENDING',
  isOptional,
  size = 'sm',
  className = '',
}: GroupProgressBarProps) {
  const barColor = STATE_COLORS[state] ?? 'bg-text-dim';
  const height = size === 'sm' ? 'h-1.5' : 'h-2.5';
  const label = state === 'PENDING' && isOptional ? 'Opcional' : (STATE_LABELS[state] ?? state);

  return (
    <div className={`space-y-1 ${className}`}>
      <div className="flex items-center justify-between text-[10px]">
        <span className="text-text-muted">
          {label}{' · '}{done}/{total}
        </span>
        <span className="text-text-muted">{percent}%</span>
      </div>
      <div className={`w-full ${height} rounded-full bg-glass-bg overflow-hidden`}>
        <div
          className={`${height} rounded-full transition-all duration-500 ease-out ${barColor}`}
          style={{ width: `${Math.max(percent > 0 ? 2 : 0, percent)}%` }}
        />
      </div>
    </div>
  );
}
