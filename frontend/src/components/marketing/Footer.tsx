import { Link } from 'react-router-dom';
import { ROUTES } from '@/utils/constants';

const CURRENT_YEAR = new Date().getFullYear();

export default function Footer() {
  const currentYear = CURRENT_YEAR;

  return (
    <footer className="bg-light-bg dark:bg-dark-bg border-t border-light-border dark:border-dark-border pt-16 pb-12 transition-colors">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-10 mb-16">
          {/* Brand Column */}
          <div className="lg:col-span-2">
            <Link to="/" className="flex items-center gap-3 mb-4 focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded-lg">
              <img
                src="/logo.png"
                alt="Nexus"
                className="h-7 w-7 object-contain rounded-md"
              />
              <span className="text-lg font-bold tracking-tight text-light-text dark:text-dark-text">
                Nexus
              </span>
            </Link>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary mb-2">
              Connect Knowledge. Know Better.
            </p>
            <p className="text-sm text-light-muted dark:text-dark-muted max-w-sm mb-6 leading-relaxed">
              Enterprise-grade AI knowledge management and Retrieval-Augmented Generation (RAG) platform delivering grounded answers with verifiable source citations.
            </p>
          </div>

          {/* Product Links */}
          <div>
            <h4 className="text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-4">
              Product
            </h4>
            <ul className="space-y-3 text-sm text-light-muted dark:text-dark-muted">
              <li>
                <a href="/#features" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Features
                </a>
              </li>
              <li>
                <a href="/#how-it-works" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  How It Works
                </a>
              </li>
              <li>
                <a href="/#solutions" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Solutions
                </a>
              </li>
              <li>
                <a href="/#security" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Security
                </a>
              </li>
              <li>
                <a href="/#pricing" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Pricing
                </a>
              </li>
            </ul>
          </div>

          {/* Resources Links */}
          <div>
            <h4 className="text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-4">
              Resources
            </h4>
            <ul className="space-y-3 text-sm text-light-muted dark:text-dark-muted">
              <li>
                <Link to={ROUTES.DOCS} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Documentation
                </Link>
              </li>
              <li>
                <Link to={ROUTES.DOCS} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  API Reference
                </Link>
              </li>
              <li>
                <a href="/#faq" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Help Center & FAQ
                </a>
              </li>
              <li>
                <a href="/#security" className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Security Overview
                </a>
              </li>
            </ul>
          </div>

          {/* Platform Access */}
          <div>
            <h4 className="text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-4">
              Platform
            </h4>
            <ul className="space-y-3 text-sm text-light-muted dark:text-dark-muted">
              <li>
                <Link to={ROUTES.LOGIN} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Sign In
                </Link>
              </li>
              <li>
                <Link to={ROUTES.REGISTER} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  Get Started Free
                </Link>
              </li>
              <li>
                <Link to={ROUTES.DASHBOARD} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
                  App Dashboard
                </Link>
              </li>
            </ul>
          </div>
        </div>

        {/* Bottom Bar */}
        <div className="pt-8 border-t border-light-border dark:border-dark-border flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-light-muted dark:text-dark-muted">
          <p>© {currentYear} Nexus. All rights reserved.</p>
          <div className="flex flex-wrap justify-center gap-5">
            <Link to={ROUTES.PRIVACY} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
              Privacy Policy
            </Link>
            <Link to={ROUTES.TERMS} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
              Terms of Service
            </Link>
            <Link to={ROUTES.COOKIES} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
              Cookie Policy
            </Link>
            <Link to={ROUTES.AUP} className="hover:text-light-text dark:hover:text-dark-text transition-colors">
              Acceptable Use
            </Link>
          </div>
        </div>
      </div>
    </footer>
  );
}
