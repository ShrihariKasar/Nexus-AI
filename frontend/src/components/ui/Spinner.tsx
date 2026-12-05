import { ButtonLoader } from './loaders/ButtonLoader';

type SpinnerSize = 'sm' | 'md' | 'lg';

interface SpinnerProps {
  size?: SpinnerSize;
  className?: string;
  label?: string;
}

/**
 * Signature Nexus Spinner (ButtonLoader)
 * Compact animated N symbol replacing generic spinning circles across all buttons and inputs.
 */
export function Spinner({ size = 'md', className, label }: SpinnerProps) {
  return <ButtonLoader size={size} className={className} label={label} />;
}
