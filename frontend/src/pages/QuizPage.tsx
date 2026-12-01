import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, RotateCcw, XCircle } from 'lucide-react';
import { api, formatTimestamp } from '../api';
import type { QuizResultResponse, StudyPackResponse } from '../types';

export function QuizPage() {
  const { id } = useParams<{ id: string }>();
  const [pack, setPack] = useState<StudyPackResponse | null>(null);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [result, setResult] = useState<QuizResultResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    api.getStudyPack(id)
      .then(setPack)
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load quiz'));
  }, [id]);

  if (error) return <div className="alert alert-error" role="alert">{error}</div>;
  if (!pack) return <div className="card">Loading quiz...</div>;

  const questions = pack.quiz.questions;
  const currentQ = questions[currentIdx];
  const allAnswered = questions.every((_, idx) => answers[idx] !== undefined);

  const handleSubmit = async () => {
    setSubmitting(true);
    setError(null);
    try {
      const payload = questions.map((_, idx) => answers[idx] ?? -1);
      const res = await api.submitQuiz(pack.id, payload);
      setResult(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit quiz');
    } finally {
      setSubmitting(false);
    }
  };

  const resetQuiz = () => {
    setAnswers({});
    setCurrentIdx(0);
    setResult(null);
  };

  if (result) {
    const pct = Math.round((result.score / result.total) * 100);
    return (
      <div style={{ maxWidth: 740, margin: '0 auto' }}>
        <div className="page-header">
          <h1>Quiz Results</h1>
          <Link to={`/lectures/${id}`} className="btn btn-secondary">Back to Study Pack</Link>
        </div>

        <div className="card" style={{ marginBottom: '1.25rem', textAlign: 'center' }}>
          <h2 style={{ margin: 0, fontSize: '2rem' }}>{result.score} / {result.total} ({pct}%)</h2>
          <p className="muted">Review the explanations below to reinforce what you learned.</p>
          <button type="button" className="btn btn-primary" onClick={resetQuiz}>
            <RotateCcw size={16} aria-hidden="true" />
            Retake Quiz
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          {result.feedback.map((fb) => {
            const q = questions[fb.questionIndex];
            return (
              <article key={fb.questionIndex} className="card">
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.5rem' }}>
                  {fb.correct ? (
                    <CheckCircle2 size={20} style={{ color: 'var(--success)' }} aria-hidden="true" />
                  ) : (
                    <XCircle size={20} style={{ color: 'var(--danger)' }} aria-hidden="true" />
                  )}
                  <strong>Question {fb.questionIndex + 1}</strong>
                  <span className="timestamp-chip" style={{ marginLeft: 'auto' }}>
                    Source: {formatTimestamp(q.sourceTimestampSec)}
                  </span>
                </div>
                <p style={{ fontWeight: 600, margin: '0 0 0.5rem' }}>{q.question}</p>
                <p style={{ margin: '0 0 0.25rem' }}>
                  Your answer: <strong>{q.options[fb.selectedIndex] ?? 'None'}</strong>
                </p>
                {!fb.correct && (
                  <p style={{ margin: '0 0 0.25rem', color: 'var(--success)' }}>
                    Correct answer: <strong>{q.options[fb.correctIndex]}</strong>
                  </p>
                )}
                <p className="muted" style={{ margin: '0.5rem 0 0' }}>{fb.explanation}</p>
              </article>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div style={{ maxWidth: 680, margin: '0 auto' }}>
      <div className="page-header">
        <h1>Practice Quiz</h1>
        <Link to={`/lectures/${id}`} className="btn btn-secondary">Exit Quiz</Link>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
          <span className="muted" style={{ fontWeight: 600 }}>
            Question {currentIdx + 1} of {questions.length}
          </span>
          <span className="badge badge-info">{currentQ.difficulty} · {currentQ.type}</span>
        </div>

        <h2 style={{ marginTop: 0, fontSize: '1.25rem' }}>{currentQ.question}</h2>

        <fieldset style={{ border: 'none', padding: 0, margin: '1.25rem 0', display: 'flex', flexDirection: 'column', gap: '0.6rem' }}>
          <legend className="skip-link">Select an answer</legend>
          {currentQ.options.map((opt, optIdx) => {
            const selected = answers[currentIdx] === optIdx;
            return (
              <label
                key={optIdx}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.75rem',
                  padding: '0.75rem 1rem',
                  borderRadius: 8,
                  border: `2px solid ${selected ? 'var(--primary)' : 'var(--border)'}`,
                  background: selected ? 'var(--primary-soft)' : 'var(--surface)',
                  cursor: 'pointer',
                }}
              >
                <input
                  type="radio"
                  name={`question-${currentIdx}`}
                  checked={selected}
                  onChange={() => setAnswers((prev) => ({ ...prev, [currentIdx]: optIdx }))}
                />
                <span>{opt}</span>
              </label>
            );
          })}
        </fieldset>

        <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: '1.5rem' }}>
          <button
            type="button"
            className="btn btn-secondary"
            disabled={currentIdx === 0}
            onClick={() => setCurrentIdx((i) => i - 1)}
          >
            Previous
          </button>

          {currentIdx < questions.length - 1 ? (
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => setCurrentIdx((i) => i + 1)}
            >
              Next
            </button>
          ) : (
            <button
              type="button"
              className="btn btn-primary"
              disabled={!allAnswered || submitting}
              onClick={handleSubmit}
            >
              {submitting ? 'Submitting...' : 'Submit Quiz'}
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
