import React from 'react';

export default function Sidebar({ user, activeTab, onTabChange, onLogout }) {
  const isAdmin = user.role === 'SUPER_ADMIN';

  const navItems = isAdmin
    ? [
        { id: 'overview', label: 'System Overview' },
        { id: 'transactions', label: 'All Transactions' }
      ]
    : [
        { id: 'overview', label: 'Account & Top-Up' },
        { id: 'history', label: 'Transaction History' }
      ];

  return (
    <aside className="sidebar">
      <div className="sidebar-header">
        <div className="brand-mark">NB</div>
        <div>
          <div className="sidebar-brand-title">NovaBank</div>
          <div className="sidebar-brand-sub">POC Portal</div>
        </div>
      </div>

      <div className="user-pill">
        <div className="user-pill-name">{user.fullName}</div>
        <span className={`role-badge ${isAdmin ? 'role-admin' : 'role-customer'}`}>
          {isAdmin ? 'SUPER ADMIN' : 'CUSTOMER'}
        </span>
      </div>

      <nav className="sidebar-nav" aria-label="Main navigation">
        {navItems.map((item) => (
          <button
            key={item.id}
            type="button"
            className={`nav-item ${activeTab === item.id ? 'nav-item-active' : ''}`}
            onClick={() => onTabChange(item.id)}
          >
            {item.label}
          </button>
        ))}
      </nav>

      <div className="sidebar-footer">
        <button type="button" className="btn btn-outline-light btn-full" onClick={onLogout}>
          Sign Out
        </button>
      </div>
    </aside>
  );
}

