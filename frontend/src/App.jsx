import React, { useState } from 'react';
import { loginWithCredentials } from './api/bankingApi';
import LoginView from './components/LoginView';
import Sidebar from './components/Sidebar';
import CustomerDashboard from './components/CustomerDashboard';
import AdminDashboard from './components/AdminDashboard';

export default function App() {
  const [session, setSession] = useState(null);
  const [loginLoading, setLoginLoading] = useState(false);
  const [loginError, setLoginError] = useState('');
  const [activeTab, setActiveTab] = useState('overview');

  const handleLogin = async (username, password) => {
    setLoginLoading(true);
    setLoginError('');
    try {
      const result = await loginWithCredentials(username, password);
      setSession(result);
      setActiveTab('overview');
    } catch (err) {
      setLoginError(err.message || 'Login failed. Verify System 2 is running on port 8082.');
    } finally {
      setLoginLoading(false);
    }
  };

  const handleLogout = () => {
    setSession(null);
    setLoginError('');
    setActiveTab('overview');
  };

  if (!session) {
    return (
      <LoginView
        onLogin={handleLogin}
        loading={loginLoading}
        error={loginError}
      />
    );
  }

  return (
    <div className="app-shell">
      <Sidebar
        user={session.user}
        activeTab={activeTab}
        onTabChange={setActiveTab}
        onLogout={handleLogout}
      />
      <main className="main-area">
        {session.user.role === 'SUPER_ADMIN' ? (
          <AdminDashboard authHeader={session.authHeader} activeTab={activeTab} />
        ) : (
          <CustomerDashboard authHeader={session.authHeader} activeTab={activeTab} />
        )}
      </main>
    </div>
  );
}

