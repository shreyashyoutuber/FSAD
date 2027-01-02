const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ||
    (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1'
        ? "http://localhost:8080/api"
        : "https://fsad-tpxy.onrender.com/api");


export const warmUpBackend = () => {
    // Just a simple ping to wake up the Render server
    fetch(`${API_BASE_URL}/users`).catch(() => {});
};

export const fetchWithTimeout = async (url, options = {}) => {
    const { timeout = 60000 } = options;
    const controller = new AbortController();
    const id = setTimeout(() => controller.abort(), timeout);
    
    // Add JWT Token to headers if present
    const token = localStorage.getItem("token");
    const headers = {
        ...options.headers,
        ...(token ? { "Authorization": `Bearer ${token}` } : {})
    };

    try {
        const response = await fetch(url, { 
            ...options, 
            headers,
            signal: controller.signal 
        });
        clearTimeout(id);
        
        // Handle unauthorized (expired token)
        if (response.status === 401 && !url.includes("/auth/login")) {
            localStorage.removeItem("token");
            localStorage.removeItem("user");
            window.location.href = "/login";
        }
        
        return response;
    } catch (error) {
        clearTimeout(id);
        if (error.name === 'AbortError') {
            throw new Error("Request timed out. The backend might be cold-starting or not deployed yet.");
        }
        throw error;
    }
};

export const fetchUsers = async () => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/users`);
    if (!response.ok) throw new Error("Failed to fetch users");
    return response.json();
};

export const generatePlannerLayout = async (requirements) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/planner/generate`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(requirements),
        timeout: 90000,
    });
    if (!response.ok) {
        let message = "AI plan generation failed.";
        const responseCopy = response.clone();
        try {
            const errorData = await response.json();
            message = errorData.message || errorData.error || message;
            if (errorData.errors) {
                message = `${message}: ${Object.values(errorData.errors).join(", ")}`;
            }
        } catch {
            const text = await responseCopy.text();
            message = text || message;
        }
        throw new Error(message);
    }
    return response.json();
};

export const generatePlannerExterior = async (requirements) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/planner/exterior`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(requirements),
        timeout: 180000,
    });
    if (!response.ok) {
        let message = "Exterior image generation failed.";
        const responseCopy = response.clone();
        try {
            const errorData = await response.json();
            message = errorData.message || errorData.error || message;
        } catch {
            const text = await responseCopy.text();
            message = text || message;
        }
        throw new Error(message);
    }
    return response.json();
};

export const generateRoomMakeover = async (image, preferences) => {
    const formData = new FormData();
    formData.append("image", image);
    formData.append("preferences", preferences);

    const response = await fetchWithTimeout(`${API_BASE_URL}/room-makeover/generate`, {
        method: "POST",
        body: formData,
        timeout: 180000,
    });
    if (!response.ok) {
        let message = "Room redesign failed.";
        const responseCopy = response.clone();
        try {
            const errorData = await response.json();
            message = errorData.message || errorData.error || message;
        } catch {
            const text = await responseCopy.text();
            message = text || message;
        }
        throw new Error(message);
    }
    return response.json();
};

// ── OTP ──────────────────────────────────────────────────────────────────────
export const sendOtp = async (email, name) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/send-otp`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, name }),
    });
    const clone = response.clone();
    if (!response.ok) {
        try {
            const errorData = await response.json();
            throw new Error(errorData.message || "Failed to send OTP");
        } catch (e) {
            const text = await clone.text();
            throw new Error(text || "Failed to send OTP");
        }
    }
    return response.text();
};

export const verifyOtp = async (email, otp) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/verify-otp`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, otp }),
    });
    const text = await response.text();
    if (!response.ok) throw new Error(text || "OTP verification failed");
    return text;
};

// ── Auth ──────────────────────────────────────────────────────────────────────
export const signup = async (userData) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/signup`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(userData),
    });
    
    const clone = response.clone();
    if (!response.ok) {
        try {
            const errorData = await response.json();
            throw new Error(errorData.message || "Signup failed");
        } catch (e) {
            const text = await clone.text();
            throw new Error(text || "Signup failed");
        }
    }

    const data = await response.json();
    if (data.token) {
        localStorage.setItem("token", data.token);
        // Map top-level UserResponse fields to a user object for frontend compatibility
        const user = { 
            id: data.id, 
            name: data.name, 
            email: data.email, 
            phone: data.phone 
        };
        localStorage.setItem("user", JSON.stringify(user));
    }
    return data;
};

export const login = async (credentials) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(credentials),
    });

    const clone = response.clone();
    if (!response.ok) {
        try {
            const errorData = await response.json();
            throw new Error(errorData.message || "Login failed");
        } catch (e) {
            const text = await clone.text();
            throw new Error(text || "Login failed");
        }
    }

    const data = await response.json();
    if (data.token) {
        localStorage.setItem("token", data.token);
        // Map top-level UserResponse fields to a user object for frontend compatibility
        const user = { 
            id: data.id, 
            name: data.name, 
            email: data.email, 
            phone: data.phone,
            savedIdeas: data.savedIdeas
        };
        localStorage.setItem("user", JSON.stringify(user));
    }
    return data;
};

export const logout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    window.location.href = "/login";
};

// ── Admin Auth ────────────────────────────────────────────────────────────────
export const adminLogin = async (credentials) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/admin/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(credentials),
    });

    const clone = response.clone();
    if (!response.ok) {
        try {
            const text = await clone.text();
            throw new Error(text || "Admin login failed");
        } catch (e) {
            throw new Error("Invalid admin credentials. Please try again.");
        }
    }

    return response.json();
};

// ── Password Reset ────────────────────────────────────────────────────────────
export const forgotPassword = async (email) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/forgot-password`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email }),
    });
    const text = await response.text();
    if (!response.ok) throw new Error(text || "Request failed");
    return text;
};

export const resetPassword = async (token, newPassword) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/auth/reset-password`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token, newPassword }),
    });
    const text = await response.text();
    if (!response.ok) throw new Error(text || "Reset failed");
    return text;
};

// ── Estimations ───────────────────────────────────────────────────────────────
export const saveEstimation = async (estimationData) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/estimations`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(estimationData),
        timeout: 300000 // 5 minutes for property photo uploads (5 images can be large)
    });
    if (!response.ok) {
        let errorMsg = "Failed to save estimation";
        try {
            const errorData = await response.json();
            errorMsg = errorData.message || errorMsg;
        } catch (e) {
            try {
                const text = await response.clone().text();
                errorMsg = text || errorMsg;
            } catch (e2) {}
        }
        throw new Error(errorMsg);
    }
    return response.json();
};

export const fetchAllEstimations = async () => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/estimations`);
    if (!response.ok) throw new Error("Failed to fetch estimations");
    return response.json();
};

export const fetchUserEstimations = async (userEmail) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/estimations/user?email=${encodeURIComponent(userEmail)}`);
    if (!response.ok) throw new Error("Failed to fetch estimations");
    return response.json();
};

export const respondToEstimation = async (id, responseData) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/estimations/${id}/response`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(responseData),
    });
    if (!response.ok) throw new Error("Failed to save response");
    return response.json();
};

export const deleteEstimation = async (id, email) => {
    const response = await fetchWithTimeout(
        `${API_BASE_URL}/estimations/${id}?email=${encodeURIComponent(email)}`,
        { method: "DELETE" }
    );
    if (!response.ok) throw new Error("Failed to delete estimation");
};

export const createUser = async (user) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/users`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(user),
    });
    if (!response.ok) throw new Error("Failed to create user");
    return response.json();
};

export const getCurrentUser = async () => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/users/me`);
    if (!response.ok) throw new Error("Failed to fetch profile");
    return response.json();
};

export const updateProfile = async (userData) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/users/profile`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(userData),
    });
    const clone = response.clone();
    if (!response.ok) {
        try {
            const errorData = await response.json();
            throw new Error(errorData.message || "Failed to update profile");
        } catch (e) {
            const text = await clone.text();
            throw new Error(text || "Failed to update profile");
        }
    }
    const data = await response.json();
    // Update local storage with new user data
    localStorage.setItem("user", JSON.stringify(data));
    return data;
};

export const updateSavedIdeas = async (savedIdeas) => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/users/saved-ideas`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(savedIdeas),
    });
    if (!response.ok) throw new Error("Failed to save ideas");
    return response.json();
};

export const clearDatabaseData = async () => {
    const response = await fetchWithTimeout(`${API_BASE_URL}/admin/clear-data`, {
        method: "POST",
        headers: { "Content-Type": "application/json" }
    });
    const clone = response.clone();
    if (!response.ok) {
        try {
            const errorData = await response.json();
            throw new Error(errorData.message || "Failed to clear database");
        } catch (e) {
            const text = await clone.text();
            throw new Error(text || "Failed to clear database");
        }
    }
    return response.text();
};
