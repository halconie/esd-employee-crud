const LOGIN_ERRORS = {
  not_registered:
    'This Google account isn’t an admin or a registered employee. Sign in with the admin account, or ask an admin to register your email.',
  email_not_verified: 'This Google account’s email address isn’t verified. Verify it with Google, then try again.',
}

export default function SignIn() {
  const code = new URLSearchParams(window.location.search).get('loginError')
  const message = code && (LOGIN_ERRORS[code] || 'Google sign-in didn’t complete. Try again.')

  return (
    <main className="signin">
      <div className="signin-panel">
        <h1>Staff register</h1>
        <p>Admins register employees and manage their records. Employees can sign in to view the staff directory.</p>
        {message && <p className="alert" role="alert">{message}</p>}
        {/* Full-page navigation: Spring Boot starts the OAuth 2.0 authorization-code flow */}
        <a className="btn btn-primary btn-large" href="/oauth2/authorization/google">Sign in with Google</a>
      </div>
    </main>
  )
}
