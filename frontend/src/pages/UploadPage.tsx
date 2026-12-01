import { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { UploadCloud, FileAudio } from 'lucide-react';
import { api } from '../api';

const ALLOWED_EXTS = ['mp3', 'wav', 'm4a', 'mp4', 'webm'];
const MAX_SIZE_BYTES = 500 * 1024 * 1024;

export function UploadPage() {
  const navigate = useNavigate();
  const fileInputRef = useRef<HTMLInputElement>(null);

  const [file, setFile] = useState<File | null>(null);
  const [title, setTitle] = useState('');
  const [dragActive, setDragActive] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const validateAndSelect = (selected: File | null) => {
    setError(null);
    if (!selected) return;

    const ext = selected.name.split('.').pop()?.toLowerCase() ?? '';
    if (!ALLOWED_EXTS.includes(ext)) {
      setError(`Unsupported file type ".${ext}". Allowed: ${ALLOWED_EXTS.join(', ')}`);
      return;
    }
    if (selected.size > MAX_SIZE_BYTES) {
      setError('File exceeds maximum size of 500 MB.');
      return;
    }

    setFile(selected);
    if (!title.trim()) {
      setTitle(selected.name.replace(/\.[^.]+$/, ''));
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) {
      setError('Please select a lecture audio or video file.');
      return;
    }
    setUploading(true);
    setError(null);
    try {
      const res = await api.uploadLecture(file, title);
      if (res.jobId) {
        navigate(`/jobs/${res.jobId}`);
      } else {
        navigate(`/lectures/${res.lectureId}`);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed');
      setUploading(false);
    }
  };

  const estimatedMinutes = file ? Math.max(1, Math.round(file.size / (1024 * 1024) * 0.5)) : null;

  return (
    <div style={{ maxWidth: 680, margin: '0 auto' }}>
      <div className="page-header">
        <h1>Upload a Lecture</h1>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="card" style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
        <div>
          <label htmlFor="lecture-title" style={{ display: 'block', fontWeight: 600, marginBottom: '0.4rem' }}>
            Lecture Title
          </label>
          <input
            id="lecture-title"
            type="text"
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="e.g., Week 4: Distributed Systems & CAP Theorem"
          />
        </div>

        <div
          className={`dropzone ${dragActive ? 'active' : ''}`}
          role="button"
          tabIndex={0}
          aria-label="Drop lecture audio or video file here, or press Enter to browse"
          onClick={() => fileInputRef.current?.click()}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              fileInputRef.current?.click();
            }
          }}
          onDragOver={(e) => {
            e.preventDefault();
            setDragActive(true);
          }}
          onDragLeave={() => setDragActive(false)}
          onDrop={(e) => {
            e.preventDefault();
            setDragActive(false);
            validateAndSelect(e.dataTransfer.files?.[0] ?? null);
          }}
        >
          <input
            ref={fileInputRef}
            type="file"
            accept=".mp3,.wav,.m4a,.mp4,.webm"
            style={{ display: 'none' }}
            onChange={(e) => validateAndSelect(e.target.files?.[0] ?? null)}
          />
          {file ? (
            <div>
              <FileAudio size={36} style={{ color: 'var(--primary)' }} aria-hidden="true" />
              <p style={{ fontWeight: 600, margin: '0.5rem 0 0.25rem' }}>{file.name}</p>
              <p className="muted" style={{ margin: 0, fontSize: '0.9rem' }}>
                {(file.size / (1024 * 1024)).toFixed(1)} MB · Estimated local processing: ~{estimatedMinutes} min (CPU) · Cost: $0.00
              </p>
            </div>
          ) : (
            <div>
              <UploadCloud size={40} className="muted" aria-hidden="true" />
              <p style={{ fontWeight: 600, margin: '0.5rem 0 0.25rem' }}>
                Drag & drop your lecture file here, or click to browse
              </p>
              <p className="muted" style={{ margin: 0, fontSize: '0.88rem' }}>
                Supports MP3, WAV, M4A, MP4, WebM up to 500 MB (runs 100% locally)
              </p>
            </div>
          )}
        </div>

        <button type="submit" className="btn btn-primary" disabled={!file || uploading}>
          {uploading ? 'Uploading...' : 'Generate Study Pack'}
        </button>
      </form>

      <section className="card" style={{ marginTop: '1.25rem', opacity: 0.75 }} aria-label="YouTube ingestion coming soon">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h2 style={{ margin: 0, fontSize: '1.05rem' }}>YouTube URL Ingestion</h2>
          <span className="badge badge-info">Coming in v1.1</span>
        </div>
        <p className="muted" style={{ margin: '0.5rem 0 0', fontSize: '0.9rem' }}>
          Paste a YouTube lecture link to fetch audio-only captions and generate a study pack.
        </p>
      </section>
    </div>
  );
}
