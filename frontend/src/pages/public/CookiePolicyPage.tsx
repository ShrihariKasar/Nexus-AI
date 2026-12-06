import { LegalPageLayout } from './LegalPageLayout';

export default function CookiePolicyPage() {
  return (
    <LegalPageLayout
      title="Cookie & Local Storage Policy"
      lastUpdated="December 6, 2026"
      summary="Nexus AI uses browser storage strictly to keep you signed in, remember your active workspace, and respect your theme and consent preferences."
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">1. Strictly Necessary Storage</h2>
        <p>
          We store authentication session tokens (`nexus_access_token`, `nexus_refresh_token`), your
          active workspace selection (`nexus_active_workspace`), and your consent decision
          (`nexus_cookie_consent`) to provide core application functionality.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">2. Preference Storage</h2>
        <p>
          UI preferences such as dark/light theme (`nexus_theme`) and sidebar state
          (`nexus_sidebar_collapsed`) are stored locally in your browser and never shared with
          third-party ad networks.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-light-text dark:text-dark-text">3. Managing Your Choices</h2>
        <p>
          You can accept or reject non-essential storage via the consent banner or clear browser
          storage at any time through your browser settings.
        </p>
      </section>
    </LegalPageLayout>
  );
}
