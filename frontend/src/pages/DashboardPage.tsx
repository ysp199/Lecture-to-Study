import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Clock, FileAudio, Plus, Trash2 } from 'lucide-react';
import { api, formatTimestamp } from '../api';
import type { LectureListItem } from '../types';

function statusBadgeClass(state: string): string {
  if (state === 'COMPLETED') return 'badge badge-success';
  if (state === 'FAILED' || state === 'CANCELLED') return 'badge badge-danger';
  if (state === 'QUEUED') return 'badge badge-warning';
  return 'badge badge-info';
}

export function DashboardPage() {
  const [lectures, setLectures] = useState<LectureListItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadLectures = async () => {
    try {
      const data = await api.listLectures();
      setLectures(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load lectures');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLectures();
  }, []);

  useEffect(() => {
    const hasActive = lectures.some(
      (l) => !['COMPLETED', 'FAILED', 'CANCELLED'].includes(l.status)
    );
    if (!hasActive) return;
    const timer = setInterval(loadLectures, 4000);
    return () => clearInterval(timer);
  }, [lectures]);

  const handleDelete = async (id: string, title: string) => {
    if (!window.confirm(`Delete "${title}" and its study pack?`)) return;
    try {
      await api.deleteLecture(id);
      setLectures((prev) => prev.filter((l) => l.id !== id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete lecture');
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>My Lectures</h1>
          <p className="muted" style={{ margin: '0.25rem 0 0' }}>
            Local-first transcripts, structured summaries, key terms, and quizzes.
          </p>
        </div>
        <Link to="/upload" className="btn btn-primary">
          <Plus size={18} aria-hidden="true" />
          Upload Lecture
        </Link>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {loading ? (
        <div className="card">Loading lectures...</div>
      ) : lectures.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '3rem 1.5rem' }}>
          <FileAudio size={40} className="muted" aria-hidden="true" />
          <h2 style={{ marginTop: '0.75rem' }}>No lectures yet</h2>
          <p className="muted">Upload an audio or video recording to generate your first study pack.</p>
          <Link to="/upload" className="btn btn-primary" style={{ marginTop: '0.5rem' }}>
            Upload your first lecture
          </Link>
        </div>
      ) : (
        <div className="grid-cards">
          {lectures.map((lecture) => {
            const isCompleted = lecture.status === 'COMPLETED';
            const targetLink = isCompleted
              ? `/lectures/${lecture.id}`
              : lecture.jobId
                ? `/jobs/${lecture.jobId}`
                : `/lectures/${lecture.id}`;

            return (
              <article key={lecture.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '0.5rem' }}>
                  <h2 style={{ margin: 0, fontSize: '1.1rem' }}>
                    <Link to={targetLink} style={{ color: 'inherit', textDecoration: 'none' }}>
                      {lecture.title}
                    </Link>
                  </h2>
                  <span className={statusBadgeClass(lecture.status)}>{lecture.status}</span>
                </div>

                <div className="muted" style={{ display: 'flex', gap: '1rem', fontSize: '0.88rem' }}>
                  <span>{lecture.sourceType}</span>
                  {lecture.durationSeconds != null && (
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                      <Clock size={14} aria-hidden="true" />
                      {formatTimestamp(lecture.durationSeconds)}
                    </span>
                  )}
                </div>

                {!isCompleted && lecture.status !== 'FAILED' && lecture.status !== 'CANCELLED' && (
                  <div>
                    <div className="progress-track" aria-label={`Processing ${lecture.progressPct}%`}>
                      <div className="progress-fill" style={{ width: `${lecture.progressPct}%` }} />
                    </div>
                  </div>
                )}

                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 'auto', paddingTop: '0.5rem' }}>
                  <Link to={targetLink} className="btn btn-secondary" style={{ fontSize: '0.85rem', padding: '0.4rem 0.75rem' }}>
                    {isCompleted ? 'Open Study Pack' : 'View Status'}
                  </Link>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    style={{ padding: '0.4rem 0.6rem', color: 'var(--danger)' }}
                    onClick={() => handleDelete(lecture.id, lecture.title)}
                    aria-label={`Delete ${lecture.title}`}
                  >
                    <Trash2 size={16} aria-hidden="true" />
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
