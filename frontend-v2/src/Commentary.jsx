import { useEffect, useRef, useState } from 'react'

const WORDS = {
  hi: { W: '{w} ने {b} को आउट किया!', 4: 'चौका! {b} का शानदार शॉट।', 6: 'छक्का! {b} ने गेंद दर्शकों में पहुँचाई।', 0: '{w} की गेंद पर {b}, कोई रन नहीं।', run: '{b} ने {r} रन लिए।', extra: '{w} की अतिरिक्त गेंद।' },
  te: { W: '{w} బౌలింగ్‌లో {b} అవుట్!', 4: 'ఫోర్! {b} అద్భుతమైన షాట్.', 6: 'సిక్స్! {b} బంతిని స్టాండ్స్‌లోకి పంపారు.', 0: '{w} బంతికి {b}, పరుగు లేదు.', run: '{b} {r} పరుగులు తీశారు.', extra: '{w} అదనపు బంతి వేశారు.' },
}

export function ballText(b, lang) {
  if (lang === 'en') return b.commentary
  const key = b.wicket ? 'W' : b.extra ? 'extra' : [0, 4, 6].includes(b.runs) ? b.runs : 'run'
  return WORDS[lang][key].replace('{b}', b.batter).replace('{w}', b.bowler).replace('{r}', b.runs)
}

export default function Commentary({ ball, matchId, token, lang, setLang }) {
  const [notes, setNotes] = useState([])
  const [voice, setVoice] = useState(false)
  const spoken = useRef('')

  useEffect(() => {
    const load = () => fetch(`/api/matches/${matchId}/notes`, { headers: { Authorization: `Bearer ${token}` } })
        .then(r => r.ok ? r.json().then(setNotes) : null).catch(() => {})
    load()
    const t = setInterval(load, 3000)
    return () => clearInterval(t)
  }, [matchId])

  useEffect(() => {
    const latest = notes[0]
    if (!voice || !latest || !window.speechSynthesis || spoken.current === latest.id + lang) return
    spoken.current = latest.id + lang
    const u = new SpeechSynthesisUtterance(latest[lang])
    u.lang = `${lang}-IN`
    speechSynthesis.cancel()
    speechSynthesis.speak(u)
  }, [notes, voice, lang])
  useEffect(() => () => window.speechSynthesis?.cancel(), [voice])

  useEffect(() => {
    if (!voice || !ball || !window.speechSynthesis || speechSynthesis.speaking) return
    if (!ball.wicket && ball.runs !== 4 && ball.runs !== 6) return
    const u = new SpeechSynthesisUtterance(ballText(ball, lang))
    u.lang = `${lang}-IN`
    speechSynthesis.speak(u)
  }, [ball?.seq, voice])

  return (
      <section className="rounded-2xl border border-emerald-500/40 bg-white/5 p-3 space-y-2">
        <div className="flex items-center gap-2">
          <h2 className="font-bold flex-1">🎙️ AI commentary</h2>
          <select aria-label="Language" className="rounded bg-slate-900 p-1" value={lang} onChange={e => setLang(e.target.value)}>
            <option value="en">English</option><option value="hi">हिन्दी</option><option value="te">తెలుగు</option>
          </select>
          <button onClick={() => { spoken.current = ''; setVoice(!voice) }} aria-pressed={voice}>{voice ? '🔊' : '🔇'}</button>
        </div>
        {!notes.length && <p className="text-sm text-slate-400">The first summary arrives after one over.</p>}
        {notes.slice(0, 3).map(n => <p key={n.id} className="text-sm"><span className="text-xs text-emerald-400">{n.label}</span><br />{n[lang]}</p>)}
      </section>
  )
}
