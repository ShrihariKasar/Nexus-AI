import { GraduationCap, Laptop, Rocket, Building2, Stethoscope, ArrowRight } from 'lucide-react';
import { Link } from 'react-router-dom';
import { ROUTES } from '@/utils/constants';
import { Reveal } from '@/components/ui/motion';

const industries = [
  {
    icon: GraduationCap,
    title: 'Education & Academia',
    audience: 'Universities, research faculties, and academic institutions',
    example: 'Indexing 2,000+ research papers, theses, and course syllabi',
    description:
      'Enable students and faculty to query complex academic literature and historical course materials. Nexus returns precise passages with exact page citations, accelerating literature reviews and student research.',
  },
  {
    icon: Laptop,
    title: 'IT & Software Companies',
    audience: 'Engineering teams, DevOps leads, and technical product managers',
    example: 'Centralizing architectural decision records (ADRs), API specs, and runbooks',
    description:
      'Eliminate on-call friction. When production incidents occur, engineers can ask natural language questions against deployment handbooks and system documentation to locate recovery commands in seconds.',
  },
  {
    icon: Rocket,
    title: 'Startups & Fast-Growing Teams',
    audience: 'Founders, early product teams, and scaling operations',
    example: 'Onboarding new hires across rapidly evolving product handbooks and meeting notes',
    description:
      'Prevent tribal knowledge loss as your company scales. Consolidate product specifications, customer feedback logs, and internal guidelines so new team members can self-serve answers from day one.',
  },
  {
    icon: Building2,
    title: 'Enterprise Operations',
    audience: 'Corporate operations, HR leadership, and compliance officers',
    example: 'Segregating HR policies, procurement contracts, and vendor terms across departments',
    description:
      'Enforce departmental data boundaries with isolated workspaces and role-based permissions. Staff can query company benefits and travel policies without risking exposure of sensitive corporate legal drafts.',
  },
  {
    icon: Stethoscope,
    title: 'Healthcare & Clinical Operations',
    audience: 'Medical administration, hospital operations, and healthcare teams',
    example: 'Organizing clinical protocol handbooks, administrative guides, and operational standards',
    description:
      'Provide healthcare administrative teams with immediate lookup across institutional operating procedures, equipment manuals, and administrative compliance manuals.',
    disclaimer: 'Nexus is an enterprise knowledge management tool for institutional procedures; it does not provide medical advice or clinical diagnostic decisions.',
  },
];

export default function SolutionsSection() {
  return (
    <section id="solutions" className="py-24 md:py-32 bg-light-bg dark:bg-dark-bg border-t border-light-border dark:border-dark-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="text-xs font-semibold text-primary uppercase tracking-wider mb-3">
              Tailored Solutions
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              Tailored For Modern Workforces
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              Practical knowledge management built for the specific operational demands of your organization.
            </p>
          </div>
        </Reveal>

        {/* Industry Cards Grid */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8">
          {/* First 2 items (larger cards, 6 cols each) */}
          {industries.slice(0, 2).map((item, idx) => {
            const Icon = item.icon;
            return (
              <div key={item.title} className="lg:col-span-6">
                <Reveal variant="fade-up" delay={idx * 100} className="h-full">
                  <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                    <div>
                      <div className="flex items-center justify-between mb-6">
                        <div className="h-10 w-10 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border text-primary flex items-center justify-center group-hover:scale-105 group-hover:bg-primary/10 transition-transform duration-300">
                          <Icon className="h-5 w-5" />
                        </div>
                        <span className="text-xs text-light-muted dark:text-dark-muted font-medium">
                          {item.audience}
                        </span>
                      </div>

                      <h3 className="text-xl font-bold text-light-text dark:text-dark-text mb-2 group-hover:text-primary transition-colors">
                        {item.title}
                      </h3>
                      <div className="text-xs font-medium text-primary mb-4">
                        Common Use Case: {item.example}
                      </div>
                      <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed mb-6">
                        {item.description}
                      </p>
                    </div>

                    <div className="pt-4 border-t border-light-border dark:border-dark-border">
                      <Link
                        to={ROUTES.REGISTER}
                        className="inline-flex items-center text-xs font-semibold text-primary hover:text-primary-hover active:scale-[0.98] transition-all"
                      >
                        Explore for {item.title.split('&')[0].trim()}{' '}
                        <ArrowRight className="h-3.5 w-3.5 ml-1 group-hover:translate-x-0.5 transition-transform" />
                      </Link>
                    </div>
                  </div>
                </Reveal>
              </div>
            );
          })}

          {/* Remaining 3 items (4 cols each) */}
          {industries.slice(2).map((item, idx) => {
            const Icon = item.icon;
            return (
              <div key={item.title} className="lg:col-span-4">
                <Reveal variant="fade-up" delay={150 + idx * 80} className="h-full">
                  <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                    <div>
                      <div className="h-10 w-10 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border text-primary flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-primary/10 transition-transform duration-300">
                        <Icon className="h-5 w-5" />
                      </div>

                      <h3 className="text-lg font-bold text-light-text dark:text-dark-text mb-2 group-hover:text-primary transition-colors">
                        {item.title}
                      </h3>
                      <div className="text-xs font-medium text-primary mb-3">
                        Use Case: {item.example}
                      </div>
                      <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed mb-4">
                        {item.description}
                      </p>
                    </div>

                    {item.disclaimer && (
                      <div className="mt-4 pt-3 border-t border-light-border dark:border-dark-border text-[11px] leading-tight text-light-muted dark:text-dark-muted italic">
                        {item.disclaimer}
                      </div>
                    )}
                  </div>
                </Reveal>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
