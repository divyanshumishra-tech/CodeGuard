import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/useAuth";

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: "",
    email: "",
    password: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const handleChange = (event) => {
    setForm({
      ...form,
      [event.target.name]: event.target.value,
    });
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    setError("");
    setSuccess("");
    setLoading(true);

    try {
      const response = await register(
        form.fullName,
        form.email,
        form.password
      );

      setSuccess(response.message || "Registration successful!");

      setTimeout(() => {
        navigate("/login");
      }, 1200);
    } catch (err) {
      console.error("Registration error:", err);

      const backendMessage =
        err.response?.data?.message ||
        err.response?.data?.error ||
        (typeof err.response?.data === "string"
          ? err.response.data
          : null);

      setError(
        backendMessage ||
          "Unable to connect to the server. Please try again."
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
          <div className="mb-8">
            <div className="w-14 h-14 rounded-xl bg-white/15 flex items-center justify-center text-2xl font-bold mb-6">
              CG
            </div>

            <h1 className="text-4xl font-bold leading-tight">
              Welcome to CodeGuard
            </h1>

            <p className="mt-4 text-blue-100 text-lg leading-relaxed">
              AI-powered code analysis to help you write secure,
              maintainable and high-quality software.
            </p>
          </div>

          <div className="space-y-4 text-blue-50">
            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>Analyze your source code</span>
            </div>

            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>Detect quality and security issues</span>
            </div>

            <div className="flex items-center gap-3">
              <span className="w-7 h-7 rounded-full bg-white/15 flex items-center justify-center">
                ✓
              </span>
              <span>Get AI-assisted recommendations</span>
            </div>
          </div>
        </div>

        {/* Registration Form */}
        <div className="p-8 sm:p-10 md:p-12">
          <div className="mb-8">
            <p className="text-blue-400 font-medium mb-2">
              Get started
            </p>

            <h2 className="text-3xl font-bold">
              Create your account
            </h2>

            <p className="text-slate-400 mt-2">
              Create an account to start analyzing your code.
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">

            {/* Full Name */}
            <div>
              <label
                htmlFor="fullName"
                className="block text-sm font-medium text-slate-300 mb-2"
              >
                Full Name
              </label>

              <input
                id="fullName"
                name="fullName"
                type="text"
                value={form.fullName}
                onChange={handleChange}
                placeholder="Enter your full name"
                required
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-4 py-3 text-white placeholder-slate-500 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
              />
            </div>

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
                  placeholder="Create a strong password"
                  required
                  minLength={6}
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

            {/* Success */}
            {success && (
              <div className="rounded-lg border border-green-500/30 bg-green-500/10 px-4 py-3 text-sm text-green-300">
                {success}
              </div>
            )}

            {/* Submit */}
            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-lg bg-blue-600 hover:bg-blue-500 disabled:bg-blue-800 disabled:cursor-not-allowed px-4 py-3 font-semibold transition"
            >
              {loading ? "Creating account..." : "Create Account"}
            </button>
          </form>

          {/* Login link */}
          <p className="text-center text-sm text-slate-400 mt-7">
            Already have an account?{" "}
            <Link
              to="/login"
              className="text-blue-400 hover:text-blue-300 font-medium"
            >
              Sign in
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