import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { fetchAdminDashboard, fetchAdminTransactions } from '../api/bankingApi';

function formatCurrency(value) {
  if (value === null || value === undefined) return '—';
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD'
  }).format(Number(value));
}

function formatDateTime(isoString) {
  if (!isoString) return '—';
  return new Date(isoString).toLocaleString();
}

export default function AdminDashboard({ authHeader, activeTab }) {
  const [summary, setSummary] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [statusFilter, setStatusFilter] = useState('ALL');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [dashboardData, txList] = await Promise.all([
        fetchAdminDashboard(authHeader),
        fetchAdminTransactions(authHeader)
      ]);
      setSummary(dashboardData);
      setTransactions(txList);
    } catch (err) {
      setError(err.message || 'Unable to load admin monitoring data.');
    } finally {
      setLoading(false);
    }
  }, [authHeader]);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  const filteredTransactions = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    return transactions.filter((tx) => {
      if (statusFilter !== 'ALL' && tx.status !== statusFilter) return false;
      if (typeFilter !== 'ALL' && tx.type !== typeFilter) return false;
      if (!query) return true;
      return (
        (tx.transactionRef && tx.transactionRef.toLowerCase().includes(query)) ||
        (tx.customerUsername && tx.customerUsername.toLowerCase().includes(query)) ||
        (tx.maskedCardNumber && tx.maskedCardNumber.toLowerCase().includes(query)) ||
        (tx.failureReason && tx.failureReason.toLowerCase().includes(query))
      );
    });
  }, [transactions, statusFilter, typeFilter, searchQuery]);

  return (
    <div className="dashboard-content">
      <div className="page-header">
        <div>
          <h2>Super Admin Monitoring</h2>
          <p>Real-time visibility across all card accounts, transaction volumes, and failure logs.</p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={loadAdminData} disabled={loading}>
          {loading ? 'Refreshing...' : 'Refresh Data'}
        </button>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {activeTab === 'overview' && (
        <div className="kpi-grid">
          <div className="kpi-card kpi-highlight">
            <span className="kpi-label">Total Transactions</span>
            <strong className="kpi-value">{summary ? summary.totalTransactions : '...'}</strong>
            <span className="kpi-sub">
              Success: {summary?.successfulTransactions ?? 0} • Failed: {summary?.failedTransactions ?? 0}
            </span>
          </div>

          <div className="kpi-card">
            <span className="kpi-label">Successful Top-Ups</span>
            <strong className="kpi-value text-success">
              {summary ? formatCurrency(summary.totalTopupAmount) : '...'}
            </strong>
            <span className="kpi-sub">Credited to customer cards</span>
          </div>

          <div className="kpi-card">
            <span className="kpi-label">Successful Withdrawals</span>
            <strong className="kpi-value">
              {summary ? formatCurrency(summary.totalWithdrawAmount) : '...'}
            </strong>
            <span className="kpi-sub">Debited from customer cards</span>
          </div>

          <div className="kpi-card">
            <span className="kpi-label">Total Accounts Balance</span>
            <strong className="kpi-value">
              {summary ? formatCurrency(summary.totalAccountsBalance) : '...'}
            </strong>
            <span className="kpi-sub">Volume: {summary ? formatCurrency(summary.totalTransactionVolume) : '—'}</span>
          </div>
        </div>
      )}

      <section className="panel">
        <div className="panel-header">
          <h3>System-Wide Transaction Ledger</h3>
          <span className="panel-sub">
            Showing {filteredTransactions.length} of {transactions.length} transactions
          </span>
        </div>

        <div className="filter-bar">
          <input
            type="search"
            placeholder="Search reference, customer, card, or reason..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="filter-search"
          />

          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="ALL">All Statuses</option>
            <option value="SUCCESS">Success Only</option>
            <option value="FAILED">Failed Only</option>
          </select>

          <select value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
            <option value="ALL">All Types</option>
            <option value="TOPUP">Top-Up</option>
            <option value="WITHDRAW">Withdraw</option>
          </select>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Reference</th>
                <th>Customer</th>
                <th>Masked Card</th>
                <th>Type</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Reason / Notes</th>
                <th>Balance After</th>
                <th>Timestamp</th>
              </tr>
            </thead>
            <tbody>
              {filteredTransactions.length === 0 ? (
                <tr>
                  <td colSpan="9" className="empty-cell">
                    {loading ? 'Loading system transactions...' : 'No matching transactions found.'}
                  </td>
                </tr>
              ) : (
                filteredTransactions.map((tx) => (
                  <tr key={tx.id}>
                    <td><code>{tx.transactionRef}</code></td>
                    <td>{tx.customerUsername || <span className="muted">Unknown</span>}</td>
                    <td><code>{tx.maskedCardNumber}</code></td>
                    <td>
                      <span className={`type-pill type-${tx.type.toLowerCase()}`}>{tx.type}</span>
                    </td>
                    <td className="num-cell">{formatCurrency(tx.amount)}</td>
                    <td>
                      <span className={`status-badge status-${tx.status.toLowerCase()}`}>
                        {tx.status}
                      </span>
                    </td>
                    <td>{tx.failureReason || 'Processed'}</td>
                    <td className="num-cell">{formatCurrency(tx.balanceAfter)}</td>
                    <td>{formatDateTime(tx.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

