import {
  KeyRound,
  ShieldCheck,
  EyeOff,
  Database,
  FileCheck2,
  Users2,
} from 'lucide-react';
import { Reveal } from '@/components/ui/motion';

const securityFeatures = [
  {
    icon: KeyRound,
    title: 'Stateless Authentication',
    description:
      'JWT token-based authentication with automated session refresh handling, encrypted credential hashing, and immediate invalidation on logout.',
  },
  {
    icon: ShieldCheck,
    title: 'Role-Based Access Control',
    description:
      'Granular roles (Owner, Admin, Member) prevent unauthorized members from editing knowledge bases, inviting users, or altering workspace settings.',
  },
  {
    icon: EyeOff,
    title: 'Strict Workspace Isolation',
    description:
      'Every workspace operates in a segregated tenant boundary. Search queries and document indexing are strictly scoped to the active workspace.',
  },
  {
    icon: Database,
    title: 'Protected Document Storage',
    description:
      'Uploaded files (PDF, DOCX, TXT) are kept in secure object storage with strict access controls and integrity verification.',
  },
  {
    icon: FileCheck2,
    title: 'Source Attribution & Traceability',
    description:
      'Every AI response cites specific document pages and excerpts, enabling complete verification and eliminating fabricated answers.',
  },
  {
    icon: Users2,
    title: 'Organizational Permissions',
    description:
      'Workspace administrators can invite collaborators, assign roles, and revoke member access at any time with immediate effect.',
  },
];

export default function SecuritySection() {
  return (
    <section id="security" className="py-24 md:py-32 bg-light-elevated/40 dark:bg-dark-elevated/20 border-t border-light-border dark:border-dark-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="text-xs font-semibold text-primary uppercase tracking-wider mb-3">
              Security & Governance
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              Security Designed at Every Boundary
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              Enterprise knowledge requires verifiable data protection, transparent boundaries, and clear permission governance.
            </p>
          </div>
        </Reveal>

        {/* 6 Grid Cards */}
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
          {securityFeatures.map((item, idx) => {
            const Icon = item.icon;
            return (
              <Reveal key={item.title} variant="fade-up" delay={idx * 80} className="h-full">
                <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                  <div>
                    <div className="h-10 w-10 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border text-primary flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-primary/10 transition-transform duration-300">
                      <Icon className="h-5 w-5" />
                    </div>
                    <h3 className="text-lg font-bold text-light-text dark:text-dark-text mb-2.5 group-hover:text-primary transition-colors">
                      {item.title}
                    </h3>
                    <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                      {item.description}
                    </p>
                  </div>
                </div>
              </Reveal>
            );
          })}
        </div>
      </div>
    </section>
  );
}
