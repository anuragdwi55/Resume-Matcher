import { useState } from 'react';
import { Alert, Field, inputClass } from './ui';

/**
 * Enterprise PDF ingest flow: select → preview extract → confirm save.
 */
export default function PdfIngestPanel({
  onPreview,
  onConfirm,
  metaFields = [],
  confirmLabel = 'Save document',
}) {
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [meta, setMeta] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleFile = (e) => {
    const next = e.target.files?.[0] || null;
    setFile(next);
    setPreview(null);
    setError('');
  };

  const runPreview = async () => {
    if (!file) {
      setError('Select a PDF file first.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const form = new FormData();
      form.append('file', file);
      const data = await onPreview(form);
      setPreview(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not extract text from PDF');
      setPreview(null);
    } finally {
      setBusy(false);
    }
  };

  const confirmSave = async () => {
    if (!file || !preview) return;
    setBusy(true);
    setError('');
    try {
      const form = new FormData();
      form.append('file', file);
      Object.entries(meta).forEach(([key, value]) => {
        if (value !== undefined && value !== null && String(value).trim() !== '') {
          form.append(key, value);
        }
      });
      await onConfirm(form);
      setFile(null);
      setPreview(null);
      setMeta({});
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save uploaded PDF');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      {error && <Alert title="Upload error">{error}</Alert>}

      <div className="rounded border border-dashed border-surface-borderStrong bg-surface-muted/60 p-5">
        <Field
          label="PDF document"
          hint="Text-layer PDFs only · max 5MB · scanned images need OCR (not supported)"
        >
          <input
            type="file"
            accept=".pdf,application/pdf"
            onChange={handleFile}
            className="block w-full text-sm text-navy-600 file:mr-3 file:rounded file:border-0 file:bg-accent file:px-3 file:py-2 file:text-sm file:font-semibold file:text-white hover:file:bg-accent-hover"
          />
        </Field>
        {file && (
          <p className="mt-3 font-mono text-xs text-navy-500">
            Selected: {file.name} · {(file.size / 1024).toFixed(1)} KB
          </p>
        )}
        <button type="button" onClick={runPreview} disabled={busy || !file} className="btn-secondary mt-4">
          {busy && !preview ? 'Extracting…' : 'Preview extracted text'}
        </button>
      </div>

      {preview && (
        <div className="panel overflow-hidden">
          <div className="panel-header">
            <div>
              <h3 className="text-sm font-semibold text-navy-900">Extraction preview</h3>
              <p className="text-xs text-navy-500">
                {preview.filename} · {preview.characterCount?.toLocaleString()} characters
              </p>
            </div>
            <span className="badge-success">Ready to save</span>
          </div>
          <div className="panel-body space-y-4">
            <div className="grid gap-4 md:grid-cols-2">
              {metaFields.map((field) => (
                <Field key={field.name} label={field.label}>
                  <input
                    className={inputClass(false)}
                    type={field.type || 'text'}
                    value={meta[field.name] || ''}
                    onChange={(e) => setMeta((m) => ({ ...m, [field.name]: e.target.value }))}
                    placeholder={field.placeholder}
                  />
                </Field>
              ))}
            </div>
            <div>
              <p className="label-text">Extracted text</p>
              <pre className="max-h-64 overflow-auto rounded border border-surface-border bg-navy-50 p-4 font-mono text-xs leading-relaxed text-navy-700 whitespace-pre-wrap">
                {preview.extractedText}
              </pre>
            </div>
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={confirmSave} disabled={busy} className="btn-primary">
                {busy ? 'Saving…' : confirmLabel}
              </button>
              <button
                type="button"
                className="btn-ghost"
                onClick={() => {
                  setPreview(null);
                  setFile(null);
                }}
              >
                Discard
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
