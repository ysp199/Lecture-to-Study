import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, Circle, Loader2, RotateCcw, XCircle } from 'lucide-react';
import { api } from '../api';
import type { JobStatusResponse } from '../types';

const STEP_LABELS: Record<string, string> = {
  PREPROCESSING: 'Extract & Chunk Audio (FFmpeg)',
  TRANSCRIBING: 'Transcribe Speech to Text (Whisper)',
  SUMMARIZING: 'Generate Summary & Key Terms (Ollama)',
  QUIZ_GENERATING: 'Create Practice Quiz (Ollama)',
};

export function ProcessingPage() {
  const { jobId } = useParams<{ jobId: string }>();
  const [status, setStatus] = useState<JobStatusResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!jobId) return;
    let active = true;

    const fetchStatus = async () => {
      try {
        const data = await api.getJobStatus(jobId);
        if (active) {
          setStatus(data);
          setError(null);
        }
      } catch (err) {
        if (active) {
          setError(err instanceof Error ? err.message : 'Failed to load job status');
        }
      }
    };

    fetchStatus();

    const eventSource = new EventSource(`/api/jobs/${jobId}/events`);
    eventSource.addEventListener('status', (event) => {
      if (!active) return;
      try {
        const parsed: JobStatusResponse = JSON.parse((event as MessageEvent).data);
        setStatus(parsed);
      } catch {
        // fallback handled by interval
      }
    });

    const pollInterval = setInterval(() => {
      if (status && ['COMPLETED', 'FAILED', 'CANCELLED'].includes(status.state)) {
        return;
      }
      fetchStatus();
    }, 3000);

    return () => {
      active = false;
      eventSource.close();
      clearInterval(pollInterval);
    };
  }, [jobId]);

  const handleCancel = async () => {
    if (!jobId) return;
    await api.cancelJob(jobId);
    const updated = await api.getJobStatus(jobId);
    setStatus(updated);
  };

  const handleRetry = async () => {
    if (!jobId) return;
    await api.retryJob(jobId);
    const updated = await api.getJobStatus(jobId);
    setStatus(updated);
  };

  if (error) {
    return (
      <div className="alert alert-error" role="alert">
        {error}
      </div>
    );
  }

  if (!status) {
    return <div className="card">Loading job status...</div>;
  }

  const isDone = status.state === 'COMPLETED';
  const isFailed = status.state === 'FAILED';
  const isCancelled = status.state === 'CANCELLED';

  return (
    <div style={{ maxWidth: 680, margin: '0 auto' }}>
      <div className="page-header">
        <h1>Processing Lecture</h1>
        <span className="badge badge-info">{status.state}</span>
      </div>

      <div className="card" aria-live="polite">
        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem', fontWeight: 600 }}>
          <span>{STEP_LABELS[status.currentStep ?? ''] ?? status.currentStep ?? 'Queued'}</span>
          <span>{status.progressPct}%</span>
        </div>

        <div className="progress-track" role="progressbar" aria-valuenow={status.progressPct} aria-valuemin={0} aria-valuemax={100}>
          <div className="progress-fill" style={{ width: `${status.progressPct}%` }} />
        </div>

        <p className="muted" style={{ fontSize: '0.9rem', marginTop: '0.75rem' }}>
          You can safely leave this page and return later from your Dashboard.
        </p>

        <ul style={{ listStyle: 'none', padding: 0, margin: '1.25rem 0', display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
          {status.steps.map((step) => (
            <li key={step.stepName} style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
              {step.status === 'COMPLETED' && <CheckCircle2 size={20} style={{ color: 'var(--success)' }} aria-hidden="true" />}
              {step.status === 'RUNNING' && <Loader2 size={20} style={{ color: 'var(--primary)' }} aria-hidden="true" />}
              {step.status === 'FAILED' && <XCircle size={20} style={{ color: 'var(--danger)' }} aria-hidden="true" />}
              {(step.status === 'PENDING' || step.status === 'SKIPPED') && <Circle size={20} className="muted" aria-hidden="true" />}
              <span style={{ fontWeight: step.status === 'RUNNING' ? 700 : 400 }}>
                {STEP_LABELS[step.stepName] ?? step.stepName}
              </span>
              <span className="muted" style={{ marginLeft: 'auto', fontSize: '0.82rem' }}>
                {step.status}
              </span>
            </li>
          ))}
        </ul>

        {isFailed && status.errorMessage && (
          <div className="alert alert-error" role="alert">
            <strong>Error ({status.errorCode}):</strong> {status.errorMessage}
          </div>
        )}

        <div style={{ display: 'flex', gap: '0.75rem', marginTop: '1rem' }}>
          {isDone && (
            <Link to={`/lectures/${status.lectureId}`} className="btn btn-primary">
              View Study Pack
            </Link>
          )}
          {isFailed && (
            <button type="button" className="btn btn-primary" onClick={handleRetry}>
              <RotateCcw size={16} aria-hidden="true" />
              Retry from Failed Step
            </button>
          )}
          {!isDone && !isFailed && !isCancelled && (
            <button type="button" className="btn btn-secondary" onClick={handleCancel}>
              Cancel Job
            </button>
          )}
          <Link to="/dashboard" className="btn btn-secondary">
            Back to Dashboard
          </Link>
        </div>
      </div>
    </div>
  );
}
