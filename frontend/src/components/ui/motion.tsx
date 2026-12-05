import React, { useEffect, useRef, useState } from 'react';

/**
 * Hook to detect if the user has requested reduced motion in their OS/browser settings.
 */
export function useReducedMotion(): boolean {
  const [reducedMotion, setReducedMotion] = useState<boolean>(() => {
    if (typeof window === 'undefined') return false;
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mediaQuery.addEventListener('change', onChange);
    return () => mediaQuery.removeEventListener('change', onChange);
  }, []);

  return reducedMotion;
}

/**
 * Hook to trigger animations once an element scrolls into the viewport.
 */
export function useInView<T extends HTMLElement = HTMLDivElement>(
  options: {
    threshold?: number;
    rootMargin?: string;
    once?: boolean;
  } = {}
): [React.RefObject<T | null>, boolean] {
  const { threshold = 0.15, rootMargin = '0px', once = true } = options;
  const ref = useRef<T | null>(null);
  const [isInView, setIsInView] = useState(false);

  useEffect(() => {
    const el = ref.current;
    if (!el) return;

    if (typeof IntersectionObserver === 'undefined') {
      setIsInView(true);
      return;
    }

    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setIsInView(true);
          if (once) {
            observer.unobserve(el);
          }
        } else if (!once) {
          setIsInView(false);
        }
      },
      { threshold, rootMargin }
    );

    observer.observe(el);
    return () => observer.disconnect();
  }, [threshold, rootMargin, once]);

  return [ref, isInView];
}

export type AnimationVariant =
  | 'fade-up'
  | 'fade-in'
  | 'slide-left'
  | 'slide-right'
  | 'scale-subtle';

interface RevealProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode;
  variant?: AnimationVariant;
  delay?: number; // In milliseconds
  duration?: number; // In milliseconds
  className?: string;
  as?: React.ElementType;
}

/**
 * Reusable Reveal component that applies hardware-accelerated transforms
 * and opacity transitions as elements enter the viewport.
 */
export function Reveal({
  children,
  variant = 'fade-up',
  delay = 0,
  duration = 500,
  className = '',
  as: Component = 'div',
  ...props
}: RevealProps) {
  const prefersReduced = useReducedMotion();
  const [ref, inView] = useInView<HTMLDivElement>({ threshold: 0.12, once: true });

  if (prefersReduced) {
    return (
      <Component className={className} {...props}>
        {children}
      </Component>
    );
  }

  // Initial and active transition styles
  const getTransformStyles = (): React.CSSProperties => {
    const baseTransition = `opacity ${duration}ms cubic-bezier(0.16, 1, 0.3, 1) ${delay}ms, transform ${duration}ms cubic-bezier(0.16, 1, 0.3, 1) ${delay}ms`;

    if (!inView) {
      switch (variant) {
        case 'fade-up':
          return {
            opacity: 0,
            transform: 'translate3d(0, 20px, 0)',
            transition: baseTransition,
            willChange: 'opacity, transform',
          };
        case 'slide-left':
          return {
            opacity: 0,
            transform: 'translate3d(-24px, 0, 0)',
            transition: baseTransition,
            willChange: 'opacity, transform',
          };
        case 'slide-right':
          return {
            opacity: 0,
            transform: 'translate3d(24px, 0, 0)',
            transition: baseTransition,
            willChange: 'opacity, transform',
          };
        case 'scale-subtle':
          return {
            opacity: 0,
            transform: 'scale3d(0.96, 0.96, 1)',
            transition: baseTransition,
            willChange: 'opacity, transform',
          };
        case 'fade-in':
        default:
          return {
            opacity: 0,
            transform: 'translate3d(0, 0, 0)',
            transition: baseTransition,
            willChange: 'opacity',
          };
      }
    }

    return {
      opacity: 1,
      transform: 'translate3d(0, 0, 0) scale3d(1, 1, 1)',
      transition: baseTransition,
    };
  };

  return (
    <Component
      ref={ref}
      style={getTransformStyles()}
      className={className}
      {...props}
    >
      {children}
    </Component>
  );
}

/**
 * Stagger container wrapper to automatically increment child delays
 */
export function StaggerChildren({
  children,
  staggerDelay = 80,
  baseDelay = 0,
  variant = 'fade-up',
  className = '',
}: {
  children: React.ReactNode;
  staggerDelay?: number;
  baseDelay?: number;
  variant?: AnimationVariant;
  className?: string;
}) {
  const prefersReduced = useReducedMotion();
  const [ref, inView] = useInView<HTMLDivElement>({ threshold: 0.1, once: true });

  return (
    <div ref={ref} className={className}>
      {React.Children.map(children, (child, index) => {
        if (!React.isValidElement(child)) return child;
        if (prefersReduced) return child;

        const delay = baseDelay + index * staggerDelay;
        return (
          <Reveal variant={variant} delay={inView ? delay : 0} key={child.key || index}>
            {child}
          </Reveal>
        );
      })}
    </div>
  );
}
