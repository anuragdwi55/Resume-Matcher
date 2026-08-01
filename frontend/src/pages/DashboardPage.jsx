import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { dashboardApi } from '../api/client';
import {
  Alert,
  EmptyState,
  HorizontalBars,
  LoadingBlock,
  PageHeader,
  ScoreMeter,
  SkillChips,
  StatTile,
} from '../components/ui';

export default function DashboardPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    dashboardApi
      .get()
      .then(({ data: d }) => setData(d))
      .catch((err) => setError(err.response?.data?.message || 'Failed to load dashboard'));
  }, []);

  if (error) return <Alert title="Dashboard unavailable">{error}</Alert>;
  if (!data) return <LoadingBlock label="Loading workspace overview…" />;

  return (
    <div>
      <PageHeader
        eyebrow="Overview"
        title={`Good day, ${data.fullName?.split(' ')[0] || 'there'}`}
        subtitle="Operational snapshot of resumes, job coverage, match quality, and recommendation pipeline health."
        actions={
          <>
            <Link to="/match" className="btn-primary">
              Open match studio
            </Link>
            <Link to="/history" className="btn-secondary">
              View history
            </Link>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatTile label="Resumes" value={data.resumeCount} hint="Owned by you" />
        <StatTile label="Job catalog" value={data.totalJobCount} hint={`${data.myJobCount} created by you`} />
        <StatTile label="Matches executed" value={data.matchHistoryCount} hint="Persisted results" />
        <StatTile
          label="Average score"
          value={data.averageMatchScore != null ? `${Math.round(data.averageMatchScore * 100)}%` : '—'}
          hint="Across recent history"
        />
      </div>

      <div className="mt-6 grid gap-6 xl:grid-cols-5">
        <section className="panel xl:col-span-2">
          <div className="panel-header">
            <div>
              <h2 className="text-sm font-semibold text-navy-900">Skill gap analysis</h2>
              <p className="text-xs text-navy-500">Most frequent missing skills from match history</p>
            </div>
          </div>
          <div className="panel-body">
            <HorizontalBars
              items={data.commonMissingSkills || []}
              emptyLabel="Run matches to populate gap analytics."
            />
          </div>
        </section>

        <section className="panel xl:col-span-3">
          <div className="panel-header">
            <div>
              <h2 className="text-sm font-semibold text-navy-900">Recommended roles</h2>
              <p className="text-xs text-navy-500">
                {data.topRecommendedJobs?.strategy || 'Upload a resume to generate recommendations'}
              </p>
            </div>
            {data.topRecommendedJobs?.cacheHit && <span className="badge-info">Cache hit</span>}
          </div>
          <div className="panel-body p-0">
            {!data.topRecommendedJobs?.results?.length ? (
              <EmptyState
                title="No recommendations yet"
                description="Add a resume, then open Match Studio to rank jobs with inverted-index pruning and Top-K selection."
                action={<Link to="/resumes" className="btn-primary">Add resume</Link>}
              />
            ) : (
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Role</th>
                    <th>Matched skills</th>
                    <th className="text-right">Score</th>
                  </tr>
                </thead>
                <tbody>
                  {data.topRecommendedJobs.results.map((job) => (
                    <tr key={job.id}>
                      <td>
                        <p className="font-medium text-navy-900">{job.title}</p>
                        <p className="mt-1 line-clamp-1 text-xs text-navy-500">{job.explanation}</p>
                      </td>
                      <td>
                        <SkillChips skills={job.matchedSkills?.slice(0, 4)} variant="matched" max={4} />
                      </td>
                      <td className="text-right">
                        <ScoreMeter score={job.jaccardScore} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="panel">
          <div className="panel-header">
            <h2 className="text-sm font-semibold text-navy-900">Strongest matched skills</h2>
          </div>
          <div className="panel-body">
            <SkillChips
              skills={(data.trendingMatchedSkills || []).map((s) => s.skill)}
              variant="matched"
            />
          </div>
        </section>

        <section className="panel">
          <div className="panel-header">
            <h2 className="text-sm font-semibold text-navy-900">Cache health</h2>
            <span className="badge-neutral">Caffeine</span>
          </div>
          <div className="panel-body">
            <div className="grid gap-3 sm:grid-cols-2">
              {(data.cacheStats || []).map((c) => (
                <div key={c.name} className="rounded border border-surface-border bg-surface-muted/50 p-4">
                  <p className="text-2xs font-semibold uppercase tracking-[0.06em] text-navy-400">{c.name}</p>
                  <p className="mt-2 font-mono text-sm text-navy-800">
                    {c.hits} hits / {c.misses} misses
                  </p>
                  <p className="mt-1 text-xs text-navy-500">
                    Hit rate {Math.round((c.hitRate || 0) * 100)}% · size {c.size}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}
