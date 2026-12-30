import { useEffect, useState } from 'react'
import Avatar from './Avatar'

const TEAMS = ['India', 'Australia', 'Pakistan', 'New Zealand', 'Sri Lanka', 'West Indies']

export default function Players({ token, back }) {
  const [list, setList] = useState([])
  const [country, setCountry] = useState(null)
  const [picked, setPicked] = useState(null)
  const [form, setForm] = useState({ name: '', team: 'India', role: 'Batter' })
  const [error, setError] = useState('')
  const headers = { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }
  const admin = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).role === 'ADMIN'

  const load = () => fetch('/api/players', { headers }).then(r => r.ok ? r.json().then(setList) : setError('Could not load players')).catch(() => setError('Could not load players'))
  useEffect(() => { load() }, [])

  async function post(path, body, failure) {
    const r = await fetch(`/api/players${path}`, { method: 'POST', headers, body: body && JSON.stringify(body) })
    setError(r.ok ? '' : failure)
    if (r.ok) { setForm({ ...form, name: '' }); load() }
  }
  async function show(p) {
    const r = await fetch(`/api/players/${p.id}/stats`, { headers })
    if (r.ok) setPicked({ ...p, stats: await r.json() })
  }
  const field = (key, options) => (
    <select aria-label={key} className="rounded bg-slate-900 p-2" value={form[key]} onChange={e => setForm({ ...form, [key]: e.target.value })}>
      {options.map(o => <option key={o}>{o}</option>)}
    </select>
  )

  return (
    <main className="min-h-screen text-white mx-auto max-w-md p-4 space-y-3">
      <button onClick={country ? () => setCountry(null) : back}>‹ {country ? 'All countries' : 'All matches'}</button>
      {!country && TEAMS.map(t => (
        <button key={t} className="flex w-full justify-between rounded-xl bg-slate-800 p-4 font-bold cursor-pointer" onClick={() => { setCountry(t); setForm({ ...form, team: t }) }}>
          {t} players <span className="text-emerald-400">›</span>
        </button>
      ))}
      {admin && country && (
        <div className="space-y-2 rounded-xl bg-slate-800 p-3">
          <input className="w-full rounded p-2 bg-slate-900" placeholder="Player name" value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} />
          <div className="flex gap-2">{field('role', ['Batter', 'Bowler', 'All-rounder', 'Wicketkeeper'])}
            <button className="rounded bg-emerald-600 px-3" onClick={() => post('', form, 'Could not add. Is the name already used?')}>Add player</button></div>
          <p className="text-sm text-slate-400">To swap a player, remove one from the XI, then add the other. Changes apply to matches that have not started.</p>
        </div>
      )}
      <p role="alert">{error}</p>
      {picked && (
        <div className="fixed inset-0 z-20 grid place-items-center bg-black/70 p-4">
        <div className="w-full max-w-sm rounded-xl border border-white/20 p-4" style={{ backgroundColor: '#1e293b' }}>
          <div className="flex justify-center mb-2"><Avatar name={picked.name} size="w-24 h-24" /></div>
          <h2 className="text-xl font-bold">{picked.name}</h2>
          <p className="text-slate-400">{picked.team}, {picked.role}</p>
          <dl className="grid grid-cols-2">{Object.entries(picked.stats).map(([k, v]) => <div key={k}><dt className="text-sm text-slate-400">{k}</dt><dd>{v}</dd></div>)}</dl>
          <button className="mt-3 w-full rounded bg-emerald-600 py-2" onClick={() => setPicked(null)}>Close</button>
        </div>
        </div>
      )}
      {(country ? [country] : []).map(team => (
        <section key={team}>
          <h2 className="font-bold">{team} (XI: {list.filter(p => p.team === team && p.playing).length}/11)</h2>
          {list.filter(p => p.team === team).map(p => (
            <div key={p.id} className="flex justify-between border-b border-white/10 py-2">
              <button className="flex flex-1 items-center gap-3 text-left cursor-pointer" onClick={() => show(p)}>
                <Avatar name={p.name} size="w-12 h-12" />
                <span className="flex-1">{p.name}<br /><span className="text-sm text-slate-400">{p.role}{p.playing ? '' : ', bench'}</span></span>
                <span className="text-sm text-emerald-400 pr-2">View profile ›</span>
              </button>
              {admin && <button className="text-emerald-400" onClick={() => post(`/${p.id}/toggle`, null, 'The XI already has 11 players')}>{p.playing ? 'Remove from XI' : 'Add to XI'}</button>}
            </div>
          ))}
        </section>
      ))}
    </main>
  )
}
