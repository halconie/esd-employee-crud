import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError, messageOf } from '../api.js'
import SeatStrip from './SeatStrip.jsx'

const EMPTY = { employeeId: '', firstName: '', lastName: '', email: '', title: '', departmentId: '' }
const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const MAX_PHOTO_BYTES = 2 * 1024 * 1024

function Field({ label, error, hint, children }) {
  return (
    <label className={error ? 'field field-invalid' : 'field'}>
      <span className="field-label">{label}</span>
      {children}
      {hint && !error && <span className="hint">{hint}</span>}
      {error && <span className="field-error">{error}</span>}
    </label>
  )
}

export default function EmployeeForm() {
  const { employeeId } = useParams()
  const isEdit = Boolean(employeeId)
  const navigate = useNavigate()

  const [form, setForm] = useState(EMPTY)
  const [original, setOriginal] = useState(null)
  const [departments, setDepartments] = useState([])
  const [photo, setPhoto] = useState(null)
  const [preview, setPreview] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let cancelled = false
    Promise.all([api.listDepartments(), isEdit ? api.getEmployee(employeeId) : Promise.resolve(null)])
      .then(([depts, emp]) => {
        if (cancelled) return
        setDepartments(depts)
        if (emp) {
          setOriginal(emp)
          setPreview(emp.photographUrl)
          setForm({
            employeeId: emp.employeeId,
            firstName: emp.firstName,
            lastName: emp.lastName ?? '',
            email: emp.email,
            title: emp.title,
            departmentId: String(emp.departmentId),
          })
        }
      })
      .catch((err) => !cancelled && setError(messageOf(err)))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [employeeId, isEdit])

  // Free the old object URL whenever the preview changes or the form unmounts.
  useEffect(() => () => {
    if (preview?.startsWith('blob:')) URL.revokeObjectURL(preview)
  }, [preview])

  const setFieldError = (field, message) => setFieldErrors((fe) => ({ ...fe, [field]: message }))

  const update = (field) => (e) => {
    setForm((f) => ({ ...f, [field]: e.target.value }))
    setFieldError(field, undefined)
  }

  function choosePhoto(e) {
    const file = e.target.files?.[0]
    e.target.value = '' // allow picking the same file again after an error
    if (!file) return
    if (!PHOTO_TYPES.includes(file.type)) return setFieldError('photo', 'Choose a JPEG, PNG or WebP image.')
    if (file.size > MAX_PHOTO_BYTES) return setFieldError('photo', 'Photograph must be 2 MB or smaller.')
    setPhoto(file)
    setPreview(URL.createObjectURL(file))
    setFieldError('photo', undefined)
  }

  const selected = departments.find((d) => String(d.departmentId) === form.departmentId)
  const movingIn = Boolean(selected) && original?.departmentId !== selected.departmentId

  async function submit(e) {
    e.preventDefault()
    if (!isEdit && !photo) {
      setFieldError('photo', 'Add a photograph of the employee.')
      return
    }
    setSaving(true)
    setError(null)
    const payload = {
      ...form,
      employeeId: isEdit ? form.employeeId.trim() : null,
      departmentId: form.departmentId ? Number(form.departmentId) : null,
    }
    try {
      const saved = isEdit
        ? await api.updateEmployee(employeeId, payload, photo)
        : await api.createEmployee(payload, photo)
      const name = [saved.firstName, saved.lastName].filter(Boolean).join(' ')
      const notice = isEdit ? `Saved changes to ${saved.employeeId}.` : `Registered ${name} as ${saved.employeeId}.`
      navigate('/', { state: { notice } })
    } catch (err) {
      setFieldErrors(err instanceof ApiError ? err.fieldErrors : {})
      setError(messageOf(err))
      // A department may have filled up while the form was open: refresh the seat counts.
      if (err instanceof ApiError && err.status === 409) {
        api.listDepartments().then(setDepartments).catch(() => {})
      }
      setSaving(false)
    }
  }

  if (loading) return <p className="muted">Loading…</p>
  if (isEdit && !original) {
    return (
      <div className="empty">
        <p>{error}</p>
        <Link className="btn btn-quiet" to="/">Back to employees</Link>
      </div>
    )
  }

  return (
    <form className="employee-form" onSubmit={submit} noValidate>
      <div className="form-head">
        <h1>{isEdit ? `Edit ${original.employeeId}` : 'Register employee'}</h1>
        <p className="muted">
          {isEdit
            ? 'Every detail can be changed here, including the employee ID, photograph and department.'
            : 'The employee ID is assigned automatically when you register.'}
        </p>
      </div>

      {error && <p className="alert" role="alert">{error}</p>}

      <div className="form-body">
        <div className="photo-col">
          <div className={fieldErrors.photo ? 'photo-frame photo-frame-invalid' : 'photo-frame'}>
            {preview ? <img src={preview} alt="Employee photograph" /> : <span>No photograph yet</span>}
          </div>
          <label className="btn btn-quiet file-btn">
            {preview ? 'Replace photograph' : 'Choose photograph'}
            <input type="file" accept="image/jpeg,image/png,image/webp" onChange={choosePhoto} />
          </label>
          {fieldErrors.photo
            ? <span className="field-error">{fieldErrors.photo}</span>
            : <span className="hint">JPEG, PNG or WebP, up to 2 MB.</span>}
        </div>

        <div className="fields">
          {isEdit && (
            <Field label="Employee ID" error={fieldErrors.employeeId} hint="Must be unique. Letters, digits and hyphens.">
              <input value={form.employeeId} onChange={update('employeeId')} maxLength={20} required />
            </Field>
          )}

          <div className="row">
            <Field label="First name" error={fieldErrors.firstName}>
              <input value={form.firstName} onChange={update('firstName')} maxLength={50} autoComplete="off" required />
            </Field>
            <Field label="Last name" error={fieldErrors.lastName} hint="Optional">
              <input value={form.lastName} onChange={update('lastName')} maxLength={50} autoComplete="off" />
            </Field>
          </div>

          <Field
            label="Email"
            error={fieldErrors.email}
            hint="Use the employee’s Google account. They sign in with it as a Normal User."
          >
            <input type="email" value={form.email} onChange={update('email')} maxLength={100} autoComplete="off" required />
          </Field>

          <Field label="Title" error={fieldErrors.title}>
            <input value={form.title} onChange={update('title')} maxLength={100} placeholder="Software Engineer" required />
          </Field>

          <Field label="Department" error={fieldErrors.departmentId}>
            <select value={form.departmentId} onChange={update('departmentId')} required>
              <option value="" disabled>Choose a department</option>
              {departments.map((d) => {
                const isCurrent = original?.departmentId === d.departmentId
                const full = d.seatsLeft === 0 && !isCurrent
                const note = isCurrent ? 'current' : full ? 'full' : `${d.seatsLeft} of ${d.capacity} seats free`
                return (
                  <option key={d.departmentId} value={d.departmentId} disabled={full}>
                    {d.name} ({note})
                  </option>
                )
              })}
            </select>
          </Field>

          {selected && (
            <div className="seat-preview">
              <SeatStrip taken={selected.employeeCount} capacity={selected.capacity} pending={movingIn ? 1 : 0} />
              <span className="muted small">
                {movingIn
                  ? `${selected.name}: ${Math.max(0, selected.seatsLeft - 1)} seats left after this employee joins.`
                  : `${selected.name}: ${selected.employeeCount} of ${selected.capacity} seats taken.`}
              </span>
            </div>
          )}

          <div className="actions">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving…' : isEdit ? 'Save changes' : 'Register employee'}
            </button>
            <Link to="/" className="btn btn-quiet">Cancel</Link>
          </div>
        </div>
      </div>
    </form>
  )
}
