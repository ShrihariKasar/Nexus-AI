import { useState, useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Database,
  FileText,
  Search,
  CheckCircle2,
  ChevronDown,
  Sparkles,
  Send,
  ExternalLink,
  RotateCcw,
} from 'lucide-react';
import { ROUTES } from '@/utils/constants';
import { Reveal, useReducedMotion } from '@/components/ui/motion';

interface ProductScenario {
  id: string;
  name: string;
  kbName: string;
  userQuery: string;
  answerSummary: string;
  citations: Array<{
    fileName: string;
    section: string;
    page: string;
  }>;
}

const scenarios: ProductScenario[] = [
  {
    id: 'governance',
    name: 'Compliance & Governance',
    kbName: 'Legal & InfoSec Knowledge Base',
    userQuery: 'What are our data retention requirements for customer activity logs?',
    answerSummary:
      'Customer audit logs must be preserved for a minimum of 365 days in encrypted cold storage. After 12 months, automated purging schedules execute unless an active legal hold flag is associated with the tenant account.',
    citations: [
      { fileName: 'Data_Retention_Policy_v4.pdf', section: 'Section 4.1: Log Lifecycle', page: 'p. 18' },
      { fileName: 'Tenant_Security_Addendum.docx', section: 'Appendix B: Cold Archival', page: 'p. 7' },
    ],
  },
  {
    id: 'operations',
    name: 'Engineering Runbooks',
    kbName: 'DevOps & Infrastructure KB',
    userQuery: 'What is the rollback procedure if a migration fails during deployment?',
    answerSummary:
      'Immediately execute the down-migration script using Flyway schema version rollback. If the schema lock is maintained, notify the on-call release lead and restore the database snapshot taken prior to deployment window initiation.',
    citations: [
      { fileName: 'Production_Deployment_Runbook.pdf', section: 'Chapter 8: Emergency Rollback', page: 'p. 32' },
      { fileName: 'Database_Snapshot_Standard.txt', section: 'Section 2: Point-in-Time Recovery', page: 'p. 3' },
    ],
  },
  {
    id: 'people-ops',
    name: 'People Operations',
    kbName: 'HR & Employee Benefits KB',
    userQuery: 'What is the parental leave duration and how do employees submit the request?',
    answerSummary:
      'Eligible full-time employees receive up to 16 weeks of 100% paid parental leave. Requests must be submitted via the People Portal at least 30 days prior to the planned start date to ensure coverage scheduling.',
    citations: [
      { fileName: 'Employee_Handbook_2026.pdf', section: 'Section 6.3: Family & Medical Leave', page: 'p. 42' },
      { fileName: 'Parental_Benefits_Summary.docx', section: 'Guidelines: Benefit Enrollment', page: 'p. 4' },
    ],
  },
];

type SimulationStep = 'thinking' | 'response' | 'citations' | 'highlighted' | 'settled';

export default function HeroSection() {
  const [activeScenario, setActiveScenario] = useState<ProductScenario>(scenarios[0]);
  const prefersReduced = useReducedMotion();
  const [simulationStep, setSimulationStep] = useState<SimulationStep>(
    prefersReduced ? 'settled' : 'thinking'
  );
  const timerRef = useRef<ReturnType<typeof setTimeout>[]>([]);

  // Function to run the 5-step sequence smoothly
  const runSequence = () => {
    // Clear any previous timers
    timerRef.current.forEach(clearTimeout);
    timerRef.current = [];

    if (prefersReduced) {
      setSimulationStep('settled');
      return;
    }

    setSimulationStep('thinking');

    // Step 2: reveal AI response after 900ms
    const t1 = setTimeout(() => {
      setSimulationStep('response');
    }, 900);

    // Step 3: reveal citations after 1800ms
    const t2 = setTimeout(() => {
      setSimulationStep('citations');
    }, 1800);

    // Step 4: highlight citations briefly after 2400ms
    const t3 = setTimeout(() => {
      setSimulationStep('highlighted');
    }, 2400);

    // Step 5: calm settled state after 3600ms
    const t4 = setTimeout(() => {
      setSimulationStep('settled');
    }, 3600);

    timerRef.current = [t1, t2, t3, t4];
  };

  useEffect(() => {
    runSequence();
    return () => {
      timerRef.current.forEach(clearTimeout);
    };
  }, [activeScenario.id, prefersReduced]);

  return (
    <section className="relative pt-20 pb-24 md:pt-28 md:pb-32 bg-light-bg dark:bg-dark-bg subtle-grid overflow-hidden">
      {/* Ambient background lighting movement */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute top-10 left-1/2 -translate-x-1/2 w-[700px] h-[400px] -z-10 overflow-hidden"
      >
        <div className="absolute top-0 left-1/4 w-[380px] h-[320px] rounded-full bg-primary/15 dark:bg-primary/20 blur-[90px] ambient-glow-primary" />
        <div className="absolute top-12 right-1/4 w-[340px] h-[300px] rounded-full bg-secondary/15 dark:bg-secondary/20 blur-[85px] ambient-glow-secondary" />
      </div>

      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Editorial Heading & Subheading */}
        <div className="max-w-3xl mx-auto text-center mb-12 sm:mb-16">
          <Reveal variant="fade-up" delay={50}>
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-md border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card text-xs font-medium text-light-muted dark:text-dark-muted mb-6 shadow-card">
              <span className="h-2 w-2 rounded-full bg-primary" />
              Enterprise Knowledge Management & RAG
            </div>
          </Reveal>

          <Reveal variant="fade-up" delay={150}>
            <h1 className="text-4xl sm:text-5xl lg:text-6xl font-bold tracking-tight text-light-text dark:text-dark-text leading-[1.15] mb-6">
              Connect Knowledge.{' '}
              <span className="text-primary">Know Better.</span>
            </h1>
          </Reveal>

          <Reveal variant="fade-up" delay={250}>
            <p className="text-lg sm:text-xl text-light-muted dark:text-dark-muted leading-relaxed max-w-2xl mx-auto mb-8">
              Bring your documents together, discover relevant information, and get intelligent answers grounded in your organizational knowledge.
            </p>
          </Reveal>

          {/* Action CTAs */}
          <Reveal variant="fade-up" delay={350}>
            <div className="flex flex-col sm:flex-row items-center justify-center gap-3.5">
              <Link
                to={ROUTES.REGISTER}
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2 text-sm font-semibold text-white bg-primary hover:bg-primary-hover active:scale-[0.98] px-6 py-3 rounded-lg shadow-sm transition-all focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
              >
                Get Started Free <ArrowRight className="h-4 w-4" />
              </Link>
              <a
                href="#features"
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2 text-sm font-medium text-light-text dark:text-dark-text bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border hover:bg-light-elevated dark:hover:bg-dark-elevated active:scale-[0.98] px-6 py-3 rounded-lg shadow-card transition-all focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
              >
                Explore Features
              </a>
            </div>
          </Reveal>

          {/* Value signals */}
          <Reveal variant="fade-up" delay={450}>
            <div className="flex items-center justify-center gap-6 mt-8 text-xs text-light-muted dark:text-dark-muted">
              <span className="flex items-center gap-1.5">
                <CheckCircle2 className="h-3.5 w-3.5 text-success" /> No credit card required
              </span>
              <span className="flex items-center gap-1.5">
                <CheckCircle2 className="h-3.5 w-3.5 text-success" /> Free starter plan
              </span>
              <span className="hidden sm:flex items-center gap-1.5">
                <CheckCircle2 className="h-3.5 w-3.5 text-success" /> Multi-format support
              </span>
            </div>
          </Reveal>
        </div>

        {/* Polished Nexus Product Interface Preview */}
        <Reveal variant="scale-subtle" delay={550} duration={600}>
          <div className="relative rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-elevated preview-frame-breathe overflow-hidden">
            {/* Subtle Simulation Notice Strip */}
            <div className="bg-light-elevated dark:bg-dark-elevated/70 border-b border-light-border dark:border-dark-border px-4 py-1.5 flex items-center justify-between text-[11px] text-light-muted dark:text-dark-muted">
              <span className="flex items-center gap-2">
                <span className="h-1.5 w-1.5 rounded-full bg-success inline-block" />
                <span>Interactive Product Preview — Simulated Sample Data</span>
              </span>
              <div className="flex items-center gap-3">
                <span className="hidden sm:inline font-mono text-[10px]">
                  Active Workspace: Acme Global / Production
                </span>
                <button
                  type="button"
                  onClick={runSequence}
                  title="Replay sequence demonstration"
                  className="inline-flex items-center gap-1 text-[10px] text-light-muted dark:text-dark-muted hover:text-primary transition-colors focus:outline-none"
                >
                  <RotateCcw className="h-3 w-3" />
                  <span>Replay Demo</span>
                </button>
              </div>
            </div>

            {/* Mock Window Top Bar */}
            <div className="h-12 border-b border-light-border dark:border-dark-border bg-light-elevated/80 dark:bg-dark-elevated/80 px-4 flex items-center justify-between gap-4">
              <div className="flex items-center gap-2">
                <div className="h-3 w-3 rounded-full bg-light-muted/30 dark:bg-dark-muted/30" />
                <div className="h-3 w-3 rounded-full bg-light-muted/30 dark:bg-dark-muted/30" />
                <div className="h-3 w-3 rounded-full bg-light-muted/30 dark:bg-dark-muted/30" />
                <span className="ml-3 text-xs font-medium text-light-muted dark:text-dark-muted hidden sm:inline">
                  nexus.app / workspace / production
                </span>
              </div>

              {/* Scenario Switcher Tabs */}
              <div className="flex items-center gap-1.5 overflow-x-auto">
                <span className="text-[11px] text-light-muted dark:text-dark-muted font-medium mr-1 hidden md:inline shrink-0">
                  Sample Query:
                </span>
                {scenarios.map((s) => (
                  <button
                    key={s.id}
                    type="button"
                    onClick={() => setActiveScenario(s)}
                    className={`text-xs px-2.5 py-1 rounded font-medium shrink-0 transition-all ${
                      activeScenario.id === s.id
                        ? 'bg-primary text-white shadow-xs'
                        : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text bg-light-card/60 dark:bg-dark-card/60'
                    }`}
                  >
                    {s.name}
                  </button>
                ))}
              </div>
            </div>

            {/* Software Shell */}
            <div className="grid grid-cols-12 min-h-[460px]">
              {/* Sidebar Rail */}
              <div className="hidden lg:col-span-3 lg:flex flex-col border-r border-light-border dark:border-dark-border p-4 bg-light-elevated/30 dark:bg-dark-elevated/30 text-xs">
                <div className="flex items-center gap-2 px-2 py-2 rounded-lg bg-light-elevated dark:bg-dark-elevated mb-4 text-light-text dark:text-dark-text font-medium">
                  <Database className="h-4 w-4 text-primary shrink-0" />
                  <span className="truncate">{activeScenario.kbName}</span>
                  <ChevronDown className="h-3.5 w-3.5 ml-auto text-light-muted dark:text-dark-muted" />
                </div>

                <div className="space-y-1 text-light-muted dark:text-dark-muted">
                  <div className="px-2 py-1.5 font-semibold uppercase tracking-wider text-[10px]">
                    Indexed Sources ({activeScenario.citations.length})
                  </div>
                  {activeScenario.citations.map((c) => (
                    <div
                      key={c.fileName}
                      className="flex items-center gap-2 px-2 py-1.5 rounded hover:bg-light-elevated dark:hover:bg-dark-elevated text-light-text dark:text-dark-text cursor-default transition-colors"
                    >
                      <FileText className="h-3.5 w-3.5 text-light-muted dark:text-dark-muted shrink-0" />
                      <span className="truncate">{c.fileName}</span>
                    </div>
                  ))}
                </div>

                <div className="mt-auto pt-4 border-t border-light-border dark:border-dark-border space-y-1 text-[11px] text-light-muted dark:text-dark-muted">
                  <div className="flex justify-between">
                    <span>Grounding Status:</span>
                    <span className="text-success font-medium">Strict Verification</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Indexed Chunks:</span>
                    <span className="font-mono text-light-text dark:text-dark-text">1,248</span>
                  </div>
                </div>
              </div>

              {/* Main Interactive Chat Area */}
              <div className="col-span-12 lg:col-span-9 flex flex-col p-6 sm:p-8">
                {/* Message Thread */}
                <div className="flex-1 space-y-6">
                  {/* Step 1: User Message */}
                  <div className="flex justify-end transition-opacity duration-300">
                    <div className="max-w-xl rounded-xl bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border px-4 py-3 text-sm text-light-text dark:text-dark-text shadow-xs">
                      <span className="block text-[10px] font-semibold text-light-muted dark:text-dark-muted uppercase tracking-wider mb-1">
                        User Query
                      </span>
                      {activeScenario.userQuery}
                    </div>
                  </div>

                  {/* Step 2: Typing / Retrieval indicator */}
                  {simulationStep === 'thinking' && (
                    <div className="flex justify-start transition-opacity duration-200">
                      <div className="rounded-xl bg-light-elevated/70 dark:bg-dark-elevated/70 border border-light-border dark:border-dark-border px-4 py-3 text-xs text-light-muted dark:text-dark-muted flex items-center gap-3">
                        <div className="flex items-center gap-1">
                          <span className="h-1.5 w-1.5 rounded-full bg-primary typing-dot-1" />
                          <span className="h-1.5 w-1.5 rounded-full bg-primary typing-dot-2" />
                          <span className="h-1.5 w-1.5 rounded-full bg-primary typing-dot-3" />
                        </div>
                        <span>Retrieving semantic passages from {activeScenario.citations.length} documents...</span>
                      </div>
                    </div>
                  )}

                  {/* Step 3, 4, 5: Grounded Response */}
                  {simulationStep !== 'thinking' && (
                    <div className="flex justify-start">
                      <div className="max-w-2xl rounded-xl bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border p-5 text-sm text-light-text dark:text-dark-text shadow-sm space-y-4 transition-all duration-300">
                        <div className="flex items-center gap-2 text-xs font-semibold text-primary">
                          <Sparkles className="h-3.5 w-3.5" />
                          <span>Nexus Grounded Response</span>
                        </div>

                        <p className="leading-relaxed text-light-text dark:text-dark-text text-sm">
                          {activeScenario.answerSummary}
                        </p>

                        {/* Step 4 & 5: Verifiable Citations */}
                        {(simulationStep === 'citations' ||
                          simulationStep === 'highlighted' ||
                          simulationStep === 'settled') && (
                          <div
                            className={`pt-3 border-t border-light-border dark:border-dark-border space-y-2 transition-all duration-300 ${
                              simulationStep === 'highlighted'
                                ? 'ring-1 ring-primary/40 rounded-lg p-2 bg-primary/5'
                                : ''
                            }`}
                          >
                            <div className="flex items-center justify-between">
                              <span className="text-[11px] font-semibold text-light-muted dark:text-dark-muted uppercase tracking-wider block">
                                Source References & Ground Truth
                              </span>
                              {simulationStep === 'highlighted' && (
                                <span className="text-[10px] text-primary font-semibold uppercase tracking-wider animate-pulse">
                                  Verified Citations
                                </span>
                              )}
                            </div>
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                              {activeScenario.citations.map((cite) => (
                                <div
                                  key={cite.fileName}
                                  className={`flex items-start gap-2.5 p-2.5 rounded-lg border transition-all text-xs ${
                                    simulationStep === 'highlighted'
                                      ? 'border-primary/50 bg-primary/10 shadow-xs'
                                      : 'border-light-border dark:border-dark-border bg-light-elevated/50 dark:bg-dark-elevated/50'
                                  }`}
                                >
                                  <FileText className="h-4 w-4 text-primary shrink-0 mt-0.5" />
                                  <div className="min-w-0 flex-1">
                                    <span className="font-medium text-light-text dark:text-dark-text block truncate">
                                      {cite.fileName}
                                    </span>
                                    <span className="text-[11px] text-light-muted dark:text-dark-muted">
                                      {cite.section} • {cite.page}
                                    </span>
                                  </div>
                                  <ExternalLink className="h-3 w-3 text-light-muted dark:text-dark-muted shrink-0" />
                                </div>
                              ))}
                            </div>
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                </div>

                {/* Chat Input Bar */}
                <div className="mt-8 pt-4 border-t border-light-border dark:border-dark-border">
                  <div className="flex items-center gap-3 rounded-lg border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated px-4 py-2.5">
                    <Search className="h-4 w-4 text-light-muted dark:text-dark-muted shrink-0" />
                    <input
                      type="text"
                      readOnly
                      value="Ask questions across your authorized documents..."
                      className="w-full bg-transparent text-xs sm:text-sm text-light-muted dark:text-dark-muted cursor-default focus:outline-none"
                    />
                    <div className="flex items-center gap-1.5 shrink-0 text-light-muted dark:text-dark-muted text-xs">
                      <span className="hidden sm:inline">Scope:</span>
                      <span className="px-2 py-0.5 rounded bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border text-light-text dark:text-dark-text font-medium text-[11px]">
                        Active KB
                      </span>
                      <button
                        type="button"
                        onClick={runSequence}
                        aria-label="Send query"
                        className="p-1.5 rounded-md bg-primary text-white ml-2 hover:bg-primary-hover active:scale-95 transition-all"
                      >
                        <Send className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
