import { useEffect, useState } from 'react'
import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router-dom'
import { api } from './api.js'
import SignIn from './components/SignIn.jsx'
import EmployeeList from './components/EmployeeList.jsx'
import EmployeeForm from './components/EmployeeForm.jsx'

export default function App() {
  // undefined = still checking, null = signed out, object = signed in ({ name, email, picture, role })
  const [user, setUser] = useState(undefined)

  useEffect(() => {
    api.me().then(setUser).catch(() => setUser(null))
  }, [])

  async function signOut() {
    try {
      await api.logout()
    } finally {
      window.history.replaceState(null, '', '/')
      setUser(null)
    }
  }

  if (user === undefined) return <p className="boot">Checking your sign-in…</p>
  if (user === null) return <SignIn />

  const isAdmin = user.role === 'ADMIN'
  // Admin-only screens. The server enforces the same rule; this only hides what a Normal User can't use.
  const adminOnly = (element) =>
    isAdmin ? element : <Navigate to="/" replace state={{ notice: 'Only an admin can register or edit employees.' }} />

  return (
    <BrowserRouter>
      <header className="topbar">
        <Link to="/" className="brand">Staff register</Link>
        <div className="who">
          {user.picture && <img src={user.picture} alt="" referrerPolicy="no-referrer" />}
          <span className="who-name">{user.name || user.email}</span>
          <span className={isAdmin ? 'role role-admin' : 'role'}>{isAdmin ? 'Admin' : 'Employee'}</span>
          <button type="button" className="btn btn-quiet" onClick={signOut}>Sign out</button>
        </div>
      </header>
      <main className="page">
        <Routes>
          <Route path="/" element={<EmployeeList user={user} isAdmin={isAdmin} />} />
          <Route path="/employees/new" element={adminOnly(<EmployeeForm />)} />
          <Route path="/employees/:employeeId/edit" element={adminOnly(<EmployeeForm />)} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </BrowserRouter>
  )
}
