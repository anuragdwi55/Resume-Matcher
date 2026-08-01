import { Fragment, useEffect, useState } from 'react';
import { matchApi } from '../api/client';
import {
  Alert,
  EmptyState,
  LoadingBlock,
  PageHeader,
  ScoreMeter,
  SkillChips,
} from '../components/ui';

export default function HistoryPage() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [expanded, setExpanded] = useState(null);

  const load = (nextPage = 0) => {
    setLoading(true);
    matchApi
      .history(nextPage, 10)
      .then(({ data }) => {
        setRows(data.content || []);
        setPage(data.page ?? nextPage);
        setTotalPages(data.totalPages || 0);
        setTotalElements(data.totalElements || 0);
      })
      .catch((err) => setError(err.response?.data?.message || 'Failed to load history'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load(0);
  }, []);

  return (
    <div>
      <PageHeader
        eyebrow="Intelligence"
        title="Match history"
        subtitle="Persisted pairwise results for auditability, dashboards, and interview demos of scoring explainability."
      />

      {error && (
        <div className="mb-4">
          <Alert title="Error">{error}</Alert>
        </div>
      )}

      <div className="panel">
        <div className="panel-header">
          <div>
            <h2 className="text-sm font-semibold text-navy-900">Executed matches</h2>
            <p className="text-xs text-navy-500">{totalElements} total records</p>
          </div>
        </div>
        <div className="panel-body p-0">
          {loading ? (
            <div className="px-5">
              <LoadingBlock />
            </div>
          ) : rows.length === 0 ? (
            <EmptyState
              title="No match history"
              description="Run a pair match in Match Studio to populate this audit trail."
            />
          ) : (
            <table className="data-table">
              <thead>
                <tr>
                  <th>When</th>
                  <th>Pair</th>
                  <th>Summary</th>
                  <th className="text-right">Score</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => (
                  <Fragment key={row.matchResultId}>
                    <tr>
                      <td className="whitespace-nowrap font-mono text-xs text-navy-500">
                        {row.createdAt ? new Date(row.createdAt).toLocaleString() : '—'}
                      </td>
                      <td>
                        <p className="font-medium text-navy-900">{row.resumeTitle}</p>
                        <p className="text-xs text-navy-500">vs {row.jobTitle}</p>
                      </td>
                      <td>
                        <SkillChips skills={row.matchedSkills?.slice(0, 3)} variant="matched" max={3} />
                      </td>
                      <td className="text-right">
                        <ScoreMeter score={row.jaccardScore} matchScore={row.matchScore} />
                      </td>
                      <td className="text-right">
                        <button
                          type="button"
                          className="btn-ghost"
                          onClick={() =>
                            setExpanded(expanded === row.matchResultId ? null : row.matchResultId)
                          }
                        >
                          {expanded === row.matchResultId ? 'Hide' : 'Details'}
                        </button>
                      </td>
                    </tr>
                    {expanded === row.matchResultId && (
                      <tr>
                        <td colSpan={5} className="bg-surface-muted/50">
                          <div className="grid gap-4 p-2 lg:grid-cols-3">
                            <div>
                              <p className="label-text">Matched</p>
                              <SkillChips skills={row.matchedSkills} variant="matched" />
                            </div>
                            <div>
                              <p className="label-text">Missing</p>
                              <SkillChips skills={row.missingSkills} variant="missing" />
                            </div>
                            <div>
                              <p className="label-text">Related</p>
                              <SkillChips skills={row.relatedSkills} variant="related" />
                            </div>
                            {(row.importantMissingKeywords || []).length > 0 && (
                              <div className="lg:col-span-3">
                                <p className="label-text">Important missing keywords</p>
                                <SkillChips
                                  skills={row.importantMissingKeywords.map((k) => k.keyword)}
                                  variant="missing"
                                />
                              </div>
                            )}
                            {(row.improvementActions || []).length > 0 && (
                              <div className="lg:col-span-3">
                                <p className="label-text">Top improvement actions</p>
                                <ol className="mt-1 list-decimal space-y-1 pl-4 text-sm text-navy-700">
                                  {row.improvementActions.map((a) => (
                                    <li key={a.priority}>{a.action}</li>
                                  ))}
                                </ol>
                              </div>
                            )}
                            <div className="lg:col-span-3">
                              <p className="label-text">Explanation</p>
                              <p className="text-sm text-navy-700">{row.explanation}</p>
                            </div>
                          </div>
                        </td>
                      </tr>
                    )}
                  </Fragment>
                ))}
              </tbody>
            </table>
          )}
        </div>
        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-surface-border px-5 py-3">
            <p className="text-xs text-navy-500">
              Page {page + 1} of {totalPages}
            </p>
            <div className="flex gap-2">
              <button
                type="button"
                className="btn-secondary"
                disabled={page <= 0}
                onClick={() => load(page - 1)}
              >
                Previous
              </button>
              <button
                type="button"
                className="btn-secondary"
                disabled={page + 1 >= totalPages}
                onClick={() => load(page + 1)}
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
