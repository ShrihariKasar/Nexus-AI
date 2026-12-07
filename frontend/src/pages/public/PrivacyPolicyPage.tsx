import { LegalPageLayout } from './LegalPageLayout';

export default function PrivacyPolicyPage() {
  return (
    <LegalPageLayout
      title="Privacy Policy"
      lastUpdated="December 6, 2026"
      summary="This Privacy Policy explains how Nexus AI collects, processes, stores, and protects personal data and organizational knowledge assets across our Retrieval-Augmented Generation (RAG) platform."
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">1. Data We Collect</h2>
        <p>
          We collect account information (full name, work email, hashed password, and role), workspace and
          organization memberships, uploaded knowledge-base documents (PDF, DOCX, TXT), chat prompts,
          and operational security telemetry (IP rate-limit counters, correlation IDs, and usage analytics).
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">2. AI Processing &amp; Zero Model Training</h2>
        <p>
          Document chunks, vector embeddings, and chat prompts are processed solely to provide grounded
          retrieval and responses to your authorized workspace members. We do not use customer documents
          or prompts to train public or third-party foundation models.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">3. Sub-Processors &amp; Transfers</h2>
        <p>
          We rely on vetted infrastructure and AI sub-processors, including PostgreSQL (`pgvector`) for
          relational and vector storage, S3-compatible MinIO object storage for uploaded binaries, and
          local Ollama AI models for text embeddings and grounded response synthesis.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">4. Age Requirement</h2>
        <p>
          Nexus AI is an enterprise platform intended strictly for individuals aged 18 or older (or the
          minimum legal age in your jurisdiction). We do not knowingly collect data from minors.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">5. Your Privacy Rights (GDPR / CCPA / DPDP)</h2>
        <p>
          You may access, export, or permanently delete/anonymize your account directly from
          <strong> Settings → Privacy &amp; Data</strong>. Deleting your account revokes all active
          sessions and anonymizes personal identifiers.
        </p>
      </section>
    </LegalPageLayout>
  );
}
