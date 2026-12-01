export interface LectureUploadResponse {
  lectureId: string;
  jobId: string;
  message: string;
}

export interface JobStepDetail {
  stepName: string;
  status: 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED' | 'SKIPPED';
  attempt: number;
  startedAt: string | null;
  finishedAt: string | null;
}

export interface JobStatusResponse {
  jobId: string;
  lectureId: string;
  state: string;
  currentStep: string | null;
  progressPct: number;
  errorCode: string | null;
  errorMessage: string | null;
  startedAt: string | null;
  finishedAt: string | null;
  steps: JobStepDetail[];
}

export interface LectureListItem {
  id: string;
  title: string;
  sourceType: 'UPLOAD' | 'YOUTUBE';
  durationSeconds: number | null;
  status: string;
  progressPct: number;
  jobId: string | null;
  createdAt: string;
}

export interface LectureDetailResponse {
  id: string;
  title: string;
  sourceType: string;
  sourceUrl: string | null;
  durationSeconds: number | null;
  language: string;
  hasStudyPack: boolean;
  jobId: string | null;
  jobState: string;
  createdAt: string;
}

export interface SegmentDto {
  index: number;
  startMs: number;
  endMs: number;
  text: string;
}

export interface TranscriptResponse {
  lectureId: string;
  segments: SegmentDto[];
}

export interface SectionNote {
  heading: string;
  content: string;
  startTimestampSec: number;
  endTimestampSec: number;
}

export interface SummaryDto {
  tldr: string;
  sections: SectionNote[];
  keyTakeaways: string[];
}

export interface KeyTermDto {
  term: string;
  definition: string;
  firstSeenTimestampSec: number;
  importance: string;
}

export interface QuizQuestionDto {
  type: 'MCQ' | 'TRUE_FALSE' | 'SHORT_ANSWER' | string;
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
  sourceTimestampSec: number;
  difficulty: string;
}

export interface QuizDto {
  questions: QuizQuestionDto[];
}

export interface StudyPackResponse {
  id: string;
  lectureId: string;
  summary: SummaryDto;
  keyTerms: KeyTermDto[];
  quiz: QuizDto;
  modelName: string;
  promptVersion: string;
  createdAt: string;
}

export interface QuizAnswerFeedback {
  questionIndex: number;
  correct: boolean;
  selectedIndex: number;
  correctIndex: number;
  explanation: string;
}

export interface QuizResultResponse {
  attemptId: string;
  score: number;
  total: number;
  feedback: QuizAnswerFeedback[];
}

export interface QuizAttemptSummary {
  id: string;
  score: number;
  totalQuestions: number;
  takenAt: string;
}
