import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/useAuth";

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    email: "",
    password: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const handleChange = (event) => {
    setForm({
      ...form,
      [event.target.name]: event.target.value,
    });
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    setError("");
    setLoading(true);

    try {
      await login(form.email, form.password);

      // Login successful
      navigate("/dashboard");
    } catch (err) {
      console.error("Login error:", err);

      const backendMessage =
        err.response?.data?.message ||
        err.response?.data?.error ||
        (typeof err.response?.data === "string"
          ? err.response.data
          : null);

      setError(
        backendMessage ||
          "Invalid email or password. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 text-white flex items-center justify-center px-4 py-10">
      <div className="w-full max-w-5xl grid md:grid-cols-2 bg-slate-900 rounded-2xl overflow-hidden shadow-2xl border border-slate-800">

        {/* Left Section */}
        <div className="hidden md:flex flex-col justify-center bg-gradient-to-br from-blue-700 via-indigo-700 to-purple-800 p-10">
          <div>
            <div className="w-14 h-14 rounded-xl bg-white/15 flex items-center justify-center text-2xl font-bold mb-6">
              CG
            </div>

            <h1 className="text-4xl font-bold leading-tight">
              Welcome back
            </h1>

            <p className="mt-4 text-blue-100 text-lg leading-relaxed">
              Sign in to CodeGuard and continue analyzing,
              improving, and securing your code.
            </p>
          </div>

          <div className="mt-10 space-y-4 text-blue-50">
            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>Static code analysis</span>
            </div>

            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>Security vulnerability detection</span>
            </div>

            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>AI-powered recommendations</span>
            </div>
          </div>
        </div>

        {/* Login Form */}
        <div className="p-8 sm:p-10 md:p-12">
          <div className="mb-8">
            <p className="text-blue-400 font-medium mb-2">
              CodeGuard
            </p>

            <h2 className="text-3xl font-bold">
              Sign in to your account
            </h2>

            <p className="text-slate-400 mt-2">
              Enter your credentials to access your dashboard.
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">

            {/* Email */}
            <div>
              <label
                htmlFor="email"
                className="block text-sm font-medium text-slate-300 mb-2"
              >
                Email Address
              </label>

              <input
                id="email"
                name="email"
                type="email"
                value={form.email}
                onChange={handleChange}
                placeholder="you@example.com"
                autoComplete="email"
                required
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-4 py-3 text-white placeholder-slate-500 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
              />
            </div>

            {/* Password */}
            <div>
              <label
                htmlFor="password"
                className="block text-sm font-medium text-slate-300 mb-2"
              >
                Password
              </label>

              <div className="relative">
                <input
                  id="password"
                  name="password"
                  type={showPassword ? "text" : "password"}
                  value={form.password}
                  onChange={handleChange}
                  placeholder="Enter your password"
                  autoComplete="current-password"
                  required
                  className="w-full rounded-lg bg-slate-800 border border-slate-700 px-4 py-3 pr-20 text-white placeholder-slate-500 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
                />

                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-sm text-slate-400 hover:text-white"
                >
                  {showPassword ? "Hide" : "Show"}
                </button>
              </div>
            </div>

            {/* Error */}
            {error && (
              <div className="rounded-lg border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
                {error}
              </div>
            )}

            {/* Submit */}
            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-lg bg-blue-600 hover:bg-blue-500 disabled:bg-blue-800 disabled:cursor-not-allowed px-4 py-3 font-semibold transition"
            >
              {loading ? "Signing in..." : "Sign In"}
            </button>
          </form>

          {/* Register */}
          <p className="text-center text-sm text-slate-400 mt-7">
            Don't have an account?{" "}
            <Link
              to="/register"
              className="text-blue-400 hover:text-blue-300 font-medium"
            >
              Create an account
            </Link>
          </p>

          <p className="text-center text-xs text-slate-600 mt-8">
            CodeGuard • AI-Powered Developer Intelligence Platform
          </p>
        </div>
      </div>
    </div>
  );
}