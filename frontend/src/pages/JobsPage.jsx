import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { jobApi } from '../api/client';
import PdfIngestPanel from '../components/PdfIngestPanel';
import {
  Alert,
  EmptyState,
  Field,
  LoadingBlock,
  Modal,
  PageHeader,
  SkillChips,
  Tabs,
  inputClass,
} from '../components/ui';

export default function JobsPage() {
  const [jobs, setJobs] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [mode, setMode] = useState('browse');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    defaultValues: {
      title: '',
      company: '',
      rawText: '',
      location: '',
      experienceRequired: 2,
    },
  });

  const load = () => {
    setLoading(true);
    jobApi
      .list(0, 50, false)
      .then(({ data }) => setJobs(data.content || []))
      .catch((err) => setError(err.response?.data?.message || 'Failed to load jobs'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const onSubmitText = async (values) => {
    setError('');
    setSuccess('');
    try {
      await jobApi.create({
        ...values,
        experienceRequired: Number(values.experienceRequired) || null,
      });
      setSuccess('Job description added to catalog.');
      reset();
      setMode('browse');
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save job');
    }
  };

  const handleDelete = async (id, ownerUserId) => {
    if (!ownerUserId) {
      setError('Seeded catalog jobs are read-only.');
      return;
    }
    if (!window.confirm('Delete this job description?')) return;
    await jobApi.remove(id);
    load();
  };

  return (
    <div>
      <PageHeader
        eyebrow="Talent data"
        title="Job catalog"
        subtitle="Browse seeded roles or publish your own descriptions. Skills feed inverted-index search and recommendations."
        actions={
          mode === 'browse' ? (
            <button type="button" className="btn-primary" onClick={() => setMode('create')}>
              Add job
            </button>
          ) : (
            <button type="button" className="btn-secondary" onClick={() => setMode('browse')}>
              Back to catalog
            </button>
          )
        }
      />

      {error && (
        <div className="mb-4">
          <Alert title="Notice">{error}</Alert>
        </div>
      )}
      {success && (
        <div className="mb-4">
          <Alert type="success">{success}</Alert>
        </div>
      )}

      {mode !== 'browse' && (
        <div className="panel mb-6">
          <div className="px-5 pt-2">
            <Tabs
              tabs={[
                { id: 'create', label: 'Paste JD' },
                { id: 'pdf', label: 'Upload PDF' },
              ]}
              active={mode === 'pdf' ? 'pdf' : 'create'}
              onChange={(id) => setMode(id)}
            />
          </div>
          <div className="panel-body">
            {mode === 'create' ? (
              <form onSubmit={handleSubmit(onSubmitText)} className="space-y-4">
                <div className="grid gap-4 md:grid-cols-2">
                  <Field label="Title" error={errors.title?.message}>
                    <input className={inputClass(!!errors.title)} {...register('title', { required: 'Required' })} />
                  </Field>
                  <Field label="Company">
                    <input className={inputClass(false)} {...register('company')} />
                  </Field>
                  <Field label="Location">
                    <input className={inputClass(false)} {...register('location')} />
                  </Field>
                  <Field label="Experience required">
                    <input type="number" className={inputClass(false)} {...register('experienceRequired')} />
                  </Field>
                </div>
                <Field label="Job description" error={errors.rawText?.message}>
                  <textarea rows={8} className={inputClass(!!errors.rawText)} {...register('rawText', { required: 'Required' })} />
                </Field>
                <button type="submit" disabled={isSubmitting} className="btn-primary">
                  Publish job
                </button>
              </form>
            ) : (
              <PdfIngestPanel
                onPreview={async (form) => {
                  const { data } = await jobApi.previewPdf(form);
                  return data;
                }}
                onConfirm={async (form) => {
                  await jobApi.uploadPdf(form);
                  setSuccess('PDF job saved after preview.');
                  setMode('browse');
                  load();
                }}
                confirmLabel="Confirm & publish job"
                metaFields={[
                  { name: 'title', label: 'Title' },
                  { name: 'company', label: 'Company' },
                  { name: 'location', label: 'Location' },
                  { name: 'experienceRequired', label: 'Experience required', type: 'number' },
                ]}
              />
            )}
          </div>
        </div>
      )}

      <div className="panel">
        <div className="panel-header">
          <div>
            <h2 className="text-sm font-semibold text-navy-900">Catalog</h2>
            <p className="text-xs text-navy-500">{jobs.length} roles available</p>
          </div>
        </div>
        <div className="panel-body p-0">
          {loading ? (
            <div className="px-5">
              <LoadingBlock />
            </div>
          ) : jobs.length === 0 ? (
            <EmptyState title="No jobs in catalog" description="Add a job description to begin matching." />
          ) : (
            <table className="data-table">
              <thead>
                <tr>
                  <th>Role</th>
                  <th>Company / location</th>
                  <th>Skills</th>
                  <th className="text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {jobs.map((j) => (
                  <tr key={j.id}>
                    <td>
                      <p className="font-medium text-navy-900">{j.title}</p>
                      <p className="mt-1 text-xs text-navy-500">Req. {j.experienceRequired ?? '—'} yrs</p>
                    </td>
                    <td className="text-sm text-navy-600">
                      {j.company || '—'}
                      <br />
                      <span className="text-xs text-navy-400">{j.location || 'Remote / unspecified'}</span>
                    </td>
                    <td>
                      <SkillChips skills={j.skills} max={4} />
                    </td>
                    <td className="text-right">
                      <div className="flex justify-end gap-2">
                        <button type="button" className="btn-secondary" onClick={() => setDetail(j)}>
                          View
                        </button>
                        {j.ownerUserId && (
                          <button
                            type="button"
                            className="btn-danger"
                            onClick={() => handleDelete(j.id, j.ownerUserId)}
                          >
                            Delete
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>

      <Modal open={!!detail} title={detail?.title || 'Job'} onClose={() => setDetail(null)} wide>
        {detail && (
          <div className="space-y-4">
            <div className="grid gap-3 sm:grid-cols-3 text-sm">
              <div>
                <p className="label-text">Company</p>
                <p>{detail.company || '—'}</p>
              </div>
              <div>
                <p className="label-text">Location</p>
                <p>{detail.location || '—'}</p>
              </div>
              <div>
                <p className="label-text">Experience</p>
                <p>{detail.experienceRequired ?? '—'} years</p>
              </div>
            </div>
            <div>
              <p className="label-text">Required skills</p>
              <SkillChips skills={detail.skills} />
            </div>
            <div>
              <p className="label-text">Description</p>
              <pre className="max-h-80 overflow-auto rounded border border-surface-border bg-navy-50 p-4 font-mono text-xs whitespace-pre-wrap text-navy-700">
                {detail.rawText}
              </pre>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
