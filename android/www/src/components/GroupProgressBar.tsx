/**
 * GroupProgressBar
 * Barra de progreso con etiquetas de grupo, porcentaje y estado visual.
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
  COMPLETED: 'bg-green',
  RUNNING: 'bg-accent',
  PARTIAL: 'bg-accent-light',
  PENDING: 'bg-text-dim',
  ERROR: 'bg-red',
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

  return (
    <div className={`space-y-1 ${className}`}>
      <div className="flex items-center justify-between text-[10px]">
        <span className="text-text-muted">
          {state === 'COMPLETED' && 'Completado'}
          {state === 'RUNNING' && 'Instalando...'}
          {state === 'PARTIAL' && 'Progreso parcial'}
          {state === 'PENDING' && (isOptional ? 'Opcional' : 'Pendiente')}
          {state === 'ERROR' && 'Error'}
          {' · '}
          {done}/{total}
        </span>
        <span className="text-text-muted">{percent}%</span>
      </div>
      <div className={`w-full ${height} rounded-full bg-glass-bg overflow-hidden`}>
        <div
          className={`${height} rounded-full transition-all duration-500 ease-out ${barColor}`}
          style={{ width: `${Math.max(2, percent)}%` }}
        />
      </div>
    </div>
  );
}
