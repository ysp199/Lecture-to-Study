import type {
  JobStatusResponse,
  LectureDetailResponse,
  LectureListItem,
  LectureUploadResponse,
  QuizAttemptSummary,
  QuizResultResponse,
  StudyPackResponse,
  TranscriptResponse,
} from './types';

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(url, options);
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      if (body.message) message = body.message;
    } catch {
      // ignore parse errors
    }
    throw new Error(message);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return res.json();
}

export const api = {
  uploadLecture(file: File, title?: string): Promise<LectureUploadResponse> {
    const formData = new FormData();
    formData.append('file', file);
    if (title && title.trim()) {
      formData.append('title', title.trim());
    }
    return request<LectureUploadResponse>('/api/lectures', {
      method: 'POST',
      body: formData,
    });
  },

  listLectures(): Promise<LectureListItem[]> {
    return request<LectureListItem[]>('/api/lectures');
  },

  getLecture(id: string): Promise<LectureDetailResponse> {
    return request<LectureDetailResponse>(`/api/lectures/${id}`);
  },

  getTranscript(id: string): Promise<TranscriptResponse> {
    return request<TranscriptResponse>(`/api/lectures/${id}/transcript?format=json`);
  },

  getStudyPack(id: string): Promise<StudyPackResponse> {
    return request<StudyPackResponse>(`/api/lectures/${id}/study-pack`);
  },

  deleteLecture(id: string): Promise<void> {
    return request<void>(`/api/lectures/${id}`, { method: 'DELETE' });
  },

  getJobStatus(jobId: string): Promise<JobStatusResponse> {
    return request<JobStatusResponse>(`/api/jobs/${jobId}`);
  },

  cancelJob(jobId: string): Promise<void> {
    return request<void>(`/api/jobs/${jobId}/cancel`, { method: 'POST' });
  },

  retryJob(jobId: string): Promise<void> {
    return request<void>(`/api/jobs/${jobId}/retry`, { method: 'POST' });
  },

  submitQuiz(studyPackId: string, answers: number[]): Promise<QuizResultResponse> {
    return request<QuizResultResponse>(`/api/study-packs/${studyPackId}/attempts`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ answers }),
    });
  },

  listQuizAttempts(studyPackId: string): Promise<QuizAttemptSummary[]> {
    return request<QuizAttemptSummary[]>(`/api/study-packs/${studyPackId}/attempts`);
  },
};

export function formatTimestamp(totalSec: number): string {
  const s = Math.max(0, Math.floor(totalSec));
  const hours = Math.floor(s / 3600);
  const mins = Math.floor((s % 3600) / 60);
  const secs = s % 60;
  if (hours > 0) {
    return `${hours}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
