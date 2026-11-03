
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../../services/api";

export default function AnalysisDetails() {
  const { id } = useParams();

  const [analysis, setAnalysis] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [aiRecommendations, setAiRecommendations] = useState("");
  const [aiLoading, setAiLoading] = useState(false);
  const [aiError, setAiError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function fetchAnalysis() {
      try {
        setLoading(true);
        setError("");

        const response = await api.get(`/analyses/${id}`);

        if (!cancelled) {
          setAnalysis(response.data);
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err.response?.status === 404
              ? "Analysis not found or you do not have access to it."
              : err.response?.status === 401
                ? "Your session has expired. Please log in again."
                : "Unable to load analysis details. Please try again."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    fetchAnalysis();

    return () => {
      cancelled = true;
    };
  }, [id]);

  async function handleGenerateRecommendations() {
    if (aiLoading) return;

    setAiLoading(true);
    setAiError("");
    setAiRecommendations("");

    try {
      const response = await api.post(
        `/analyses/${id}/recommendations`
      );

      if (typeof response.data !== "string" || !response.data.trim()) {
        throw new Error("The AI service returned an empty response.");
      }

      setAiRecommendations(response.data);
    } catch (err) {
      const status = err.response?.status;

      setAiError(
        status === 401
          ? "Your session has expired. Please log in again."
          : status === 404
            ? "Analysis not found or you do not have access to it."
            : err.response
              ? "Unable to generate AI recommendations. The AI service may be temporarily unavailable."
              : err.message === "The AI service returned an empty response."
                ? err.message
                : "Unable to connect to CodeGuard. Check that the backend is running and try again."
      );
    } finally {
      setAiLoading(false);
    }
  }

  if (loading) {
    return (
      <div className="p-6 text-slate-300">
        Loading analysis details...
      </div>
    );
  }

  if (error) {
    return (
      <div className="space-y-4 p-6">
        <p className="text-red-400">{error}</p>
        <Link
          to="/dashboard"
          className="text-indigo-400 hover:text-indigo-300"
        >
          Back to Dashboard
        </Link>
      </div>
    );
  }

  if (!analysis) {
    return null;
  }

  return (
    <div className="space-y-6 p-6 text-slate-100">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">
            Analysis #{analysis.id}
          </h1>
          <p className="mt-1 text-sm text-slate-400">
            Created:{" "}
            {analysis.createdAt
              ? new Date(analysis.createdAt).toLocaleString()
              : "Not available"}
          </p>
        </div>

        <Link
          to="/dashboard"
          className="rounded-lg border border-slate-600 px-4 py-2 hover:bg-slate-800"
        >
          Back to Dashboard
        </Link>
      </div>

      <section className="rounded-xl border border-slate-700 bg-slate-900 p-5">
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <p className="text-sm text-slate-400">Status</p>
            <p className="mt-1 font-semibold">{analysis.status}</p>
          </div>

          <div>
            <p className="text-sm text-slate-400">Total Findings</p>
            <p className="mt-1 text-2xl font-bold text-indigo-400">
              {analysis.findingCount}
            </p>
          </div>
        </div>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold">Source Code</h2>
        <pre className="overflow-x-auto whitespace-pre-wrap break-words rounded-xl border border-slate-700 bg-slate-950 p-4 text-sm text-slate-200">
          <code>{analysis.sourceCode}</code>
        </pre>
      </section>

      <section className="space-y-4">
        <h2 className="text-xl font-semibold">Analysis Findings</h2>

        {!analysis.findings || analysis.findings.length === 0 ? (
          <p className="rounded-xl border border-slate-700 p-4 text-slate-400">
            No saved finding details are available for this analysis.
          </p>
        ) : (
          analysis.findings.map((finding, index) => (
            <article
              key={`${finding.ruleId}-${finding.line}-${index}`}
              className="space-y-3 rounded-xl border border-slate-700 bg-slate-900 p-5"
            >
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded-md bg-indigo-500/15 px-3 py-1 text-sm font-semibold text-indigo-300">
                  {finding.ruleId}
                </span>

                <span className="rounded-md bg-amber-500/15 px-3 py-1 text-sm text-amber-300">
                  {finding.severity}
                </span>
              </div>

              <h3 className="text-lg font-semibold">
                {finding.title}
              </h3>

              <pre className="overflow-x-auto whitespace-pre-wrap break-words rounded-lg bg-slate-950 p-3 text-sm">
                <code>{finding.evidence}</code>
              </pre>

              <p className="text-sm leading-6 text-slate-300">
                {finding.explanation}
              </p>

              <p className="text-sm text-slate-400">
                Line: {finding.line}
              </p>

              <p className="text-sm leading-6 text-indigo-300">
                <strong>Static recommendation:</strong>{" "}
                {finding.recommendation || "No recommendation provided."}
              </p>
            </article>
          ))
        )}
      </section>

      <section className="space-y-4 rounded-xl border border-indigo-500/30 bg-slate-900 p-5">
        <div>
          <h2 className="text-xl font-semibold">
            AI-Powered Recommendations
          </h2>
          <p className="mt-2 text-sm leading-6 text-slate-400">
            Generate additional remediation guidance based on the saved
            findings for this analysis.
          </p>
        </div>

        <button
          type="button"
          onClick={handleGenerateRecommendations}
          disabled={aiLoading}
          className="rounded-lg bg-indigo-600 px-4 py-2 font-medium text-white transition hover:bg-indigo-500 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {aiLoading
            ? "Generating recommendations..."
            : aiRecommendations
              ? "Regenerate AI Recommendations"
              : "Generate AI Recommendations"}
        </button>

        {aiLoading && (
          <p role="status" className="text-sm text-slate-300">
            Analyzing findings and preparing recommendations...
          </p>
        )}

        {aiError && (
          <div
            role="alert"
            className="rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-300"
          >
            {aiError}
          </div>
        )}

        {aiRecommendations && (
          <div
            aria-live="polite"
            className="whitespace-pre-wrap break-words rounded-lg border border-slate-700 bg-slate-950 p-4 text-sm leading-7 text-slate-200"
          >
            {aiRecommendations}
          </div>
        )}
      </section>
    </div>
  );
}
