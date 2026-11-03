import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../../services/api";

const HISTORY_PAGE_SIZE = 10;

export default function Dashboard() {
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [showForm, setShowForm] = useState(false);

  const [analyses, setAnalyses] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [historyError, setHistoryError] = useState("");
  const [historyPage, setHistoryPage] = useState(0);
  const [historyTotalPages, setHistoryTotalPages] = useState(0);
  const [historyTotalElements, setHistoryTotalElements] = useState(0);

  const [analytics, setAnalytics] = useState(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(true);
  const [analyticsError, setAnalyticsError] = useState("");

  const [form, setForm] = useState({
    projectName: "",
    description: "",
    language: "Java",
  });

  const loadProjects = async () => {
    setLoading(true);
    setError("");

    try {
      const response = await api.get("/projects");
      setProjects(response.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load projects. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  const loadAnalysisHistory = async (page = 0) => {
    setHistoryLoading(true);
    setHistoryError("");

    try {
      const response = await api.get("/analyses", {
        params: {
          page,
          size: HISTORY_PAGE_SIZE,
        },
      });

      const data = response.data;

      setAnalyses(data.content ?? []);
      setHistoryPage(data.number ?? page);
      setHistoryTotalPages(data.totalPages ?? 0);
      setHistoryTotalElements(data.totalElements ?? 0);
    } catch (err) {
      setHistoryError(
        err.response?.data?.message ||
          "Unable to load analysis history. Please try again."
      );
    } finally {
      setHistoryLoading(false);
    }
  };

  const loadAnalytics = async () => {
    setAnalyticsLoading(true);
    setAnalyticsError("");

    try {
      const response = await api.get("/analyses/analytics");
      setAnalytics(response.data);
    } catch (err) {
      setAnalyticsError(
        err.response?.data?.message ||
          "Unable to load analytics. Please try again."
      );
    } finally {
      setAnalyticsLoading(false);
    }
  };

  useEffect(() => {
    loadProjects();
    loadAnalysisHistory(0);
    loadAnalytics();
  }, []);

  const handleChange = (event) => {
    setForm({
      ...form,
      [event.target.name]: event.target.value,
    });
  };

  const handleCreate = async (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");
    setSubmitting(true);

    try {
      await api.post("/projects", form);

      setForm({
        projectName: "",
        description: "",
        language: "Java",
      });

      setShowForm(false);
      setSuccess("Project created successfully.");
      await loadProjects();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to create project. Please try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this project?"
    );

    if (!confirmed) return;

    setError("");
    setSuccess("");

    try {
      await api.delete(`/projects/${id}`);

      setProjects((current) =>
        current.filter((project) => project.id !== id)
      );

      setSuccess("Project deleted successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to delete project. Please try again."
      );
    }
  };

  const formatDate = (dateString) => {
    const date = new Date(dateString);

    if (Number.isNaN(date.getTime())) {
      return "Date unavailable";
    }

    return date.toLocaleString();
  };

  const handlePreviousPage = () => {
    if (historyPage > 0 && !historyLoading) {
      loadAnalysisHistory(historyPage - 1);
    }
  };

  const handleNextPage = () => {
    if (
      historyPage < historyTotalPages - 1 &&
      !historyLoading
    ) {
      loadAnalysisHistory(historyPage + 1);
    }
  };

  return (
    <main className="min-h-screen bg-slate-950 px-4 py-10 text-white sm:px-8">
      <div className="mx-auto max-w-6xl">
        {/* Dashboard Header */}
        <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <p className="mb-2 text-sm font-medium text-cyan-400">
              CODEGUARD WORKSPACE
            </p>

            <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
              Project Dashboard
            </h1>

            <p className="mt-2 text-slate-400">
              Manage your projects and review previous code analyses.
            </p>
          </div>

          <button
            type="button"
            onClick={() => {
              setShowForm((current) => !current);
              setError("");
              setSuccess("");
            }}
            className="rounded-lg bg-cyan-500 px-5 py-3 font-semibold text-slate-950 transition hover:bg-cyan-400"
          >
            {showForm ? "Cancel" : "+ New Project"}
          </button>
        </div>

        {/* General Error Message */}
        {error && (
          <div
            role="alert"
            className="mb-5 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-300"
          >
            {error}
          </div>
        )}

        {/* Success Message */}
        {success && (
          <div
            role="status"
            className="mb-5 rounded-lg border border-emerald-500/30 bg-emerald-500/10 p-4 text-emerald-300"
          >
            {success}
          </div>
        )}

        {/* Create Project Form */}
        {showForm && (
          <form
            onSubmit={handleCreate}
            className="mb-8 rounded-2xl border border-slate-800 bg-slate-900 p-6"
          >
            <h2 className="mb-5 text-xl font-semibold">
              Create a Project
            </h2>

            <div className="grid gap-5 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="projectName"
                  className="mb-2 block text-sm text-slate-300"
                >
                  Project Name *
                </label>

                <input
                  id="projectName"
                  name="projectName"
                  value={form.projectName}
                  onChange={handleChange}
                  required
                  maxLength={255}
                  placeholder="e.g. CodeGuard"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-cyan-400"
                />
              </div>

              <div>
                <label
                  htmlFor="language"
                  className="mb-2 block text-sm text-slate-300"
                >
                  Programming Language *
                </label>

                <select
                  id="language"
                  name="language"
                  value={form.language}
                  onChange={handleChange}
                  required
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-cyan-400"
                >
                  <option>Java</option>
                  <option>JavaScript</option>
                  <option>Python</option>
                  <option>C</option>
                  <option>C++</option>
                  <option>C#</option>
                  <option>TypeScript</option>
                  <option>Go</option>
                  <option>Other</option>
                </select>
              </div>

              <div className="sm:col-span-2">
                <label
                  htmlFor="description"
                  className="mb-2 block text-sm text-slate-300"
                >
                  Description
                </label>

                <textarea
                  id="description"
                  name="description"
                  value={form.description}
                  onChange={handleChange}
                  maxLength={1000}
                  rows={3}
                  placeholder="Describe what this project does..."
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-4 py-3 outline-none focus:border-cyan-400"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="mt-5 rounded-lg bg-cyan-500 px-5 py-3 font-semibold text-slate-950 transition hover:bg-cyan-400 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {submitting ? "Creating..." : "Create Project"}
            </button>
          </form>
        )}

        {/* Analysis Overview */}
        <section className="mb-10">
          <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-xl font-semibold">
                Analysis Overview
              </h2>

              <p className="mt-1 text-sm text-slate-400">
                Summary of your saved code analyses and detected findings.
              </p>
            </div>

            <button
              type="button"
              onClick={loadAnalytics}
              disabled={analyticsLoading}
              className="rounded-lg border border-slate-700 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-cyan-400 hover:text-cyan-300 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {analyticsLoading
                ? "Refreshing..."
                : "Refresh Analytics"}
            </button>
          </div>

          {analyticsError && (
            <div
              role="alert"
              className="mb-4 rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-300"
            >
              <p>{analyticsError}</p>

              <button
                type="button"
                onClick={loadAnalytics}
                disabled={analyticsLoading}
                className="mt-2 text-sm font-semibold underline disabled:opacity-50"
              >
                Try again
              </button>
            </div>
          )}

          {analyticsLoading ? (
            <div className="rounded-2xl border border-slate-800 bg-slate-900 p-8 text-center text-slate-400">
              Loading analytics...
            </div>
          ) : analytics ? (
            <>
              {/* Summary Metrics */}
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
                    <p className="text-sm text-slate-400">
                      {metric.label}
                    </p>

                    <p className="mt-3 text-3xl font-bold tracking-tight text-white">
                      {metric.value ?? 0}
                    </p>
                  </article>
                ))}
              </div>

              {/* Findings by Severity */}
              <div className="mt-5 rounded-2xl border border-slate-800 bg-slate-900 p-5">
                <h3 className="mb-4 font-semibold">
                  Findings by Severity
                </h3>

                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                  {[
                    {
                      label: "Critical",
                      key: "CRITICAL",
                      style: "text-red-300",
                    },
                    {
                      label: "High",
                      key: "HIGH",
                      style: "text-orange-300",
                    },
                    {
                      label: "Medium",
                      key: "MEDIUM",
                      style: "text-amber-300",
                    },
                    {
                      label: "Low",
                      key: "LOW",
                      style: "text-sky-300",
                    },
                    {
                      label: "Info",
                      key: "INFO",
                      style: "text-slate-300",
                    },
                  ].map((severity) => (
                    <div
                      key={severity.key}
                      className="rounded-xl border border-slate-800 bg-slate-950/60 p-4"
                    >
                      <p className={`text-sm ${severity.style}`}>
                        {severity.label}
                      </p>

                      <p className="mt-2 text-2xl font-semibold text-white">
                        {analytics.severityCounts?.[severity.key] ?? 0}
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            </>
          ) : null}
        </section>

        {/* Your Projects */}
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-xl font-semibold">Your Projects</h2>

          <span className="rounded-full bg-slate-800 px-3 py-1 text-sm text-slate-300">
            {projects.length}{" "}
            {projects.length === 1 ? "project" : "projects"}
          </span>
        </div>

        {loading ? (
          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-10 text-center text-slate-400">
            Loading projects...
          </div>
        ) : projects.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-700 bg-slate-900/60 px-6 py-14 text-center">
            <h3 className="text-lg font-semibold">
              No projects yet
            </h3>

            <p className="mt-2 text-slate-400">
              Create your first project to get started with CodeGuard.
            </p>

            <button
              type="button"
              onClick={() => setShowForm(true)}
              className="mt-5 rounded-lg border border-cyan-400 px-5 py-2.5 font-medium text-cyan-300 transition hover:bg-cyan-400/10"
            >
              Create your first project
            </button>
          </div>
        ) : (
          <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
            {projects.map((project) => (
              <article
                key={project.id}
                className="rounded-2xl border border-slate-800 bg-slate-900 p-6 transition hover:border-slate-600"
              >
                <div className="mb-4 flex items-start justify-between gap-3">
                  <h3 className="break-words text-lg font-semibold">
                    {project.projectName}
                  </h3>

                  <span className="shrink-0 rounded-md bg-cyan-400/10 px-2.5 py-1 text-xs font-medium text-cyan-300">
                    {project.language}
                  </span>
                </div>

                <p className="min-h-12 whitespace-pre-wrap break-words text-sm leading-6 text-slate-400">
                  {project.description || "No description provided."}
                </p>

                <div className="mt-5 flex items-center justify-between gap-3 border-t border-slate-800 pt-4">
                  <span className="text-xs text-slate-500">
                    ID: {project.id}
                  </span>

                  <button
                    type="button"
                    onClick={() => handleDelete(project.id)}
                    className="rounded-md px-3 py-2 text-sm font-medium text-red-300 transition hover:bg-red-500/10"
                  >
                    Delete
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}

        {/* Analysis History */}
        <section className="mt-12">
          <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-xl font-semibold">
                Analysis History
              </h2>

              <p className="mt-1 text-sm text-slate-400">
                Your most recent code analysis records.
              </p>
            </div>

            <div className="flex items-center gap-3">
              {!historyLoading && !historyError && (
                <span className="rounded-full bg-slate-800 px-3 py-1 text-sm text-slate-300">
                  {historyTotalElements}{" "}
                  {historyTotalElements === 1
                    ? "analysis"
                    : "analyses"}
                </span>
              )}

              <button
                type="button"
                onClick={() => loadAnalysisHistory(historyPage)}
                disabled={historyLoading}
                className="rounded-lg border border-slate-700 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-cyan-400 hover:text-cyan-300 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {historyLoading ? "Refreshing..." : "Refresh"}
              </button>
            </div>
          </div>

          {historyError && (
            <div
              role="alert"
              className="rounded-lg border border-red-500/30 bg-red-500/10 p-4 text-red-300"
            >
              <p>{historyError}</p>

              <button
                type="button"
                onClick={() => loadAnalysisHistory(historyPage)}
                disabled={historyLoading}
                className="mt-2 text-sm font-semibold underline disabled:opacity-50"
              >
                Try again
              </button>
            </div>
          )}

          {historyLoading ? (
            <div className="rounded-2xl border border-slate-800 bg-slate-900 p-8 text-center text-slate-400">
              Loading analysis history...
            </div>
          ) : !historyError && analyses.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-700 bg-slate-900/60 px-6 py-10 text-center">
              <h3 className="text-lg font-semibold">
                No analyses yet
              </h3>

              <p className="mt-2 text-slate-400">
                Analyze some code to see your history here.
              </p>
            </div>
          ) : !historyError ? (
            <>
              <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900">
                <table className="w-full min-w-[720px] text-left text-sm">
                  <thead className="border-b border-slate-800 bg-slate-950/60 text-slate-400">
                    <tr>
                      <th className="px-5 py-4 font-medium">
                        Analysis ID
                      </th>
                      <th className="px-5 py-4 font-medium">
                        Status
                      </th>
                      <th className="px-5 py-4 font-medium">
                        Findings
                      </th>
                      <th className="px-5 py-4 font-medium">
                        Date
                      </th>
                      <th className="px-5 py-4 font-medium">
                        Action
                      </th>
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

                        <td className="px-5 py-4">
                          <span
                            className={`rounded-full px-2.5 py-1 text-xs font-medium ${
                              analysis.status === "COMPLETED"
                                ? "bg-emerald-400/10 text-emerald-300"
                                : "bg-amber-400/10 text-amber-300"
                            }`}
                          >
                            {analysis.status}
                          </span>
                        </td>

                        <td className="px-5 py-4 text-slate-300">
                          {analysis.findingCount}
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

              {/* History Pagination */}
              <div className="mt-4 flex flex-col gap-3 rounded-xl border border-slate-800 bg-slate-900 p-4 sm:flex-row sm:items-center sm:justify-between">
                <p className="text-sm text-slate-400">
                  Page{" "}
                  <span className="font-semibold text-white">
                    {historyPage + 1}
                  </span>{" "}
                  of{" "}
                  <span className="font-semibold text-white">
                    {Math.max(historyTotalPages, 1)}
                  </span>

                  <span className="ml-2">
                    ({historyTotalElements} total records)
                  </span>
                </p>

                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    onClick={handlePreviousPage}
                    disabled={historyPage === 0 || historyLoading}
                    className="rounded-lg border border-slate-700 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-cyan-400 hover:text-cyan-300 disabled:cursor-not-allowed disabled:opacity-40"
                  >
                    Previous
                  </button>

                  <button
                    type="button"
                    onClick={handleNextPage}
                    disabled={
                      historyTotalPages === 0 ||
                      historyPage >= historyTotalPages - 1 ||
                      historyLoading
                    }
                    className="rounded-lg border border-slate-700 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-cyan-400 hover:text-cyan-300 disabled:cursor-not-allowed disabled:opacity-40"
                  >
                    Next
                  </button>
                </div>
              </div>
            </>
          ) : null}
        </section>
      </div>
    </main>
  );
}