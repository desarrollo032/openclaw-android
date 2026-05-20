/**
 * installer/types.ts
 * Tipos compartidos para el sistema de instalación por grupos.
 */

export type PhaseStateLabel = 'pending' | 'running' | 'done' | 'skipped' | 'error';

export interface PhaseInfo {
  key: string;
  state: PhaseStateLabel;
  message: string;
  completed: boolean;
}

export interface GroupStatus {
  groupId: string;
  title: string;
  description: string;
  isOptional: boolean;
  isComplete: string;
  percent: number;
  done: number;
  total: number;
  phases: PhaseInfo[];
}

export interface GroupSummary {
  state: string;
  percent: number;
  done: number;
  total: number;
  isOptional: boolean;
}

export interface AllGroupsStatus {
  base?: GroupSummary;
  frameworks?: GroupSummary;
  platforms?: GroupSummary;
}

export interface InstallProgressEvent {
  phase: string;
  phaseStatus: 'start' | 'step' | 'ok' | 'skip' | 'error' | 'log';
  message: string;
  logLine: string;
}

export interface PlatformInfo {
  id: string;
  name: string;
  description?: string;
  installed: boolean;
  recommended?: boolean;
  icon?: string;
}

export interface SetupStatus {
  bootstrapInstalled?: boolean;
  platformInstalled?: string;
  onboardComplete?: boolean;
  freeSpaceMB?: number;
  requiredSpaceMB?: number;
  hasEnoughSpace?: boolean;
  alpineRootfsInstalled?: boolean;
  nodeInstalled?: boolean;
  npmInstalled?: boolean;
  openclawInstalled?: boolean;
  /** Grupo único de entorno (Alpine + Node.js + npm + pnpm) completo. */
  envReady?: boolean;
  /** El usuario eligió saltar la instalación; persiste entre sesiones. */
  installBypassed?: boolean;
  // ── Backward compat ──
  /** @deprecated Usar envReady */
  alpineReady?: boolean;
  /** @deprecated Usar envReady */
  group1Ready?: boolean;
  /** @deprecated Usar envReady */
  group2Ready?: boolean;
  /** @deprecated Usar envReady */
  frameworksReady?: boolean;
  /** @deprecated Usar envReady */
  alpineAvailable?: boolean;
  /** @deprecated Usar envReady */
  alpineSizeBytes?: number;
  /** @deprecated Usar envReady */
  alpineSource?: string;
  /** @deprecated Usar envReady */
  canDownloadRemotely?: boolean;
}
