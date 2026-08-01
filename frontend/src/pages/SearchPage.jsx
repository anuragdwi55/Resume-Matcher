import { useEffect, useState } from 'react';
import { searchApi } from '../api/client';
import {
  Alert,
  EmptyState,
  Field,
  PageHeader,
  SkillChips,
  inputClass,
} from '../components/ui';

export default function SearchPage() {
  const [query, setQuery] = useState('java,spring boot');
  const [target, setTarget] = useState('JOB');
  const [mode, setMode] = useState('OR');
  const [location, setLocation] = useState('');
  const [suggestions, setSuggestions] = useState([]);
  const [results, setResults] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const prefix = query.split(',').pop()?.trim() || '';
    if (prefix.length < 1) {
      setSuggestions([]);
      return undefined;
    }
    const timer = setTimeout(() => {
      searchApi
        .autocomplete(prefix, 'SKILL', 8)
        .then(({ data }) => setSuggestions(data.suggestions || []))
        .catch(() => setSuggestions([]));
    }, 220);
    return () => clearTimeout(timer);
  }, [query]);

  const runSearch = async (e) => {
    e?.preventDefault();
    setLoading(true);
    setError('');
    try {
      const { data } = await searchApi.search({
        q: query,
        target,
        mode,
        location: location || undefined,
        limit: 20,
      });
      setResults(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Search failed');
    } finally {
      setLoading(false);
    }
  };

  const addSuggestion = (skill) => {
    const parts = query
      .split(',')
      .map((p) => p.trim())
      .filter(Boolean);
    if (parts.length) parts.pop();
    parts.push(skill);
    setQuery(parts.join(', '));
    setSuggestions([]);
  };

  return (
    <div>
      <PageHeader
        eyebrow="Intelligence"
        title="Skill search"
        subtitle="Trie-powered autocomplete with inverted-index OR/AND retrieval across jobs or resumes."
      />

      {error && (
        <div className="mb-4">
          <Alert title="Search error">{error}</Alert>
        </div>
      )}

      <form onSubmit={runSearch} className="panel mb-6">
        <div className="panel-header">
          <h2 className="text-sm font-semibold text-navy-900">Query builder</h2>
        </div>
        <div className="panel-body space-y-4">
          <Field label="Skills" hint="Comma-separated. Suggestions appear as you type the last token.">
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              className={inputClass(false)}
              placeholder="java, spring boot, docker"
            />
          </Field>

          {suggestions.length > 0 && (
            <div>
              <p className="label-text">Trie suggestions</p>
              <div className="flex flex-wrap gap-2">
                {suggestions.map((s) => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => addSuggestion(s)}
                    className="rounded border border-surface-border bg-white px-2.5 py-1 font-mono text-xs text-navy-700 hover:border-accent hover:text-accent"
                  >
                    {s}
                  </button>
                ))}
              </div>
            </div>
          )}

          <div className="grid gap-4 md:grid-cols-3">
            <Field label="Target corpus">
              <select value={target} onChange={(e) => setTarget(e.target.value)} className={inputClass(false)}>
                <option value="JOB">Jobs</option>
                <option value="RESUME">Resumes</option>
              </select>
            </Field>
            <Field label="Boolean mode">
              <select value={mode} onChange={(e) => setMode(e.target.value)} className={inputClass(false)}>
                <option value="OR">OR · union of posting lists</option>
                <option value="AND">AND · intersection</option>
              </select>
            </Field>
            <Field label="Location filter">
              <input
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                className={inputClass(false)}
                placeholder="Bengaluru"
              />
            </Field>
          </div>

          <button type="submit" disabled={loading} className="btn-primary">
            {loading ? 'Searching…' : 'Execute search'}
          </button>
        </div>
      </form>

      {results && (
        <section className="panel">
          <div className="panel-header">
            <div>
              <h2 className="text-sm font-semibold text-navy-900">
                {results.resultCount} result{results.resultCount === 1 ? '' : 's'}
              </h2>
              <p className="text-xs text-navy-500">
                {results.mode} · {results.target}
              </p>
            </div>
            {results.cacheHit && <span className="badge-info">Cache hit</span>}
          </div>
          <div className="panel-body p-0">
            {results.results.length === 0 ? (
              <EmptyState
                title="No documents matched"
                description="Try OR mode, fewer required skills, or clear the location filter."
              />
            ) : (
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Document</th>
                    <th>Location / experience</th>
                    <th>Skills</th>
                  </tr>
                </thead>
                <tbody>
                  {results.results.map((hit) => (
                    <tr key={hit.id}>
                      <td className="font-medium text-navy-900">{hit.title}</td>
                      <td className="text-sm text-navy-600">
                        {hit.location || '—'}
                        <br />
                        <span className="text-xs text-navy-400">{hit.experience ?? '—'} yrs</span>
                      </td>
                      <td>
                        <SkillChips skills={hit.skills} max={6} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      )}
    </div>
  );
}
