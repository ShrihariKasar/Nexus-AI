import Navbar from '@/components/marketing/Navbar';
import HeroSection from '@/components/marketing/HeroSection';
import FeaturesSection from '@/components/marketing/FeaturesSection';
import HowItWorks from '@/components/marketing/HowItWorks';
import SolutionsSection from '@/components/marketing/SolutionsSection';
import SecuritySection from '@/components/marketing/SecuritySection';
import PricingSection from '@/components/marketing/PricingSection';
import FAQSection from '@/components/marketing/FAQSection';
import Footer from '@/components/marketing/Footer';

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-light-bg dark:bg-dark-bg text-light-text dark:text-dark-text selection:bg-primary/20 selection:text-primary">
      <Navbar />
      <main>
        <HeroSection />
        <FeaturesSection />
        <HowItWorks />
        <SolutionsSection />
        <SecuritySection />
        <PricingSection />
        <FAQSection />
      </main>
      <Footer />
    </div>
  );
}
