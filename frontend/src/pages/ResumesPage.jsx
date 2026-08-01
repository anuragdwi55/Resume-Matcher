import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { resumeApi } from '../api/client';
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

export default function ResumesPage() {
  const [resumes, setResumes] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [mode, setMode] = useState('text');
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
      rawText: '',
      experienceYears: 1,
      location: 'Bengaluru',
    },
  });

  const load = () => {
    setLoading(true);
    resumeApi
      .list(0, 50)
      .then(({ data }) => setResumes(data.content || []))
      .catch((err) => setError(err.response?.data?.message || 'Failed to load resumes'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const onSubmitText = async (values) => {
    setError('');
    setSuccess('');
    try {
      await resumeApi.create({
        ...values,
        experienceYears: Number(values.experienceYears) || null,
      });
      setSuccess('Resume saved. Skills indexed for matching and search.');
      reset();
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save resume');
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this resume permanently?')) return;
    await resumeApi.remove(id);
    load();
  };

  return (
    <div>
      <PageHeader
        eyebrow="Talent data"
        title="Resume library"
        subtitle="Ingest resume text or PDF once. Skills are normalized and indexed; matching never re-reads the PDF."
      />

      {error && (
        <div className="mb-4">
          <Alert title="Error">{error}</Alert>
        </div>
      )}
      {success && (
        <div className="mb-4">
          <Alert type="success" title="Saved">
            {success}
          </Alert>
        </div>
      )}

      <div className="panel mb-6">
        <div className="px-5 pt-2">
          <Tabs
            tabs={[
              { id: 'text', label: 'Paste text' },
              { id: 'pdf', label: 'Upload PDF' },
            ]}
            active={mode}
            onChange={setMode}
          />
        </div>
        <div className="panel-body">
          {mode === 'text' ? (
            <form onSubmit={handleSubmit(onSubmitText)} className="space-y-4">
              <div className="grid gap-4 md:grid-cols-3">
                <Field label="Title" error={errors.title?.message} className="md:col-span-2">
                  <input className={inputClass(!!errors.title)} {...register('title', { required: 'Required' })} />
                </Field>
                <Field label="Experience (years)">
                  <input type="number" className={inputClass(false)} {...register('experienceYears')} />
                </Field>
                <Field label="Location" className="md:col-span-3">
                  <input className={inputClass(false)} {...register('location')} />
                </Field>
              </div>
              <Field label="Resume content" error={errors.rawText?.message}>
                <textarea
                  rows={9}
                  className={inputClass(!!errors.rawText)}
                  placeholder="Paste full resume text including skills and tools…"
                  {...register('rawText', { required: 'Required' })}
                />
              </Field>
              <button type="submit" disabled={isSubmitting} className="btn-primary">
                {isSubmitting ? 'Saving…' : 'Save resume'}
              </button>
            </form>
          ) : (
            <PdfIngestPanel
              onPreview={async (form) => {
                const { data } = await resumeApi.previewPdf(form);
                return data;
              }}
              onConfirm={async (form) => {
                await resumeApi.uploadPdf(form);
                setSuccess('PDF resume saved after preview confirmation.');
                load();
              }}
              confirmLabel="Confirm & save resume"
              metaFields={[
                { name: 'title', label: 'Title', placeholder: 'Optional override' },
                { name: 'experienceYears', label: 'Experience years', type: 'number' },
                { name: 'location', label: 'Location' },
              ]}
            />
          )}
        </div>
      </div>

      <div className="panel">
        <div className="panel-header">
          <div>
            <h2 className="text-sm font-semibold text-navy-900">Your resumes</h2>
            <p className="text-xs text-navy-500">{resumes.length} document{resumes.length === 1 ? '' : 's'}</p>
          </div>
        </div>
        <div className="panel-body p-0">
          {loading ? (
            <div className="px-5">
              <LoadingBlock />
            </div>
          ) : resumes.length === 0 ? (
            <EmptyState title="No resumes yet" description="Add text or upload a PDF to start matching." />
          ) : (
            <table className="data-table">
              <thead>
                <tr>
                  <th>Resume</th>
                  <th>Source</th>
                  <th>Skills</th>
                  <th className="text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {resumes.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <p className="font-medium text-navy-900">{r.title}</p>
                      <p className="mt-1 text-xs text-navy-500">
                        {r.location || 'No location'} · {r.experienceYears ?? '—'} yrs
                      </p>
                    </td>
                    <td>
                      <span className="badge-neutral">{r.sourceType}</span>
                    </td>
                    <td>
                      <SkillChips skills={r.skills} max={5} />
                    </td>
                    <td className="text-right">
                      <div className="flex justify-end gap-2">
                        <button type="button" className="btn-secondary" onClick={() => setDetail(r)}>
                          View
                        </button>
                        <button type="button" className="btn-danger" onClick={() => handleDelete(r.id)}>
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>

      <Modal open={!!detail} title={detail?.title || 'Resume'} onClose={() => setDetail(null)} wide>
        {detail && (
          <div className="space-y-4">
            <div className="flex flex-wrap gap-2">
              <span className="badge-neutral">{detail.sourceType}</span>
              {detail.sourceFilename && <span className="badge-info">{detail.sourceFilename}</span>}
            </div>
            <p className="text-sm text-navy-600">{detail.parsedSummary}</p>
            <div>
              <p className="label-text">Detected skills</p>
              <SkillChips skills={detail.skills} />
            </div>
            <div>
              <p className="label-text">Raw text</p>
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
