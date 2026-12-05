import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { useReducedMotion } from '@/components/ui/motion';

/**
 * Top Page Navigation Progress Loader
 * Displays a sleek, non-intrusive branded gradient bar across the top of the viewport
 * during navigation state changes.
 */
export function NexusPageProgress() {
  const location = useLocation();
  const prefersReduced = useReducedMotion();
  const [navigating, setNavigating] = useState(false);

  useEffect(() => {
    if (prefersReduced) return;
    setNavigating(true);
    const timer = setTimeout(() => {
      setNavigating(false);
    }, 450);

    return () => clearTimeout(timer);
  }, [location.pathname, prefersReduced]);

  if (!navigating || prefersReduced) return null;

  return (
    <div
      role="progressbar"
      aria-label="Page loading"
      className="fixed top-0 left-0 right-0 z-[100] h-[2.5px] overflow-hidden bg-transparent pointer-events-none"
    >
      <div className="h-full w-full bg-gradient-to-r from-primary via-secondary to-accent nexus-progress-bar shadow-[0_0_8px_rgba(129,140,248,0.8)]" />
    </div>
  );
}
