import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const API = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8080/api/v1';

function App() {
  const [token, setToken] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [products, setProducts] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function request(path, options = {}) {
    const response = await fetch(`${API}${path}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers },
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || `Yêu cầu thất bại (${response.status})`);
    return data;
  }

  async function login(event) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      const data = await request('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) });
      setToken(data.accessToken);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  useEffect(() => {
    if (!token) return;
    let active = true;
    request('/catalog/products?page=0&size=50&sort=name')
      .then((data) => { if (active) setProducts(data.items || data); })
      .catch((e) => { if (active) setError(e.message); });
    return () => { active = false; };
  }, [token]);

  async function logout() {
    try { await request('/auth/logout', { method: 'POST', body: '{}' }); } catch { /* Clear local session either way. */ }
    setToken(''); setProducts([]);
  }

  return <main className="shell">
    <aside className="rail"><div className="brand">🥤 <span>Drink Store</span></div><div className="nav active">▦ <span>Sản phẩm</span></div><div className="rail-note">Desktop · dùng chung API</div></aside>
    <section className="content">
      <header><div><div className="eyebrow">QUẢN LÝ CỬA HÀNG</div><h1>{token ? 'Danh sách sản phẩm' : 'Đăng nhập'}</h1></div>{token && <button className="quiet" onClick={logout}>Đăng xuất</button>}</header>
      {error && <div className="error">{error}</div>}
      {!token ? <form className="login card" onSubmit={login}><h2>Chào mừng trở lại</h2><p>Đăng nhập bằng tài khoản backend hiện có.</p><label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoComplete="username" /></label><label>Mật khẩu<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required autoComplete="current-password" /></label><button className="primary" disabled={busy}>{busy ? 'Đang đăng nhập…' : 'Đăng nhập'}</button><small>API: {API}</small></form> : <div className="card table-card"><div className="table-head"><strong>Sản phẩm</strong><span>{products.length} mục</span></div><div className="table"><div className="row heading"><span>TÊN SẢN PHẨM</span><span>TRẠNG THÁI</span><span>ID</span></div>{products.map((p) => <div className="row" key={p.id}><strong>{p.ten || p.name || 'Sản phẩm'}</strong><span className="badge">{p.trang_thai || p.status || 'Đang bán'}</span><span>#{p.id}</span></div>)}{!products.length && <div className="empty">Chưa có sản phẩm để hiển thị.</div>}</div></div>}
    </section>
  </main>;
}

createRoot(document.getElementById('root')).render(<App />);
