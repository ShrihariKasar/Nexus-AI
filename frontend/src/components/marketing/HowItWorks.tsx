import { useState, useEffect } from 'react';
import { UploadCloud, FileCog, SearchCheck, CheckCircle2, ArrowRight } from 'lucide-react';
import { Reveal, useInView, useReducedMotion } from '@/components/ui/motion';

const steps = [
  {
    number: '01',
    icon: UploadCloud,
    title: 'Upload Content',
    desc: 'Add PDF, DOCX, and TXT documents directly into your workspace knowledge bases with drag-and-drop ease.',
    detail: 'Supports files up to 50MB with automated format parsing',
  },
  {
    number: '02',
    icon: FileCog,
    title: 'Extract and Process',
    desc: 'Nexus extracts text content, cleans formatting artifacts, respects headings, and creates meaningful semantic chunks.',
    detail: '512-token chunks with 64-token semantic boundary overlap',
  },
  {
    number: '03',
    icon: SearchCheck,
    title: 'Intelligent Retrieval',
    desc: 'Queries trigger dense vector similarity combined with exact keyword matching to locate the most relevant document passages.',
    detail: 'Sub-second hybrid lookup across authorized knowledge bases',
  },
  {
    number: '04',
    icon: CheckCircle2,
    title: 'Grounded AI Answers',
    desc: 'Generate context-aware responses strictly grounded in retrieved document excerpts, complete with clickable page references.',
    detail: 'Footnotes cite exact document title, section, and page number',
  },
];

export default function HowItWorks() {
  const [sectionRef, inView] = useInView<HTMLElement>({ threshold: 0.2, once: false });
  const prefersReduced = useReducedMotion();
  const [activeStep, setActiveStep] = useState<number>(0);
  const [isPaused, setIsPaused] = useState<boolean>(false);

  // Sequential progression highlight every 2.4s when visible
  useEffect(() => {
    if (!inView || prefersReduced || isPaused) return;

    const interval = setInterval(() => {
      setActiveStep((prev) => (prev + 1) % steps.length);
    }, 2400);

    return () => clearInterval(interval);
  }, [inView, prefersReduced, isPaused]);

  return (
    <section
      ref={sectionRef}
      id="how-it-works"
      className="py-24 md:py-32 bg-light-elevated/40 dark:bg-dark-elevated/20 border-t border-light-border dark:border-dark-border"
    >
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="flex items-center gap-2 mb-3">
              <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                Product Workflow
              </span>
              <span className="text-[10px] text-light-muted dark:text-dark-muted px-2 py-0.5 rounded-full bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border">
                Sequential Pipeline
              </span>
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              How Nexus Powers Answers
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              A reliable four-step journey from raw corporate files to verifiable conversational answers.
            </p>
          </div>
        </Reveal>

        {/* Process Flow - Clean Editorial Grid with Horizontal Continuity */}
        <div className="relative">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 lg:gap-8">
            {steps.map((step, idx) => {
              const Icon = step.icon;
              const isActive = activeStep === idx && inView && !prefersReduced;
              const isPast = activeStep >= idx && inView && !prefersReduced;

              return (
                <Reveal key={step.number} variant="fade-up" delay={idx * 100} className="h-full">
                  <div
                    onMouseEnter={() => {
                      setIsPaused(true);
                      setActiveStep(idx);
                    }}
                    onMouseLeave={() => setIsPaused(false)}
                    className={`relative rounded-2xl border bg-light-card dark:bg-dark-card p-7 shadow-card flex flex-col justify-between transition-all duration-300 h-full ${
                      isActive
                        ? 'border-primary ring-1 ring-primary/40 -translate-y-1 shadow-elevated'
                        : 'border-light-border dark:border-dark-border hover:border-primary/40 hover:-translate-y-0.5'
                    }`}
                  >
                    <div>
                      {/* Step Number & Icon Header */}
                      <div className="flex items-center justify-between mb-6">
                        <div
                          className={`h-10 w-10 rounded-lg border text-primary flex items-center justify-center transition-all duration-300 ${
                            isActive
                              ? 'bg-primary/15 border-primary/40 scale-105'
                              : 'bg-light-elevated dark:bg-dark-elevated border-light-border dark:border-dark-border'
                          }`}
                        >
                          <Icon className="h-5 w-5" />
                        </div>
                        <span
                          className={`text-xs font-mono font-bold px-2 py-0.5 rounded transition-colors ${
                            isActive
                              ? 'bg-primary text-white'
                              : 'text-light-muted dark:text-dark-muted bg-light-elevated dark:bg-dark-elevated'
                          }`}
                        >
                          Step {step.number}
                        </span>
                      </div>

                      <h3
                        className={`text-base font-bold mb-2.5 transition-colors ${
                          isActive
                            ? 'text-primary'
                            : 'text-light-text dark:text-dark-text'
                        }`}
                      >
                        {step.title}
                      </h3>
                      <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                        {step.desc}
                      </p>
                    </div>

                    {/* Subtext indicator */}
                    <div className="mt-6 pt-4 border-t border-light-border dark:border-dark-border text-[11px] text-light-muted dark:text-dark-muted">
                      {step.detail}
                    </div>

                    {/* Desktop connector between steps */}
                    {idx < steps.length - 1 && (
                      <div
                        aria-hidden="true"
                        className={`hidden lg:flex absolute -right-4 top-1/2 -translate-y-1/2 z-10 h-7 w-7 rounded-full border items-center justify-center shadow-xs pointer-events-none transition-all duration-300 ${
                          isPast
                            ? 'bg-primary text-white border-primary shadow-glow scale-110'
                            : 'bg-light-card dark:bg-dark-card border-light-border dark:border-dark-border text-light-muted dark:text-dark-muted'
                        }`}
                      >
                        <ArrowRight className="h-3 w-3" />
                      </div>
                    )}
                  </div>
                </Reveal>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
