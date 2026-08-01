import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { jobApi, matchApi, resumeApi } from '../api/client';
import {
  Alert,
  EmptyState,
  Field,
  LoadingBlock,
  PageHeader,
  ScoreMeter,
  SkillChips,
  inputClass,
} from '../components/ui';

export default function MatchPage() {
  const [resumes, setResumes] = useState([]);
  const [jobs, setJobs] = useState([]);
  const [resumeId, setResumeId] = useState('');
  const [jobId, setJobId] = useState('');
  const [matchResult, setMatchResult] = useState(null);
  const [recommendations, setRecommendations] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [bootstrapping, setBootstrapping] = useState(true);

  useEffect(() => {
    Promise.all([resumeApi.list(), jobApi.list(0, 50, false)])
      .then(([r, j]) => {
        const resumeList = r.data.content || [];
        const jobList = j.data.content || [];
        setResumes(resumeList);
        setJobs(jobList);
        if (resumeList[0]) setResumeId(String(resumeList[0].id));
        if (jobList[0]) setJobId(String(jobList[0].id));
      })
      .finally(() => setBootstrapping(false));
  }, []);

  const runMatch = async () => {
    if (!resumeId || !jobId) return;
    setLoading(true);
    setError('');
    try {
      const { data } = await matchApi.match(Number(resumeId), Number(jobId));
      setMatchResult(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Match failed');
    } finally {
      setLoading(false);
    }
  };

  const runRecommend = async () => {
    if (!resumeId) return;
    setLoading(true);
    setError('');
    try {
      const { data } = await matchApi.recommendJobs(Number(resumeId), 5);
      setRecommendations(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Recommendation failed');
    } finally {
      setLoading(false);
    }
  };

  if (bootstrapping) return <LoadingBlock label="Preparing match studio…" />;

  if (!resumes.length || !jobs.length) {
    return (
      <EmptyState
        title="Matching requires data"
        description="Upload or paste a resume PDF/text and a job description first. PDF text is extracted once at ingest."
        action={
          <div className="flex gap-2">
            <Link to="/resumes" className="btn-primary">
              Upload resume PDF
            </Link>
            <Link to="/jobs" className="btn-secondary">
              Paste / upload JD
            </Link>
          </div>
        }
      />
    );
  }

  return (
    <div>
      <PageHeader
        eyebrow="Intelligence"
        title="Match studio"
        subtitle="Compare a resume against a job description: score out of 100, matched/missing skills, missing keywords, weak phrases, bullet rewrites, and top improvement actions."
        actions={
          <div className="flex flex-wrap gap-2">
            <Link to="/resumes" className="btn-secondary">
              Resume PDF
            </Link>
            <Link to="/jobs" className="btn-secondary">
              Job PDF / paste
            </Link>
            <Link to="/history" className="btn-secondary">
              Match history
            </Link>
          </div>
        }
      />

      {error && (
        <div className="mb-4">
          <Alert title="Pipeline error">{error}</Alert>
        </div>
      )}

      <div className="panel mb-6">
        <div className="panel-header">
          <h2 className="text-sm font-semibold text-navy-900">Configuration</h2>
        </div>
        <div className="panel-body">
          <div className="grid gap-4 md:grid-cols-2">
            <Field label="Resume" hint="Upload PDFs on the Resumes page — text is extracted with PDFBox.">
              <select value={resumeId} onChange={(e) => setResumeId(e.target.value)} className={inputClass(false)}>
                {resumes.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.title}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Job description" hint="Paste JD text or upload a JD PDF on the Jobs page.">
              <select value={jobId} onChange={(e) => setJobId(e.target.value)} className={inputClass(false)}>
                {jobs.map((j) => (
                  <option key={j.id} value={j.id}>
                    {j.title}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="mt-5 flex flex-wrap gap-2">
            <button type="button" onClick={runMatch} disabled={loading} className="btn-primary">
              {loading ? 'Computing…' : 'Run full match report'}
            </button>
            <button type="button" onClick={runRecommend} disabled={loading} className="btn-secondary">
              Recommend top 5 jobs
            </button>
          </div>
        </div>
      </div>

      {matchResult && (
        <>
          <section className="panel mb-6 overflow-hidden">
            <div className="panel-header bg-navy-50/60">
              <div>
                <h2 className="text-sm font-semibold text-navy-900">Match report</h2>
                <p className="text-xs text-navy-500">
                  {matchResult.resumeTitle} ↔ {matchResult.jobTitle}
                </p>
              </div>
              <div className="flex items-center gap-3">
                {matchResult.cacheHit && <span className="badge-info">Cache hit</span>}
                <ScoreMeter score={matchResult.jaccardScore} matchScore={matchResult.matchScore} size="lg" />
              </div>
            </div>
            <div className="panel-body grid gap-6 lg:grid-cols-3">
              <div>
                <p className="label-text text-success-text">Matched skills</p>
                <SkillChips skills={matchResult.matchedSkills} variant="matched" />
              </div>
              <div>
                <p className="label-text text-danger-text">Missing skills</p>
                <SkillChips skills={matchResult.missingSkills} variant="missing" />
              </div>
              <div>
                <p className="label-text text-accent">Related (BFS)</p>
                <SkillChips skills={matchResult.relatedSkills} variant="related" />
              </div>
            </div>
            <div className="border-t border-surface-border bg-surface-muted/40 px-5 py-4">
              <p className="label-text">Score explanation</p>
              <p className="mt-1 text-sm leading-relaxed text-navy-700">{matchResult.explanation}</p>
            </div>
          </section>

          <div className="mb-6 grid gap-6 lg:grid-cols-2">
            <section className="panel">
              <div className="panel-header">
                <h2 className="text-sm font-semibold text-navy-900">Important missing keywords</h2>
              </div>
              <div className="panel-body p-0">
                {(matchResult.importantMissingKeywords || []).length === 0 ? (
                  <p className="px-5 py-4 text-sm text-navy-500">No high-signal missing keywords detected.</p>
                ) : (
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Keyword</th>
                        <th>JD freq</th>
                        <th>Importance</th>
                      </tr>
                    </thead>
                    <tbody>
                      {matchResult.importantMissingKeywords.map((item) => (
                        <tr key={`${item.keyword}-${item.jobFrequency}`}>
                          <td className="font-medium text-navy-900">{item.keyword}</td>
                          <td className="font-mono text-xs text-navy-500">{item.jobFrequency}</td>
                          <td>
                            <span
                              className={
                                item.importance === 'HIGH'
                                  ? 'badge-danger'
                                  : 'badge-info'
                              }
                            >
                              {item.importance}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </section>

            <section className="panel">
              <div className="panel-header">
                <h2 className="text-sm font-semibold text-navy-900">Top 5 improvement actions</h2>
              </div>
              <div className="panel-body">
                {(matchResult.improvementActions || []).length === 0 ? (
                  <p className="text-sm text-navy-500">No actions generated.</p>
                ) : (
                  <ol className="space-y-3">
                    {matchResult.improvementActions.map((item) => (
                      <li key={item.priority} className="flex gap-3">
                        <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded bg-navy-100 font-mono text-2xs font-semibold text-navy-700">
                          {item.priority}
                        </span>
                        <div>
                          <p className="text-sm font-medium text-navy-900">{item.action}</p>
                          <p className="mt-0.5 text-xs leading-relaxed text-navy-500">{item.rationale}</p>
                        </div>
                      </li>
                    ))}
                  </ol>
                )}
              </div>
            </section>
          </div>

          <div className="mb-6 grid gap-6 lg:grid-cols-2">
            <section className="panel">
              <div className="panel-header">
                <h2 className="text-sm font-semibold text-navy-900">Weak phrases in resume</h2>
              </div>
              <div className="panel-body space-y-3">
                {(matchResult.weakPhrases || []).length === 0 ? (
                  <p className="text-sm text-navy-500">No weak phrases detected.</p>
                ) : (
                  matchResult.weakPhrases.map((item, idx) => (
                    <div key={`${item.phrase}-${idx}`} className="rounded border border-surface-border bg-surface-muted/40 px-3 py-2.5">
                      <p className="font-mono text-xs font-semibold text-danger-text">“{item.phrase}”</p>
                      <p className="mt-1 text-sm text-navy-700">{item.context}</p>
                      <p className="mt-1 text-xs text-navy-500">{item.reason}</p>
                    </div>
                  ))
                )}
              </div>
            </section>

            <section className="panel">
              <div className="panel-header">
                <h2 className="text-sm font-semibold text-navy-900">Suggested bullet rewrites</h2>
              </div>
              <div className="panel-body space-y-4">
                {(matchResult.suggestedBulletRewrites || []).length === 0 ? (
                  <p className="text-sm text-navy-500">No rewrite suggestions.</p>
                ) : (
                  matchResult.suggestedBulletRewrites.map((item, idx) => (
                    <div key={idx} className="space-y-2">
                      <div>
                        <p className="label-text text-navy-400">Original</p>
                        <p className="text-sm text-navy-600 line-through decoration-navy-300">{item.original}</p>
                      </div>
                      <div>
                        <p className="label-text text-success-text">Suggested</p>
                        <p className="text-sm font-medium text-navy-900">{item.suggested}</p>
                      </div>
                      <p className="text-xs text-navy-500">{item.reason}</p>
                    </div>
                  ))
                )}
              </div>
            </section>
          </div>
        </>
      )}

      {recommendations && (
        <section className="panel">
          <div className="panel-header">
            <div>
              <h2 className="text-sm font-semibold text-navy-900">Top-K recommendations</h2>
              <p className="text-xs text-navy-500">
                {recommendations.candidateCount} candidates · {recommendations.strategy}
              </p>
            </div>
            {recommendations.cacheHit && <span className="badge-info">Cache hit</span>}
          </div>
          <div className="panel-body p-0">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Rank</th>
                  <th>Role</th>
                  <th>Overlap</th>
                  <th className="text-right">Score</th>
                </tr>
              </thead>
              <tbody>
                {recommendations.results.map((item, idx) => (
                  <tr key={item.id}>
                    <td className="font-mono text-xs text-navy-400">#{idx + 1}</td>
                    <td>
                      <p className="font-medium text-navy-900">{item.title}</p>
                      <p className="mt-1 line-clamp-2 text-xs text-navy-500">{item.explanation}</p>
                    </td>
                    <td>
                      <SkillChips skills={item.matchedSkills?.slice(0, 5)} variant="matched" max={5} />
                    </td>
                    <td className="text-right">
                      <ScoreMeter score={item.jaccardScore} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </div>
  );
}
