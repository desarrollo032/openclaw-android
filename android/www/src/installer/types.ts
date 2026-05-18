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
  alpineReady?: boolean;
  alpineAvailable?: boolean;
  alpineSizeBytes?: number;
  alpineSource?: string;
  canDownloadRemotely?: boolean;
  onboardComplete?: boolean;
  freeSpaceMB?: number;
  requiredSpaceMB?: number;
  hasEnoughSpace?: boolean;
  /** @deprecated Use granular fields */
  alpineRootfsInstalled?: boolean;
  nodeInstalled?: boolean;
  npmInstalled?: boolean;
  openclawInstalled?: boolean;
  /** Grupo 1 (Alpine + dependencias base) completo. */
  group1Ready?: boolean;
  /** Grupo 2 (Node + npm + pnpm) completo. */
  group2Ready?: boolean;
  /** G1+G2 completos. Alias semántico. */
  frameworksReady?: boolean;
  /** El usuario eligió saltar la instalación; persiste entre sesiones. */
  installBypassed?: boolean;
}
