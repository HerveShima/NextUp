import { useState, type FormEvent } from 'react'
import { api } from '../api/client'
import type { AuthResponse } from '../types'
import { NextUpLogo } from './NextUpLogo'
import { SportIcon } from './SportIcon'

export function AuthScreen({ onAuthenticated, onExploreDemo }: { onAuthenticated: (auth: AuthResponse) => void; onExploreDemo: () => void }) {
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [sent, setSent] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  async function requestCode(event?: FormEvent) {
    event?.preventDefault()
    setBusy(true)
    setError('')
    try {
      await api.requestOtp(email.trim())
      setSent(true)
      setOtp('')
      setMessage(`We sent a sign-in code to ${email.trim()}.`)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not request a sign-in code.')
    } finally {
      setBusy(false)
    }
  }

  async function verifyCode(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const auth = await api.verifyOtp(email.trim(), otp.trim())
      onAuthenticated(auth)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'That code did not work. Request a new one and try again.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-art" aria-label="NextUp sports community">
        <NextUpLogo tone="light" />
        <div className="auth-art-copy">
          <span className="eyebrow eyebrow-light">AUGUSTANA PLAYS HERE</span>
          <h1>Your next game<br />starts with <em>hello.</em></h1>
          <p>Find a court, find your people, and get in the game.</p>
        </div>
        <div className="auth-art-balls" aria-hidden="true"><SportIcon sport="basketball" /><SportIcon sport="football" /><SportIcon sport="volleyball" /></div>
        <div className="auth-art-footer"><span className="live-dot" /> Made for the Augustana community</div>
      </section>
      <section className="auth-panel">
        <NextUpLogo className="brand-mobile" />
        <div className="auth-form-wrap">
          <span className="eyebrow">WELCOME TO NEXTUP</span>
          <h2>{sent ? 'Check your inbox' : 'Get in the game'}</h2>
          <p className="muted">{sent ? `Enter the 6-digit code sent to ${email}.` : 'Sign in with your Augustana email to find a game or reserve your place in line.'}</p>
          {message && sent && <p className="inline-success" role="status">{message}</p>}
          {error && <p className="inline-error" role="alert">{error}</p>}
          {!sent ? (
            <form className="stack-form" onSubmit={requestCode}>
              <label htmlFor="email">Augustana email</label>
              <input id="email" type="email" autoComplete="email" placeholder="you@augustana.edu" value={email} onChange={e => setEmail(e.target.value)} required />
              <button className="button button-primary button-wide" disabled={busy}>{busy ? 'Sending…' : 'Send me a sign-in code'}<span aria-hidden="true">↗</span></button>
            </form>
          ) : (
            <form className="stack-form" onSubmit={verifyCode}>
              <label htmlFor="otp">6-digit code</label>
              <input id="otp" className="otp-input" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} placeholder="000000" value={otp} onChange={e => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))} required />
              <button className="button button-primary button-wide" disabled={busy || otp.length !== 6}>{busy ? 'Verifying…' : 'Continue'}<span aria-hidden="true">↗</span></button>
              <button type="button" className="text-button" disabled={busy} onClick={() => requestCode()}>{busy ? 'Sending…' : 'Resend code'}</button>
              <button type="button" className="text-button" onClick={() => { setSent(false); setOtp(''); setMessage(''); setError('') }}>Use a different email</button>
            </form>
          )}
          <div className="demo-entry">
            <div><strong>Just looking around?</strong><span>Explore sample courts, games, and the queue. No account or email needed.</span></div>
            <button type="button" className="button button-outline" onClick={onExploreDemo}>Explore demo <span aria-hidden="true">↗</span></button>
          </div>
          <div className="auth-note"><span className="lock-mark" aria-hidden="true">✳</span><span>Only Augustana College email addresses can join.</span></div>
        </div>
      </section>
    </main>
  )
}
