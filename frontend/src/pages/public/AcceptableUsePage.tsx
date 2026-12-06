import { LegalPageLayout } from './LegalPageLayout';

export default function AcceptableUsePage() {
  return (
    <LegalPageLayout
      title="Acceptable Use Policy"
      lastUpdated="December 6, 2026"
      summary="This Acceptable Use Policy defines prohibited conduct when uploading documents, querying knowledge bases, and interacting with Nexus AI."
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">1. Prohibited Content &amp; Conduct</h2>
        <ul className="list-disc pl-5 space-y-1.5">
          <li>Uploading malware, executable payloads, or content that infringes third-party intellectual property rights.</li>
          <li>Attempting prompt injection, jailbreaks, cross-tenant access, or bypassing rate limits and authentication controls.</li>
          <li>Using Nexus AI as a standalone high-risk automated decision system for hiring, credit scoring, or medical diagnosis without human oversight.</li>
        </ul>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">2. Enforcement</h2>
        <p>
          Violations of this policy may result in immediate suspension of access, revocation of API
          tokens, or termination of workspace accounts.
        </p>
      </section>
    </LegalPageLayout>
  );
}
