import { useEffect, useState } from 'react'

const when = t => new Date(t).toLocaleString('en-IN', { weekday: 'long', day: 'numeric', month: 'long',
  year: 'numeric', hour: 'numeric', minute: '2-digit', timeZoneName: 'short' })

const countdown = ms => {
  if (ms <= 0) return 'Starting…'
  const s = Math.floor(ms / 1000)
  const d = Math.floor(s / 86400), h = Math.floor(s / 3600) % 24, n = Math.floor(s / 60) % 60
  return `Starts in ${d ? d + 'd ' : ''}${h ? h + 'h ' : ''}${n}m ${s % 60}s`
}

export default function Matches({ token, logout, open }) {
  const [list, setList] = useState([])
  const [venue, setVenue] = useState('')
  const [date, setDate] = useState('')
  const [hour, setHour] = useState('7')
  const [min, setMin] = useState('00')
  const [ap, setAp] = useState('PM')
  const [opponent, setOpponent] = useState('Australia')
  const [now, setNow] = useState(Date.now())
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t) }, [])
  const [error, setError] = useState('')
  const headers = { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }
  // hides the form from fans; the server is what enforces admin rights
  const admin = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).role === 'ADMIN'

  const load = () => fetch('/api/matches', { headers })
      .then(r => r.status === 401 ? logout() : r.ok ? r.json().then(setList) : null)
      .catch(() => {})
  useEffect(() => { load(); const t = setInterval(load, 5000); return () => clearInterval(t) }, [])

  async function create() {
    if (!venue.trim() || !date) return setError('Enter a venue and date')
    const h = Number(hour) % 12 + (ap === 'PM' ? 12 : 0)
    const start = new Date(`${date}T${String(h).padStart(2, '0')}:${min}:00`)
    if (start <= new Date()) return setError("Can't create a match in the past")
    const r = await fetch('/api/matches', { method: 'POST', headers,
      body: JSON.stringify({ venue, opponent, startTime: start.toISOString() }) })
    setError(r.ok ? '' : 'Could not create the match')
    if (r.ok) { setVenue(''); setDate(''); load() }
  }

  const select = (label, value, set, options) => (
      <select aria-label={label} className="rounded bg-slate-900 p-2" value={value} onChange={e => set(e.target.value)}>
        {options.map(o => <option key={o}>{o}</option>)}
      </select>
  )

  return (
      <main className="min-h-screen text-white w-full max-w-7xl mx-auto p-4 lg:px-8 grid gap-4 content-start md:grid-cols-2 xl:grid-cols-3">
        <header className="col-span-full flex justify-between">
          <h1 className="text-2xl font-extrabold">Krikbuzz</h1>
          <button onClick={logout}>Logout</button>
        </header>
        {admin && (
            <div className="col-span-full w-full max-w-xl space-y-2 rounded-xl bg-slate-800 p-3">
              <h2 className="font-bold">Create match</h2>
              <input className="w-full rounded p-2 bg-slate-900" placeholder="Venue and city" value={venue} onChange={e => setVenue(e.target.value)} />
              <div className="flex items-center gap-2">India vs {select('Opponent', opponent, setOpponent, ['Australia', 'Pakistan', 'New Zealand', 'Sri Lanka', 'West Indies'])}</div>
              <div className="flex gap-2">
                <input type="date" aria-label="Date" className="flex-1 rounded p-2 bg-slate-900" value={date} onChange={e => setDate(e.target.value)} />
                {select('Hour', hour, setHour, Array.from({ length: 12 }, (_, i) => String(i + 1)))}
                {select('Minute', min, setMin, Array.from({ length: 60 }, (_, i) => String(i).padStart(2, '0')))}
                {select('AM or PM', ap, setAp, ['AM', 'PM'])}
              </div>
              <button className="rounded bg-emerald-600 px-4 py-2" onClick={create}>Create match</button>
              <p role="alert">{error}</p>
            </div>
        )}
        {!list.length && <p>No matches yet.</p>}
        {list.map(m => (
            <button key={m.id} onClick={() => open(m.id)} className="block w-full text-left rounded-xl bg-slate-800 p-3">
              {m.status === 'upcoming' && <p className="font-bold text-amber-400">⏳ {countdown(new Date(m.startTime) - now)}</p>}
              {m.status === 'live' && <p className="font-bold text-red-500 animate-pulse">● LIVE</p>}
              {m.status === 'completed' && <p className="text-emerald-400"><span className="rounded bg-slate-700 text-white px-2 py-0.5 text-sm mr-2">✓ Completed</span>{m.result}</p>}
              <p className="font-bold">India vs {m.opponent}</p>
              {m.status !== 'upcoming' && <p>India {m.india}, {m.opponent} {m.australia}</p>}
              <p className="text-sm text-slate-400">{m.venue}<br />{when(m.startTime)}</p>
            </button>
        ))}
      </main>
  )
}
