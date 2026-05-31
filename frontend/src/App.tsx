import { useState, useEffect, useCallback } from 'react'

// URL de base de l'API (vide = meme origine que le frontend)
const API = ''

// ── Types ──

// Element de statistique (label + valeur numerique)
interface StatItem {
  label: string
  valeur: number
}

// Resume d'une declaration (affiche dans la liste de recherche)
interface DeclarationSummary {
  id: number
  nomCommercial: string
  entrepriseNom: string
  formeGalenique: string
  decision: string
  dateDecision: string
}

// Plante liee a une declaration
interface DeclarationPlante {
  nomLatin: string
  partie: string
  preparation: string
  quantiteParDjr: string
  unite: string
}

// Substance liee a une declaration
interface DeclarationSubstance {
  nom: string
  quantiteParDjr: string
  unite: string
}

// Detail complet d'une declaration
interface DeclarationDetail {
  id: number
  numeroDeclarationTeleicare: string
  articleProcedure: string
  decision: string
  dateDecision: string
  dateRetrait: string | null
  nomCommercial: string
  gamme: string
  formeGalenique: string
  doseJournaliere: string
  modeEmploi: string
  misesEnGarde: string
  objectifEffet: string
  aromes: string
  entrepriseNom: string
  entrepriseSiret: string
  marqueNom: string
  plantes: DeclarationPlante[]
  substances: DeclarationSubstance[]
  additifs: string[]
  populationsCibles: string[]
}

// Reponse paginee du backend
interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

// ── Helpers ──

// Appel GET generique avec token JWT optionnel
// Ajoute le header Authorization si un token est fourni
async function fetchJson<T>(url: string, token?: string | null): Promise<T> {
  const headers: Record<string, string> = {}
  if (token) headers['Authorization'] = `Bearer ${token}`
  const res = await fetch(url, { headers })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}

// Retourne la classe CSS selon le type de decision
function decisionClass(d: string | null): string {
  if (!d) return 'decision-autre'
  const lower = d.toLowerCase()
  if (lower.includes('autoris')) return 'decision-autorise'
  if (lower.includes('refus') || lower.includes('rejet')) return 'decision-refuse'
  return 'decision-autre'
}

// Formate une date ISO en format francais (jj/mm/aaaa)
function formatDate(d: string | null): string {
  if (!d) return '—'
  try {
    return new Date(d).toLocaleDateString('fr-FR')
  } catch {
    return d
  }
}

// ── Dashboard (Statistiques) ──

// Liste des endpoints de statistiques a charger
const STAT_ENDPOINTS = [
  { key: 'plantes', title: 'Plantes les plus fréquentes', url: '/api/stats/plantes-frequentes?limit=15' },
  { key: 'formes', title: 'Formes galéniques', url: '/api/stats/formes-galeniques' },
  { key: 'decisions', title: 'Décisions par article', url: '/api/stats/decisions-par-article' },
  { key: 'entreprises', title: 'Top entreprises', url: '/api/stats/top-entreprises?limit=15' },
  { key: 'populations', title: 'Populations cibles', url: '/api/stats/populations-cibles' },
  { key: 'annees', title: 'Déclarations par année', url: '/api/stats/declarations-par-annee' },
  { key: 'pays', title: 'Répartition par pays', url: '/api/stats/repartition-pays' },
] as const

// Affiche une liste de barres horizontales proportionnelles
function StatBars({ items }: { items: StatItem[] }) {
  const max = Math.max(...items.map(i => i.valeur), 1)
  return (
    <div>
      {items.map((item, i) => (
        <div className="stat-bar-row" key={i}>
          <div className="stat-bar-top">
            <span className="stat-bar-label" title={item.label}>{item.label}</span>
            <span className="stat-bar-value">{item.valeur.toLocaleString('fr-FR')}</span>
          </div>
          <div className="stat-bar-track">
            <div className="stat-bar-fill" style={{ width: `${(item.valeur / max) * 100}%` }} />
          </div>
        </div>
      ))}
    </div>
  )
}

// Tableau de bord : charge et affiche toutes les stats (necessite un token)
function Dashboard({ token }: { token: string }) {
  const [data, setData] = useState<Record<string, StatItem[]>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Charge toutes les stats en parallele au montage
  useEffect(() => {
    setLoading(true)
    Promise.all(
      STAT_ENDPOINTS.map(ep =>
        fetchJson<StatItem[]>(`${API}${ep.url}`, token).then(items => ({ key: ep.key, items }))
      )
    )
      .then(results => {
        const d: Record<string, StatItem[]> = {}
        results.forEach(r => { d[r.key] = r.items })
        setData(d)
        setError('')
      })
      .catch(e => setError(`Erreur de chargement : ${e.message}`))
      .finally(() => setLoading(false))
  }, [token])

  if (loading) return <div className="loading-text">Chargement des statistiques…</div>
  if (error) return <div className="error-text">{error}</div>

  return (
    <div className="stats-grid">
      {STAT_ENDPOINTS.map(ep => (
        <div className="stat-section card" key={ep.key}>
          <div className="stat-section-title">{ep.title}</div>
          {data[ep.key]?.length ? (
            <StatBars items={data[ep.key]} />
          ) : (
            <div className="loading-text">Aucune donnée</div>
          )}
        </div>
      ))}
    </div>
  )
}

// ── Recherche ──

// Composant de recherche multicriteres avec resultats pagines (public, pas de token)
function Search({ onSelect }: { onSelect: (id: number) => void }) {
  const [filters, setFilters] = useState({
    nom: '', decision: '', forme: '', plante: '', additif: '', siret: ''
  })
  const [page, setPage] = useState(0)
  const [result, setResult] = useState<PageResponse<DeclarationSummary> | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  // Lance la recherche avec les filtres actuels
  const search = useCallback((p: number) => {
    setLoading(true)
    setError('')
    const params = new URLSearchParams()
    // Ajoute seulement les filtres non vides
    Object.entries(filters).forEach(([k, v]) => { if (v.trim()) params.set(k, v.trim()) })
    params.set('page', String(p))
    params.set('size', '20')

    // Pas de token : la recherche est publique
    fetchJson<PageResponse<DeclarationSummary>>(`${API}/api/declarations?${params}`)
      .then(data => {
        setResult(data)
        setPage(data.number)
      })
      .catch(e => setError(e.message))
      .finally(() => setLoading(false))
  }, [filters])

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    search(0)
  }

  const set = (k: string, v: string) => setFilters(f => ({ ...f, [k]: v }))

  return (
    <div>
      {/* Formulaire de filtres */}
      <form className="card" onSubmit={handleSubmit}>
        <div className="filters">
          <div className="filter-field">
            <label>Nom</label>
            <input value={filters.nom} onChange={e => set('nom', e.target.value)} placeholder="Nom commercial…" />
          </div>
          <div className="filter-field">
            <label>Décision</label>
            <input value={filters.decision} onChange={e => set('decision', e.target.value)} placeholder="Autorisé…" />
          </div>
          <div className="filter-field">
            <label>Forme</label>
            <input value={filters.forme} onChange={e => set('forme', e.target.value)} placeholder="Gélule…" />
          </div>
          <div className="filter-field">
            <label>Plante</label>
            <input value={filters.plante} onChange={e => set('plante', e.target.value)} placeholder="Ginkgo…" />
          </div>
          <div className="filter-field">
            <label>Additif</label>
            <input value={filters.additif} onChange={e => set('additif', e.target.value)} placeholder="E…" />
          </div>
          <div className="filter-field">
            <label>SIRET</label>
            <input value={filters.siret} onChange={e => set('siret', e.target.value)} placeholder="SIRET…" />
          </div>
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Recherche…' : 'Rechercher'}
          </button>
        </div>
      </form>

      {error && <div className="error-text">{error}</div>}

      {/* Tableau de resultats */}
      {result && (
        <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
          {result.content.length === 0 ? (
            <div style={{ padding: '1.5rem' }} className="loading-text">Aucun résultat</div>
          ) : (
            <>
              <table className="results-table">
                <thead>
                  <tr>
                    <th>Nom commercial</th>
                    <th>Entreprise</th>
                    <th>Forme</th>
                    <th>Décision</th>
                    <th>Date</th>
                  </tr>
                </thead>
                <tbody>
                  {result.content.map(d => (
                    <tr key={d.id} onClick={() => onSelect(d.id)}>
                      <td>{d.nomCommercial || '—'}</td>
                      <td>{d.entrepriseNom || '—'}</td>
                      <td>{d.formeGalenique || '—'}</td>
                      <td>
                        <span className={`decision-badge ${decisionClass(d.decision)}`}>
                          {d.decision || '—'}
                        </span>
                      </td>
                      <td>{formatDate(d.dateDecision)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {/* Pagination */}
              <div className="pagination">
                <button disabled={page <= 0} onClick={() => search(page - 1)}>← Précédent</button>
                <span>Page {page + 1} / {result.totalPages} ({result.totalElements} résultats)</span>
                <button disabled={page >= result.totalPages - 1} onClick={() => search(page + 1)}>Suivant →</button>
              </div>
            </>
          )}
        </div>
      )}
    </div>
  )
}

// ── Modal de detail ──

// Affiche le detail complet d'une declaration dans une modale
function DetailModal({ id, onClose }: { id: number; onClose: () => void }) {
  const [data, setData] = useState<DeclarationDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Charge le detail au montage (endpoint public)
  useEffect(() => {
    setLoading(true)
    fetchJson<DeclarationDetail>(`${API}/api/declarations/${id}`)
      .then(d => { setData(d); setError('') })
      .catch(e => setError(e.message))
      .finally(() => setLoading(false))
  }, [id])

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal" onClick={e => e.stopPropagation()}>
        <div className="modal-header">
          <h2>{data?.nomCommercial || `Déclaration #${id}`}</h2>
          <button className="modal-close" onClick={onClose}>×</button>
        </div>
        <div className="modal-body">
          {loading && <div className="loading-text">Chargement…</div>}
          {error && <div className="error-text">{error}</div>}
          {data && <DetailContent data={data} />}
        </div>
      </div>
    </div>
  )
}

// Contenu structure du detail d'une declaration
function DetailContent({ data }: { data: DeclarationDetail }) {
  return (
    <>
      {/* Informations generales */}
      <div className="detail-section">
        <div className="detail-section-title">Informations générales</div>
        <div className="detail-grid">
          <Item label="N° Téleicare" value={data.numeroDeclarationTeleicare} />
          <Item label="Article" value={data.articleProcedure} />
          <Item label="Décision">
            <span className={`decision-badge ${decisionClass(data.decision)}`}>{data.decision}</span>
          </Item>
          <Item label="Date décision" value={formatDate(data.dateDecision)} />
          <Item label="Date retrait" value={data.dateRetrait ? formatDate(data.dateRetrait) : null} />
          <Item label="Forme galénique" value={data.formeGalenique} />
        </div>
      </div>

      {/* Entreprise */}
      <div className="detail-section">
        <div className="detail-section-title">Entreprise</div>
        <div className="detail-grid">
          <Item label="Nom" value={data.entrepriseNom} />
          <Item label="SIRET" value={data.entrepriseSiret} />
          <Item label="Marque" value={data.marqueNom} />
          <Item label="Gamme" value={data.gamme} />
        </div>
      </div>

      {/* Dosage et mode d'emploi */}
      <div className="detail-section">
        <div className="detail-section-title">Dosage & emploi</div>
        <div className="detail-grid">
          <Item label="Dose journalière" value={data.doseJournaliere} />
          <Item label="Mode d'emploi" value={data.modeEmploi} />
          <Item label="Arômes" value={data.aromes} />
        </div>
      </div>

      {/* Liste des plantes */}
      {data.plantes?.length > 0 && (
        <div className="detail-section">
          <div className="detail-section-title">Plantes ({data.plantes.length})</div>
          <table className="detail-table">
            <thead>
              <tr>
                <th>Nom latin</th>
                <th>Partie</th>
                <th>Préparation</th>
                <th>Quantité/DJR</th>
                <th>Unité</th>
              </tr>
            </thead>
            <tbody>
              {data.plantes.map((p, i) => (
                <tr key={i}>
                  <td>{p.nomLatin || '—'}</td>
                  <td>{p.partie || '—'}</td>
                  <td>{p.preparation || '—'}</td>
                  <td>{p.quantiteParDjr || '—'}</td>
                  <td>{p.unite || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Liste des substances */}
      {data.substances?.length > 0 && (
        <div className="detail-section">
          <div className="detail-section-title">Substances ({data.substances.length})</div>
          <table className="detail-table">
            <thead>
              <tr>
                <th>Nom</th>
                <th>Quantité/DJR</th>
                <th>Unité</th>
              </tr>
            </thead>
            <tbody>
              {data.substances.map((s, i) => (
                <tr key={i}>
                  <td>{s.nom || '—'}</td>
                  <td>{s.quantiteParDjr || '—'}</td>
                  <td>{s.unite || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Additifs */}
      {data.additifs?.length > 0 && (
        <div className="detail-section">
          <div className="detail-section-title">Additifs</div>
          <div className="tag-list">
            {data.additifs.map((a, i) => <span className="tag" key={i}>{a}</span>)}
          </div>
        </div>
      )}

      {/* Populations cibles */}
      {data.populationsCibles?.length > 0 && (
        <div className="detail-section">
          <div className="detail-section-title">Populations cibles</div>
          <div className="tag-list">
            {data.populationsCibles.map((p, i) => <span className="tag" key={i}>{p}</span>)}
          </div>
        </div>
      )}

      {/* Mises en garde et objectifs */}
      {(data.misesEnGarde || data.objectifEffet) && (
        <div className="detail-section">
          <div className="detail-section-title">Mises en garde & objectifs</div>
          {data.misesEnGarde && <Item label="Mises en garde" value={data.misesEnGarde} />}
          {data.objectifEffet && <Item label="Objectif / Effet" value={data.objectifEffet} />}
        </div>
      )}
    </>
  )
}

// Affiche un champ label/valeur dans le detail
function Item({ label, value, children }: { label: string; value?: string | null; children?: React.ReactNode }) {
  return (
    <div className="detail-item">
      <div className="detail-label">{label}</div>
      <div className="detail-value">{children || value || ''}</div>
    </div>
  )
}

// ── Formulaire de connexion ──

// Affiche quand l'utilisateur n'est pas connecte et veut voir les stats
function LoginForm({ onLogin }: { onLogin: (token: string) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  // Envoie les identifiants au backend et stocke le token si OK
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      const res = await fetch(`${API}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password }),
      })
      if (!res.ok) {
        setError('Identifiants invalides')
        return
      }
      const data = await res.json()
      onLogin(data.token) // Remonte le token au parent
    } catch {
      setError('Erreur de connexion')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-container">
      <form className="login-form card" onSubmit={handleSubmit}>
        <div className="login-title">Connexion requise</div>
        <p className="login-subtitle">Connectez-vous pour accéder aux statistiques</p>
        {error && <div className="error-text">{error}</div>}
        <div className="login-field">
          <label>Utilisateur</label>
          <input value={username} onChange={e => setUsername(e.target.value)} autoFocus />
        </div>
        <div className="login-field">
          <label>Mot de passe</label>
          <input type="password" value={password} onChange={e => setPassword(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary login-btn" disabled={loading}>
          {loading ? 'Connexion…' : 'Se connecter'}
        </button>
      </form>
    </div>
  )
}

// ── Application principale ──

type Tab = 'stats' | 'search'

function App() {
  const [tab, setTab] = useState<Tab>('stats')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  // Recupere le token depuis localStorage au demarrage
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('jwt'))

  // Stocke le token en localStorage et dans le state
  const handleLogin = (t: string) => {
    localStorage.setItem('jwt', t)
    setToken(t)
  }

  // Supprime le token (deconnexion)
  const handleLogout = () => {
    localStorage.removeItem('jwt')
    setToken(null)
  }

  return (
    <>
      {/* En-tete avec titre et bouton deconnexion */}
      <div className="app-header">
        <div className="app-header-row">
          <h1>Compl'<span>Alim</span></h1>
          {token && (
            <button className="btn btn-secondary" onClick={handleLogout}>
              Déconnexion
            </button>
          )}
        </div>
      </div>

      {/* Onglets de navigation */}
      <div className="tabs">
        <button className={`tab ${tab === 'stats' ? 'active' : ''}`} onClick={() => setTab('stats')}>
          Statistiques
        </button>
        <button className={`tab ${tab === 'search' ? 'active' : ''}`} onClick={() => setTab('search')}>
          Recherche
        </button>
      </div>

      {/* Contenu : stats (login requis) ou recherche (public) */}
      {tab === 'stats' && (
        token ? <Dashboard token={token} /> : <LoginForm onLogin={handleLogin} />
      )}
      {tab === 'search' && <Search onSelect={id => setSelectedId(id)} />}

      {/* Modale de detail (s'affiche au clic sur une ligne) */}
      {selectedId !== null && (
        <DetailModal id={selectedId} onClose={() => setSelectedId(null)} />
      )}
    </>
  )
}

export default App
