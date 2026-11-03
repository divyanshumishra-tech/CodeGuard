
import { Link } from "react-router-dom";

const codeLines = [
  { number: "01", code: "public class CodeReview {", color: "text-blue-300" },
  { number: "02", code: "  public void analyzeCode() {", color: "text-slate-200" },
  { number: "03", code: "    // Detect code issues", color: "text-slate-500" },
  { number: "04", code: "    scanForVulnerabilities();", color: "text-emerald-300" },
  { number: "05", code: "    improveCodeQuality();", color: "text-emerald-300" },
  { number: "06", code: "  }", color: "text-slate-200" },
  { number: "07", code: "}", color: "text-blue-300" },
];

export default function Hero() {
  return (
    <section className="relative isolate overflow-hidden bg-slate-950 text-white">
      {/* Background glow */}
      <div className="pointer-events-none absolute -left-40 top-10 -z-10 h-96 w-96 rounded-full bg-blue-600/20 blur-[120px]" />
      <div className="pointer-events-none absolute -right-20 top-40 -z-10 h-96 w-96 rounded-full bg-indigo-600/20 blur-[120px]" />

      <div className="mx-auto grid min-h-[calc(100vh-73px)] max-w-7xl items-center gap-14 px-6 py-20 lg:grid-cols-2 lg:px-10 lg:py-24">
        {/* Hero content */}
        <div>
          <div className="mb-7 inline-flex items-center gap-2 rounded-full border border-blue-400/20 bg-blue-500/10 px-4 py-2 text-sm font-medium text-blue-300">
            <span className="h-2 w-2 rounded-full bg-blue-400" />
            AI-Powered Code Intelligence
          </div>

          <h1 className="max-w-2xl text-4xl font-extrabold leading-tight tracking-tight sm:text-5xl lg:text-6xl">
            Write better code.
            <span className="mt-2 block bg-gradient-to-r from-blue-400 to-indigo-400 bg-clip-text text-transparent">
              Build with confidence.
            </span>
          </h1>

          <p className="mt-6 max-w-xl text-base leading-8 text-slate-300 sm:text-lg">
            Analyze code quality, identify potential issues, and get
            actionable recommendations to build cleaner, safer, and
            more maintainable software.
          </p>

          <div className="mt-9 flex flex-col gap-4 sm:flex-row">
            <Link
              to="/register"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-600 px-7 py-3.5 font-semibold text-white shadow-lg shadow-blue-600/20 transition hover:-translate-y-0.5 hover:bg-blue-500"
            >
              Start Analyzing
              <span aria-hidden="true">→</span>
            </Link>

            <a
              href="#features"
              className="inline-flex items-center justify-center rounded-xl border border-white/15 bg-white/5 px-7 py-3.5 font-semibold text-slate-200 transition hover:border-blue-400/40 hover:bg-white/10"
            >
              Explore Features
            </a>
          </div>

          <div className="mt-10 flex flex-wrap gap-x-6 gap-y-3 text-sm text-slate-400">
            <span>✓ Code quality analysis</span>
            <span>✓ Security-focused checks</span>
            <span>✓ Actionable findings</span>
          </div>
        </div>

        {/* Code preview panel */}
        <div className="relative mx-auto w-full max-w-xl">
          <div className="absolute -inset-4 rounded-3xl bg-blue-500/10 blur-2xl" />

          <div className="relative overflow-hidden rounded-2xl border border-white/10 bg-slate-900/95 shadow-2xl shadow-black/30">
            <div className="flex items-center justify-between border-b border-white/10 px-5 py-4">
              <div className="flex items-center gap-2">
                <span className="h-3 w-3 rounded-full bg-red-400" />
                <span className="h-3 w-3 rounded-full bg-amber-400" />
                <span className="h-3 w-3 rounded-full bg-emerald-400" />
              </div>
              <span className="text-xs text-slate-400">
                CodeGuard · Java Analysis
              </span>
            </div>

            <div className="overflow-x-auto px-4 py-6 sm:px-6">
              <div className="min-w-max space-y-3 font-mono text-sm">
                {codeLines.map((line) => (
                  <div key={line.number} className="flex gap-5">
                    <span className="w-5 text-right text-slate-600">
                      {line.number}
                    </span>
                    <code className={line.color}>{line.code}</code>
                  </div>
                ))}
              </div>
            </div>

            <div className="border-t border-white/10 bg-slate-950/70 p-5">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-400">
                  ✓
                </div>
                <div>
                  <p className="font-semibold text-white">
                    Ready for analysis
                  </p>
                  <p className="mt-1 text-xs text-slate-400">
                    Submit your code to inspect supported rules.
                  </p>
                </div>
                <span className="ml-auto rounded-full border border-emerald-400/20 bg-emerald-400/10 px-3 py-1 text-xs text-emerald-300">
                  Preview
                </span>
              </div>
            </div>
          </div>

          <p className="mt-4 text-center text-xs text-slate-500">
            Illustrative code preview — not a live analysis result.
          </p>
        </div>
      </div>
    </section>
  );
}
