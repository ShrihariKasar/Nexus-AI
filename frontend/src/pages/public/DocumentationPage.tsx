import { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BookOpen,
  FileText,
  Search,
  ShieldCheck,
  ArrowRight,
  ChevronRight,
} from 'lucide-react';
import Navbar from '@/components/marketing/Navbar';
import Footer from '@/components/marketing/Footer';
import { ROUTES } from '@/utils/constants';

interface DocSection {
  id: string;
  title: string;
  category: string;
}

const docSections: DocSection[] = [
  { id: 'overview', title: 'System Overview', category: 'Getting Started' },
  { id: 'quickstart', title: 'Quickstart Guide', category: 'Getting Started' },
  { id: 'document-ingestion', title: 'Document Ingestion & Chunking', category: 'Core Concepts' },
  { id: 'hybrid-search', title: 'Hybrid Retrieval & Embeddings', category: 'Core Concepts' },
  { id: 'grounded-generation', title: 'Grounded Generation & Citations', category: 'Core Concepts' },
  { id: 'security-governance', title: 'Security & Access Isolation', category: 'Security' },
  { id: 'api-reference', title: 'REST API Reference', category: 'Developers' },
];

export default function DocumentationPage() {
  const [activeId, setActiveId] = useState('overview');

  return (
    <div className="min-h-screen flex flex-col bg-light-bg dark:bg-dark-bg text-light-text dark:text-dark-text transition-colors">
      <Navbar />

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-10 md:py-16">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10">
          {/* Docs Sidebar Navigation */}
          <aside className="lg:col-span-3">
            <div className="sticky top-24 space-y-6">
              <div className="flex items-center gap-2 px-3 py-2 rounded-lg bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border text-xs font-semibold text-primary">
                <BookOpen className="h-4 w-4" />
                <span>Nexus Technical Documentation</span>
              </div>

              <nav className="space-y-6">
                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted px-3 mb-2">
                    Getting Started
                  </h3>
                  <div className="space-y-1">
                    {docSections
                      .filter((s) => s.category === 'Getting Started')
                      .map((s) => (
                        <button
                          key={s.id}
                          type="button"
                          onClick={() => setActiveId(s.id)}
                          className={`w-full text-left px-3 py-2 rounded-lg text-sm font-medium flex items-center justify-between transition-colors ${
                            activeId === s.id
                              ? 'bg-primary/10 text-primary font-semibold'
                              : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                          }`}
                        >
                          <span>{s.title}</span>
                          {activeId === s.id && <ChevronRight className="h-4 w-4" />}
                        </button>
                      ))}
                  </div>
                </div>

                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted px-3 mb-2">
                    Core Concepts
                  </h3>
                  <div className="space-y-1">
                    {docSections
                      .filter((s) => s.category === 'Core Concepts')
                      .map((s) => (
                        <button
                          key={s.id}
                          type="button"
                          onClick={() => setActiveId(s.id)}
                          className={`w-full text-left px-3 py-2 rounded-lg text-sm font-medium flex items-center justify-between transition-colors ${
                            activeId === s.id
                              ? 'bg-primary/10 text-primary font-semibold'
                              : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                          }`}
                        >
                          <span>{s.title}</span>
                          {activeId === s.id && <ChevronRight className="h-4 w-4" />}
                        </button>
                      ))}
                  </div>
                </div>

                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted px-3 mb-2">
                    Security & Governance
                  </h3>
                  <div className="space-y-1">
                    {docSections
                      .filter((s) => s.category === 'Security')
                      .map((s) => (
                        <button
                          key={s.id}
                          type="button"
                          onClick={() => setActiveId(s.id)}
                          className={`w-full text-left px-3 py-2 rounded-lg text-sm font-medium flex items-center justify-between transition-colors ${
                            activeId === s.id
                              ? 'bg-primary/10 text-primary font-semibold'
                              : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                          }`}
                        >
                          <span>{s.title}</span>
                          {activeId === s.id && <ChevronRight className="h-4 w-4" />}
                        </button>
                      ))}
                  </div>
                </div>

                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-light-muted dark:text-dark-muted px-3 mb-2">
                    Developer API
                  </h3>
                  <div className="space-y-1">
                    {docSections
                      .filter((s) => s.category === 'Developers')
                      .map((s) => (
                        <button
                          key={s.id}
                          type="button"
                          onClick={() => setActiveId(s.id)}
                          className={`w-full text-left px-3 py-2 rounded-lg text-sm font-medium flex items-center justify-between transition-colors ${
                            activeId === s.id
                              ? 'bg-primary/10 text-primary font-semibold'
                              : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                          }`}
                        >
                          <span>{s.title}</span>
                          {activeId === s.id && <ChevronRight className="h-4 w-4" />}
                        </button>
                      ))}
                  </div>
                </div>
              </nav>
            </div>
          </aside>

          {/* Main Docs Content */}
          <article className="lg:col-span-9 max-w-3xl space-y-12">
            {/* Overview */}
            {activeId === 'overview' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Getting Started
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Nexus System Overview
                  </h1>
                  <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
                    Nexus is an enterprise Retrieval-Augmented Generation (RAG) platform that indexes corporate documents, extracts verifiable knowledge chunks, and synthesizes grounded answers with strict source traceability.
                  </p>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-4">
                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-card">
                    <FileText className="h-6 w-6 text-primary mb-3" />
                    <h3 className="font-semibold text-sm mb-1">Multi-Format Ingestion</h3>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Native support for PDF, Word (.docx), and plain text (.txt) files.
                    </p>
                  </div>
                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-card">
                    <Search className="h-6 w-6 text-primary mb-3" />
                    <h3 className="font-semibold text-sm mb-1">Hybrid Search</h3>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Semantic vector matching combined with keyword precision.
                    </p>
                  </div>
                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-card">
                    <ShieldCheck className="h-6 w-6 text-primary mb-3" />
                    <h3 className="font-semibold text-sm mb-1">Strict Citations</h3>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Footnotes with document titles, sections, and exact page numbers.
                    </p>
                  </div>
                </div>

                <div className="pt-6 border-t border-light-border dark:border-dark-border flex items-center justify-between">
                  <span className="text-xs text-light-muted dark:text-dark-muted">
                    Next: Quickstart Guide
                  </span>
                  <button
                    type="button"
                    onClick={() => setActiveId('quickstart')}
                    className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary hover:text-primary-hover"
                  >
                    Continue to Quickstart <ArrowRight className="h-3.5 w-3.5" />
                  </button>
                </div>
              </section>
            )}

            {/* Quickstart */}
            {activeId === 'quickstart' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Getting Started
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Quickstart Guide
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    Set up your first Knowledge Base and start querying verified document excerpts in under 3 minutes.
                  </p>
                </div>

                <div className="space-y-6 pt-2">
                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 shadow-card space-y-3">
                    <div className="flex items-center gap-3">
                      <span className="h-6 w-6 rounded-full bg-primary text-white flex items-center justify-center text-xs font-bold">1</span>
                      <h3 className="text-base font-semibold">Create a Workspace & Knowledge Base</h3>
                    </div>
                    <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed pl-9">
                      Navigate to the <strong>Knowledge Bases</strong> page in your dashboard. Click <strong>Create Knowledge Base</strong>, provide a descriptive name (e.g., &ldquo;Engineering Runbooks&rdquo; or &ldquo;Legal Policies&rdquo;), and select your indexing strategy.
                    </p>
                  </div>

                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 shadow-card space-y-3">
                    <div className="flex items-center gap-3">
                      <span className="h-6 w-6 rounded-full bg-primary text-white flex items-center justify-center text-xs font-bold">2</span>
                      <h3 className="text-base font-semibold">Upload Documents</h3>
                    </div>
                    <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed pl-9">
                      Drag and drop PDF, DOCX, or TXT documents. Nexus automatically processes text structure, cleans layout artifacts, and creates indexed vector chunks.
                    </p>
                  </div>

                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 shadow-card space-y-3">
                    <div className="flex items-center gap-3">
                      <span className="h-6 w-6 rounded-full bg-primary text-white flex items-center justify-center text-xs font-bold">3</span>
                      <h3 className="text-base font-semibold">Ask Questions & Inspect Citations</h3>
                    </div>
                    <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed pl-9">
                      Open <strong>Chat</strong>, select your target Knowledge Base, and ask any factual question. Nexus streams the answer and attaches grounded source references with page numbers.
                    </p>
                  </div>
                </div>

                <div className="pt-4">
                  <Link
                    to={ROUTES.REGISTER}
                    className="inline-flex items-center gap-2 text-sm font-semibold text-white bg-primary hover:bg-primary-hover px-5 py-2.5 rounded-lg shadow-sm transition-colors"
                  >
                    Launch Free Account <ArrowRight className="h-4 w-4" />
                  </Link>
                </div>
              </section>
            )}

            {/* Document Ingestion */}
            {activeId === 'document-ingestion' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Core Concepts
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Document Ingestion & Chunking
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    How Nexus processes raw files into searchable semantic units while preserving document context.
                  </p>
                </div>

                <div className="space-y-4">
                  <h3 className="text-lg font-bold">Supported File Types</h3>
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div className="p-4 rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card">
                      <span className="font-mono font-bold text-sm text-primary">.PDF</span>
                      <p className="text-xs text-light-muted dark:text-dark-muted mt-1">Multi-page corporate reports, whitepapers, legal contracts.</p>
                    </div>
                    <div className="p-4 rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card">
                      <span className="font-mono font-bold text-sm text-primary">.DOCX</span>
                      <p className="text-xs text-light-muted dark:text-dark-muted mt-1">Microsoft Word documents with formatted sections and tables.</p>
                    </div>
                    <div className="p-4 rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card">
                      <span className="font-mono font-bold text-sm text-primary">.TXT</span>
                      <p className="text-xs text-light-muted dark:text-dark-muted mt-1">Plain text guidelines, logs, and markdown files.</p>
                    </div>
                  </div>
                </div>

                <div className="space-y-4 pt-4">
                  <h3 className="text-lg font-bold">Chunking Strategy</h3>
                  <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                    Documents are split into semantic chunks (default 512 tokens with 64-token sliding overlap). This guarantees that sentence-level continuity is never severed across chunk boundaries.
                  </p>
                  <div className="p-4 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border text-xs font-mono space-y-1">
                    <p className="text-light-muted dark:text-dark-muted">// Semantic Chunk Metadata Schema</p>
                    <p>{'{'}</p>
                    <p className="pl-4">&quot;chunk_id&quot;: &quot;chk_9824f812&quot;,</p>
                    <p className="pl-4">&quot;document_id&quot;: &quot;doc_71b93f0a&quot;,</p>
                    <p className="pl-4">&quot;page_number&quot;: 14,</p>
                    <p className="pl-4">&quot;token_count&quot;: 482,</p>
                    <p className="pl-4">&quot;section_header&quot;: &quot;Section 4.2: Incident Severity Tiers&quot;</p>
                    <p>{'}'}</p>
                  </div>
                </div>
              </section>
            )}

            {/* Hybrid Search */}
            {activeId === 'hybrid-search' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Core Concepts
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Hybrid Retrieval & Embeddings
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    Why hybrid search outperforms pure vector similarity for specialized corporate vocabularies.
                  </p>
                </div>

                <div className="space-y-4">
                  <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                    Pure vector retrieval can struggle with specific acronyms, error codes, and exact part numbers. Nexus blends dense embeddings (semantic similarity) with sparse keyword indexing (exact term frequency) using Reciprocal Rank Fusion (RRF).
                  </p>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
                    <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-2">
                      <h4 className="font-semibold text-sm">Dense Vector Search</h4>
                      <p className="text-xs text-light-muted dark:text-dark-muted">
                        Understands conceptual synonyms: &ldquo;vacation quota&rdquo; matches &ldquo;Paid Time Off Schedule&rdquo;.
                      </p>
                    </div>
                    <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-2">
                      <h4 className="font-semibold text-sm">Exact Sparse Keyword</h4>
                      <p className="text-xs text-light-muted dark:text-dark-muted">
                        Preserves precision for exact identifiers like &ldquo;CVE-2024-3094&rdquo; or &ldquo;ERR_CONN_TIMEDOUT&rdquo;.
                      </p>
                    </div>
                  </div>
                </div>
              </section>
            )}

            {/* Grounded Generation */}
            {activeId === 'grounded-generation' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Core Concepts
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Grounded Generation & Citations
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    How Nexus prevents hallucination by strictly constraining AI responses to retrieved passages.
                  </p>
                </div>

                <div className="space-y-4">
                  <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
                    When answering, the AI model is given strict instructions: if the retrieved context does not contain the answer, the model explicitly states that the supporting information was not found in the documents.
                  </p>

                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-3">
                    <h4 className="font-semibold text-sm text-primary">Citation Integrity Principles</h4>
                    <ul className="space-y-2 text-xs text-light-muted dark:text-dark-muted list-disc pl-4 leading-relaxed">
                      <li>Every factual assertion must map to a retrieved chunk footnote.</li>
                      <li>Footnotes link directly to the page number and document name.</li>
                      <li>No synthesis is allowed from external public web training data.</li>
                    </ul>
                  </div>
                </div>
              </section>
            )}

            {/* Security */}
            {activeId === 'security-governance' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Security & Governance
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    Security & Access Isolation
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    Architecture and access models designed for multi-tenant enterprise data separation.
                  </p>
                </div>

                <div className="space-y-4">
                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-2">
                    <h4 className="font-semibold text-sm">Tenant Segregation</h4>
                    <p className="text-xs text-light-muted dark:text-dark-muted leading-relaxed">
                      All queries, vector embeddings, and document records are partitioned by workspace ID at the database layer. No cross-tenant lookup or indexing is mathematically possible.
                    </p>
                  </div>

                  <div className="p-5 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-2">
                    <h4 className="font-semibold text-sm">Role-Based Access Control (RBAC)</h4>
                    <p className="text-xs text-light-muted dark:text-dark-muted leading-relaxed">
                      Roles include <strong>Owner</strong> (billing, member management, workspace deletion), <strong>Admin</strong> (KB creation, document uploading, invitations), and <strong>Member</strong> (chat and read-only query access).
                    </p>
                  </div>
                </div>
              </section>
            )}

            {/* API Reference */}
            {activeId === 'api-reference' && (
              <section className="space-y-6">
                <div>
                  <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                    Developers
                  </span>
                  <h1 className="text-3xl sm:text-4xl font-bold tracking-tight mt-1 mb-4">
                    REST API Reference
                  </h1>
                  <p className="text-base text-light-muted dark:text-dark-muted leading-relaxed">
                    Integrate Nexus directly into your existing internal workflows, portals, and bots.
                  </p>
                </div>

                <div className="space-y-6 pt-2">
                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-5 space-y-3">
                    <div className="flex items-center gap-2">
                      <span className="px-2 py-0.5 rounded text-[11px] font-mono font-bold bg-primary/10 text-primary">POST</span>
                      <span className="font-mono text-xs font-semibold">/api/v1/chat</span>
                    </div>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Submit a question against an active knowledge base and stream back the grounded response with citations.
                    </p>
                    <div className="p-3 rounded bg-light-elevated dark:bg-dark-elevated text-xs font-mono">
                      curl -X POST https://nexus.app/api/v1/chat \<br />
                      &nbsp;&nbsp;-H &quot;Authorization: Bearer &lt;TOKEN&gt;&quot; \<br />
                      &nbsp;&nbsp;-d &apos;{`{"knowledgeBaseId": "kb_123", "message": "What is our vacation policy?"}`}&apos;
                    </div>
                  </div>

                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-5 space-y-3">
                    <div className="flex items-center gap-2">
                      <span className="px-2 py-0.5 rounded text-[11px] font-mono font-bold bg-success/10 text-success">POST</span>
                      <span className="font-mono text-xs font-semibold">/api/v1/documents/upload</span>
                    </div>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Upload a PDF, DOCX, or TXT file into a designated knowledge base.
                    </p>
                  </div>

                  <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-5 space-y-3">
                    <div className="flex items-center gap-2">
                      <span className="px-2 py-0.5 rounded text-[11px] font-mono font-bold bg-sky-500/10 text-sky-500">GET</span>
                      <span className="font-mono text-xs font-semibold">/api/v1/search</span>
                    </div>
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Execute hybrid semantic search queries directly and return matching chunk excerpts with relevance scores.
                    </p>
                  </div>
                </div>
              </section>
            )}
          </article>
        </div>
      </main>

      <Footer />
    </div>
  );
}
