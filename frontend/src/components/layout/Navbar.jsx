
import { Link, useLocation } from "react-router-dom";
import { useState } from "react";

export default function Navbar() {
  const [menuOpen, setMenuOpen] = useState(false);
  const location = useLocation();

  const homeLink = (hash) =>
    location.pathname === "/" ? hash : `/${hash}`;

  return (
    <header className="sticky top-0 z-50 border-b border-white/10 bg-slate-950/90 backdrop-blur-xl">
      <nav className="mx-auto flex max-w-7xl items-center justify-between px-6 py-4 lg:px-10">

        <Link to="/" className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-600 font-bold text-white shadow-lg shadow-blue-600/20">
            CG
          </div>
          <span className="text-xl font-bold tracking-tight text-white">
            Code<span className="text-blue-500">Guard</span>
          </span>
        </Link>

        <div className="hidden items-center gap-8 md:flex">
          <a href={homeLink("#features")} className="text-sm text-slate-300 transition hover:text-white">
            Features
          </a>
          <a href={homeLink("#workflow")} className="text-sm text-slate-300 transition hover:text-white">
            How It Works
          </a>
          <a href={homeLink("#tech-stack")} className="text-sm text-slate-300 transition hover:text-white">
            Technology
          </a>
        </div>

        <div className="hidden items-center gap-4 md:flex">
          <Link to="/login" className="text-sm font-medium text-slate-300 transition hover:text-white">
            Sign In
          </Link>
          <Link
            to="/register"
            className="rounded-xl bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-500"
          >
            Get Started
          </Link>
        </div>

        <button
          type="button"
          className="rounded-lg border border-white/15 px-3 py-2 text-white md:hidden"
          onClick={() => setMenuOpen(!menuOpen)}
          aria-label="Toggle navigation menu"
          aria-expanded={menuOpen}
        >
          {menuOpen ? "Close" : "Menu"}
        </button>
      </nav>

      {menuOpen && (
        <div className="flex flex-col gap-4 border-t border-white/10 bg-slate-950 px-6 py-5 md:hidden">
          <a href={homeLink("#features")} onClick={() => setMenuOpen(false)}>
            Features
          </a>
          <a href={homeLink("#workflow")} onClick={() => setMenuOpen(false)}>
            How It Works
          </a>
          <a href={homeLink("#tech-stack")} onClick={() => setMenuOpen(false)}>
            Technology
          </a>
          <Link to="/login" onClick={() => setMenuOpen(false)}>
            Sign In
          </Link>
          <Link
            to="/register"
            onClick={() => setMenuOpen(false)}
            className="rounded-lg bg-blue-600 px-4 py-3 text-center font-semibold text-white"
          >
            Get Started
          </Link>
        </div>
      )}
    </header>
  );
}
