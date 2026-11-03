
import { useState } from "react";
import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/useAuth";

const navigationItems = [
  { label: "Dashboard", path: "/dashboard", icon: "▦" },
  { label: "Analyze Code", path: "/upload", icon: "⌘" },
  { label: "Reports", path: "/reports", icon: "▤" },
  { label: "Settings", path: "/settings", icon: "⚙" },
];

export default function WorkspaceLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const { user, profileLoading, logout } = useAuth();
  const navigate = useNavigate();

  const initials = user?.fullName?.trim()
    ? user.fullName
        .trim()
        .split(/\s+/)
        .map((part) => part[0])
        .join("")
        .slice(0, 2)
        .toUpperCase()
    : "U";

  const linkClass = ({ isActive }) =>
    `flex items-center gap-3 rounded-xl px-3 py-3 text-sm font-medium transition-colors ${
      isActive
        ? "bg-blue-600/15 text-blue-400"
        : "text-slate-400 hover:bg-white/5 hover:text-white"
    }`;

  const handleLogout = () => {
    setProfileOpen(false);
    logout();
    navigate("/login", { replace: true });
  };

  const navigateToSettings = (section) => {
    setProfileOpen(false);
    navigate("/settings", { state: { section } });
  };

  return (
    <div className="min-h-screen bg-slate-950 text-white">
      {/* Fixed top navigation */}
      <header className="fixed inset-x-0 top-0 z-50 h-16 border-b border-white/10 bg-slate-950/95 backdrop-blur-xl">
        <div className="flex h-full items-center justify-between px-4 sm:px-6">
          {/* Brand and sidebar controls */}
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen((open) => !open)}
              className="rounded-lg border border-white/10 px-3 py-2 text-slate-300 hover:bg-white/5 lg:hidden"
              aria-label="Toggle sidebar"
              aria-expanded={mobileOpen}
            >
              ☰
            </button>

            <button
              type="button"
              onClick={() => setCollapsed((value) => !value)}
              className="hidden rounded-lg px-3 py-2 text-slate-400 hover:bg-white/5 hover:text-white lg:block"
              aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
              title={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            >
              {collapsed ? "☰" : "◧"}
            </button>

            <Link to="/dashboard" className="flex items-center gap-3">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-600 font-bold text-white shadow-lg shadow-blue-600/20">
                CG
              </div>

              <span className="text-lg font-bold tracking-tight">
                Code<span className="text-blue-500">Guard</span>
              </span>
            </Link>
          </div>

          {/* Developer Space and profile icon */}
          <div className="relative flex items-center gap-3 sm:gap-4">
            <span className="hidden text-sm font-medium text-slate-300 sm:block">
              Developer Space
            </span>

            <button
              type="button"
              onClick={() => setProfileOpen((open) => !open)}
              className="flex h-10 w-10 items-center justify-center rounded-full border border-blue-400/30 bg-blue-500/10 font-semibold text-blue-300 transition hover:bg-blue-500/20"
              aria-label="Open developer profile menu"
              aria-expanded={profileOpen}
              title="Developer Profile"
            >
              {initials}
            </button>

            {/* Profile dropdown */}
            {profileOpen && (
              <>
                <button
                  type="button"
                  className="fixed inset-0 z-40 cursor-default"
                  aria-label="Close profile menu"
                  onClick={() => setProfileOpen(false)}
                />

                <div className="absolute right-0 top-12 z-50 w-72 overflow-hidden rounded-2xl border border-white/10 bg-slate-900 shadow-2xl shadow-black/40">
                  {/* Developer information */}
                  <div className="border-b border-white/10 px-4 py-4">
                    <div className="flex items-center gap-3">
                      <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-blue-600/20 font-bold text-blue-300">
                        {initials}
                      </div>

                      <div className="min-w-0">
                        <p className="truncate font-semibold text-white">
                          {profileLoading
                            ? "Loading profile..."
                            : user?.fullName || "Developer"}
                        </p>

                        <p className="truncate text-sm text-slate-400">
                          {user?.email || "Profile information unavailable"}
                        </p>
                      </div>
                    </div>

                    {user?.role && (
                      <p className="mt-3 text-xs text-slate-500">
                        Role: {user.role}
                      </p>
                    )}
                  </div>

                  {/* Profile actions */}
                  <div className="p-2">
                    <button
                      type="button"
                      onClick={() => navigateToSettings("profile")}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm text-slate-300 transition hover:bg-white/5 hover:text-white"
                    >
                      <span>◉</span>
                      My Profile
                    </button>

                    <button
                      type="button"
                      onClick={() => navigateToSettings("account")}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm text-slate-300 transition hover:bg-white/5 hover:text-white"
                    >
                      <span>⚙</span>
                      Account Settings
                    </button>
                  </div>

                  {/* Sign out */}
                  <div className="border-t border-white/10 p-2">
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm text-red-400 transition hover:bg-red-500/10"
                    >
                      <span>↪</span>
                      Sign Out
                    </button>
                  </div>
                </div>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Mobile backdrop */}
      {mobileOpen && (
        <button
          type="button"
          aria-label="Close sidebar"
          className="fixed inset-0 z-30 bg-black/60 lg:hidden"
          onClick={() => setMobileOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed bottom-0 left-0 top-16 z-40 flex flex-col border-r border-white/10 bg-slate-900 transition-all duration-200 ${
          collapsed ? "w-20" : "w-64"
        } ${
          mobileOpen
            ? "translate-x-0"
            : "-translate-x-full lg:translate-x-0"
        }`}
      >
        <div className="flex-1 overflow-y-auto px-3 py-6">
          {!collapsed && (
            <p className="mb-4 px-3 text-xs font-semibold uppercase tracking-widest text-slate-500">
              Workspace
            </p>
          )}

          <nav
            className="space-y-2"
            aria-label="Workspace navigation"
          >
            {navigationItems.map((item) => (
              <NavLink
                key={item.path}
                to={item.path}
                end
                title={collapsed ? item.label : undefined}
                className={linkClass}
                onClick={() => setMobileOpen(false)}
              >
                <span className="flex h-6 w-6 shrink-0 items-center justify-center text-lg">
                  {item.icon}
                </span>

                {!collapsed && <span>{item.label}</span>}
              </NavLink>
            ))}
          </nav>
        </div>

        {/* Public home link */}
        <div className="border-t border-white/10 p-3">
          <Link
            to="/"
            title={collapsed ? "Public home page" : undefined}
            onClick={() => setMobileOpen(false)}
            className="flex items-center gap-3 rounded-xl px-3 py-3 text-sm text-slate-400 transition hover:bg-white/5 hover:text-white"
          >
            <span className="flex h-6 w-6 shrink-0 items-center justify-center text-lg">
              ↗
            </span>

            {!collapsed && <span>Public Home</span>}
          </Link>
        </div>
      </aside>

      {/* Page content */}
      <main
        className={`min-h-screen pt-16 transition-[margin] duration-200 ${
          collapsed ? "lg:ml-20" : "lg:ml-64"
        }`}
      >
        <div className="min-h-[calc(100vh-4rem)] p-4 sm:p-6 lg:p-8">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
