import { Link } from 'react-router-dom';
import { Check } from 'lucide-react';
import { PLAN_LIMITS, ROUTES } from '@/utils/constants';
import { Reveal } from '@/components/ui/motion';

function formatBytes(bytes: number): string {
  if (bytes >= 1_073_741_824) return `${(bytes / 1_073_741_824).toFixed(0)} GB`;
  if (bytes >= 1_048_576) return `${(bytes / 1_048_576).toFixed(0)} MB`;
  return `${bytes} B`;
}

const tiers = [
  {
    name: 'Free Starter',
    price: '$0',
    period: '/ month',
    desc: 'For individual professionals evaluating document search and AI synthesis.',
    highlight: false,
    cta: 'Get Started Free',
    href: ROUTES.REGISTER,
    features: [
      `${PLAN_LIMITS.FREE.workspaces} Workspace`,
      `Up to ${PLAN_LIMITS.FREE.documents} Documents`,
      `${formatBytes(PLAN_LIMITS.FREE.storageBytes)} Document Storage`,
      `${PLAN_LIMITS.FREE.queries.toLocaleString()} AI Queries / month`,
      'Semantic Search with Citations',
      'PDF, DOCX & TXT File Support',
      'Standard Processing Queue',
    ],
  },
  {
    name: 'Professional',
    price: '$49',
    period: '/ month',
    desc: 'For growing teams and departments managing shared operational repositories.',
    highlight: true,
    badge: 'Recommended',
    cta: 'Start Professional Trial',
    href: ROUTES.REGISTER,
    features: [
      `${PLAN_LIMITS.PRO.workspaces} Workspaces`,
      `Up to ${PLAN_LIMITS.PRO.documents} Documents`,
      `${formatBytes(PLAN_LIMITS.PRO.storageBytes)} Document Storage`,
      `${PLAN_LIMITS.PRO.queries.toLocaleString()} AI Queries / month`,
      'Real-Time Streaming Chat',
      'Role-Based Access Control',
      'Usage Analytics & Monitoring',
      'Priority Processing Queue',
    ],
  },
  {
    name: 'Enterprise',
    price: 'Custom',
    period: '',
    desc: 'For organizations requiring large-scale document volumes, SLAs, and dedicated setups.',
    highlight: false,
    cta: 'Contact Sales',
    href: ROUTES.REGISTER,
    features: [
      `${PLAN_LIMITS.ENTERPRISE.workspaces} Workspaces`,
      `Up to ${PLAN_LIMITS.ENTERPRISE.documents.toLocaleString()} Documents`,
      `${formatBytes(PLAN_LIMITS.ENTERPRISE.storageBytes)} Document Storage`,
      `${PLAN_LIMITS.ENTERPRISE.queries.toLocaleString()} AI Queries / month`,
      'Dedicated Instance Deployment',
      'Custom Access & Role Boundaries',
      'Dedicated Account Support',
      'Custom Retention & SLA Governance',
    ],
  },
];

export default function PricingSection() {
  return (
    <section id="pricing" className="py-24 md:py-32 bg-light-bg dark:bg-dark-bg border-t border-light-border dark:border-dark-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="text-xs font-semibold text-primary uppercase tracking-wider mb-3">
              Predictable Pricing
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              Plans Built for Sustainable Growth
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              Transparent resource limits based on your active document volume and query capacity.
            </p>
          </div>
        </Reveal>

        {/* 3 Pricing Cards */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-8 items-stretch max-w-6xl mx-auto">
          {tiers.map((tier, idx) => (
            <Reveal key={tier.name} variant="fade-up" delay={idx * 100} className="h-full">
              <div
                className={`rounded-2xl p-8 flex flex-col justify-between border transition-all duration-300 h-full hover:-translate-y-1 ${
                  tier.highlight
                    ? 'border-primary ring-1 ring-primary/40 bg-light-card dark:bg-dark-card shadow-md hover:shadow-elevated relative'
                    : 'border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-card hover:shadow-elevated hover:border-primary/40'
                }`}
              >
                <div>
                  <div className="flex items-center justify-between mb-4">
                    <h3 className="text-xl font-bold text-light-text dark:text-dark-text">
                      {tier.name}
                    </h3>
                    {tier.badge && (
                      <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-primary/10 text-primary border border-primary/20">
                        {tier.badge}
                      </span>
                    )}
                  </div>

                  <div className="flex items-baseline gap-1 mb-4">
                    <span className="text-4xl font-extrabold text-light-text dark:text-dark-text tracking-tight">
                      {tier.price}
                    </span>
                    {tier.period && (
                      <span className="text-sm font-medium text-light-muted dark:text-dark-muted">
                        {tier.period}
                      </span>
                    )}
                  </div>

                  <p className="text-xs text-light-muted dark:text-dark-muted mb-6 leading-relaxed">
                    {tier.desc}
                  </p>

                  <div className="h-px bg-light-border dark:border-dark-border mb-6" />

                  <ul className="space-y-3 mb-8">
                    {tier.features.map((feat) => (
                      <li key={feat} className="flex items-center gap-2.5 text-xs sm:text-sm text-light-text dark:text-dark-text">
                        <Check className="h-4 w-4 text-primary shrink-0" />
                        <span>{feat}</span>
                      </li>
                    ))}
                  </ul>
                </div>

                <div>
                  <Link
                    to={tier.href}
                    className={`w-full py-2.5 px-4 rounded-lg font-semibold text-center text-sm block transition-all active:scale-[0.98] focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 ${
                      tier.highlight
                        ? 'bg-primary text-white hover:bg-primary-hover shadow-sm'
                        : 'border border-light-border dark:border-dark-border text-light-text dark:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                    }`}
                  >
                    {tier.cta}
                  </Link>
                </div>
              </div>
            </Reveal>
          ))}
        </div>

        <p className="text-center mt-10 text-xs text-light-muted dark:text-dark-muted">
          Quotas are configurable per workspace. Contact sales for enterprise custom limits and procurement contracts.
        </p>
      </div>
    </section>
  );
}
