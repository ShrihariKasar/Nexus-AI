import { useState, useEffect } from 'react';
import { Check, Shield, Sparkles } from 'lucide-react';
import { billingService, type BillingPlan, type BillingHistoryItem } from '@/api/services/billing.service';
import { PLAN_LIMITS } from '@/utils/constants';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { Modal } from '@/components/ui/Modal';
import { Progress } from '@/components/ui/Progress';
import { Skeleton } from '@/components/ui/Skeleton';
import { useToast } from '@/contexts/ToastContext';
import { useWorkspace } from '@/hooks/useWorkspace';
import { formatBytes, formatDate } from '@/utils/format';

export default function BillingPage() {
  const toast = useToast();
  const { activeWorkspace } = useWorkspace();
  const isMemberOnly = activeWorkspace?.currentUserRole === 'MEMBER';
  const [plan, setPlan] = useState<BillingPlan | null>(null);
  const [history, setHistory] = useState<BillingHistoryItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedTier, setSelectedTier] = useState<'PRO' | 'ENTERPRISE' | null>(null);

  useEffect(() => {
    const fetchBilling = async () => {
      try {
        setLoading(true);
        const [planRes, historyRes] = await Promise.allSettled([
          billingService.getPlan(),
          billingService.getHistory(),
        ]);
        if (planRes.status === 'fulfilled') {
          setPlan(planRes.value.data.data);
        } else {
          // Fallback initial plan representation
          setPlan({
            planName: 'FREE',
            documentsUsed: 0,
            documentsLimit: PLAN_LIMITS.FREE.documents,
            storageUsedBytes: 0,
            storageLimitBytes: PLAN_LIMITS.FREE.storageBytes,
            queriesUsed: 0,
            queriesLimit: PLAN_LIMITS.FREE.queries,
          });
        }
        if (historyRes.status === 'fulfilled') {
          setHistory(historyRes.value.data.data || []);
        }
      } catch {
        // Fallback default state maintained
      } finally {
        setLoading(false);
      }
    };
    if (!isMemberOnly) {
      fetchBilling();
    } else {
      setLoading(false);
    }
  }, [isMemberOnly]);

  if (isMemberOnly) {
    return (
      <div className="max-w-2xl mx-auto mt-12 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 text-center space-y-3">
        <Shield className="w-10 h-10 text-primary mx-auto" />
        <h1 className="text-xl font-bold text-light-text dark:text-dark-text">
          Billing Access Restricted
        </h1>
        <p className="text-sm text-light-muted dark:text-dark-muted">
          Only workspace Owners and Admins can view and manage subscription billing.
        </p>
      </div>
    );
  }

  const calculatePct = (used: number, limit: number) => {
    if (!limit || limit === 0) return 0;
    return Math.min(Math.round((used / limit) * 100), 100);
  };

  return (
    <div className="space-y-8 max-w-5xl mx-auto">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
          Subscription & Billing
        </h1>
        <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
          Review your resource quotas, active tier, and invoice receipts
        </p>
      </div>

      {loading ? (
        <div className="space-y-6">
          <Skeleton className="h-44 w-full rounded-2xl" />
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <Skeleton className="h-80 w-full rounded-2xl" />
            <Skeleton className="h-80 w-full rounded-2xl" />
            <Skeleton className="h-80 w-full rounded-2xl" />
          </div>
        </div>
      ) : (
        <div className="space-y-8">
          {/* Active Plan Usage Card */}
          {plan && (
            <div className="rounded-3xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 sm:p-8 shadow-sm">
              <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6">
                <div>
                  <span className="text-xs font-semibold text-light-muted dark:text-dark-muted uppercase tracking-wider block mb-1">
                    Active Plan
                  </span>
                  <div className="flex items-center gap-2.5">
                    <h2 className="text-2xl font-extrabold text-light-text dark:text-dark-text">
                      {plan.planName} Tier
                    </h2>
                    <Badge variant={plan.planName === 'FREE' ? 'default' : 'info'}>
                      Current
                    </Badge>
                  </div>
                </div>

                {plan.planName === 'FREE' && (
                  <Button size="sm" onClick={() => setSelectedTier('PRO')}>
                    <Sparkles className="h-4 w-4 mr-1.5" /> Upgrade to Pro
                  </Button>
                )}
              </div>

              {/* Resource meters */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-6 pt-6 border-t border-light-border dark:border-dark-border">
                {/* Documents */}
                <div className="space-y-2">
                  <div className="flex justify-between text-xs">
                    <span className="font-semibold text-light-text dark:text-dark-text">
                      Documents
                    </span>
                    <span className="text-light-muted dark:text-dark-muted font-mono">
                      {plan.documentsUsed} / {plan.documentsLimit}
                    </span>
                  </div>
                  <Progress value={calculatePct(plan.documentsUsed, plan.documentsLimit)} />
                </div>

                {/* Storage */}
                <div className="space-y-2">
                  <div className="flex justify-between text-xs">
                    <span className="font-semibold text-light-text dark:text-dark-text">
                      Storage
                    </span>
                    <span className="text-light-muted dark:text-dark-muted font-mono">
                      {formatBytes(plan.storageUsedBytes)} / {formatBytes(plan.storageLimitBytes)}
                    </span>
                  </div>
                  <Progress value={calculatePct(plan.storageUsedBytes, plan.storageLimitBytes)} />
                </div>

                {/* AI Queries */}
                <div className="space-y-2">
                  <div className="flex justify-between text-xs">
                    <span className="font-semibold text-light-text dark:text-dark-text">
                      AI Queries
                    </span>
                    <span className="text-light-muted dark:text-dark-muted font-mono">
                      {plan.queriesUsed} / {plan.queriesLimit}
                    </span>
                  </div>
                  <Progress value={calculatePct(plan.queriesUsed, plan.queriesLimit)} />
                </div>
              </div>
            </div>
          )}

          {/* Plan Comparison */}
          <div>
            <h3 className="text-lg font-bold text-light-text dark:text-dark-text mb-4">
              Available Tiers
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {[
                {
                  name: 'FREE',
                  price: '$0/mo',
                  docs: PLAN_LIMITS.FREE.documents,
                  storage: formatBytes(PLAN_LIMITS.FREE.storageBytes),
                  queries: PLAN_LIMITS.FREE.queries,
                  current: plan?.planName === 'FREE',
                },
                {
                  name: 'PRO',
                  price: '$49/mo',
                  docs: PLAN_LIMITS.PRO.documents,
                  storage: formatBytes(PLAN_LIMITS.PRO.storageBytes),
                  queries: PLAN_LIMITS.PRO.queries,
                  current: plan?.planName === 'PRO',
                },
                {
                  name: 'ENTERPRISE',
                  price: 'Custom',
                  docs: PLAN_LIMITS.ENTERPRISE.documents.toLocaleString(),
                  storage: formatBytes(PLAN_LIMITS.ENTERPRISE.storageBytes),
                  queries: PLAN_LIMITS.ENTERPRISE.queries.toLocaleString(),
                  current: plan?.planName === 'ENTERPRISE',
                },
              ].map((tier) => (
                <div
                  key={tier.name}
                  className={`rounded-2xl p-6 border flex flex-col justify-between ${
                    tier.current
                      ? 'border-primary bg-primary/5 dark:bg-primary/10'
                      : 'border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card'
                  }`}
                >
                  <div>
                    <div className="flex justify-between items-center mb-2">
                      <span className="text-base font-bold text-light-text dark:text-dark-text">
                        {tier.name}
                      </span>
                      {tier.current && <Badge variant="info">Active</Badge>}
                    </div>
                    <span className="text-2xl font-extrabold text-light-text dark:text-dark-text block mb-4">
                      {tier.price}
                    </span>

                    <ul className="space-y-2 text-xs text-light-muted dark:text-dark-muted mb-6">
                      <li className="flex items-center gap-2">
                        <Check className="h-3.5 w-3.5 text-success" />
                        <span>Up to {tier.docs} indexed documents</span>
                      </li>
                      <li className="flex items-center gap-2">
                        <Check className="h-3.5 w-3.5 text-success" />
                        <span>{tier.storage} dedicated storage</span>
                      </li>
                      <li className="flex items-center gap-2">
                        <Check className="h-3.5 w-3.5 text-success" />
                        <span>{tier.queries} monthly LLM queries</span>
                      </li>
                    </ul>
                  </div>

                  <Button
                    variant={tier.current ? 'outline' : 'primary'}
                    disabled={tier.current}
                    size="sm"
                    onClick={() => {
                      if (tier.name === 'PRO' || tier.name === 'ENTERPRISE') {
                        setSelectedTier(tier.name);
                      }
                    }}
                  >
                    {tier.current ? 'Current Plan' : `Switch to ${tier.name}`}
                  </Button>
                </div>
              ))}
            </div>
            <p className="text-xs italic text-light-muted dark:text-dark-muted mt-3">
              Prices shown are illustrative. Contact sales for enterprise terms.
            </p>
          </div>

          {/* Payment History */}
          <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 shadow-sm">
            <h3 className="text-base font-bold text-light-text dark:text-dark-text mb-4">
              Billing Receipts
            </h3>

            {history.length === 0 ? (
              <p className="text-xs text-light-muted dark:text-dark-muted py-4">
                No past transactions recorded on this account.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs sm:text-sm">
                  <thead>
                    <tr className="border-b border-light-border dark:border-dark-border text-light-muted dark:text-dark-muted text-[11px] uppercase">
                      <th className="py-2.5">Date</th>
                      <th className="py-2.5">Description</th>
                      <th className="py-2.5">Amount</th>
                      <th className="py-2.5 text-right">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-light-border dark:border-dark-border">
                    {history.map((item) => (
                      <tr key={item.id}>
                        <td className="py-3 text-light-muted dark:text-dark-muted">
                          {formatDate(item.date)}
                        </td>
                        <td className="py-3 font-medium text-light-text dark:text-dark-text">
                          {item.description}
                        </td>
                        <td className="py-3 font-mono">
                          ${(item.amount / 100).toFixed(2)}
                        </td>
                        <td className="py-3 text-right">
                          <Badge variant={item.status === 'PAID' ? 'success' : 'warning'}>
                            {item.status}
                          </Badge>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      <Modal
        open={selectedTier !== null}
        onClose={() => setSelectedTier(null)}
        title={`Upgrade to ${selectedTier ?? ''} Tier`}
        size="sm"
        footer={
          <>
            <Button variant="ghost" size="sm" onClick={() => setSelectedTier(null)}>
              Close
            </Button>
            <Button
              size="sm"
              onClick={() => {
                const tier = selectedTier;
                setSelectedTier(null);
                toast.success(
                  'Free Tier Protected',
                  `Paid ${tier ?? ''} billing is disabled in this local environment (no charges enabled).`
                );
              }}
            >
              Got It
            </Button>
          </>
        }
      >
        <p className="text-sm text-light-muted dark:text-dark-muted leading-relaxed">
          Nexus is currently configured to run strictly on the <strong className="text-light-text dark:text-dark-text">Free Tier</strong> with no paid billing gateway or automatic upgrades enabled. Connect Stripe in production to activate {selectedTier} plan upgrades.
        </p>
      </Modal>
    </div>
  );
}
