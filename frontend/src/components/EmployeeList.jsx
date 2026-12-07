import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { api, messageOf } from '../api.js'
import SeatStrip from './SeatStrip.jsx'

const fullName = (e) => [e.firstName, e.lastName].filter(Boolean).join(' ')

export default function EmployeeList({ user, isAdmin }) {
  const location = useLocation()
  const navigate = useNavigate()
  const [notice, setNotice] = useState(location.state?.notice ?? null)
  const [query, setQuery] = useState('')
  const [employees, setEmployees] = useState(null)
  const [departments, setDepartments] = useState([])
  const [error, setError] = useState(null)

  // Clear the one-time notice from history so a refresh doesn't show it again.
  useEffect(() => {
    if (location.state?.notice) navigate(location.pathname, { replace: true, state: null })
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  async function load(q) {
    try {
      const [emps, depts] = await Promise.all([api.listEmployees(q), api.listDepartments()])
      setEmployees(emps)
      setDepartments(depts)
      setError(null)
    } catch (err) {
      setError(messageOf(err))
      setEmployees((current) => current ?? [])
    }
  }

  // Debounced search
  useEffect(() => {
    const timer = setTimeout(() => load(query.trim()), 250)
    return () => clearTimeout(timer)
  }, [query])

  async function remove(emp) {
    const ok = window.confirm(`Delete ${fullName(emp)} (${emp.employeeId})? Their photograph is deleted too.`)
    if (!ok) return
    try {
      await api.deleteEmployee(emp.employeeId)
      setNotice(`Deleted ${emp.employeeId}.`)
      load(query.trim())
    } catch (err) {
      setError(messageOf(err))
    }
  }

  return (
    <>
      <div className="toolbar">
        <h1>Employees</h1>
        <input
          type="search"
          className="search"
          placeholder="Search name, ID, email, title or department"
          aria-label="Search employees"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
        {isAdmin && <Link className="btn btn-primary" to="/employees/new">Register employee</Link>}
      </div>

      {notice && <p className="notice" role="status">{notice}</p>}
      {error && <p className="alert" role="alert">{error}</p>}

      {departments.length > 0 && (
        <section className="departments" aria-labelledby="dept-heading">
          <h2 id="dept-heading">Department seats</h2>
          <ul className="dept-grid">
            {departments.map((d) => (
              <li key={d.departmentId} className={d.seatsLeft === 0 ? 'dept dept-full' : 'dept'}>
                <div className="dept-head">
                  <strong>{d.name}</strong>
                  <span>{d.seatsLeft === 0 ? 'Full' : `${d.seatsLeft} free`}</span>
                </div>
                <SeatStrip taken={d.employeeCount} capacity={d.capacity} />
              </li>
            ))}
          </ul>
        </section>
      )}

      {employees === null ? (
        <p className="muted">Loading employees…</p>
      ) : employees.length === 0 ? (
        <div className="empty">
          {query.trim() ? (
            <p>No employees match “{query.trim()}”. Try a name, an employee ID such as EMP00001, or an email.</p>
          ) : isAdmin ? (
            <>
              <p>No employees yet. Registering the first one assigns their employee ID and a department seat.</p>
              <Link className="btn btn-primary" to="/employees/new">Register employee</Link>
            </>
          ) : (
            <p>No employees have been registered yet.</p>
          )}
        </div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th scope="col">Employee</th>
                <th scope="col">Employee ID</th>
                <th scope="col">Department</th>
                <th scope="col">Title</th>
                {isAdmin && <th scope="col"><span className="sr-only">Actions</span></th>}
              </tr>
            </thead>
            <tbody>
              {employees.map((emp) => (
                <tr key={emp.employeeId}>
                  <td>
                    <div className="person">
                      <img src={emp.photographUrl} alt="" loading="lazy" />
                      <div>
                        <div className="person-name">
                          {fullName(emp)}
                          {emp.email === user.email?.toLowerCase() && <span className="you">You</span>}
                        </div>
                        <div className="muted small">{emp.email}</div>
                      </div>
                    </div>
                  </td>
                  <td><span className="emp-id">{emp.employeeId}</span></td>
                  <td>{emp.departmentName}</td>
                  <td>{emp.title}</td>
                  {isAdmin && (
                    <td className="row-actions">
                      <Link className="btn btn-quiet" to={`/employees/${encodeURIComponent(emp.employeeId)}/edit`}>Edit</Link>
                      <button type="button" className="btn btn-danger" onClick={() => remove(emp)}>Delete</button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
