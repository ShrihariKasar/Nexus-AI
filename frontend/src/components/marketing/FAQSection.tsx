import { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import { Reveal } from '@/components/ui/motion';

const faqs = [
  {
    q: 'How does Nexus ensure AI answers are grounded and reliable?',
    a: 'Nexus employs a strict Retrieval-Augmented Generation (RAG) architecture. When a question is submitted, the system retrieves only the relevant context passages from your authorized documents and passes those excerpts to the language model. The model is constrained to synthesize answers strictly from the provided text and explicitly states when supporting information is not found in your knowledge base rather than fabricating an answer.',
  },
  {
    q: 'Which document formats can our team upload?',
    a: 'Nexus natively supports Adobe PDF (.pdf), Microsoft Word (.docx), and plain text (.txt) files. Headings, paragraphs, and list hierarchies are extracted to generate structured semantic chunks.',
  },
  {
    q: 'How are source citations displayed in the chat interface?',
    a: 'Every generated answer includes reference footnotes displaying the document title, the section header, and the exact page number. Users can inspect the grounded excerpt directly from the interface to verify accuracy.',
  },
  {
    q: 'Is our corporate data used to train public AI models?',
    a: 'No. All documents and queries are processed using private, isolated tenant storage and API endpoints. Your proprietary knowledge is never used to train or fine-tune public foundation models.',
  },
  {
    q: 'Can we create separate repositories for different departments?',
    a: 'Yes. Workspaces allow you to create isolated Knowledge Bases (for example: HR Policies, Engineering Runbooks, or Legal Agreements). Access permissions ensure team members only query information authorized for their role.',
  },
  {
    q: 'How quickly can we evaluate Nexus with our team?',
    a: 'You can register for a Free Starter account in seconds, upload your files, and immediately begin querying your documents without requiring custom engineering or complex infrastructure setup.',
  },
];

export default function FAQSection() {
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  return (
    <section id="faq" className="py-24 md:py-32 bg-light-elevated/40 dark:bg-dark-elevated/20 border-t border-light-border dark:border-dark-border">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Section Header */}
        <Reveal variant="fade-up">
          <div className="max-w-3xl mb-16 md:mb-20">
            <div className="text-xs font-semibold text-primary uppercase tracking-wider mb-3">
              Common Questions
            </div>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-light-text dark:text-dark-text mb-4">
              Frequently Asked Questions
            </h2>
            <p className="text-base sm:text-lg text-light-muted dark:text-dark-muted leading-relaxed">
              Clear answers about evaluation, document handling, and enterprise security.
            </p>
          </div>
        </Reveal>

        {/* Accordion List */}
        <Reveal variant="fade-up" delay={100}>
          <div className="divide-y divide-light-border dark:divide-dark-border border-y border-light-border dark:border-dark-border">
            {faqs.map(({ q, a }, idx) => {
              const isOpen = openIndex === idx;
              return (
                <div key={q} className="py-6">
                  <button
                    type="button"
                    aria-expanded={isOpen}
                    aria-controls={`faq-answer-${idx}`}
                    onClick={() => setOpenIndex(isOpen ? null : idx)}
                    className="w-full flex items-center justify-between text-left focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded-lg group"
                  >
                    <span className="text-base sm:text-lg font-semibold text-light-text dark:text-dark-text group-hover:text-primary transition-colors pr-6">
                      {q}
                    </span>
                    <ChevronDown
                      className={`h-5 w-5 text-light-muted dark:text-dark-muted shrink-0 transition-transform duration-300 ease-out ${
                        isOpen ? 'rotate-180 text-primary' : ''
                      }`}
                    />
                  </button>
                  <div
                    id={`faq-answer-${idx}`}
                    className={`grid transition-all duration-300 ease-in-out ${
                      isOpen ? 'grid-rows-[1fr] opacity-100 pt-4' : 'grid-rows-[0fr] opacity-0 pt-0'
                    }`}
                  >
                    <div className="overflow-hidden text-sm sm:text-base leading-relaxed text-light-muted dark:text-dark-muted max-w-3xl">
                      {a}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </Reveal>
      </div>
    </section>
  );
}
