import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Sun, Moon, Menu, X } from 'lucide-react';
import { useTheme } from '@/hooks/useTheme';
import { ROUTES } from '@/utils/constants';

export default function Navbar() {
  const { theme, setTheme } = useTheme();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const location = useLocation();

  const navLinks = [
    { label: 'Features', href: '/#features', isInternal: false },
    { label: 'How It Works', href: '/#how-it-works', isInternal: false },
    { label: 'Solutions', href: '/#solutions', isInternal: false },
    { label: 'Security', href: '/#security', isInternal: false },
    { label: 'Pricing', href: '/#pricing', isInternal: false },
    { label: 'Documentation', href: ROUTES.DOCS, isInternal: true },
  ];

  return (
    <header className="sticky top-0 z-50 w-full border-b border-light-border dark:border-dark-border bg-light-bg/95 dark:bg-dark-bg/95 backdrop-blur-md transition-colors duration-200">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex h-16 items-center justify-between gap-6">
          {/* Logo & Brand */}
          <Link
            to="/"
            className="flex items-center gap-3 shrink-0 focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded-lg active:scale-95 transition-transform"
          >
            <img
              src="/logo.png"
              alt="Nexus"
              className="h-8 w-8 object-contain rounded-md"
            />
            <span className="text-lg font-bold tracking-tight text-light-text dark:text-dark-text">
              Nexus
            </span>
          </Link>

          {/* Desktop Nav Links */}
          <nav className="hidden md:flex items-center gap-8 text-sm font-medium">
            {navLinks.map((link) => {
              const isCurrent = link.isInternal && location.pathname === link.href;

              return link.isInternal ? (
                <Link
                  key={link.href}
                  to={link.href}
                  className={`relative py-1 transition-colors duration-150 focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded ${
                    isCurrent
                      ? 'text-primary font-semibold'
                      : 'text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text'
                  }`}
                >
                  {link.label}
                  {isCurrent && (
                    <span className="absolute bottom-0 left-0 right-0 h-0.5 bg-primary rounded-full" />
                  )}
                </Link>
              ) : (
                <a
                  key={link.href}
                  href={link.href}
                  className="py-1 text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text transition-colors duration-150 focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded"
                >
                  {link.label}
                </a>
              );
            })}
          </nav>

          {/* Right Action Items */}
          <div className="flex items-center gap-3">
            {/* Theme Toggle */}
            <button
              type="button"
              onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
              className="p-2 rounded-lg text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated active:scale-90 transition-all focus:outline-none focus-visible:ring-2 focus-visible:ring-primary"
              aria-label="Toggle theme"
            >
              {theme === 'dark' ? (
                <Sun className="h-4 w-4 transition-transform rotate-0 hover:rotate-45" />
              ) : (
                <Moon className="h-4 w-4 transition-transform rotate-0 hover:-rotate-12" />
              )}
            </button>

            {/* Sign In */}
            <Link
              to={ROUTES.LOGIN}
              className="hidden sm:inline-flex text-sm font-medium text-light-text dark:text-dark-text hover:text-primary transition-colors px-3 py-2 active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded-lg"
            >
              Sign In
            </Link>

            {/* Get Started CTA */}
            <Link
              to={ROUTES.REGISTER}
              className="inline-flex items-center justify-center text-sm font-semibold text-white bg-primary hover:bg-primary-hover active:scale-[0.98] px-4 py-2 rounded-lg shadow-sm transition-all focus:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
            >
              Get Started Free
            </Link>

            {/* Mobile Menu Trigger */}
            <button
              type="button"
              onClick={() => setMobileMenuOpen((open) => !open)}
              className="md:hidden p-2 rounded-lg text-light-muted dark:text-dark-muted hover:bg-light-elevated dark:hover:bg-dark-elevated active:scale-95 transition-all focus:outline-none focus-visible:ring-2 focus-visible:ring-primary"
              aria-label="Open navigation menu"
            >
              {mobileMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>

        {/* Mobile Navigation Drawer with smooth slide/fade */}
        <div
          className={`md:hidden overflow-hidden transition-all duration-300 ease-in-out border-t border-light-border dark:border-dark-border ${
            mobileMenuOpen ? 'max-h-96 opacity-100 py-4' : 'max-h-0 opacity-0 py-0'
          }`}
        >
          <div className="space-y-2">
            {navLinks.map((link) =>
              link.isInternal ? (
                <Link
                  key={link.href}
                  to={link.href}
                  onClick={() => setMobileMenuOpen(false)}
                  className="block px-3 py-2 rounded-lg text-sm font-medium text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                >
                  {link.label}
                </Link>
              ) : (
                <a
                  key={link.href}
                  href={link.href}
                  onClick={() => setMobileMenuOpen(false)}
                  className="block px-3 py-2 rounded-lg text-sm font-medium text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                >
                  {link.label}
                </a>
              )
            )}
            <div className="pt-2 border-t border-light-border dark:border-dark-border">
              <Link
                to={ROUTES.LOGIN}
                onClick={() => setMobileMenuOpen(false)}
                className="block px-3 py-2 rounded-lg text-sm font-medium text-light-text dark:text-dark-text"
              >
                Sign In
              </Link>
            </div>
          </div>
        </div>
      </div>
    </header>
  );
}
