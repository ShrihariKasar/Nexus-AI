import { Link } from 'react-router-dom';
import { BarChart3, ShieldCheck, Users, Zap } from 'lucide-react';
import { ROUTES } from '@/utils/constants';
import { KnowledgeNetworkBackground } from './KnowledgeNetworkBackground';

const FEATURES = [
  {
    icon: Zap,
    label: 'Smart RAG Search',
  },
  {
    icon: ShieldCheck,
    label: 'Secure & Scalable',
  },
  {
    icon: Users,
    label: 'Built for Teams',
  },
] as const;

export function NexusBrandPanel() {
  return (
    <aside
      className="relative flex flex-col justify-between overflow-hidden px-7 py-8 text-white sm:px-10 sm:py-10 lg:w-[52%] lg:px-11 lg:py-11"
      style={{
        background:
          'linear-gradient(145deg, #07154D 0%, #101F80 42%, #3A25B8 76%, #6738F5 100%)',
      }}
    >
      <KnowledgeNetworkBackground />

      {/* Top-left: Nexus Logo + Brand Name + Tagline + Accent line */}
      <div className="relative z-10">
        <Link to={ROUTES.HOME} className="inline-flex items-center gap-3 group">
          <img
            src="/logo.png"
            alt="Nexus Logo"
            className="h-10 w-10 rounded-xl object-contain drop-shadow-[0_4px_14px_rgba(139,69,255,0.45)] transition-transform duration-200 group-hover:scale-105"
          />
          <span className="text-[26px] font-bold tracking-tight text-white">
            Nexus
          </span>
        </Link>

        <p className="mt-2.5 text-sm font-medium tracking-wide text-slate-200/90">
          Connect Knowledge. Know Better.
        </p>

        {/* Small blue-violet accent line */}
        <div
          className="mt-3.5 h-[2.5px] w-16 rounded-full"
          style={{
            background: 'linear-gradient(90deg, #3B82F6 0%, #8B45FF 100%)',
            boxShadow: '0 0 12px rgba(96, 165, 250, 0.75)',
          }}
        />
      </div>

      {/* Middle: Main Heading + Supporting Text + 3 Feature Points */}
      <div className="relative z-10 my-8 lg:my-0">
        <h1 className="text-3xl font-extrabold leading-[1.15] tracking-tight text-white sm:text-[34px] xl:text-[38px]">
          Your AI-Powered
          <span className="block bg-gradient-to-r from-[#C4B5FD] via-[#A78BFA] to-[#93C5FD] bg-clip-text text-transparent">
            Knowledge Hub
          </span>
        </h1>

        <p className="mt-4 max-w-[330px] text-[15px] leading-relaxed text-slate-200/90">
          Organize, search and discover information with the power of AI.
        </p>

        <ul className="mt-7 space-y-3.5">
          {FEATURES.map(({ icon: Icon, label }) => (
            <li key={label} className="flex items-center gap-3.5">
              <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-[#8B45FF]/70 to-[#6738F5]/70 ring-1 ring-white/20 shadow-[0_0_16px_rgba(139,69,255,0.4)]">
                <Icon className="h-4 w-4 text-white" />
              </span>
              <span className="text-[14.5px] font-medium text-white/95">
                {label}
              </span>
            </li>
          ))}
        </ul>
      </div>

      {/* Bottom-left: Floating Information Card */}
      <div className="relative z-10">
        <div className="nexus-auth-float inline-flex items-center gap-3.5 rounded-2xl border border-white/15 bg-white/[0.08] px-4 py-3 backdrop-blur-md shadow-[0_8px_28px_rgba(7,21,77,0.35)]">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-white/15 text-[#C4B5FD]">
            <BarChart3 className="h-4 w-4" />
          </div>
          <div className="text-xs leading-snug">
            <p className="font-semibold text-white">Smarter Knowledge.</p>
            <p className="text-slate-200/85">Greater Possibilities.</p>
          </div>
        </div>
      </div>
    </aside>
  );
}
