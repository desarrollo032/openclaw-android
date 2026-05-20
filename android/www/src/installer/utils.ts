/**
 * installer/utils.ts
 * Utilidades compartidas para el sistema de instalación.
 */

import type { PhaseInfo } from './types';

export interface GroupState {
  isComplete: string; // PENDING | IN_PROGRESS | COMPLETE | ERROR
  percent: number;
  done: number;
  total: number;
}

/**
 * Calcula el estado agregado de un grupo a partir de sus fases.
 * Algoritmo:
 *   - Si hay error → ERROR
 *   - Si todas están done/skipped → COMPLETE
 *   - Si hay running o alguna completada → IN_PROGRESS
 *   - Si no hay actividad → PENDING
 */
export function computeGroupState(phases: PhaseInfo[]): GroupState {
  const total = phases.length;
  if (total === 0) {
    return { isComplete: 'PENDING', percent: 0, done: 0, total: 0 };
  }

  const done = phases.filter(p => p.state === 'done' || p.state === 'skipped').length;
  const hasError = phases.some(p => p.state === 'error');
  const hasRunning = phases.some(p => p.state === 'running');
  const percent = Math.round((done / total) * 100);

  let isComplete = 'PENDING';
  if (hasError) {
    isComplete = 'ERROR';
  } else if (done === total) {
    isComplete = 'COMPLETE';
  } else if (hasRunning || done > 0) {
    isComplete = 'IN_PROGRESS';
  }

  return { isComplete, percent, done, total };
}

/**
 * Convierte un array de keys de fases y un mapa de estado en PhaseInfo[].
 * Las fases sin estado se marcan como 'pending'.
 */
export function buildPhaseList(
  keys: string[],
  phaseStatus: Record<string, PhaseInfo>,
): PhaseInfo[] {
  return keys.map(key =>
    phaseStatus[key] ?? { key, state: 'pending' as const, message: '', completed: false },
  );
}
