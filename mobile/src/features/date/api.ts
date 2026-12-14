import { api } from '../../shared/api/client';

export interface SessionView {
  sessionId: number;
  status: string;
  scheduledFor: string;
  timeSlot: string;
  rerollCount: number;
  mySurveySubmitted: boolean;
  myVote: string | null;
  planId: number | null;
}

export interface SurveyAnswer {
  budget: string;
  transport: string;
  maxTravelMinutes: number;
  durationHours: number;
  energy: string;
  mood: string;
  categories: string[];
  preferFamiliar: string;
  avoid: string[];
}

export interface StopView {
  name: string;
  address: string;
  lat: number | null;
  lng: number | null;
  categoryLabel: string | null;
  visitedBefore: boolean;
}

export interface CandidateView {
  pickType: string;
  category: string;
  title: string;
  description: string;
  reasons: string[];
  constraints: { budget?: string; maxTravelMinutes?: number; durationHours?: number };
  stops: StopView[];
}

export interface RecommendationsView {
  runVersion: number;
  candidates: CandidateView[];
  myVote: string | null;
}

export interface VoteResult {
  outcome: string;
  planId: number | null;
  newRunVersion: number | null;
}

export interface PlanView {
  planId: number;
  status: string;
  scheduledFor: string;
  selected: CandidateView;
  myFeedbackSubmitted: boolean;
}

export interface TodayQuestion {
  instanceId: number;
  type: string;
  prompt: string;
  answerSchema: string;
  myAnswered: boolean;
  /** RELATIONSHIP 전용: 둘 다 답하면 서로 공개 (스펙 4.2 v1.2.1) */
  bothAnswered: boolean;
  myAnswerText: string | null;
  partnerAnswerText: string | null;
}

const BASE = '/api/v1/couples/current';

export const dateApi = {
  activeSession: () => api.get<SessionView>(`${BASE}/date-sessions/active`),
  createSession: (scheduledFor: string, timeSlot: string, locationContext?: string) =>
    api.post<{ sessionId: number }>(`${BASE}/date-sessions`, { scheduledFor, timeSlot, locationContext }),
  saveSurvey: (sessionId: number, answer: SurveyAnswer) =>
    api.put<SessionView>(`${BASE}/date-sessions/${sessionId}/my-survey`, answer),
  submitSurvey: (sessionId: number) =>
    api.post<SessionView>(`${BASE}/date-sessions/${sessionId}/submit`),
  recommendations: (sessionId: number) =>
    api.get<RecommendationsView>(`${BASE}/date-sessions/${sessionId}/recommendations`),
  vote: (sessionId: number, voteType: string) =>
    api.put<VoteResult>(`${BASE}/date-sessions/${sessionId}/my-vote`, { voteType }),
  reroll: (sessionId: number, reasonTag?: string) =>
    api.post<VoteResult>(`${BASE}/date-sessions/${sessionId}/reroll`, { reasonTag }),
  plan: (planId: number) => api.get<PlanView>(`${BASE}/date-plans/${planId}`),
  feedback: (planId: number, fitScore: string, adjustmentTags: string[]) =>
    api.put<void>(`${BASE}/date-plans/${planId}/my-feedback`, { fitScore, adjustmentTags }),
  ourDna: () =>
    api.get<{ loveTogether: { category: string; title: string }[]; tryNext: { category: string; title: string }[] }>(
      `${BASE}/date-dna`,
    ),
  todayQuestion: () => api.get<TodayQuestion>(`${BASE}/questions/today`),
  answerQuestion: (instanceId: number, value: number) =>
    api.put<void>(`${BASE}/questions/${instanceId}/my-answer`, { value }),
  answerQuestionText: (instanceId: number, text: string) =>
    api.put<void>(`${BASE}/questions/${instanceId}/my-answer`, { text }),
};
