import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export const stages = { FILLING: 'Наполнение', STUDYING: 'Изучение', FINISHED: 'Завершён' };
export const roles = { OWNER: 'Владелец', MODERATOR: 'Модератор', MEMBER: 'Участник' };

export interface ExamPreview {
  title: string;
  examDate: string;
  stage: keyof typeof stages;
}

export interface Exam extends ExamPreview {
  deadline: string;
  id: number;
  description: string | null;
  inviteCode: string;
  priority: number;
  atRisk: boolean;
  examToday: boolean;
  role: keyof typeof roles;
}

export interface Member {
  userId: number;
  login: string;
  avatarObjectKey: string | null;
  role: keyof typeof roles;
  blocked: boolean;
}

export interface Card {
  id: number;
  question: string;
  answer: string | null;
  minutesToLearn: number;
  fixed: boolean;
}

export type CardInput = Pick<Card, 'question' | 'answer' | 'minutesToLearn'>;

export interface Note {
  createdAt: string;
  id: number;
  text: string;
  status: 'LOCAL' | 'PROPOSED' | 'ACCEPTED';
}

export interface ChangeRequest {
  id: number;
  cardId: number;
  authorId: number;
  originalAnswer: string | null;
  newAnswer: string;
}

@Injectable({ providedIn: 'root' })
export class ExamService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/exams';

  list() {
    return this.http.get<Exam[]>(this.url);
  }

  get(id: number) {
    return this.http.get<Exam>(`${this.url}/${id}`);
  }

  create(data: Pick<Exam, 'title' | 'examDate' | 'description'>) {
    return this.http.post<Exam>(this.url, data);
  }

  update(id: number, title: string, examDate: string) {
    return this.http.patch<Exam>(`${this.url}/${id}`, { title, examDate });
  }

  remove(id: number) {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  importQuestions(id: number, file: File) {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<number>(`${this.url}/${id}/cards/import`, data);
  }

  exportCards(id: number) {
    return this.http.get(`${this.url}/${id}/cards/export`, { responseType: 'blob' });
  }

  preview(code: string) {
    return this.http.get<ExamPreview>(`${this.url}/join/${code}`);
  }

  join(code: string) {
    return this.http.post<Exam>(`${this.url}/join/${code}`, null);
  }

  priorities(exams: Exam[]) {
    const priorities = exams.map(({ id, priority }) => ({ examId: id, priority }));
    return this.http.patch<Exam[]>(this.url + '/priority', priorities);
  }

  resetPriorities() {
    return this.http.delete<Exam[]>(this.url + '/priority');
  }

  nextStage(id: number) {
    return this.http.post<Exam>(`${this.url}/${id}/next-stage`, null);
  }

  member(id: number, userId: number, action: 'block' | 'moderator', enable: boolean) {
    const url = `${this.url}/${id}/members/${userId}/${action}`;
    return enable ? this.http.put<void>(url, null) : this.http.delete<void>(url);
  }

  leave(id: number) {
    return this.http.delete<void>(`${this.url}/${id}/members/me`);
  }

  members(id: number) {
    return this.http.get<Member[]>(`${this.url}/${id}/members`);
  }

  cards(id: number) {
    return this.http.get<Card[]>(`${this.url}/${id}/cards`);
  }

  card(id: number, cardId: number) {
    return this.http.get<Card>(`${this.url}/${id}/cards/${cardId}`);
  }

  addCard(id: number, data: CardInput) {
    return this.http.post<Card>(`${this.url}/${id}/cards`, data);
  }

  editCard(id: number, cardId: number, data: Partial<CardInput>) {
    return this.http.patch<Card>(`${this.url}/${id}/cards/${cardId}`, data);
  }

  deleteCard(id: number, cardId: number) {
    return this.http.delete<void>(`${this.url}/${id}/cards/${cardId}`);
  }

  notes(id: number, cardId: number) {
    return this.http.get<Note[]>(`${this.url}/${id}/cards/${cardId}/notes`);
  }

  addNote(id: number, cardId: number, text: string) {
    return this.http.post<Note>(`${this.url}/${id}/cards/${cardId}/notes`, { text });
  }

  deleteNote(id: number, cardId: number, noteId: number) {
    return this.http.delete<void>(`${this.url}/${id}/cards/${cardId}/notes/${noteId}`);
  }

  propose(id: number, cardId: number, data: { newAnswer: string } | { noteId: number }) {
    return this.http.post<ChangeRequest>(`${this.url}/${id}/cards/${cardId}/change-requests`, data);
  }

  requests(id: number) {
    return this.http.get<ChangeRequest[]>(`${this.url}/${id}/change-requests`);
  }

  review(id: number, requestId: number, decision: 'apply' | 'reject') {
    return this.http.post<void>(`${this.url}/${id}/change-requests/${requestId}/${decision}`, null);
  }
}
