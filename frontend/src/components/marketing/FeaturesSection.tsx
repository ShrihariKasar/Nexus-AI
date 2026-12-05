import {
  FileText,
  Brain,
  Search,
  MessageSquare,
  Users,
  Check,
  FileCheck2,
  Lock,
} from 'lucide-react';
import { Reveal } from '@/components/ui/motion';

export default function FeaturesSection() {
  return (
    <section id="features" className="py-24 md:py-32 bg-light-bg dark:bg-dark-bg border-t border-light-border dark:border-dark-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="text-xs font-semibold text-primary uppercase tracking-wider mb-3">
              Core Capabilities
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              Engineered for Precision & Speed
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              Every feature in Nexus solves a real knowledge bottleneck: from ingesting disorganized file formats to delivering grounded, verifiable answers.
            </p>
          </div>
        </Reveal>

        {/* Editorial Feature Grid (Asymmetrical Bento) */}
        <div className="space-y-8">
          {/* Row 1: Featured Grounded AI & Document Processing */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8">
            {/* Grounded AI Answers & Source Citations (7 cols) */}
            <div className="lg:col-span-7">
              <Reveal variant="fade-up" delay={50} className="h-full">
                <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                  <div>
                    <div className="h-10 w-10 rounded-lg bg-primary/10 text-primary flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-primary/15 transition-transform duration-300">
                      <Brain className="h-5 w-5" />
                    </div>
                    <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                      Verifiable Accuracy
                    </span>
                    <h3 className="text-xl sm:text-2xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                      Grounded AI Answers & Source Citations
                    </h3>
                    <div className="space-y-3 mb-6 text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                      <p>
                        <strong className="text-light-text dark:text-dark-text font-medium">The Challenge:</strong> Typical AI tools guess or fabricate answers when facts are missing from their training data.
                      </p>
                      <p>
                        <strong className="text-light-text dark:text-dark-text font-medium">The Nexus Solution:</strong> Responses are synthesized strictly from retrieved document passages. Every claim links to verifiable document footnotes, showing the exact page number and text excerpt.
                      </p>
                    </div>
                  </div>

                  {/* In-Card Interactive UI Element */}
                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-elevated/60 dark:bg-dark-elevated/60 p-4 text-xs space-y-2.5 group-hover:border-primary/30 transition-colors">
                    <div className="flex items-center justify-between text-light-muted dark:text-dark-muted border-b border-light-border dark:border-dark-border pb-2">
                      <span className="font-semibold text-light-text dark:text-dark-text">Citation Verification Sample</span>
                      <span className="text-success font-medium">Ground Truth Verified</span>
                    </div>
                    <div className="flex items-start gap-2.5">
                      <FileCheck2 className="h-4 w-4 text-primary shrink-0 mt-0.5" />
                      <p className="text-light-text dark:text-dark-text leading-relaxed">
                        &ldquo;Standard SLA response for critical severity is 15 minutes as defined in Master_Services_Agreement_2026.pdf (Section 3.2, p. 14).&rdquo;
                      </p>
                    </div>
                  </div>
                </div>
              </Reveal>
            </div>

            {/* Intelligent Document Processing (5 cols) */}
            <div className="lg:col-span-5">
              <Reveal variant="fade-up" delay={150} className="h-full">
                <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                  <div>
                    <div className="h-10 w-10 rounded-lg bg-accent/10 text-accent flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-accent/15 transition-transform duration-300">
                      <FileText className="h-5 w-5" />
                    </div>
                    <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                      Format Ingestion
                    </span>
                    <h3 className="text-xl sm:text-2xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                      Intelligent Document Processing
                    </h3>
                    <div className="space-y-3 mb-6 text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                      <p>
                        <strong className="text-light-text dark:text-dark-text font-medium">The Challenge:</strong> Institutional data is scattered across manuals, PDFs, Word docs, and plain text notes.
                      </p>
                      <p>
                        <strong className="text-light-text dark:text-dark-text font-medium">The Nexus Solution:</strong> Automatic ingestion extracts raw text, respects layout hierarchies, and creates cohesive semantic chunks ready for retrieval.
                      </p>
                    </div>
                  </div>

                  {/* Supported formats preview */}
                  <div className="grid grid-cols-3 gap-2 text-center text-xs">
                    <div className="p-3 rounded-lg border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated group-hover:border-primary/20 transition-colors">
                      <span className="font-bold text-light-text dark:text-dark-text block">.PDF</span>
                      <span className="text-[10px] text-light-muted dark:text-dark-muted">Reports & Manuals</span>
                    </div>
                    <div className="p-3 rounded-lg border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated group-hover:border-primary/20 transition-colors">
                      <span className="font-bold text-light-text dark:text-dark-text block">.DOCX</span>
                      <span className="text-[10px] text-light-muted dark:text-dark-muted">Word Documents</span>
                    </div>
                    <div className="p-3 rounded-lg border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated group-hover:border-primary/20 transition-colors">
                      <span className="font-bold text-light-text dark:text-dark-text block">.TXT</span>
                      <span className="text-[10px] text-light-muted dark:text-dark-muted">Plain Text Logs</span>
                    </div>
                  </div>
                </div>
              </Reveal>
            </div>
          </div>

          {/* Row 2: Hybrid Search & Real-Time Chat (Balanced 2 cols) */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
            {/* Hybrid Semantic Search */}
            <Reveal variant="fade-up" delay={50} className="h-full">
              <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                <div>
                  <div className="h-10 w-10 rounded-lg bg-secondary/10 text-secondary flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-secondary/15 transition-transform duration-300">
                    <Search className="h-5 w-5" />
                  </div>
                  <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                    Contextual Retrieval
                  </span>
                  <h3 className="text-xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                    Hybrid Semantic Search
                  </h3>
                  <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed mb-6">
                    Keyword matching fails when users phrase questions differently than author terminology. Nexus combines semantic embeddings with exact keyword heuristics to locate the right context every time.
                  </p>
                </div>

                <div className="p-3.5 rounded-xl border border-light-border dark:border-dark-border bg-light-elevated/50 dark:bg-dark-elevated/50 text-xs flex items-center justify-between group-hover:border-primary/20 transition-colors">
                  <span className="text-light-muted dark:text-dark-muted">User queries &ldquo;vacation quota&rdquo;</span>
                  <span className="font-medium text-primary">Matches &ldquo;Paid Time Off Schedule&rdquo;</span>
                </div>
              </div>
            </Reveal>

            {/* Real-Time AI Chat */}
            <Reveal variant="fade-up" delay={150} className="h-full">
              <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300 flex flex-col justify-between">
                <div>
                  <div className="h-10 w-10 rounded-lg bg-amber-500/10 text-amber-500 flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-amber-500/15 transition-transform duration-300">
                    <MessageSquare className="h-5 w-5" />
                  </div>
                  <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                    Conversational UX
                  </span>
                  <h3 className="text-xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                    Real-Time AI Chat
                  </h3>
                  <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed mb-6">
                    Interact naturally with your company knowledge base. Stream formatted responses with code highlighting, lists, and reference cards in a responsive layout designed for focused productivity.
                  </p>
                </div>

                <div className="p-3.5 rounded-xl border border-light-border dark:border-dark-border bg-light-elevated/50 dark:bg-dark-elevated/50 text-xs flex items-center justify-between group-hover:border-primary/20 transition-colors">
                  <span className="text-light-muted dark:text-dark-muted">Interactive Streaming</span>
                  <span className="font-medium text-success flex items-center gap-1.5">
                    <Check className="h-3.5 w-3.5" /> Sub-second response initiation
                  </span>
                </div>
              </div>
            </Reveal>
          </div>

          {/* Row 3: Organizational Workspaces & Enterprise Security */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
            {/* Organizational Workspaces */}
            <Reveal variant="fade-up" delay={50} className="h-full">
              <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300">
                <div className="h-10 w-10 rounded-lg bg-sky-500/10 text-sky-500 flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-sky-500/15 transition-transform duration-300">
                  <Users className="h-5 w-5" />
                </div>
                <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                  Tenant Segmentation
                </span>
                <h3 className="text-xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                  Organizational Workspaces
                </h3>
                <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                  Partition knowledge bases by team, department, or client project. Keep Human Resources, Legal, and Product specifications strictly segregated with zero cross-tenant contamination.
                </p>
              </div>
            </Reveal>

            {/* Enterprise Security */}
            <Reveal variant="fade-up" delay={150} className="h-full">
              <div className="group h-full rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 sm:p-10 shadow-card hover:shadow-elevated hover:border-primary/50 hover:-translate-y-1 transition-all duration-300">
                <div className="h-10 w-10 rounded-lg bg-success/10 text-success flex items-center justify-center mb-6 group-hover:scale-105 group-hover:bg-success/15 transition-transform duration-300">
                  <Lock className="h-5 w-5" />
                </div>
                <span className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted block mb-1">
                  Data Protection
                </span>
                <h3 className="text-xl font-bold text-light-text dark:text-dark-text mb-3 group-hover:text-primary transition-colors">
                  Enterprise Security & Access Control
                </h3>
                <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                  Safeguard proprietary documents using stateless authentication, role boundaries (Owner, Admin, Member), and secure document storage protocols designed for corporate compliance.
                </p>
              </div>
            </Reveal>
          </div>
        </div>
      </div>
    </section>
  );
}
