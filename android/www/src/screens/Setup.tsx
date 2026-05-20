/**
 * Setup — Wizard de instalación en 2 pasos.
 *
 * Paso 0 → EnvironmentInstallCard (autónomo)
 * Paso 1 → InstallCompleteStep
 */

import { useState, useCallback } from 'react';
import { bridge } from '../lib/bridge';
import { Shield, Check } from 'lucide-react';
import { EnvironmentInstallCard } from '../components/EnvironmentInstallCard';
import { InstallCompleteStep } from '../components/InstallCompleteStep';

interface Props {
  onComplete: () => void;
}

const STEPS = [
  { key: 'install', label: 'Instalación', icon: Shield },
  { key: 'done', label: 'Listo', icon: Check },
];

export function Setup({ onComplete }: Props) {
  const [stepIdx, setStepIdx] = useState(() => {
    if (!bridge.isAvailable()) return 0;
    const s = bridge.callJson<{ envReady?: boolean; bootstrapInstalled?: boolean }>('getSetupStatus');
    if (s?.envReady || s?.bootstrapInstalled) return 1;
    return 0;
  });

  const [animKey, setAnimKey] = useState(0);
  const nextAnim = () => setAnimKey(k => k + 1);
  const current = STEPS[stepIdx];

  const handleEnvComplete = useCallback(() => {
    setStepIdx(1);
    nextAnim();
    // Auto-redirect after completion animation
    setTimeout(() => onComplete(), 1500);
  }, [onComplete]);

  return (
    <div className="min-h-screen bg-bg flex flex-col items-center justify-center p-4 pb-safe">
      <div className="w-full max-w-md mx-auto animate-fade-in" key={animKey}>
        {/* ── Header ── */}
        <div className="text-center mb-6">
          <div className="relative w-14 h-14 mx-auto mb-3">
            <div className="absolute inset-0 rounded-2xl bg-accent-soft animate-breathe" />
            <div className="absolute inset-0 rounded-2xl flex items-center justify-center">
              <Shield size={28} className="text-accent" />
            </div>
          </div>
          <h1 className="text-lg font-bold text-text-primary tracking-tight">OpenClaw</h1>
          <p className="text-[12px] text-text-muted mt-0.5">Instalación del sistema</p>
        </div>

        {/* ── Step dots ── */}
        <div className="flex items-center justify-center gap-3 mb-6">
          {STEPS.map((s, i) => (
            <div key={s.key} className="flex items-center gap-3">
              <div
                className={`step-dot ${
                  i <= stepIdx ? (i < stepIdx ? 'done' : 'active') : ''
                }`}
              />
              {i < STEPS.length - 1 && (
                <div
                  className={`w-8 h-[2px] rounded-full ${
                    i < stepIdx ? 'bg-accent-light' : 'bg-glass-bg'
                  }`}
                />
              )}
            </div>
          ))}
        </div>

        {/* ── Step content ── */}
        <div className="card p-5 space-y-4">
          {/* Step header */}
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-accent-soft flex items-center justify-center shrink-0">
              <current.icon size={20} className="text-accent" />
            </div>
            <div>
              <h2 className="text-sm font-bold text-text-primary">{current.label}</h2>
              <p className="text-[11px] text-text-muted mt-0.5">
                {stepIdx === 0 && 'Alpine Linux · Node 24 · npm · pnpm'}
                {stepIdx === 1 && '¡Entorno listo!'}
              </p>
            </div>
          </div>

          {/* Step 0: Installation */}
          {stepIdx === 0 && (
            <EnvironmentInstallCard onComplete={handleEnvComplete} />
          )}

          {/* Step 1: Done */}
          {stepIdx === 1 && (
            <InstallCompleteStep onComplete={onComplete} autoRedirectMs={1500} />
          )}
        </div>
      </div>
    </div>
  );
}
