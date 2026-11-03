
import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../../services/api";
import { fetchAllAnalyses } from "./reportUtils";

const PAGE_SIZE = 100;

const SEVERITIES = [
  { label: "Critical", key: "CRITICAL", style: "text-red-300" },
  { label: "High", key: "HIGH", style: "text-orange-300" },
  { label: "Medium", key: "MEDIUM", style: "text-amber-300" },
  { label: "Low", key: "LOW", style: "text-sky-300" },
  { label: "Info", key: "INFO", style: "text-slate-300" },
];

function formatDate(value) {
  if (!value) return "Date unavailable";

  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? "Date unavailable"
    : date.toLocaleString();
}

function getFindingCount(analysis) {
  if (Array.isArray(analysis.findings)) {
    return analysis.findings.length;
  }

  return analysis.findingCount ?? 0;
}

function csvCell(value) {
  let text = String(value ?? "");

  // Prevent spreadsheet formula injection in exported values.
  if (/^[\s]*[=+\-@]/.test(text)) {
    text = `'${text}`;
  }

  return `"${text.replace(/"/g, '""')}"`;
}

function downloadCsv(rows) {
  const csv = rows.map((row) => row.map(csvCell).join(",")).join("\r\n");

  const blob = new Blob(["\uFEFF", csv], {
    type: "text/csv;charset=utf-8;",
  });

  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");

  link.href = url;
  link.download = `codeguard-report-${new Date()
    .toISOString()
    .slice(0, 10)}.csv`;

  document.body.appendChild(link);
  link.click();
  link.remove();

  // Allow the browser to begin processing the download before cleanup.
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export default function Reports() {
  const [analytics, setAnalytics] = useState(null);
  const [analyses, setAnalyses] = useState([]);

  const [analyticsLoading, setAnalyticsLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(true);

  const [analyticsError, setAnalyticsError] = useState("");
  const [historyError, setHistoryError] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);

  const loadAnalytics = useCallback(async () => {
    setAnalyticsLoading(true);
    setAnalyticsError("");

    try {
      const response = await api.get("/analyses/analytics");
      setAnalytics(response.data);
    } catch (error) {
      setAnalyticsError(
        error.response?.data?.message ||
          "Unable to load report analytics."
      );
    } finally {
      setAnalyticsLoading(false);
    }
  }, []);

  const loadAllAnalyses = useCallback(async () => {
    setHistoryLoading(true);
    setHistoryError("");

    try {
      const allAnalyses = await fetchAllAnalyses(api, PAGE_SIZE);
      setAnalyses(allAnalyses);
    } catch (error) {
      setHistoryError(
        error.response?.data?.message ||
          "Unable to load report history."
      );
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAnalytics();
    loadAllAnalyses();
  }, [loadAnalytics, loadAllAnalyses, refreshKey]);

  const handleExport = () => {
    if (
      !analytics ||
      analyticsLoading ||
      Boolean(analyticsError) ||
      historyLoading ||
      Boolean(historyError)
    ) {
      return;
    }

    const rows = [
      ["CodeGuard Analysis Report"],
      ["Generated At", new Date().toISOString()],
      [],
      ["Metric", "Value"],
      ["Total Analyses", analytics.totalAnalyses ?? 0],
      ["Total Findings", analytics.totalFindings ?? 0],
      ["Completed Analyses", analytics.completedAnalyses ?? 0],
      [],
      ["Severity", "Count"],
      ...SEVERITIES.map(({ label, key }) => [
        label,
        analytics.severityCounts?.[key] ?? 0,
      ]),
      [],
      [
        "Analysis ID",
        "Project ID",
        "Status",
        "Finding Count",
        "Created At",
      ],
      ...analyses.map((analysis) => [
        analysis.id,
        analysis.projectId ?? "",
        analysis.status ?? "UNKNOWN",
        getFindingCount(analysis),
        analysis.createdAt ?? "",
      ]),
    ];

    downloadCsv(rows);
  };

  const refreshReports = () => {
    setRefreshKey((current) => current + 1);
  };

  const busy = analyticsLoading || historyLoading;

  const exportDisabled =
    !analytics ||
    analyticsLoading ||
    Boolean(analyticsError) ||
    historyLoading ||
    Boolean(historyError);

  return (
    <main className="min-h-screen bg-slate-950 px-4 py-10 text-white sm:px-8">
      <div className="mx-auto max-w-6xl">
        <header className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <p className="mb-2 text-sm font-medium text-cyan-400">
              CODEGUARD WORKSPACE
            </p>

            <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
              Reports
            </h1>

            <p className="mt-2 text-slate-400">
              Review your saved code analyses and export a report.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              onClick={refreshReports}
              disabled={busy}
              className="rounded-lg border border-slate-700 px-4 py-3 font-medium text-slate-200 transition hover:border-cyan-400 hover:text-cyan-300 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {busy ? "Refreshing..." : "Refresh Reports"}
            </button>

            <button
              type="button"
              onClick={handleExport}
              disabled={exportDisabled}
              className="rounded-lg bg-cyan-500 px-5 py-3 font-semibold text-slate-950 transition hover:bg-cyan-400 disabled:cursor-not-allowed disabled:opacity-50"
            >
              Export CSV
            </button>
          </div>
        </header>

        {analyticsError && (
          <div
            role="alert"
            className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-300"
          >
            <p>{analyticsError}</p>
            <button
              type="button"
              onClick={loadAnalytics}
              className="mt-2 text-sm font-semibold underline"
            >
              Retry analytics
            </button>
          </div>
        )}

        <section className="mb-10">
          <h2 className="mb-5 text-xl font-semibold">Report Summary</h2>

          {analyticsLoading ? (
            <div className="rounded-2xl border border-slate-800 bg-slate-900 p-8 text-center text-slate-400">
              Loading report summary...
            </div>
          ) : analytics ? (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {[
                {
                  label: "Total Analyses",
                  value: analytics.totalAnalyses,
                },
                {
                  label: "Total Findings",
                  value: analytics.totalFindings,
                },
                {
                  label: "Completed Analyses",
                  value: analytics.completedAnalyses,
                },
              ].map((metric) => (
                <article
                  key={metric.label}
                  className="rounded-2xl border border-slate-800 bg-slate-900 p-5"
                >
                  <p className="text-sm text-slate-400">{metric.label}</p>
                  <p className="mt-3 text-3xl font-bold tracking-tight">
                    {metric.value ?? 0}
                  </p>
                </article>
              ))}
            </div>
          ) : null}

          {!analyticsLoading && analytics && (
            <div className="mt-5 rounded-2xl border border-slate-800 bg-slate-900 p-5">
              <h3 className="mb-4 font-semibold">Findings by Severity</h3>

              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                {SEVERITIES.map(({ label, key, style }) => (
                  <article
                    key={key}
                    className="rounded-xl border border-slate-800 bg-slate-950/60 p-4"
                  >
                    <p className={`text-sm ${style}`}>{label}</p>
                    <p className="mt-2 text-2xl font-semibold">
                      {analytics.severityCounts?.[key] ?? 0}
                    </p>
                  </article>
                ))}
              </div>
            </div>
          )}
        </section>

        <section>
          <div className="mb-5 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-xl font-semibold">
                Analysis Report History
              </h2>
              <p className="mt-1 text-sm text-slate-400">
                Saved analyses and their report details.
              </p>
            </div>

            {!historyLoading && !historyError && (
              <span className="rounded-full bg-slate-800 px-3 py-1 text-sm text-slate-300">
                {analyses.length} records loaded
              </span>
            )}
          </div>

          {historyError && (
            <div
              role="alert"
              className="rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-300"
            >
              <p>{historyError}</p>
              <button
                type="button"
                onClick={loadAllAnalyses}
                className="mt-2 text-sm font-semibold underline"
              >
                Retry report history
              </button>
            </div>
          )}

          {historyLoading ? (
            <div className="rounded-2xl border border-slate-800 bg-slate-900 p-8 text-center text-slate-400">
              Loading analysis records...
            </div>
          ) : !historyError && analyses.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-700 bg-slate-900/60 px-6 py-12 text-center">
              <h3 className="text-lg font-semibold">No reports available</h3>
              <p className="mt-2 text-slate-400">
                Analyze some code to generate your first report.
              </p>
              <Link
                to="/upload"
                className="mt-5 inline-block rounded-lg bg-cyan-500 px-5 py-3 font-semibold text-slate-950 transition hover:bg-cyan-400"
              >
                Analyze Code
              </Link>
            </div>
          ) : !historyError ? (
            <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900">
              <table className="w-full min-w-[760px] text-left text-sm">
                <thead className="border-b border-slate-800 bg-slate-950/60 text-slate-400">
                  <tr>
                    <th className="px-5 py-4 font-medium">Analysis ID</th>
                    <th className="px-5 py-4 font-medium">Project ID</th>
                    <th className="px-5 py-4 font-medium">Status</th>
                    <th className="px-5 py-4 font-medium">Findings</th>
                    <th className="px-5 py-4 font-medium">Created At</th>
                    <th className="px-5 py-4 font-medium">Action</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-slate-800">
                  {analyses.map((analysis) => (
                    <tr
                      key={analysis.id}
                      className="transition hover:bg-slate-800/40"
                    >
                      <td className="px-5 py-4 font-medium">
                        #{analysis.id}
                      </td>
                      <td className="px-5 py-4 text-slate-300">
                        {analysis.projectId ?? "—"}
                      </td>
                      <td className="px-5 py-4">
                        <span
                          className={`rounded-full px-2.5 py-1 text-xs font-medium ${
                            analysis.status === "COMPLETED"
                              ? "bg-emerald-400/10 text-emerald-300"
                              : "bg-amber-400/10 text-amber-300"
                          }`}
                        >
                          {analysis.status ?? "UNKNOWN"}
                        </span>
                      </td>
                      <td className="px-5 py-4 text-slate-300">
                        {getFindingCount(analysis)}
                      </td>
                      <td className="px-5 py-4 text-slate-400">
                        {formatDate(analysis.createdAt)}
                      </td>
                      <td className="px-5 py-4">
                        <Link
                          to={`/analyses/${analysis.id}`}
                          className="whitespace-nowrap font-medium text-cyan-300 transition hover:text-cyan-200 hover:underline"
                        >
                          View Details
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : null}
        </section>

        <footer className="mt-8 text-sm text-slate-500">
          Reports include analysis metadata and aggregate severity counts.
          Source code is not included in the CSV export.
        </footer>
      </div>
    </main>
  );
}
