

import {
  useEffect,
  useState,
} from "react";
import { AuthContext } from "./AuthContext.js";
import api from "../services/api";

export function AuthProvider({ children }) {

  const [token, setToken] = useState(
    () => localStorage.getItem("codeguard_token")
  );

  const [user, setUser] = useState(null);
  const [profileLoading, setProfileLoading] = useState(false);

  const login = async (email, password) => {
    const response = await api.post("/auth/login", {
      email,
      password,
    });

    const jwt = response.data.token;

    localStorage.setItem("codeguard_token", jwt);
    setToken(jwt);

    return response.data;
  };

  const register = async (fullName, email, password) => {
    const response = await api.post("/auth/register", {
      fullName,
      email,
      password,
    });

    return response.data;
  };

  const logout = () => {
    localStorage.removeItem("codeguard_token");
    setToken(null);
    setUser(null);
    setProfileLoading(false);
  };

  useEffect(() => {
    let cancelled = false;

    if (!token) {
      setUser(null);
      setProfileLoading(false);
      return;
    }

    const loadProfile = async () => {
      setProfileLoading(true);

      try {
        const response = await api.get("/auth/me");

        if (!cancelled) {
          setUser(response.data);
        }
      } catch (error) {
        if (!cancelled) {
          setUser(null);

          if (error.response?.status === 401) {
            localStorage.removeItem("codeguard_token");
            setToken(null);
          }
        }
      } finally {
        if (!cancelled) {
          setProfileLoading(false);
        }
      }
    };

    loadProfile();

    return () => {
      cancelled = true;
    };
  }, [token]);

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        profileLoading,
        isAuthenticated: !!token,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
