import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Card, ExamPreview } from './exam.service';

export interface StudyDay {
  examEvents: { examId: number; title: string }[];
  exams: {
    examId: number;
    title: string;
    newCards: number;
    reviewCards: number;
    minutes: number;
    started: boolean;
    done: boolean;
  }[];
  day: string;
  status: 'PLANNED' | 'DONE' | 'MISSED' | 'DAY_OFF';
  newCards: number;
  reviewCards: number;
  minutes: number;
}

export interface Session {
  day: string;
  newCards: number;
  reviewCards: number;
  totalSteps: number;
  stepId: number | null;
  stepNumber: number | null;
  phase: 'LEARN' | 'REVIEW' | 'MIXED' | null;
  card: Card | null;
  learningCards: Card[];
  done: boolean;
}

export interface ExamStats extends ExamPreview {
  examId: number;
  totalCards: number;
  familiarCards: number;
  newCards: number;
  progressPercent: number;
  readinessPercent: number;
  atRisk: boolean;
}

export interface Progress {
  coef: number;
  nextReview: string | null;
}

export interface CardStats extends Progress {
  cardId: number;
  question: string;
  answerCount: number;
  averageGrade: number | null;
}

export interface Answer {
  id: number;
  answeredAt: string;
  grade: number;
}

@Injectable({ providedIn: 'root' })
export class StudyService {
  private readonly http = inject(HttpClient);

  calendar(month: string) {
    return this.http.get<StudyDay[]>('/api/calendar', { params: { month } });
  }

  dayOff(day: string, off: boolean) {
    const url = `/api/calendar/${day}/day-off`;
    return off ? this.http.put<StudyDay[]>(url, null) : this.http.delete<StudyDay[]>(url);
  }

  stats(examId: number | null) {
    return this.http.get<ExamStats[]>(
      '/api/exams/stats',
      examId === null ? {} : { params: { examId } },
    );
  }

  cardStats(id: number) {
    return this.http.get<CardStats[]>(`/api/exams/${id}/cards/stats`);
  }

  progress(id: number, cardId: number) {
    return this.http.get<Progress>(`/api/exams/${id}/cards/${cardId}/progress`);
  }

  answers(id: number, cardId: number) {
    return this.http.get<Answer[]>(`/api/exams/${id}/cards/${cardId}/answers`);
  }

  grade(id: number, cardId: number, grade: number) {
    return this.http.post<Answer>(`/api/exams/${id}/cards/${cardId}/answers`, { grade });
  }

  session(id: number) {
    return this.http.get<Session>(`/api/exams/${id}/session`);
  }

  start(id: number) {
    return this.http.post<Session>(`/api/exams/${id}/session`, null);
  }

  advance(id: number, stepId: number, grade?: number) {
    const url = `/api/exams/${id}/session/${stepId}`;
    return grade === undefined
      ? this.http.post<Session>(url + '/learn', null)
      : this.http.post<Session>(url + '/answer', { grade });
  }
}
