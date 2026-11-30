import React, { useCallback, useEffect, useState } from 'react';
import {
  fetchCustomerBalance,
  fetchCustomerTransactions,
  submitTransactionToSystem1
} from '../api/bankingApi';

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

export default function CustomerDashboard({ authHeader, activeTab }) {
  const [balanceInfo, setBalanceInfo] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [loadingData, setLoadingData] = useState(true);
  const [dataError, setDataError] = useState('');

  const [cardNumber, setCardNumber] = useState('');
  const [pin, setPin] = useState('');
  const [amount, setAmount] = useState('');
  const [txType, setTxType] = useState('topup');
  const [submitting, setSubmitting] = useState(false);
  const [txError, setTxError] = useState('');
  const [txSuccess, setTxSuccess] = useState(null);

  const loadAccountData = useCallback(async () => {
    setLoadingData(true);
    setDataError('');
    try {
      const [bal, txs] = await Promise.all([
        fetchCustomerBalance(authHeader),
        fetchCustomerTransactions(authHeader)
      ]);
      setBalanceInfo(bal);
      setTransactions(txs);
    } catch (err) {
      setDataError(err.message || 'Unable to load customer data.');
    } finally {
      setLoadingData(false);
    }
  }, [authHeader]);

  useEffect(() => {
    loadAccountData();
  }, [loadAccountData]);

  const handleTransactionSubmit = async (event) => {
    event.preventDefault();
    setTxError('');
    setTxSuccess(null);

    const cleanedCard = cardNumber.replace(/[\s-]+/g, '');
    if (!cleanedCard || !/^\d{13,19}$/.test(cleanedCard)) {
      setTxError('Please enter a valid 13 to 19 digit card number.');
      return;
    }
    if (!pin.trim()) {
      setTxError('Please enter your card PIN.');
      return;
    }
    const numericAmount = Number(amount);
    if (!amount || Number.isNaN(numericAmount) || numericAmount <= 0) {
      setTxError('Please enter an amount greater than 0.');
      return;
    }

    setSubmitting(true);
    try {
      const result = await submitTransactionToSystem1({
        cardNumber: cleanedCard,
        pin: pin.trim(),
        amount: numericAmount,
        type: txType
      });
      setTxSuccess(result);
      setPin('');
      setAmount('');
      await loadAccountData();
    } catch (err) {
      setTxError(err.message || 'Transaction failed.');
      await loadAccountData();
    } finally {
      setSubmitting(false);
    }
  };

  const successCount = transactions.filter((t) => t.status === 'SUCCESS').length;
  const failedCount = transactions.filter((t) => t.status === 'FAILED').length;

  return (
    <div className="dashboard-content">
      <div className="page-header">
        <div>
          <h2>Customer Banking Portal</h2>
          <p>View your account balance, initiate card top-ups via System 1, and track your history.</p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={loadAccountData} disabled={loadingData}>
          {loadingData ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      {dataError && (
        <div className="alert alert-error" role="alert">
          {dataError}
        </div>
      )}

      <div className="kpi-grid">
        <div className="kpi-card kpi-highlight">
          <span className="kpi-label">Available Balance</span>
          <strong className="kpi-value">
            {loadingData && !balanceInfo ? '...' : formatCurrency(balanceInfo?.balance)}
          </strong>
          <span className="kpi-sub">
            Card: {balanceInfo?.maskedCardNumber || '—'}
          </span>
        </div>

        <div className="kpi-card">
          <span className="kpi-label">Your Transactions</span>
          <strong className="kpi-value">{transactions.length}</strong>
          <span className="kpi-sub">Total recorded attempts</span>
        </div>

        <div className="kpi-card">
          <span className="kpi-label">Successful</span>
          <strong className="kpi-value text-success">{successCount}</strong>
          <span className="kpi-sub">{failedCount} declined/failed</span>
        </div>
      </div>

      {activeTab === 'overview' && (
        <section className="panel">
          <div className="panel-header">
            <h3>Card Top-Up &amp; Transaction Form</h3>
            <span className="panel-badge">Routed via System 1 (POST /transaction)</span>
          </div>

          <form onSubmit={handleTransactionSubmit} className="tx-form" noValidate>
            <div className="form-row">
              <div className="form-group">
                <label htmlFor="txType">Transaction Type</label>
                <select
                  id="txType"
                  value={txType}
                  onChange={(e) => setTxType(e.target.value)}
                  disabled={submitting}
                >
                  <option value="topup">Top-Up (Add Funds)</option>
                  <option value="withdraw">Withdraw (Debit Funds)</option>
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="amount">Amount (USD)</label>
                <input
                  id="amount"
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="100.00"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  disabled={submitting}
                />
              </div>
            </div>

            <div className="form-row">
              <div className="form-group">
                <label htmlFor="cardNumber">Card Number (starts with 4)</label>
                <input
                  id="cardNumber"
                  type="text"
                  inputMode="numeric"
                  placeholder="4111111111111111"
                  value={cardNumber}
                  onChange={(e) => setCardNumber(e.target.value)}
                  disabled={submitting}
                />
              </div>

              <div className="form-group">
                <label htmlFor="pin">Card PIN</label>
                <input
                  id="pin"
                  type="password"
                  inputMode="numeric"
                  placeholder="••••"
                  value={pin}
                  onChange={(e) => setPin(e.target.value)}
                  disabled={submitting}
                />
              </div>
            </div>

            {txError && (
              <div className="alert alert-error" role="alert">
                {txError}
              </div>
            )}

            {txSuccess && (
              <div className="alert alert-success" role="status">
                <strong>{txSuccess.message}</strong> Ref: <code>{txSuccess.transactionRef}</code> • New Balance:{' '}
                <strong>{formatCurrency(txSuccess.balance)}</strong>
              </div>
            )}

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting
                  ? 'Routing & Processing...'
                  : txType === 'topup'
                    ? 'Submit Top-Up'
                    : 'Submit Withdrawal'}
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="panel">
        <div className="panel-header">
          <h3>Your Transaction History</h3>
          <span className="panel-sub">Showing only transactions linked to your account</span>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Reference</th>
                <th>Type</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Balance After</th>
                <th>Notes</th>
                <th>Time</th>
              </tr>
            </thead>
            <tbody>
              {transactions.length === 0 ? (
                <tr>
                  <td colSpan="7" className="empty-cell">
                    {loadingData ? 'Loading transactions...' : 'No transactions recorded yet.'}
                  </td>
                </tr>
              ) : (
                transactions.map((tx) => (
                  <tr key={tx.id}>
                    <td><code>{tx.transactionRef}</code></td>
                    <td>
                      <span className={`type-pill type-${tx.type.toLowerCase()}`}>{tx.type}</span>
                    </td>
                    <td className="num-cell">{formatCurrency(tx.amount)}</td>
                    <td>
                      <span className={`status-badge status-${tx.status.toLowerCase()}`}>
                        {tx.status}
                      </span>
                    </td>
                    <td className="num-cell">{formatCurrency(tx.balanceAfter)}</td>
                    <td>{tx.failureReason || 'Completed'}</td>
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

