import { useState } from "react";
import api from "../../services/api";

export default function Upload() {
  const [code, setCode] = useState("");
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");

  const handleAnalyze = async () => {
    if (!code.trim()) {
      setError("Please enter Java code before starting the analysis.");
      return;
    }

    setLoading(true);
    setError("");
    setResult(null);

    try {
      const response = await api.post("/analyses", {
        sourceCode: code,
      });

      setResult(response.data);
    } catch (err) {
      const responseData = err.response?.data;
      const status = err.response?.status;

      setError(
        typeof responseData?.detail === "string"
          ? responseData.detail
          : typeof responseData?.message === "string"
            ? responseData.message
            : status === 401 || status === 403
              ? "Your session may be invalid or expired. Please sign in again."
              : status === 400
                ? "The submitted code was rejected. Please check your input."
                : "Unable to analyze the code. Please check the backend and try again."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleClear = () => {
    setCode("");
    setResult(null);
    setError("");
  };

  return (
    <div className="mx-auto w-full max-w-6xl space-y-6 p-4 md:p-8">
      {/* Page Header */}
      <header>
        <p className="text-sm font-medium uppercase tracking-wider text-indigo-400">
          CodeGuard / Analysis
        </p>

        <h1 className="mt-2 text-3xl font-bold text-white">
          Analyze Code
        </h1>

        <p className="mt-2 text-sm text-slate-400">
          Inspect your Java code and identify potential code quality issues.
        </p>
      </header>

      {/* Editor */}
      <section className="overflow-hidden rounded-xl border border-slate-700 bg-slate-900">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-700 px-5 py-4">
          <div>
            <h2 className="font-semibold text-white">Source Code Editor</h2>
            <p className="mt-1 text-xs text-slate-400">
              Paste your source code below.
            </p>
          </div>

          <span className="rounded-lg border border-slate-700 bg-slate-800 px-3 py-2 text-sm text-slate-300">
            Java
          </span>
        </div>

        <div className="p-4">
          <textarea
            value={code}
            onChange={(event) => {
              setCode(event.target.value);
              setError("");
            }}
            placeholder={`public class Main {
    public static void main(String[] args) {
        System.out.println("Hello, CodeGuard!");
    }
}`}
            spellCheck={false}
            maxLength={200000}
            rows={16}
            aria-label="Java source code"
            className="w-full resize-y rounded-lg border border-slate-700 bg-slate-950 p-4 font-mono text-sm leading-6 text-slate-200 outline-none placeholder:text-slate-600 focus:border-indigo-500"
          />

          <div className="mt-2 flex justify-between gap-3 text-xs text-slate-500">
            <span>Java static analysis</span>
            <span>{code.length.toLocaleString()} / 200,000</span>
          </div>
        </div>

        <div className="flex flex-wrap justify-between gap-3 border-t border-slate-700 px-5 py-4">
          <button
            type="button"
            onClick={handleClear}
            disabled={loading}
            className="rounded-lg border border-slate-600 px-4 py-2 text-sm text-slate-300 transition hover:bg-slate-800 disabled:opacity-50"
          >
            Clear Code
          </button>

          <button
            type="button"
            onClick={handleAnalyze}
            disabled={loading || !code.trim()}
            className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-500 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {loading ? "Analyzing..." : "Analyze Code"}
          </button>
        </div>
      </section>

      {/* Error */}
      {error && (
        <div
          role="alert"
          className="rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-sm text-red-300"
        >
          {error}
        </div>
      )}

      {/* Results */}
      {result && (
        <section className="space-y-5 rounded-xl border border-slate-700 bg-slate-900 p-5">
          <div>
            <p className="text-sm text-slate-400">Analysis Status</p>
            <h2 className="mt-1 text-xl font-bold text-white">
              {result.status ?? "Completed"}
            </h2>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="rounded-lg border border-slate-700 bg-slate-800/50 p-4">
              <p className="text-sm text-slate-400">Total Findings</p>
              <p className="mt-2 text-3xl font-bold text-indigo-400">
                {result.findingCount ?? result.findings?.length ?? 0}
              </p>
            </div>
          </div>

          <div>
            <h3 className="mb-3 font-semibold text-white">
              Analysis Findings
            </h3>

            {result.findings?.length > 0 ? (
              <div className="space-y-3">
                {result.findings.map((finding, index) => (
                  <article
                    key={`${finding.ruleId ?? "finding"}-${finding.line ?? "no-line"}-${index}`}
                    className="rounded-lg border border-slate-700 bg-slate-800/40 p-4"
                  >
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="rounded-md bg-indigo-500/10 px-2 py-1 text-xs font-semibold text-indigo-300">
                        {finding.ruleId ?? "Code Issue"}
                      </span>

                      {finding.severity && (
                        <span className="rounded-md bg-amber-500/10 px-2 py-1 text-xs text-amber-300">
                          {finding.severity}
                        </span>
                      )}
                    </div>

                    <p className="mt-3 text-sm leading-6 text-slate-200">
                      {finding.title ?? "Potential issue detected"}
                    </p>

                    {finding.evidence && (
                      <pre className="mt-3 overflow-x-auto rounded-md bg-slate-950 p-3 text-xs text-slate-300">
                        <code>{finding.evidence}</code>
                      </pre>
                    )}

                    {finding.explanation && (
                      <p className="mt-2 text-sm leading-6 text-slate-400">
                        {finding.explanation}
                      </p>
                    )}

                    {finding.line != null && (
                      <p className="mt-2 text-xs text-slate-400">
                        Line: {finding.line}
                      </p>
                    )}

                    {finding.recommendation && (
                      <p className="mt-3 text-sm leading-6 text-indigo-300">
                        <span className="font-semibold">Recommendation: </span>
                        {finding.recommendation}
                      </p>
                    )}
                  </article>
                ))}
              </div>
            ) : (
              <p className="rounded-lg border border-slate-700 bg-slate-800/40 p-4 text-sm text-slate-300">
                No findings were returned by the analyzer.
              </p>
            )}
          </div>
        </section>
      )}
    </div>
  );
}