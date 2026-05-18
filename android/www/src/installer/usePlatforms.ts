/**
 * installer/usePlatforms.ts
 * Hook para gestionar plataformas instalables (Grupo 3).
 */

import { useState, useCallback, useEffect } from 'react';
import { bridge } from '../lib/bridge';
import type { PlatformInfo } from './types';

const DEFAULT_PLATFORMS: PlatformInfo[] = [
  {
    id: 'openclaw',
    name: 'OpenClaw Core',
    description: 'Asistente de IA local con chat, terminal y agentes',
    installed: false,
    recommended: true,
  },
];

/**
 * Hook para gestionar plataformas del Grupo 3.
 * Se conecta al bridge para obtener plataformas disponibles y ejecutar instalaciones.
 */
export function usePlatforms() {
  const [platforms, setPlatforms] = useState<PlatformInfo[]>(DEFAULT_PLATFORMS);
  const [installing, setInstalling] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(() => {
    if (!bridge.isAvailable()) return;
    try {
      const raw = bridge.callJson<{ platforms?: PlatformInfo[] }>('getAvailablePlatforms');
      if (raw?.platforms && raw.platforms.length > 0) {
        setPlatforms(prev => {
          const merged = new Map<string, PlatformInfo>();
          for (const p of raw.platforms!) merged.set(p.id, p);
          // Preserve local install state for platforms not yet confirmed
          for (const p of prev) {
            if (!merged.has(p.id)) merged.set(p.id, p);
          }
          return Array.from(merged.values());
        });
      }
    } catch {
      // Bridge not available, use defaults
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const install = useCallback((id: string) => {
    if (!bridge.isAvailable() || installing) return;
    setInstalling(id);
    setError(null);
    try {
      bridge.call('installPlatform', id);
      // Optimistic update
      setPlatforms(prev => prev.map(p => p.id === id ? { ...p, installed: true } : p));
    } catch (e) {
      setError(`Error al instalar ${id}: ${(e as Error).message}`);
    }
    setInstalling(null);
  }, [installing]);

  const skipAll = useCallback(() => {
    setPlatforms(prev => prev.map(p => ({ ...p, installed: false })));
  }, []);

  return {
    platforms,
    installing,
    error,
    install,
    skipAll,
    refresh,
    allInstalled: platforms.length > 0 && platforms.every(p => p.installed),
    anyInstalled: platforms.some(p => p.installed),
  };
}
