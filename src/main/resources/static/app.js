const state = {
  requestMap: null,
  requestMarker: null,
  providerOtpTargetRequestId: null,
  providerRefreshTimer: null,
  customerRefreshTimer: null,
  adminRefreshTimer: null,
  mapSuggestionTimer: null,
  customerRequests: [],
  customerSubmittedReviewRequestIds: new Set(),
  pendingDeleteRequestId: null,
  pendingReviewRequestId: null
};

const storage = {
  get token() {
    return localStorage.getItem("lsc.token");
  },
  set token(v) {
    if (!v) localStorage.removeItem("lsc.token");
    else localStorage.setItem("lsc.token", v);
  },
  get user() {
    const raw = localStorage.getItem("lsc.user");
    return raw ? JSON.parse(raw) : null;
  },
  set user(v) {
    if (!v) localStorage.removeItem("lsc.user");
    else localStorage.setItem("lsc.user", JSON.stringify(v));
  }
};

document.addEventListener("DOMContentLoaded", () => {
  wireCommonUi();

  if (document.getElementById("loginForm") || document.getElementById("registerForm")) {
    initAuthPage().catch((e) => showMessage("authMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("profileForm")) {
    initProfilePage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("adminPageRoot")) {
    initAdminPage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("helpPageRoot")) {
    initHelpPage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("providerVerificationPageRoot")) {
    initProviderVerificationPage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("customerPageRoot")) {
    initCustomerPage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
    return;
  }
  if (document.getElementById("providerPageRoot")) {
    initProviderPage().catch((e) => showMessage("pageMessage", normalizeError(e), true));
  }
});

function wireCommonUi() {
  document.getElementById("logoutButton")?.addEventListener("click", () => {
    if (state.providerRefreshTimer) {
      clearInterval(state.providerRefreshTimer);
      state.providerRefreshTimer = null;
    }
    if (state.customerRefreshTimer) {
      clearInterval(state.customerRefreshTimer);
      state.customerRefreshTimer = null;
    }
    if (state.adminRefreshTimer) {
      clearInterval(state.adminRefreshTimer);
      state.adminRefreshTimer = null;
    }
    storage.token = null;
    storage.user = null;
    window.location.href = "auth.html";
  });
}

async function apiFetch(path, options = {}) {
  const headers = new Headers(options.headers || {});
  headers.set("Content-Type", headers.get("Content-Type") || "application/json");
  const isAuthPath = typeof path === "string" && path.startsWith("/api/auth/");
  if (storage.token && !isAuthPath) headers.set("Authorization", `Bearer ${storage.token}`);

  const res = await fetch(path, { ...options, headers });
  if (res.status === 204) return null;

  const contentType = res.headers.get("content-type") || "";
  const body = contentType.includes("application/json") ? await res.json() : await res.text();
  if (!res.ok) {
    if (typeof body === "string" && body.trim()) {
      throw new Error(body);
    }
    throw new Error(`Request failed (${res.status}).`);
  }
  return body;
}

function normalizeError(e) {
  if (!e) return "Unknown error";
  if (typeof e === "string") return e;
  if (e?.message) return e.message;
  return String(e);
}

function showMessage(elementId, text, isError = false) {
  const el = document.getElementById(elementId);
  if (!el) return;
  el.textContent = text;
  el.classList.remove("hidden");
  el.style.borderColor = isError ? "#ef4444" : "#22c55e";
  el.style.background = isError ? "#fef2f2" : "#f0fdf4";
  el.style.color = isError ? "#991b1b" : "#166534";
}

function hideMessage(elementId) {
  const el = document.getElementById(elementId);
  if (!el) return;
  el.classList.add("hidden");
  el.textContent = "";
}

/* =========================
   AUTH PAGE
========================= */
async function initAuthPage() {
  hideMessage("authMessage");
  if (window.location.search) {
    history.replaceState({}, "", window.location.pathname);
  }

  const loginForm = document.getElementById("loginForm");
  const registerForm = document.getElementById("registerForm");
  const authHeading = document.getElementById("authHeading");
  const roleContextTitle = document.getElementById("roleContextTitle");
  const roleContextText = document.getElementById("roleContextText");
  const loginRoleInput = document.getElementById("loginRole");

  // Tabs: login/register
  document.querySelectorAll("[data-auth-view]")?.forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("[data-auth-view]")?.forEach((b) => b.classList.remove("is-active"));
      btn.classList.add("is-active");
      const view = btn.getAttribute("data-auth-view");
      if (view === "register") {
        loginForm?.classList.add("hidden");
        registerForm?.classList.remove("hidden");
        authHeading && (authHeading.textContent = "Create Account");
      } else {
        registerForm?.classList.add("hidden");
        loginForm?.classList.remove("hidden");
        authHeading && (authHeading.textContent = "Customer Login");
      }
      hideMessage("authMessage");
    });
  });

  // Password show/hide
  document.querySelectorAll("[data-password-toggle]")?.forEach((btn) => {
    btn.addEventListener("click", () => {
      const targetId = btn.getAttribute("data-password-toggle");
      const input = document.getElementById(targetId);
      if (!input) return;
      const isPassword = input.getAttribute("type") === "password";
      input.setAttribute("type", isPassword ? "text" : "password");
      btn.textContent = isPassword ? "Hide" : "Show";
    });
  });

  // Login role switcher
  document.querySelectorAll("[data-login-role]")?.forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("[data-login-role]")?.forEach((b) => b.classList.remove("is-active"));
      btn.classList.add("is-active");
      const role = btn.getAttribute("data-login-role") || "CUSTOMER";
      if (loginRoleInput) loginRoleInput.value = role;
      applyLoginRoleUi(role, authHeading, roleContextTitle, roleContextText);
      hideMessage("authMessage");
    });
  });

  applyLoginRoleUi(loginRoleInput?.value || "CUSTOMER", authHeading, roleContextTitle, roleContextText);

  // Register categories
  const registerRole = document.getElementById("registerRole");
  const categoryRow = document.getElementById("categoryRow");
  const registerCategory = document.getElementById("registerCategory");
  try {
    const categories = await apiFetch("/api/categories", { method: "GET" });
    if (Array.isArray(categories) && registerCategory) {
      registerCategory.innerHTML = `<option value="">Choose category</option>` + categories
        .map((c) => `<option value="${c.id}">${escapeHtml(c.name)}</option>`)
        .join("");
    }
  } catch (err) {
    // Do not break login flow if categories API fails for any reason.
    if (registerCategory) {
      registerCategory.innerHTML = `<option value="">Categories unavailable</option>`;
    }
    showMessage("authMessage", `Category list could not load right now: ${normalizeError(err)}`, true);
  }

  function toggleRegisterCategory() {
    const isProvider = registerRole?.value === "PROVIDER";
    if (categoryRow) categoryRow.style.display = isProvider ? "" : "none";
    if (registerCategory) registerCategory.required = !!isProvider;
  }
  registerRole?.addEventListener("change", toggleRegisterCategory);
  toggleRegisterCategory();

  loginForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("authMessage");
    const submitBtn = loginForm.querySelector("button[type='submit']");
    if (submitBtn) submitBtn.disabled = true;
    try {
      const payload = {
        email: document.getElementById("loginEmail")?.value?.trim(),
        password: document.getElementById("loginPassword")?.value,
        role: document.getElementById("loginRole")?.value || "CUSTOMER"
      };
      const resp = await apiFetch("/api/auth/login", { method: "POST", body: JSON.stringify(payload) });
      persistAuthAndRedirect(resp);
    } catch (err) {
      showMessage("authMessage", normalizeError(err), true);
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });

  registerForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("authMessage");
    const submitBtn = registerForm.querySelector("button[type='submit']");
    if (submitBtn) submitBtn.disabled = true;
    try {
      const role = document.getElementById("registerRole")?.value || "CUSTOMER";
      const payload = {
        name: document.getElementById("registerName")?.value?.trim(),
        email: document.getElementById("registerEmail")?.value?.trim(),
        password: document.getElementById("registerPassword")?.value,
        role,
        serviceCategoryId: role === "PROVIDER" ? toNumberOrNull(document.getElementById("registerCategory")?.value) : null
      };
      const resp = await apiFetch("/api/auth/register", { method: "POST", body: JSON.stringify(payload) });
      persistAuthAndRedirect(resp);
    } catch (err) {
      showMessage("authMessage", normalizeError(err), true);
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

function persistAuthAndRedirect(resp) {
  storage.token = resp?.token;
  storage.user = {
    id: resp?.userId ?? resp?.id,
    name: resp?.name,
    email: resp?.email,
    role: resp?.role
  };
  if (!storage.token) throw new Error("Login succeeded but token missing.");
  window.location.href = routeForRole(resp?.role);
}

function routeForRole(role) {
  const normalizedRole = String(role || "").toUpperCase();
  if (normalizedRole === "ADMIN") return "admin.html";
  if (normalizedRole === "PROVIDER") return "provider.html";
  return "customer.html";
}

function applyLoginRoleUi(role, authHeading, roleContextTitle, roleContextText) {
  const upperRole = String(role || "CUSTOMER").toUpperCase();
  const emailInput = document.getElementById("loginEmail");

  if (upperRole === "PROVIDER") {
    if (authHeading) authHeading.textContent = "Provider Login";
    if (roleContextTitle) roleContextTitle.textContent = "Provider workspace";
    if (roleContextText) roleContextText.textContent = "Accept jobs after verification and complete them with OTP.";
    if (emailInput) emailInput.placeholder = "Provider email";
    return;
  }

  if (upperRole === "ADMIN") {
    if (authHeading) authHeading.textContent = "Admin Login";
    if (roleContextTitle) roleContextTitle.textContent = "Admin workspace";
    if (roleContextText) roleContextText.textContent = "Review provider applications, monitor trust, and manage approvals.";
    if (emailInput) emailInput.placeholder = "Admin email";
    return;
  }

  if (authHeading) authHeading.textContent = "Customer Login";
  if (roleContextTitle) roleContextTitle.textContent = "Customer workspace";
  if (roleContextText) roleContextText.textContent = "Create and track service requests.";
  if (emailInput) emailInput.placeholder = "Customer email";
}

/* =========================
   CUSTOMER PAGE
========================= */
async function initCustomerPage() {
  requireAuthOrRedirect("CUSTOMER");

  const refreshBtn = document.getElementById("refreshCustomerButton");
  refreshBtn?.addEventListener("click", () => window.location.reload());

  setSessionUi();
  await hydrateCustomerCategories();
  wireCustomerForm();
  document.getElementById("requestSearch")?.addEventListener("input", renderCustomerRequests);
  wireDeleteModal();
  wireReviewModal();

  // Delay map init until the page has laid out (Leaflet needs dimensions)
  setTimeout(() => initRequestMap(), 400);

  await loadCustomerMyReviews();
  await loadCustomerRequests();
  if (state.customerRefreshTimer) clearInterval(state.customerRefreshTimer);
  state.customerRefreshTimer = setInterval(() => {
    if (document.visibilityState === "visible") {
      Promise.all([loadCustomerMyReviews(), loadCustomerRequests()]).catch(() => {});
    }
  }, 12000);
}

function wireCustomerForm() {
  const form = document.getElementById("requestForm");
  const submitBtn = document.getElementById("requestSubmitButton");
  const cancelEditBtn = document.getElementById("cancelEditButton");

  cancelEditBtn?.addEventListener("click", () => resetCustomerForm());

  form?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("pageMessage");
    submitBtn && (submitBtn.disabled = true);
    try {
      const editingId = toNumberOrNull(document.getElementById("editingRequestId")?.value);
      const payload = {
        categoryId: toNumberOrNull(document.getElementById("requestCategoryId")?.value),
        description: document.getElementById("requestDescription")?.value?.trim(),
        location: document.getElementById("requestLocation")?.value?.trim(),
        publicLocation: document.getElementById("requestPublicLocation")?.value?.trim() || document.getElementById("requestLocation")?.value?.trim(),
        latitude: toNumberOrNull(document.getElementById("requestLatitude")?.value),
        longitude: toNumberOrNull(document.getElementById("requestLongitude")?.value)
      };

      if (!payload.categoryId) throw new Error("Please select a valid service category.");
      if (!payload.description) throw new Error("Please enter a description.");
      if (!payload.location) throw new Error("Please pick a location from the map.");
      if (payload.latitude == null || payload.longitude == null) throw new Error("Please select a point on the map.");

      if (editingId) {
        await apiFetch(`/api/requests/${editingId}`, { method: "PUT", body: JSON.stringify(payload) });
        showMessage("pageMessage", "Request updated.", false);
      } else {
        await apiFetch("/api/requests", { method: "POST", body: JSON.stringify(payload) });
        showMessage("pageMessage", "Request submitted.", false);
      }

      resetCustomerForm();
      await loadCustomerRequests();
    } catch (e2) {
      showMessage("pageMessage", normalizeError(e2), true);
    } finally {
      submitBtn && (submitBtn.disabled = false);
    }
  });

  document.getElementById("mapSearchButton")?.addEventListener("click", searchMapLocation);
  wireMapSearchSuggestions();
  document.getElementById("useCurrentLocationButton")?.addEventListener("click", useCurrentLocation);
}

function wireMapSearchSuggestions() {
  const input = document.getElementById("mapSearchInput");
  const options = document.getElementById("mapSearchOptions");
  if (!input || !options) return;

  input.addEventListener("input", () => {
    const query = input.value.trim();
    if (state.mapSuggestionTimer) clearTimeout(state.mapSuggestionTimer);
    if (query.length < 3) {
      options.innerHTML = "";
      return;
    }
    state.mapSuggestionTimer = setTimeout(async () => {
      try {
        const data = await fetchJson(`https://nominatim.openstreetmap.org/search?format=jsonv2&accept-language=en&q=${encodeURIComponent(query)}&limit=6`);
        options.innerHTML = (Array.isArray(data) ? data : [])
          .map((item) => `<option value="${escapeHtml(item.display_name || "")}"></option>`)
          .join("");
      } catch {
        options.innerHTML = "";
      }
    }, 280);
  });

  input.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      event.preventDefault();
      searchMapLocation();
    }
  });
}

async function hydrateCustomerCategories() {
  const categories = await apiFetch("/api/categories", { method: "GET" });
  const datalist = document.getElementById("requestCategoryOptions");
  const input = document.getElementById("requestCategoryInput");
  const hiddenId = document.getElementById("requestCategoryId");

  if (!datalist || !input || !hiddenId || !Array.isArray(categories)) return;

  datalist.innerHTML = categories.map((c) => `<option value="${escapeHtml(c.name)}"></option>`).join("");

  input.addEventListener("input", () => {
    const match = categories.find((c) => (c.name || "").toLowerCase() === (input.value || "").toLowerCase());
    hiddenId.value = match ? String(match.id) : "";
  });
}

async function loadCustomerRequests() {
  state.customerRequests = await apiFetch("/api/requests/my", { method: "GET" });
  renderCustomerRequests();
}

async function loadCustomerMyReviews() {
  try {
    const reviews = await apiFetch("/api/reviews/my", { method: "GET" });
    const requestIds = Array.isArray(reviews)
      ? reviews
        .filter((r) => String((r.reviewType || "")).toUpperCase() === "CUSTOMER")
        .map((r) => Number(r.serviceRequestId))
      : [];
    state.customerSubmittedReviewRequestIds = new Set(requestIds.filter((n) => Number.isFinite(n)));
  } catch {
    state.customerSubmittedReviewRequestIds = new Set();
  }
}

function renderCustomerRequests() {
  const listEl = document.getElementById("customerRequestList");
  if (!listEl) return;
  const query = (document.getElementById("requestSearch")?.value || "").trim().toLowerCase();
  const requests = !query
    ? state.customerRequests
    : state.customerRequests.filter((r) => {
      const fields = [r.categoryName, r.description, r.location, r.publicLocation, r.status, r.providerName];
      return fields.some((f) => String(f || "").toLowerCase().includes(query));
    });

  if (!Array.isArray(requests) || requests.length === 0) {
    listEl.innerHTML = `<div class="empty-state">No matching requests.</div>`;
    return;
  }

  listEl.innerHTML = requests.map(renderCustomerRequestRow).join("");
  listEl.querySelectorAll("[data-action]")?.forEach((btn) => {
    btn.addEventListener("click", async () => {
      const action = btn.getAttribute("data-action");
      const id = btn.getAttribute("data-id");
      if (!id) return;
      try {
        hideMessage("pageMessage");
        if (action === "edit") {
          const req = state.customerRequests.find((r) => String(r.id) === String(id));
          if (req) populateCustomerFormForEdit(req);
          return;
        }
        if (action === "delete") {
          state.pendingDeleteRequestId = id;
          document.getElementById("deleteModal")?.classList.remove("hidden");
          return;
        }
        if (action === "review") {
          openReviewModal(id);
          return;
        }
        if (action === "confirm") {
          await apiFetch(`/api/requests/${id}/confirm`, { method: "PUT" });
        } else if (action === "issue") {
          await apiFetch(`/api/requests/${id}/report-issue`, { method: "PUT" });
        } else if (action === "cancel") {
          await apiFetch(`/api/requests/${id}/cancel`, { method: "PUT", body: JSON.stringify({ reason: "Cancelled by customer" }) });
        }
        await loadCustomerRequests();
      } catch (e) {
        showMessage("pageMessage", normalizeError(e), true);
      }
    });
  });
}

function renderCustomerRequestRow(r) {
  const status = (r.status || "").toUpperCase();
  const statusLabel = prettifyStatus(status);
  const locationShort = summarizeLocation(r.publicLocation || r.location || "", 3);
  const canEdit = status === "REQUESTED";
  const hasEditFormOnPage = !!document.getElementById("requestForm");
  const alreadyReviewed = state.customerSubmittedReviewRequestIds.has(Number(r.id));
  const canReview = status === "COMPLETED" && !!r.providerId;

  const otpLine = status === "IN_PROGRESS" && r.completionOtp ? `<div class="pill pill-otp">OTP: <strong>${escapeHtml(r.completionOtp)}</strong></div>` : "";
  return `
    <div class="request-card">
      <div class="request-main">
        <div>
          <div class="request-title"><strong>${escapeHtml(r.categoryName || "Request")}</strong> <span class="status-pill status-${status.toLowerCase()}">${escapeHtml(statusLabel)}</span></div>
          <div class="request-meta" title="${escapeHtml(r.publicLocation || r.location || "")}">${escapeHtml(locationShort)}</div>
          <div class="request-desc">${escapeHtml(r.description || "")}</div>
          <div class="tiny">${r.providerName ? `Provider: ${escapeHtml(r.providerName)}` : "No provider assigned yet"}</div>
          ${otpLine}
        </div>
        <div class="request-actions">
          ${canEdit && hasEditFormOnPage ? `<button class="secondary-action" data-action="edit" data-id="${r.id}">Edit</button>` : ""}
          ${canEdit ? `<button class="secondary-action" data-action="delete" data-id="${r.id}">Delete</button>` : ""}
          ${canReview && !alreadyReviewed ? `<button class="primary-action" data-action="review" data-id="${r.id}">Rate Provider</button>` : ""}
          ${canReview && alreadyReviewed ? `<span class="tiny">Review submitted</span>` : ""}
          ${status !== "COMPLETED" ? `<button class="secondary-action" data-action="cancel" data-id="${r.id}">Cancel</button>` : ""}
        </div>
      </div>
    </div>
  `;
}

function populateCustomerFormForEdit(r) {
  document.getElementById("editingRequestId").value = r.id;
  document.getElementById("requestDescription").value = r.description || "";
  document.getElementById("requestLocation").value = r.location || "";
  document.getElementById("requestPublicLocation").value = r.publicLocation || r.location || "";
  document.getElementById("requestLatitude").value = r.latitude ?? "";
  document.getElementById("requestLongitude").value = r.longitude ?? "";
  document.getElementById("cancelEditButton")?.classList.remove("hidden");
  document.getElementById("requestSubmitButton") && (document.getElementById("requestSubmitButton").textContent = "Update");

  // Category input is name-based; keep it readable
  const categoryInput = document.getElementById("requestCategoryInput");
  const categoryHidden = document.getElementById("requestCategoryId");
  if (categoryInput) categoryInput.value = r.categoryName || "";

  // Best-effort: resolve id by calling categories if needed
  (async () => {
    try {
      const cats = await apiFetch("/api/categories", { method: "GET" });
      const match = Array.isArray(cats) ? cats.find((c) => (c.name || "").toLowerCase() === (r.categoryName || "").toLowerCase()) : null;
      if (categoryHidden) categoryHidden.value = match ? String(match.id) : "";
    } catch {
      // ignore
    }
  })();

  // Move marker if possible
  if (r.latitude != null && r.longitude != null) setMapMarker(r.latitude, r.longitude);
}

function resetCustomerForm() {
  document.getElementById("editingRequestId").value = "";
  document.getElementById("requestDescription").value = "";
  document.getElementById("requestLocation").value = "";
  document.getElementById("requestPublicLocation").value = "";
  document.getElementById("requestLatitude").value = "";
  document.getElementById("requestLongitude").value = "";
  document.getElementById("requestCategoryInput").value = "";
  document.getElementById("requestCategoryId").value = "";
  document.getElementById("cancelEditButton")?.classList.add("hidden");
  document.getElementById("requestSubmitButton") && (document.getElementById("requestSubmitButton").textContent = "Submit");
}

/* =========================
   PROVIDER PAGE
========================= */
async function initProviderPage() {
  requireAuthOrRedirect("PROVIDER");
  setSessionUi();

  document.getElementById("refreshProviderButton")?.addEventListener("click", () => window.location.reload());

  wireProviderProfile();
  wireOtpModal();

  await loadProviderProfile();
  try {
    await loadProviderLists();
  } catch (e) {
    showMessage("pageMessage", normalizeError(e), true);
  }
  if (state.providerRefreshTimer) clearInterval(state.providerRefreshTimer);
  state.providerRefreshTimer = setInterval(() => {
    if (document.visibilityState === "visible") {
      loadProviderLists().catch(() => {});
    }
  }, 12000);
}

async function initProviderVerificationPage() {
  requireAuthOrRedirect("PROVIDER");
  setSessionUi();
  wireProviderVerificationPage();
  await loadProviderVerification();
}

async function initAdminPage() {
  requireAuthOrRedirect("ADMIN");
  setSessionUi();
  wireAdminPage();
  await loadAdminProviders();
  if (state.adminRefreshTimer) clearInterval(state.adminRefreshTimer);
  state.adminRefreshTimer = setInterval(() => {
    if (document.visibilityState === "visible") {
      loadAdminProviders().catch(() => {});
    }
  }, 15000);
}

/* =========================
   PROFILE PAGE
========================= */
async function initProfilePage() {
  requireAuthOrRedirect();
  setSessionUi();
  wireProfilePage();
  await loadProfilePageData();
}

/* =========================
   HELP PAGE
========================= */
async function initHelpPage() {
  requireAuthOrRedirect();
  setSessionUi();
  wireHelpPage();
  await loadSupportTickets();
}

function wireHelpPage() {
  document.getElementById("refreshHelpButton")?.addEventListener("click", () => window.location.reload());

  const dashboardLink = document.getElementById("helpDashboardLink");
  if (dashboardLink) {
    const role = (storage.user?.role || "CUSTOMER").toUpperCase();
    if (role === "PROVIDER") {
      dashboardLink.href = "provider.html";
      dashboardLink.textContent = "Jobs Dashboard";
    } else if (role === "ADMIN") {
      dashboardLink.href = "admin.html";
      dashboardLink.textContent = "Approval Board";
    } else {
      dashboardLink.href = "customer.html";
      dashboardLink.textContent = "Create Request";
    }
  }

  document.getElementById("supportTicketForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("pageMessage");
    const submitButton = document.getElementById("supportTicketSubmitButton");
    if (submitButton) submitButton.disabled = true;
    try {
      const payload = {
        subject: document.getElementById("supportSubject")?.value?.trim(),
        category: document.getElementById("supportCategory")?.value || "TECHNICAL",
        priority: document.getElementById("supportPriority")?.value || "MEDIUM",
        relatedRequestId: toNumberOrNull(document.getElementById("supportRequestId")?.value),
        message: document.getElementById("supportMessage")?.value?.trim()
      };

      if (!payload.subject || !payload.message) {
        throw new Error("Subject and issue details are required.");
      }

      const created = await apiFetch("/api/support/tickets", {
        method: "POST",
        body: JSON.stringify(payload)
      });

      document.getElementById("supportTicketForm")?.reset();
      showMessage("pageMessage", `Ticket #${created.id} submitted successfully.`, false);
      await loadSupportTickets();
    } catch (err) {
      showMessage("pageMessage", normalizeError(err), true);
    } finally {
      if (submitButton) submitButton.disabled = false;
    }
  });
}

async function loadSupportTickets() {
  const list = await apiFetch("/api/support/tickets/my", { method: "GET" });
  renderSupportTickets(Array.isArray(list) ? list : []);
}

function renderSupportTickets(tickets) {
  const container = document.getElementById("supportTicketList");
  if (!container) return;
  if (tickets.length === 0) {
    container.innerHTML = `<div class="empty-state">No support tickets yet.</div>`;
    return;
  }
  container.innerHTML = tickets.map((ticket) => {
    const createdAt = ticket.createdAt ? new Date(ticket.createdAt).toLocaleString() : "";
    const status = prettifyStatus(ticket.status || "OPEN");
    return `
      <article class="request-card">
        <div class="request-main">
          <div class="request-title">
            <strong>#${ticket.id} ${escapeHtml(ticket.subject || "")}</strong>
            <span class="status-pill status-${String(ticket.status || "").toLowerCase()}">${escapeHtml(status)}</span>
          </div>
          <div class="request-meta">${escapeHtml(ticket.category || "")} Ã‚Â· ${escapeHtml(ticket.priority || "")}${ticket.relatedRequestId ? ` Ã‚Â· Request #${ticket.relatedRequestId}` : ""}</div>
          <div class="request-desc">${escapeHtml(ticket.message || "")}</div>
          <div class="tiny">${escapeHtml(createdAt)}</div>
        </div>
      </article>
    `;
  }).join("");
}

function wireProfilePage() {
  document.getElementById("refreshProfileButton")?.addEventListener("click", () => window.location.reload());

  const dashboardNavLink = document.getElementById("dashboardNavLink");
  if (dashboardNavLink) {
    const role = (storage.user?.role || "CUSTOMER").toUpperCase();
    if (role === "PROVIDER") {
      dashboardNavLink.href = "provider.html";
      dashboardNavLink.textContent = "Jobs";
    } else if (role === "ADMIN") {
      dashboardNavLink.href = "admin.html";
      dashboardNavLink.textContent = "Provider Review";
    } else {
      dashboardNavLink.href = "customer.html";
      dashboardNavLink.textContent = "Requests";
    }
  }

  document.getElementById("profileForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("pageMessage");
    const saveButton = document.getElementById("profileSaveButton");
    if (saveButton) saveButton.disabled = true;
    try {
      const payload = {
        name: document.getElementById("profileName")?.value?.trim(),
        phoneNumber: emptyToNull(document.getElementById("profilePhone")?.value),
        gender: emptyToNull(document.getElementById("profileGender")?.value),
        addressLine: emptyToNull(document.getElementById("profileAddressLine")?.value),
        city: emptyToNull(document.getElementById("profileCity")?.value),
        state: emptyToNull(document.getElementById("profileState")?.value),
        postalCode: emptyToNull(document.getElementById("profilePostalCode")?.value),
        country: emptyToNull(document.getElementById("profileCountry")?.value)
      };

      if (!payload.name) {
        throw new Error("Name is required.");
      }

      const profile = await apiFetch("/api/profile/me", { method: "PUT", body: JSON.stringify(payload) });
      applyProfileToForm(profile);
      storage.user = {
        ...(storage.user || {}),
        id: profile.userId,
        name: profile.name,
        email: profile.email,
        role: profile.role
      };
      setSessionUi();
      showMessage("pageMessage", "Profile saved successfully.", false);
    } catch (e2) {
      showMessage("pageMessage", normalizeError(e2), true);
    } finally {
      if (saveButton) saveButton.disabled = false;
    }
  });
}

async function loadProfilePageData() {
  const profile = await apiFetch("/api/profile/me", { method: "GET" });
  applyProfileToForm(profile);
}

function applyProfileToForm(profile) {
  if (!profile) return;
  document.getElementById("profileName") && (document.getElementById("profileName").value = profile.name || "");
  document.getElementById("profileEmail") && (document.getElementById("profileEmail").value = profile.email || "");
  document.getElementById("profilePhone") && (document.getElementById("profilePhone").value = profile.phoneNumber || "");
  document.getElementById("profileGender") && (document.getElementById("profileGender").value = profile.gender || "");
  document.getElementById("profileAddressLine") && (document.getElementById("profileAddressLine").value = profile.addressLine || "");
  document.getElementById("profileCity") && (document.getElementById("profileCity").value = profile.city || "");
  document.getElementById("profileState") && (document.getElementById("profileState").value = profile.state || "");
  document.getElementById("profilePostalCode") && (document.getElementById("profilePostalCode").value = profile.postalCode || "");
  document.getElementById("profileCountry") && (document.getElementById("profileCountry").value = profile.country || "");

  const categoryRow = document.getElementById("profileServiceCategoryRow");
  const categoryInput = document.getElementById("profileServiceCategory");
  const verificationRow = document.getElementById("profileVerificationRow");
  const verificationInput = document.getElementById("profileVerificationStatus");
  if (categoryRow && categoryInput) {
    if ((profile.role || "").toUpperCase() === "PROVIDER") {
      categoryRow.classList.remove("hidden");
      categoryInput.value = profile.serviceCategoryName || "Not selected";
      if (verificationRow && verificationInput) {
        verificationRow.classList.remove("hidden");
        verificationInput.value = prettifyStatus(profile.providerVerificationStatus || "NOT_SUBMITTED");
      }
    } else {
      categoryRow.classList.add("hidden");
      categoryInput.value = "";
      if (verificationRow && verificationInput) {
        verificationRow.classList.add("hidden");
        verificationInput.value = "";
      }
    }
  }
}

function wireProviderProfile() {
  document.getElementById("providerUseLocationButton")?.addEventListener("click", async () => {
    try {
      const pos = await getReliableCurrentPosition();
      document.getElementById("providerWorkLatitude").value = String(pos.lat);
      document.getElementById("providerWorkLongitude").value = String(pos.lng);
      await reverseGeocodeToField(pos.lat, pos.lng, "providerWorkLocation");
      const message = isLowConfidencePosition(pos)
        ? `Approximate current location detected (~${formatAccuracyMeters(pos.accuracy)} m). If this looks off, search manually before saving.`
        : "Current location set. Save to apply.";
      showMessage("providerProfileStatus", message, false);
    } catch (e) {
      showMessage("providerProfileStatus", normalizeError(e), true);
    }
  });

  document.getElementById("providerSearchLocationButton")?.addEventListener("click", async () => {
    const query = document.getElementById("providerWorkLocation")?.value?.trim();
    if (!query) return showMessage("providerProfileStatus", "Enter a location to search.", true);
    const data = await fetchJson(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(query)}`);
    if (!data?.length) return showMessage("providerProfileStatus", "Location not found.", true);
    const lat = parseFloat(data[0].lat);
    const lng = parseFloat(data[0].lon);
    document.getElementById("providerWorkLatitude").value = String(lat);
    document.getElementById("providerWorkLongitude").value = String(lng);
    await reverseGeocodeToField(lat, lng, "providerWorkLocation");
    showMessage("providerProfileStatus", "Location found. Save to apply.", false);
  });

  document.getElementById("providerSaveProfileButton")?.addEventListener("click", async () => {
    try {
      const payload = {
        workLocation: document.getElementById("providerWorkLocation")?.value?.trim(),
        workLatitude: toNumberOrNull(document.getElementById("providerWorkLatitude")?.value),
        workLongitude: toNumberOrNull(document.getElementById("providerWorkLongitude")?.value),
        serviceRadiusKm: toNumberOrNull(document.getElementById("providerRadius")?.value),
        isAvailable: true
      };
      if (!payload.workLocation) throw new Error("Work location required.");
      if (payload.workLatitude == null || payload.workLongitude == null) throw new Error("Work coordinates missing. Use current location or search.");
      if (payload.serviceRadiusKm == null || payload.serviceRadiusKm <= 0) throw new Error("Radius must be a positive number.");

      await apiFetch("/api/provider/profile", { method: "PUT", body: JSON.stringify(payload) });
      showMessage("providerProfileStatus", "Work area saved.", false);
      await loadProviderLists();
    } catch (e) {
      showMessage("providerProfileStatus", normalizeError(e), true);
    }
  });
}

async function loadProviderProfile() {
  const profile = await apiFetch("/api/provider/profile", { method: "GET" });
  if (!profile) return;
  document.getElementById("providerWorkLocation") && (document.getElementById("providerWorkLocation").value = profile.workLocation || "");
  document.getElementById("providerWorkLatitude") && (document.getElementById("providerWorkLatitude").value = profile.workLatitude ?? "");
  document.getElementById("providerWorkLongitude") && (document.getElementById("providerWorkLongitude").value = profile.workLongitude ?? "");
  document.getElementById("providerRadius") && (document.getElementById("providerRadius").value = profile.serviceRadiusKm ?? "15");
  if (document.getElementById("providerProfileStatus")) {
    const baseText = profile.workLocation
      ? `Work area saved: ${profile.workLocation}`
      : "Set your work area to filter jobs by radius and see distance.";
    const verificationText = profile.verificationStatus
      ? ` Verification: ${prettifyStatus(profile.verificationStatus)}`
      : "";
    document.getElementById("providerProfileStatus").textContent = `${baseText}${verificationText}`;
  }
}

function wireProviderVerificationPage() {
  document.getElementById("refreshVerificationButton")?.addEventListener("click", () => window.location.reload());
  document.getElementById("providerVerificationForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideMessage("pageMessage");
    const submitBtn = document.getElementById("providerVerificationSubmitButton");
    if (submitBtn) submitBtn.disabled = true;
    try {
      const payload = {
        businessName: document.getElementById("providerBusinessName")?.value?.trim(),
        governmentId: document.getElementById("providerGovernmentId")?.value?.trim(),
        serviceProof: document.getElementById("providerServiceProof")?.value?.trim(),
        providerBio: emptyToNull(document.getElementById("providerBio")?.value),
        experienceYears: toNumberOrNull(document.getElementById("providerExperienceYears")?.value)
      };

      if (!payload.businessName || !payload.governmentId || !payload.serviceProof) {
        throw new Error("Business name, government ID, and service proof are required.");
      }

      await apiFetch("/api/provider/verification", {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      await loadProviderVerification();
      showMessage("pageMessage", "Verification submitted. Admin review is now pending.", false);
    } catch (e2) {
      showMessage("pageMessage", normalizeError(e2), true);
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

async function loadProviderVerification() {
  const verification = await apiFetch("/api/provider/verification", { method: "GET" });
  if (!verification) return;

  document.getElementById("providerBusinessName") && (document.getElementById("providerBusinessName").value = verification.businessName || "");
  document.getElementById("providerGovernmentId") && (document.getElementById("providerGovernmentId").value = verification.governmentId || "");
  document.getElementById("providerServiceProof") && (document.getElementById("providerServiceProof").value = verification.serviceProof || "");
  document.getElementById("providerBio") && (document.getElementById("providerBio").value = verification.providerBio || "");
  document.getElementById("providerExperienceYears") && (document.getElementById("providerExperienceYears").value = verification.experienceYears ?? "");
  document.getElementById("providerReviewNotes") && (document.getElementById("providerReviewNotes").value = verification.reviewNotes || "");
  document.getElementById("verificationStatusBadge") && (document.getElementById("verificationStatusBadge").textContent = prettifyStatus(verification.status || "NOT_SUBMITTED"));
  document.getElementById("verificationSubmittedAt") && (document.getElementById("verificationSubmittedAt").textContent = verification.submittedAt ? new Date(verification.submittedAt).toLocaleString() : "-");
  document.getElementById("verificationReviewedAt") && (document.getElementById("verificationReviewedAt").textContent = verification.reviewedAt ? new Date(verification.reviewedAt).toLocaleString() : "-");
}

function wireAdminPage() {
  document.getElementById("refreshAdminButton")?.addEventListener("click", () => window.location.reload());
}

async function loadAdminProviders() {
  const providers = await apiFetch("/api/admin/providers", { method: "GET" });
  renderAdminProviders(Array.isArray(providers) ? providers : []);
}

function renderAdminProviders(providers) {
  const container = document.getElementById("adminProviderList");
  if (!container) return;

  const pending = providers.filter((provider) => provider.verificationStatus === "PENDING_APPROVAL").length;
  const approved = providers.filter((provider) => provider.verificationStatus === "APPROVED").length;
  const rejected = providers.filter((provider) => provider.verificationStatus === "REJECTED").length;
  document.getElementById("adminPendingCount") && (document.getElementById("adminPendingCount").textContent = String(pending));
  document.getElementById("adminApprovedCount") && (document.getElementById("adminApprovedCount").textContent = String(approved));
  document.getElementById("adminRejectedCount") && (document.getElementById("adminRejectedCount").textContent = String(rejected));

  if (providers.length === 0) {
    container.innerHTML = `<div class="empty-state">No provider applications yet.</div>`;
    return;
  }

  container.innerHTML = providers.map((provider) => {
    const submittedAt = provider.submittedAt ? new Date(provider.submittedAt).toLocaleString() : "Not submitted";
    const reviewedAt = provider.reviewedAt ? new Date(provider.reviewedAt).toLocaleString() : "Not reviewed";
    return `
      <article class="request-card">
        <div class="request-main">
          <div class="request-title">
            <strong>${escapeHtml(provider.name || "Provider")}</strong>
            <span class="status-pill status-${String(provider.verificationStatus || "not_submitted").toLowerCase()}">${escapeHtml(prettifyStatus(provider.verificationStatus || "NOT_SUBMITTED"))}</span>
          </div>
          <div class="request-meta">${escapeHtml(provider.serviceCategoryName || "No category")} Ã‚Â· ${escapeHtml(provider.city || "")}${provider.state ? `, ${escapeHtml(provider.state)}` : ""}</div>
          <div class="request-desc">${escapeHtml(provider.providerBio || provider.serviceProof || "No verification details submitted yet.")}</div>
          <div class="tiny">Email: ${escapeHtml(provider.email || "")}</div>
          <div class="tiny">Phone: ${escapeHtml(provider.phoneNumber || "Not added")}</div>
          <div class="tiny">Business: ${escapeHtml(provider.businessName || "Not added")}</div>
          <div class="tiny">ID / License: ${escapeHtml(provider.governmentId || "Not added")}</div>
          <div class="tiny">Proof: ${escapeHtml(provider.serviceProof || "Not added")}</div>
          <div class="tiny">Work area: ${escapeHtml(provider.workLocation || "Not set")}</div>
          <div class="tiny">Submitted: ${escapeHtml(submittedAt)} Ã‚Â· Reviewed: ${escapeHtml(reviewedAt)}</div>
          <div class="field verification-notes-field">
            <label for="review-notes-${provider.userId}">Review Notes</label>
            <textarea id="review-notes-${provider.userId}" rows="2" placeholder="Reason for approval or rejection">${escapeHtml(provider.reviewNotes || "")}</textarea>
          </div>
        </div>
        <div class="request-actions">
          <button class="primary-action" data-admin-action="approve" data-id="${provider.userId}">Approve</button>
          <button class="secondary-action" data-admin-action="reject" data-id="${provider.userId}">Reject</button>
        </div>
      </article>
    `;
  }).join("");

  container.querySelectorAll("[data-admin-action]")?.forEach((btn) => {
    btn.addEventListener("click", async () => {
      const providerId = btn.getAttribute("data-id");
      const action = btn.getAttribute("data-admin-action");
      if (!providerId || !action) return;
      try {
        const notes = document.getElementById(`review-notes-${providerId}`)?.value?.trim() || null;
        await apiFetch(`/api/admin/providers/${providerId}/review`, {
          method: "PUT",
          body: JSON.stringify({
            decision: action === "approve" ? "APPROVED" : "REJECTED",
            reviewNotes: notes
          })
        });
        showMessage("pageMessage", `Provider ${action === "approve" ? "approved" : "rejected"} successfully.`, false);
        await loadAdminProviders();
      } catch (e) {
        showMessage("pageMessage", normalizeError(e), true);
      }
    });
  });
}

async function loadProviderLists() {
  const [available, assigned, reviewSummary] = await Promise.all([
    apiFetch("/api/provider/requests", { method: "GET" }),
    apiFetch("/api/provider/requests/my", { method: "GET" }),
    apiFetch("/api/reviews/provider/me", { method: "GET" }).catch(() => null)
  ]);
  renderProviderAvailable(Array.isArray(available) ? available : []);
  renderProviderAssigned(Array.isArray(assigned) ? assigned : []);
  renderProviderReviewSummary(reviewSummary);
}

function renderProviderReviewSummary(summary) {
  const avgEl = document.getElementById("providerAvgRating");
  const totalEl = document.getElementById("providerTotalReviews");
  const listEl = document.getElementById("providerReviewList");
  if (!avgEl || !totalEl || !listEl) return;

  const average = summary?.averageRating;
  const total = summary?.totalReviews ?? 0;
  avgEl.textContent = average == null ? "-" : `${Number(average).toFixed(1)} Ã¢Ëœâ€¦`;
  totalEl.textContent = String(total);

  const recentReviews = Array.isArray(summary?.recentReviews) ? summary.recentReviews : [];
  if (recentReviews.length === 0) {
    listEl.innerHTML = `<div class="empty-state">No ratings yet. Completed jobs will appear here.</div>`;
    return;
  }

  listEl.innerHTML = recentReviews.map((review) => {
    const rating = Number(review.rating || 0);
    const stars = "Ã¢Ëœâ€¦".repeat(Math.max(0, Math.min(5, rating))) + "Ã¢Ëœâ€ ".repeat(Math.max(0, 5 - rating));
    const reviewedAt = review.createdAt ? new Date(review.createdAt).toLocaleString() : "";
    const comment = review.comment ? escapeHtml(review.comment) : "No comment provided.";
    return `
      <article class="review-item">
        <div class="review-item-head">
          <strong>${escapeHtml(review.customerName || review.reviewerName || "Customer")}</strong>
          <span class="review-stars" aria-label="${rating} stars">${stars}</span>
        </div>
        <p class="review-comment">${comment}</p>
        <div class="tiny">${escapeHtml(review.categoryName || "Service")} Ã‚Â· ${escapeHtml(reviewedAt)}</div>
      </article>
    `;
  }).join("");
}

// Override the review summary renderer with ASCII-safe literals after earlier encoding-corrupted edits.
function renderProviderReviewSummary(summary) {
  const avgEl = document.getElementById("providerAvgRating");
  const totalEl = document.getElementById("providerTotalReviews");
  const listEl = document.getElementById("providerReviewList");
  if (!avgEl || !totalEl || !listEl) return;

  const average = summary?.averageRating;
  const total = summary?.totalReviews ?? 0;
  const fullStar = String.fromCharCode(9733);
  const emptyStar = String.fromCharCode(9734);
  avgEl.textContent = average == null ? "-" : `${Number(average).toFixed(1)} ${fullStar}`;
  totalEl.textContent = String(total);

  const recentReviews = Array.isArray(summary?.recentReviews) ? summary.recentReviews : [];
  if (recentReviews.length === 0) {
    listEl.innerHTML = `<div class="empty-state">No ratings yet. Completed jobs will appear here.</div>`;
    return;
  }

  listEl.innerHTML = recentReviews.map((review) => {
    const rating = Number(review.rating || 0);
    const stars = fullStar.repeat(Math.max(0, Math.min(5, rating))) + emptyStar.repeat(Math.max(0, 5 - rating));
    const reviewedAt = review.createdAt ? new Date(review.createdAt).toLocaleString() : "";
    const comment = review.comment ? escapeHtml(review.comment) : "No comment provided.";
    return `
      <article class="review-item">
        <div class="review-item-head">
          <strong>${escapeHtml(review.customerName || review.reviewerName || "Customer")}</strong>
          <span class="review-stars" aria-label="${rating} stars">${stars}</span>
        </div>
        <p class="review-comment">${comment}</p>
        <div class="tiny">${escapeHtml(review.categoryName || "Service")} &middot; ${escapeHtml(reviewedAt)}</div>
      </article>
    `;
  }).join("");
}

function renderProviderAvailable(items) {
  const el = document.getElementById("providerAvailableList");
  if (!el) return;
  document.getElementById("providerAvailableCount") && (document.getElementById("providerAvailableCount").textContent = String(items.length));
  if (items.length === 0) {
    el.innerHTML = `<div class="empty-state">No matching jobs right now.</div>`;
    return;
  }
  el.innerHTML = items.map((r) => `
    <div class="request-row">
      <div><strong>#${r.id}</strong><div class="tiny">${escapeHtml(r.categoryName || "")}</div><div class="tiny">${escapeHtml(summarizeLocation(r.description || "", 1))}</div></div>
      <div title="${escapeHtml(r.publicLocation || "")}">${escapeHtml(summarizeLocation(r.publicLocation || "", 3))}${r.distanceKm != null ? `<div class="tiny">${r.distanceKm} km away</div>` : ""}</div>
      <div><span class="status-pill status-${String(r.status || "").toLowerCase()}">${escapeHtml(prettifyStatus(r.status || ""))}</span></div>
      <div class="row-actions">
        <button class="primary-action" data-p-action="accept" data-id="${r.id}">Accept</button>
        <button class="secondary-action" data-p-action="skip" data-id="${r.id}">Skip</button>
      </div>
    </div>
  `).join("");

  el.querySelectorAll("[data-p-action]")?.forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        const id = btn.getAttribute("data-id");
        const action = btn.getAttribute("data-p-action");
        if (!id) return;
        if (action === "accept") await apiFetch(`/api/provider/requests/${id}/accept`, { method: "PUT" });
        if (action === "skip") await apiFetch(`/api/provider/requests/${id}/skip`, { method: "PUT" });
        await loadProviderLists();
      } catch (e) {
        showMessage("pageMessage", normalizeError(e), true);
      }
    });
  });
}

function renderProviderAssigned(items) {
  const el = document.getElementById("providerAssignedList");
  if (!el) return;

  const acceptedOrActive = items.filter((r) => ["ACCEPTED", "IN_PROGRESS"].includes(r.status));
  const completed = items.filter((r) => r.status === "COMPLETED");
  document.getElementById("providerAcceptedCount") && (document.getElementById("providerAcceptedCount").textContent = String(acceptedOrActive.length));
  document.getElementById("providerCompletedCount") && (document.getElementById("providerCompletedCount").textContent = String(completed.length));

  if (items.length === 0) {
    el.innerHTML = `<div class="empty-state">No assigned jobs yet.</div>`;
    return;
  }

  el.innerHTML = items.map((r) => {
    const status = r.status || "";
    const primaryAction =
      status === "ACCEPTED"
        ? `<button class="primary-action" data-a-action="start" data-id="${r.id}">Start</button>`
        : (status === "IN_PROGRESS"
          ? `<button class="primary-action" data-a-action="finish" data-id="${r.id}">Finish</button>`
          : "");
    const mapButton = r.latitude != null && r.longitude != null ? `<button class="secondary-action" data-a-action="map" data-lat="${r.latitude}" data-lng="${r.longitude}">Open map</button>` : "";
    const loc = summarizeLocation(r.location || "", 4);
    return `
      <div class="request-row">
        <div><strong>#${r.id}</strong><div class="tiny">${escapeHtml(r.categoryName || "")}</div><div class="tiny">${escapeHtml(summarizeLocation(r.description || "", 1))}</div></div>
        <div title="${escapeHtml(r.location || "")}">${escapeHtml(r.customerName || "")}<div class="tiny">${escapeHtml(loc)}</div></div>
        <div><span class="status-pill status-${String(status).toLowerCase()}">${escapeHtml(prettifyStatus(status))}</span></div>
        <div class="row-actions">
          ${primaryAction}
          ${mapButton}
        </div>
      </div>
    `;
  }).join("");

  el.querySelectorAll("[data-a-action]")?.forEach((btn) => {
    btn.addEventListener("click", async () => {
      const action = btn.getAttribute("data-a-action");
      try {
        if (action === "map") {
          const lat = btn.getAttribute("data-lat");
          const lng = btn.getAttribute("data-lng");
          if (lat && lng) window.open(`https://www.google.com/maps?q=${encodeURIComponent(lat)},${encodeURIComponent(lng)}`, "_blank");
          return;
        }
        const id = btn.getAttribute("data-id");
        if (!id) return;
        if (action === "start") {
          await apiFetch(`/api/provider/requests/${id}/start`, { method: "PUT" });
          await loadProviderLists();
          return;
        }
        if (action === "finish") {
          openOtpModal(id);
        }
      } catch (e) {
        showMessage("pageMessage", normalizeError(e), true);
      }
    });
  });
}

function wireOtpModal() {
  const modal = document.getElementById("otpModal");
  const closeBtn = document.getElementById("otpModalClose");
  const submitBtn = document.getElementById("otpSubmitButton");

  closeBtn?.addEventListener("click", closeOtpModal);
  modal?.addEventListener("click", (e) => {
    if (e.target === modal) closeOtpModal();
  });
  submitBtn?.addEventListener("click", async () => {
    try {
      const otp = document.getElementById("otpInput")?.value?.trim();
      if (!otp || otp.length !== 6) throw new Error("Enter the 6-digit OTP.");
      const id = state.providerOtpTargetRequestId;
      if (!id) throw new Error("No request selected.");
      await apiFetch(`/api/provider/requests/${id}/finish`, { method: "PUT", body: JSON.stringify({ otp }) });
      closeOtpModal();
      await loadProviderLists();
    } catch (e) {
      showMessage("pageMessage", normalizeError(e), true);
    }
  });
}

function openOtpModal(requestId) {
  state.providerOtpTargetRequestId = requestId;
  document.getElementById("otpInput") && (document.getElementById("otpInput").value = "");
  document.getElementById("otpModal")?.classList.remove("hidden");
}

function closeOtpModal() {
  state.providerOtpTargetRequestId = null;
  document.getElementById("otpModal")?.classList.add("hidden");
}

function wireDeleteModal() {
  const modal = document.getElementById("deleteModal");
  document.getElementById("deleteModalClose")?.addEventListener("click", closeDeleteModal);
  modal?.addEventListener("click", (e) => {
    if (e.target === modal) closeDeleteModal();
  });
  document.getElementById("deleteConfirmButton")?.addEventListener("click", async () => {
    const id = state.pendingDeleteRequestId;
    if (!id) return closeDeleteModal();
    try {
      await apiFetch(`/api/requests/${id}`, { method: "DELETE" });
      closeDeleteModal();
      await loadCustomerRequests();
      showMessage("pageMessage", "Request deleted.", false);
    } catch (e) {
      showMessage("pageMessage", normalizeError(e), true);
    }
  });
}

function closeDeleteModal() {
  state.pendingDeleteRequestId = null;
  document.getElementById("deleteModal")?.classList.add("hidden");
}

function wireReviewModal() {
  const modal = document.getElementById("reviewModal");
  document.getElementById("reviewModalClose")?.addEventListener("click", closeReviewModal);
  modal?.addEventListener("click", (e) => {
    if (e.target === modal) closeReviewModal();
  });

  document.querySelectorAll("#reviewStars .star-button")?.forEach((btn) => {
    btn.addEventListener("click", () => {
      const rating = Number(btn.getAttribute("data-star"));
      setReviewRating(rating);
    });
  });

  document.getElementById("reviewSubmitButton")?.addEventListener("click", async () => {
    try {
      const requestId = state.pendingReviewRequestId;
      if (!requestId) {
        throw new Error("No request selected for review.");
      }

      const rating = Number(document.getElementById("reviewRatingInput")?.value || "0");
      if (!rating || rating < 1 || rating > 5) {
        throw new Error("Please select a rating from 1 to 5.");
      }

      const comment = document.getElementById("reviewCommentInput")?.value?.trim() || null;
      await apiFetch(`/api/reviews/requests/${requestId}/submit`, {
        method: "POST",
        body: JSON.stringify({ rating, comment })
      });

      state.customerSubmittedReviewRequestIds.add(Number(requestId));
      closeReviewModal();
      showMessage("pageMessage", "Thanks! Your rating has been submitted.", false);
      renderCustomerRequests();
    } catch (e) {
      showMessage("pageMessage", normalizeError(e), true);
    }
  });
}

function openReviewModal(requestId) {
  state.pendingReviewRequestId = requestId;
  setReviewRating(5);
  document.getElementById("reviewCommentInput") && (document.getElementById("reviewCommentInput").value = "");
  document.getElementById("reviewModal")?.classList.remove("hidden");
}

function closeReviewModal() {
  state.pendingReviewRequestId = null;
  document.getElementById("reviewModal")?.classList.add("hidden");
}

function setReviewRating(rating) {
  const value = Number(rating);
  document.getElementById("reviewRatingInput") && (document.getElementById("reviewRatingInput").value = String(value));
  document.querySelectorAll("#reviewStars .star-button")?.forEach((btn) => {
    const star = Number(btn.getAttribute("data-star"));
    btn.classList.toggle("active", star <= value);
  });
}

/* =========================
   MAP (CUSTOMER)
========================= */
function initRequestMap() {
  const el = document.getElementById("requestMap");
  if (!el) return;

  if (typeof L === "undefined") {
    console.error("Leaflet not loaded");
    return;
  }

  el.style.height = "320px";

  if (state.requestMap) {
    state.requestMap.remove();
    state.requestMap = null;
  }

  state.requestMap = L.map("requestMap").setView([12.9716, 77.5946], 13);

  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    maxZoom: 19,
    attribution: "&copy; OpenStreetMap contributors"
  }).addTo(state.requestMap);

  state.requestMap.on("click", async (e) => {
    const { lat, lng } = e.latlng;
    setMapMarker(lat, lng);
    await reverseGeocode(lat, lng);
  });

  setTimeout(() => state.requestMap?.invalidateSize(), 250);
}

function setMapMarker(lat, lng) {
  if (!state.requestMap) return;

  if (!state.requestMarker) {
    state.requestMarker = L.marker([lat, lng], { draggable: true }).addTo(state.requestMap);
    state.requestMarker.on("dragend", async () => {
      const pos = state.requestMarker.getLatLng();
      setMapMarker(pos.lat, pos.lng);
      await reverseGeocode(pos.lat, pos.lng);
    });
  } else {
    state.requestMarker.setLatLng([lat, lng]);
  }

  state.requestMap.setView([lat, lng], 16);

  const latEl = document.getElementById("requestLatitude");
  const lngEl = document.getElementById("requestLongitude");
  latEl && (latEl.value = String(lat));
  lngEl && (lngEl.value = String(lng));
}

function applyResolvedLocation(display, lat, lng) {
  const locationEl = document.getElementById("requestLocation");
  const publicEl = document.getElementById("requestPublicLocation");
  const exact = display || `${lat}, ${lng}`;
  const publicLocation = summarizeLocation(exact, 3);
  locationEl && (locationEl.value = exact);
  publicEl && (publicEl.value = publicLocation);
}

async function useCurrentLocation() {
  try {
    setLocationStatus("Fetching current location...");
    const pos = await getReliableCurrentPosition();
    setMapMarker(pos.lat, pos.lng);
    await reverseGeocode(pos.lat, pos.lng);
    if (isLowConfidencePosition(pos)) {
      const accuracyText = formatAccuracyMeters(pos.accuracy);
      setLocationStatus(`Approximate current location detected (~${accuracyText} m). Drag the pin to your exact place before submit.`);
      showMessage("pageMessage", `Browser location is approximate right now (~${accuracyText} m). Please adjust the map pin to your exact location before submitting.`, true);
    } else {
      setLocationStatus(`Current location set: ${pos.lat.toFixed(5)}, ${pos.lng.toFixed(5)}`);
      hideMessage("pageMessage");
    }
  } catch (e) {
    const errorText = normalizeError(e);
    setLocationStatus(errorText);
    showMessage("pageMessage", errorText, true);
  }
}

async function searchMapLocation() {
  const query = document.getElementById("mapSearchInput")?.value?.trim();
  if (!query) return showMessage("pageMessage", "Enter location to search.", true);
  const data = await fetchJson(`https://nominatim.openstreetmap.org/search?format=jsonv2&accept-language=en&q=${encodeURIComponent(query)}&limit=1`);
  if (!data?.length) return showMessage("pageMessage", "Location not found.", true);
  const lat = parseFloat(data[0].lat);
  const lng = parseFloat(data[0].lon);
  setMapMarker(lat, lng);
  await reverseGeocode(lat, lng);
}

async function reverseGeocode(lat, lng) {
  try {
    const data = await fetchJson(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&accept-language=en&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lng)}`);
    const display = data?.display_name || `${lat}, ${lng}`;
    applyResolvedLocation(display, lat, lng);
    return { display, countryCode: (data?.address?.country_code || "").toLowerCase() };
  } catch {
    const fallback = `${lat}, ${lng}`;
    applyResolvedLocation(fallback, lat, lng);
    return { display: fallback, countryCode: "" };
  }
}

async function reverseGeocodeToField(lat, lng, fieldId) {
  try {
    const data = await fetchJson(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&accept-language=en&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lng)}`);
    const display = data?.display_name || `${lat}, ${lng}`;
    document.getElementById(fieldId) && (document.getElementById(fieldId).value = display);
  } catch {
    document.getElementById(fieldId) && (document.getElementById(fieldId).value = `${lat}, ${lng}`);
  }
}

async function fetchJson(url) {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`Request failed: ${res.status}`);
  return await res.json();
}

function geolocationErrorMessage(err) {
  const code = err?.code;
  if (code === 1) {
    return "Location permission denied. Allow location in browser and Windows settings.";
  }
  if (code === 2) {
    return "Location unavailable from device/network. Turn on GPS or try without VPN.";
  }
  if (code === 3) {
    return "Location request timed out. Try again in open area or with better network.";
  }
  return "Could not fetch current location. Check browser and OS permissions.";
}

async function getCurrentPosition(options) {
  if (!window.isSecureContext) {
    throw new Error("Location requires a secure context (localhost/https).");
  }
  if (!navigator.geolocation) {
    throw new Error("Geolocation is not supported in this browser.");
  }
  return await new Promise((resolve, reject) => {
    navigator.geolocation.getCurrentPosition(
      (pos) => resolve({
        lat: pos.coords.latitude,
        lng: pos.coords.longitude,
        accuracy: pos.coords.accuracy ?? null
      }),
      (err) => reject(new Error(geolocationErrorMessage(err))),
      options
    );
  });
}

async function getReliableCurrentPosition() {
  const attempts = [];
  let lastError = null;
  const optionsList = [
    { enableHighAccuracy: true, timeout: 12000, maximumAge: 0 },
    { enableHighAccuracy: true, timeout: 18000, maximumAge: 0 },
    { enableHighAccuracy: false, timeout: 12000, maximumAge: 0 }
  ];

  for (const options of optionsList) {
    try {
      const pos = await getCurrentPosition(options);
      attempts.push(pos);
      if (!isLowConfidencePosition(pos)) {
        return pos;
      }
    } catch (error) {
      lastError = error;
    }
  }

  if (attempts.length > 0) {
    return attempts.sort((a, b) => {
      const aAccuracy = Number.isFinite(a?.accuracy) ? a.accuracy : Number.MAX_SAFE_INTEGER;
      const bAccuracy = Number.isFinite(b?.accuracy) ? b.accuracy : Number.MAX_SAFE_INTEGER;
      return aAccuracy - bAccuracy;
    })[0];
  }

  throw lastError?.message ? lastError : new Error("Could not fetch current location. Check browser and OS permissions.");
}

function isLowConfidencePosition(position) {
  return Number.isFinite(position?.accuracy) && position.accuracy > 250;
}

function formatAccuracyMeters(value) {
  if (!Number.isFinite(value)) return "?";
  return Math.round(value);
}

function setSessionUi() {
  const u = storage.user;
  if (!u) return;
  document.getElementById("sessionName") && (document.getElementById("sessionName").textContent = u.name || "User");
  document.getElementById("sessionRole") && (document.getElementById("sessionRole").textContent = u.role || "");
  document.getElementById("sessionNameTop") && (document.getElementById("sessionNameTop").textContent = u.name || "User");
  document.getElementById("sessionRoleTop") && (document.getElementById("sessionRoleTop").textContent = u.role || "");
}

function requireAuthOrRedirect(expectedRole) {
  if (!storage.token || !storage.user) {
    window.location.href = "auth.html";
    return;
  }
  const actualRole = String(storage.user.role || "").toUpperCase();
  const normalizedExpectedRole = String(expectedRole || "").toUpperCase();
  if (normalizedExpectedRole && actualRole !== normalizedExpectedRole) {
    window.location.href = routeForRole(actualRole);
  }
}

function toNumberOrNull(v) {
  if (v == null) return null;
  const s = String(v).trim();
  if (!s) return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
}

function emptyToNull(v) {
  if (v == null) return null;
  const s = String(v).trim();
  return s ? s : null;
}

function setLocationStatus(text) {
  const el = document.getElementById("locationStatus");
  if (el) el.textContent = text;
}

function summarizeLocation(text, maxParts = 3) {
  const parts = String(text || "").split(",").map((p) => p.trim()).filter(Boolean);
  return parts.slice(0, maxParts).join(", ");
}

function prettifyStatus(status) {
  return String(status || "").toLowerCase().replaceAll("_", " ");
}

function escapeHtml(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}
