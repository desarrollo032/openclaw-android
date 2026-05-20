/**
 * LogViewer
 * Visor de logs en vivo tipo terminal, con auto-scroll y número máximo de líneas.
 * Optimizado: Se suscribe directamente a los eventos de progreso y actualiza el DOM
 * de forma imperativa para evitar renders masivos en React.
 */

import { useEffect, useRef, useImperativeHandle, forwardRef } from 'react';
import { bridge } from '../lib/bridge';

interface LogViewerProps {
  maxHeight?: string;
  placeholder?: string;
  className?: string;
}

export interface LogViewerRef {
  clear(): void;
}

export const LogViewer = forwardRef<LogViewerRef, LogViewerProps>(({
  maxHeight = '140px',
  placeholder = 'Esperando salida del instalador…',
  className = '',
}, ref) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const endRef = useRef<HTMLDivElement | null>(null);
  const placeholderRef = useRef<HTMLDivElement | null>(null);

  const clear = () => {
    if (containerRef.current) {
      // Remover todas las líneas de log excepto el placeholder y el endRef
      const children = Array.from(containerRef.current.children);
      children.forEach((child) => {
        if (child !== placeholderRef.current && child !== endRef.current) {
          child.remove();
        }
      });
      if (placeholderRef.current) {
        placeholderRef.current.style.display = 'block';
      }
    }
  };

  useImperativeHandle(ref, () => ({
    clear,
  }));

  useEffect(() => {
    // Suscribirse a los eventos de progreso de instalación
    const handleProgress = (data: unknown) => {
      const e = data as { logLine?: string; message?: string };
      const line = e.logLine || e.message || '';
      if (!line || !containerRef.current) return;

      // Ocultar placeholder si está visible
      if (placeholderRef.current) {
        placeholderRef.current.style.display = 'none';
      }

      // Crear nuevo nodo para la línea de log
      const div = document.createElement('div');
      div.className = 'break-all whitespace-pre-wrap';
      div.innerText = line;

      // Insertar antes del endRef
      if (endRef.current) {
        containerRef.current.insertBefore(div, endRef.current);
      } else {
        containerRef.current.appendChild(div);
      }

      // Limitar a las últimas 100 líneas en el DOM
      const MAX_LINES = 100;
      const children = Array.from(containerRef.current.children);
      const logDivs = children.filter(
        child => child !== placeholderRef.current && child !== endRef.current
      );

      if (logDivs.length > MAX_LINES) {
        const toRemove = logDivs.length - MAX_LINES;
        for (let i = 0; i < toRemove; i++) {
          logDivs[i].remove();
        }
      }

      // Auto-scroll
      endRef.current?.scrollIntoView({ block: 'end', behavior: 'smooth' });
    };

    const handler = bridge.on('onInstallProgress', handleProgress);

    return () => {
      bridge.off('onInstallProgress', handler);
    };
  }, []);

  return (
    <div
      ref={containerRef}
      className={`rounded-xl bg-black/40 border border-glass-border p-2 overflow-y-auto font-mono text-[10px] text-text-muted leading-tight ${className}`}
      style={{ maxHeight }}
    >
      <div ref={placeholderRef} className="text-text-dim italic">
        {placeholder}
      </div>
      <div ref={endRef} />
    </div>
  );
});

LogViewer.displayName = 'LogViewer';
