import { useCallback, useEffect, useState } from "react";
import Header from "../components/layout/Header";
import Sidebar from "../components/layout/Sidebar";
import { ChatProvider } from "../context/ChatContext";
import { dashboardService } from "../services/dashboardService";

const dateTime = (value) => value
  ? new Date(value).toLocaleString([], { dateStyle: "medium", timeStyle: "short" })
  : "—";

function DashboardContent() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setData(await dashboardService.get());
    } catch (err) {
      setError(err?.message || "Dashboard data could not be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  return (
    <section className="dashboard" aria-labelledby="dashboard-heading">
      <div className="dashboard__intro">
        <div>
          <p className="dashboard__eyebrow">Your privacy activity</p>
          <h2 id="dashboard-heading">Privacy dashboard</h2>
          <p>Usage and request status for your PromptShield account.</p>
        </div>
        <button type="button" className="btn btn--secondary" onClick={() => void load()} disabled={loading}>
          {loading ? "Refreshing…" : "Refresh"}
        </button>
      </div>

      {error && <div className="dashboard__notice dashboard__notice--error" role="alert">{error}</div>}
      {loading && !data && <p className="dashboard__loading" role="status">Loading dashboard…</p>}

      {data && <>
        <div className="dashboard__metrics" aria-label="Privacy metrics">
          <article className="dashboard-card"><span>Total requests</span><strong>{data.totalRequests}</strong><small>Completed, failed, and in progress</small></article>
          <article className="dashboard-card"><span>Entities detected</span><strong>{data.detectedEntities}</strong><small>Across recorded chat requests</small></article>
          <article className="dashboard-card"><span>Conversations</span><strong>{data.conversations}</strong><small>Saved in your account</small></article>
          <article className="dashboard-card dashboard-card--status">
            <span>Request status</span>
            <strong>{data.completedRequests} completed</strong>
            <small>{data.failedRequests} failed · {data.processingRequests} processing</small>
          </article>
        </div>

        <div className="dashboard__details">
          <section className="dashboard-panel" aria-labelledby="dashboard-settings-heading">
            <div className="dashboard-panel__heading">
              <h3 id="dashboard-settings-heading">Privacy settings</h3>
              <span className={`dashboard-mode dashboard-mode--${data.privacyMode.toLowerCase()}`}>{data.privacyMode}</span>
            </div>
            <p>Review before sending: <strong>{data.reviewBeforeSend ? "On" : "Off"}</strong></p>
            <p className="dashboard-panel__muted">These are your current saved settings.</p>
          </section>

          <section className="dashboard-panel" aria-labelledby="dashboard-provider-heading">
            <h3 id="dashboard-provider-heading">Provider usage</h3>
            {data.providerUsage.length === 0 ? <p className="dashboard-panel__empty">No completed provider requests yet.</p> : (
              <ul className="dashboard-provider-list">
                {data.providerUsage.map((item) => (
                  <li key={item.modelId}>
                    <span><strong>{item.provider}</strong><small>{item.modelId}</small></span>
                    <b>{item.requests}</b>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        <section className="dashboard-panel dashboard-panel--activity" aria-labelledby="dashboard-activity-heading">
          <div className="dashboard-panel__heading">
            <div><h3 id="dashboard-activity-heading">Recent requests</h3><p className="dashboard-panel__muted">Up to 10 recent requests. No prompt or response text is shown.</p></div>
          </div>
          {data.recentRequests.length === 0 ? <p className="dashboard-panel__empty">Your request history will appear here.</p> : (
            <div className="dashboard-table-wrap">
              <table className="dashboard-table">
                <thead><tr><th scope="col">Time</th><th scope="col">Provider / model</th><th scope="col">Privacy</th><th scope="col">Entities</th><th scope="col">Status</th></tr></thead>
                <tbody>{data.recentRequests.map((request, index) => (
                  <tr key={`${request.createdAt}-${request.modelId}-${index}`}>
                    <td>{dateTime(request.createdAt)}</td>
                    <td><strong>{request.provider}</strong><small>{request.modelId}</small></td>
                    <td>{request.privacyMode}</td>
                    <td>{request.piiCount}</td>
                    <td><span className={`dashboard-status dashboard-status--${request.status.toLowerCase()}`}>{request.status}</span>
                      {request.errorCode && <small className="dashboard-table__error">{request.errorCode}: {request.errorSummary}</small>}
                    </td>
                  </tr>
                ))}</tbody>
              </table>
            </div>
          )}
        </section>
      </>}
    </section>
  );
}

export default function DashboardPage() {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  return (
    <ChatProvider>
      <div className="app-shell">
        <a href="#dashboard-heading" className="skip-link">Skip to dashboard</a>
        <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />
        <main className="main">
          <Header onOpenSidebar={() => setSidebarOpen(true)} titleOverride="Privacy dashboard" showChatControls={false} />
          <DashboardContent />
        </main>
      </div>
    </ChatProvider>
  );
}
