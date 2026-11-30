const SYSTEM1_URL = import.meta.env.VITE_SYSTEM1_URL || 'http://localhost:8081';
const SYSTEM2_URL = import.meta.env.VITE_SYSTEM2_URL || 'http://localhost:8082';

export function buildBasicAuthHeader(username, password) {
  return 'Basic ' + btoa(`${username}:${password}`);
}

async function parseJsonSafe(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return { message: text };
  }
}

export async function loginWithCredentials(username, password) {
  const authHeader = buildBasicAuthHeader(username, password);
  const response = await fetch(`${SYSTEM2_URL}/auth/me`, {
    method: 'GET',
    headers: {
      Authorization: authHeader
    }
  });

  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Invalid username or password.');
  }

  return { user: data, authHeader };
}

export async function fetchCustomerBalance(authHeader) {
  const response = await fetch(`${SYSTEM2_URL}/balance`, {
    headers: { Authorization: authHeader }
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Failed to load account balance.');
  }
  return data;
}

export async function fetchCustomerTransactions(authHeader) {
  const response = await fetch(`${SYSTEM2_URL}/transactions`, {
    headers: { Authorization: authHeader }
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Failed to load transaction history.');
  }
  return data;
}

export async function submitTransactionToSystem1({ cardNumber, pin, amount, type }) {
  const response = await fetch(`${SYSTEM1_URL}/transaction`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      card_number: cardNumber,
      pin,
      amount: Number(amount),
      type
    })
  });

  const data = await parseJsonSafe(response);
  if (!response.ok) {
    const error = new Error(data?.message || 'Transaction declined.');
    error.payload = data;
    throw error;
  }
  return data;
}

export async function fetchAdminDashboard(authHeader) {
  const response = await fetch(`${SYSTEM2_URL}/admin/dashboard`, {
    headers: { Authorization: authHeader }
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Failed to load admin summary.');
  }
  return data;
}

export async function fetchAdminTransactions(authHeader) {
  const response = await fetch(`${SYSTEM2_URL}/admin/transactions`, {
    headers: { Authorization: authHeader }
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Failed to load all transactions.');
  }
  return data;
}

