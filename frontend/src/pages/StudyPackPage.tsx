import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Download, PlayCircle } from 'lucide-react';
import { api, formatTimestamp } from '../api';
import type {
  LectureDetailResponse,
  QuizAttemptSummary,
  StudyPackResponse,
  TranscriptResponse,
} from '../types';

type TabId = 'captions' | 'summary' | 'terms' | 'quiz';

export function StudyPackPage() {
  const { id } = useParams<{ id: string }>();
  const audioRef = useRef<HTMLAudioElement>(null);

  const [lecture, setLecture] = useState<LectureDetailResponse | null>(null);
  const [transcript, setTranscript] = useState<TranscriptResponse | null>(null);
  const [pack, setPack] = useState<StudyPackResponse | null>(null);
  const [attempts, setAttempts] = useState<QuizAttemptSummary[]>([]);
  const [activeTab, setActiveTab] = useState<TabId>('summary');
  const [currentTimeSec, setCurrentTimeSec] = useState(0);
  const [captionSearch, setCaptionSearch] = useState('');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    let active = true;

    async function load() {
      try {
        const detail = await api.getLecture(id!);
        if (!active) return;
        setLecture(detail);

        const [tr, sp] = await Promise.all([
          api.getTranscript(id!).catch(() => null),
          detail.hasStudyPack ? api.getStudyPack(id!).catch(() => null) : Promise.resolve(null),
        ]);

        if (!active) return;
        setTranscript(tr);
        setPack(sp);

        if (sp) {
          const hist = await api.listQuizAttempts(sp.id).catch(() => []);
          if (active) setAttempts(hist);
        }
      } catch (err) {
        if (active) setError(err instanceof Error ? err.message : 'Failed to load study pack');
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [id]);

  const seekTo = (seconds: number) => {
    if (audioRef.current) {
      audioRef.current.currentTime = seconds;
      audioRef.current.play().catch(() => {});
    }
  };

  const exportMarkdown = () => {
    if (!pack || !lecture) return;
    const lines: string[] = [
      `# ${lecture.title}`,
      '',
      '## TL;DR',
      pack.summary.tldr,
      '',
      '## Section Notes',
      ...pack.summary.sections.flatMap((s) => [
        `### ${s.heading} (${formatTimestamp(s.startTimestampSec)} - ${formatTimestamp(s.endTimestampSec)})`,
        s.content,
        '',
      ]),
      '## Key Takeaways',
      ...pack.summary.keyTakeaways.map((t) => `- ${t}`),
    ];
    const blob = new Blob([lines.join('\n')], { type: 'text/markdown' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${lecture.title.replace(/\s+/g, '_')}_summary.md`;
    a.click();
    URL.revokeObjectURL(url);
  };

  if (error) {
    return <div className="alert alert-error" role="alert">{error}</div>;
  }

  if (!lecture) {
    return <div className="card">Loading study pack...</div>;
  }

  const filteredSegments = transcript?.segments.filter((s) =>
    captionSearch.trim() ? s.text.toLowerCase().includes(captionSearch.toLowerCase()) : true
  ) ?? [];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>{lecture.title}</h1>
          <p className="muted" style={{ margin: '0.25rem 0 0' }}>
            {lecture.durationSeconds != null ? `Duration: ${formatTimestamp(lecture.durationSeconds)}` : ''}
            {pack ? ` · Model: ${pack.modelName}` : ''}
          </p>
        </div>
        {!lecture.hasStudyPack && lecture.jobId && (
          <Link to={`/jobs/${lecture.jobId}`} className="btn btn-primary">
            View Processing Status ({lecture.jobState})
          </Link>
        )}
      </div>

      <div className="card" style={{ marginBottom: '1.25rem' }}>
        <audio
          ref={audioRef}
          controls
          src={`/api/lectures/${lecture.id}/media`}
          onTimeUpdate={(e) => setCurrentTimeSec(e.currentTarget.currentTime)}
          style={{ width: '100%' }}
        />
      </div>

      <div className="tabs" role="tablist" aria-label="Study pack sections">
        {(['summary', 'captions', 'terms', 'quiz'] as TabId[]).map((tab) => (
          <button
            key={tab}
            type="button"
            role="tab"
            aria-selected={activeTab === tab}
            className="tab-btn"
            onClick={() => setActiveTab(tab)}
          >
            {tab === 'summary' && 'Summary'}
            {tab === 'captions' && `Captions (${transcript?.segments.length ?? 0})`}
            {tab === 'terms' && `Key Terms (${pack?.keyTerms.length ?? 0})`}
            {tab === 'quiz' && `Quiz (${pack?.quiz.questions.length ?? 0})`}
          </button>
        ))}
      </div>

      {activeTab === 'summary' && (
        <section className="card" aria-label="Lecture Summary">
          {!pack ? (
            <p className="muted">Summary is not ready yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <h2 style={{ margin: 0 }}>TL;DR</h2>
                <button type="button" className="btn btn-secondary" onClick={exportMarkdown}>
                  <Download size={16} aria-hidden="true" />
                  Export Markdown
                </button>
              </div>
              <div className="alert alert-info" style={{ margin: 0 }}>
                {pack.summary.tldr}
              </div>

              <div>
                <h2>Section-by-Section Notes</h2>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
                  {pack.summary.sections.map((sec, idx) => (
                    <div key={idx} style={{ borderLeft: '3px solid var(--primary)', paddingLeft: '1rem' }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', flexWrap: 'wrap' }}>
                        <h3 style={{ margin: 0 }}>{sec.heading}</h3>
                        <button
                          type="button"
                          className="timestamp-chip"
                          onClick={() => seekTo(sec.startTimestampSec)}
                          title="Jump to section in audio"
                        >
                          {formatTimestamp(sec.startTimestampSec)} – {formatTimestamp(sec.endTimestampSec)}
                        </button>
                      </div>
                      <p style={{ margin: '0.4rem 0 0' }}>{sec.content}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div>
                <h2>Key Takeaways</h2>
                <ul>
                  {pack.summary.keyTakeaways.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>
            </div>
          )}
        </section>
      )}

      {activeTab === 'captions' && (
        <section className="card" aria-label="Timestamped Captions">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem', justifyContent: 'space-between', marginBottom: '1rem' }}>
            <input
              type="search"
              className="input"
              style={{ maxWidth: 340 }}
              placeholder="Search transcript..."
              aria-label="Search transcript"
              value={captionSearch}
              onChange={(e) => setCaptionSearch(e.target.value)}
            />
            <div style={{ display: 'flex', gap: '0.5rem' }}>
              <a href={`/api/lectures/${lecture.id}/transcript?format=srt`} className="btn btn-secondary">
                <Download size={16} aria-hidden="true" />
                Export SRT
              </a>
              <a href={`/api/lectures/${lecture.id}/transcript?format=vtt`} className="btn btn-secondary">
                <Download size={16} aria-hidden="true" />
                Export VTT
              </a>
            </div>
          </div>

          <div className="transcript-list">
            {filteredSegments.length === 0 ? (
              <p className="muted">No transcript segments available.</p>
            ) : (
              filteredSegments.map((seg) => {
                const startSec = seg.startMs / 1000;
                const endSec = seg.endMs / 1000;
                const isActive = currentTimeSec >= startSec && currentTimeSec <= endSec;
                return (
                  <button
                    key={seg.index}
                    type="button"
                    className={`transcript-line ${isActive ? 'active' : ''}`}
                    onClick={() => seekTo(startSec)}
                  >
                    <span className="timestamp-chip">{formatTimestamp(startSec)}</span>
                    <span>{seg.text}</span>
                  </button>
                );
              })
            )}
          </div>
        </section>
      )}

      {activeTab === 'terms' && (
        <section aria-label="Key Terms">
          {!pack ? (
            <div className="card muted">Key terms are not ready yet.</div>
          ) : (
            <div className="grid-cards">
              {pack.keyTerms.map((term, idx) => (
                <article key={idx} className="card">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem' }}>
                    <h3 style={{ margin: 0 }}>{term.term}</h3>
                    <span className="badge badge-info">{term.importance}</span>
                  </div>
                  <p style={{ margin: '0.5rem 0 0.75rem' }}>{term.definition}</p>
                  <button
                    type="button"
                    className="timestamp-chip"
                    onClick={() => seekTo(term.firstSeenTimestampSec)}
                  >
                    First mentioned at {formatTimestamp(term.firstSeenTimestampSec)}
                  </button>
                </article>
              ))}
            </div>
          )}
        </section>
      )}

      {activeTab === 'quiz' && (
        <section className="card" aria-label="Practice Quiz">
          {!pack ? (
            <p className="muted">Quiz is not ready yet.</p>
          ) : (
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '1rem' }}>
                <div>
                  <h2 style={{ margin: 0 }}>Practice Quiz</h2>
                  <p className="muted" style={{ margin: '0.25rem 0 0' }}>
                    {pack.quiz.questions.length} questions grounded in the lecture transcript.
                  </p>
                </div>
                <Link to={`/lectures/${lecture.id}/quiz`} className="btn btn-primary">
                  <PlayCircle size={18} aria-hidden="true" />
                  Start Quiz
                </Link>
              </div>

              {attempts.length > 0 && (
                <div style={{ marginTop: '1.5rem' }}>
                  <h3>Previous Attempts</h3>
                  <ul>
                    {attempts.map((a) => (
                      <li key={a.id}>
                        Score: <strong>{a.score} / {a.totalQuestions}</strong> ({Math.round((a.score / a.totalQuestions) * 100)}%) —{' '}
                        <span className="muted">{new Date(a.takenAt).toLocaleString()}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
