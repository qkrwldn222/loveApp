import React, { useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../../shared/api/client';
import { dateApi, SessionView, SurveyAnswer, VoteResult } from './api';
import { Button, Card, ErrorText, Input, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, typography, useTheme, ThemeTokens } from '../../shared/theme';

/** 선택 칩 그룹 — 비공개 설문의 기본 입력 도구. */
function Chips({
  options,
  selected,
  onToggle,
  multi = false,
}: {
  options: { value: string; label: string }[];
  selected: string[];
  onToggle: (value: string) => void;
  multi?: boolean;
}) {
  const { t } = useTheme();
  const styles = make_styles(t);
  return (
    <View style={styles.chipRow}>
      {options.map((o) => {
        const active = selected.includes(o.value);
        return (
          <Pressable
            key={o.value}
            testID={`chip-${o.value}`}
            onPress={() => onToggle(o.value)}
            style={[styles.chip, active && styles.chipActive]}
          >
            <Text style={[styles.chipLabel, active && styles.chipLabelActive]}>{o.label}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const CATEGORIES = [
  { value: 'CAFE_TOUR', label: '카페 투어' },
  { value: 'FOOD_TOUR', label: '맛집 탐방' },
  { value: 'WALK_PARK', label: '공원 산책' },
  { value: 'ACTIVITY_SPORT', label: '액티비티' },
  { value: 'EXHIBITION', label: '전시·미술관' },
  { value: 'MOVIE_NIGHT', label: '영화관' },
  { value: 'HOME_COOK', label: '홈쿡' },
  { value: 'CITY_HOT', label: '핫플 구경' },
];

function toMessage(e: unknown): string {
  return e instanceof ApiError ? e.message : '요청에 실패했어요.';
}

/** 새 데이트 세션 만들기 (스펙 화면 10). */
function CreateSessionForm({ onDone }: { onDone: () => void }) {
  const { t } = useTheme();
  const styles = make_styles(t);
  const [date, setDate] = useState(new Date(Date.now() + 3 * 86400_000).toISOString().slice(0, 10));
  const [timeSlot, setTimeSlot] = useState('AFTERNOON');
  const [location, setLocation] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const create = async () => {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
      setError('날짜를 YYYY-MM-DD로 입력해주세요.');
      return;
    }
    setLoading(true);
    setError(null);
    try {
      await dateApi.createSession(date, timeSlot, location.trim() || undefined);
      onDone();
    } catch (e) {
      setError(toMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card>
      <Title>다음 데이트 정하기</Title>
      <Muted>날짜만 정하면, 서로의 답을 보지 않고 각자 취향을 알려주는 방식이에요.</Muted>
      <Input testID="sessionDate" value={date} onChangeText={setDate} placeholder="YYYY-MM-DD" />
      <Input
        testID="sessionLocation"
        value={location}
        onChangeText={setLocation}
        placeholder="어느 동네에서 만나요? (예: 성수동)"
      />
      <Chips
        options={[
          { value: 'MORNING', label: '오전' },
          { value: 'AFTERNOON', label: '오후' },
          { value: 'EVENING', label: '저녁' },
        ]}
        selected={[timeSlot]}
        onToggle={setTimeSlot}
      />
      <ErrorText message={error} />
      <Button testID="createSession" label="데이트 시작하기" onPress={create} loading={loading} />
    </Card>
  );
}

/** 비공개 설문 (스펙 화면 11). 상대에게 보이지 않는다. */
function SurveyForm({ session, onDone }: { session: SessionView; onDone: () => void }) {
  const { t } = useTheme();
  const styles = make_styles(t);
  const [budget, setBudget] = useState('MID');
  const [energy, setEnergy] = useState('MID');
  const [mood, setMood] = useState('CALM');
  const [preferFamiliar, setPreferFamiliar] = useState('ANY');
  const [travel, setTravel] = useState('60');
  const [hours, setHours] = useState('4');
  const [categories, setCategories] = useState<string[]>([]);
  const [avoid, setAvoid] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const toggleIn = (list: string[], set: (v: string[]) => void, max?: number) => (v: string) => {
    if (list.includes(v)) set(list.filter((x) => x !== v));
    else if (!max || list.length < max) set([...list, v]);
  };

  const submit = async () => {
    setLoading(true);
    setError(null);
    try {
      const answer: SurveyAnswer = {
        budget,
        transport: 'PUBLIC',
        maxTravelMinutes: parseInt(travel, 10) || 60,
        durationHours: parseInt(hours, 10) || 4,
        energy,
        mood,
        categories,
        preferFamiliar,
        avoid,
      };
      await dateApi.saveSurvey(session.sessionId, answer);
      await dateApi.submitSurvey(session.sessionId);
      onDone();
    } catch (e) {
      setError(toMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card>
      <Title>이번 데이트 설문</Title>
      <Muted>내 답은 상대에게 공개되지 않아요. 결과만 함께 봐요.</Muted>

      <Muted>예산</Muted>
      <Chips options={[{ value: 'LOW', label: '가볍게' }, { value: 'MID', label: '보통' }, { value: 'HIGH', label: '아낌없이' }]} selected={[budget]} onToggle={setBudget} />
      <Muted>오늘의 에너지</Muted>
      <Chips options={[{ value: 'LOW', label: '차분히' }, { value: 'MID', label: '보통' }, { value: 'HIGH', label: '팔팔해요' }]} selected={[energy]} onToggle={setEnergy} />
      <Muted>원하는 분위기</Muted>
      <Chips options={[{ value: 'CALM', label: '잔잔한' }, { value: 'ACTIVE', label: '활동적인' }, { value: 'ROMANTIC', label: '로맨틱한' }]} selected={[mood]} onToggle={setMood} />
      <Muted>익숙한 것 vs 새로운 것</Muted>
      <Chips options={[{ value: 'FAMILIAR', label: '익숙한 게 좋아' }, { value: 'ANY', label: '둘 다 좋아' }, { value: 'NEW', label: '새로운 게 좋아' }]} selected={[preferFamiliar]} onToggle={setPreferFamiliar} />
      <Muted>관심 카테고리 (최대 3개)</Muted>
      <Chips options={CATEGORIES} selected={categories} onToggle={toggleIn(categories, setCategories, 3)} multi />
      <Muted>피하고 싶은 것</Muted>
      <Chips options={CATEGORIES} selected={avoid} onToggle={toggleIn(avoid, setAvoid)} multi />

      <View style={styles.inlineRow}>
        <View style={{ flex: 1 }}>
          <Muted>최대 이동(분)</Muted>
          <Input testID="travelMinutes" value={travel} onChangeText={setTravel} keyboardType="number-pad" />
        </View>
        <View style={{ flex: 1 }}>
          <Muted>가능한 시간</Muted>
          <Input testID="durationHours" value={hours} onChangeText={setHours} keyboardType="number-pad" />
        </View>
      </View>

      <ErrorText message={error} />
      <Button testID="submitSurvey" label="설문 제출하기" onPress={submit} loading={loading} />
    </Card>
  );
}

/** 추천 결과와 비공개 투표 (스펙 화면 13·14). */
function VoteSection({ session, onChanged }: { session: SessionView; onChanged: () => void }) {
  const { t } = useTheme();
  const styles = make_styles(t);
  const { data: recs, refetch } = useQuery({
    queryKey: ['recommendations', session.sessionId],
    queryFn: () => dateApi.recommendations(session.sessionId),
  });
  const [result, setResult] = useState<VoteResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  const act = async (fn: () => Promise<VoteResult>) => {
    setError(null);
    try {
      const r = await fn();
      setResult(r);
      if (r.outcome === 'MATCHED') onChanged();
      else await refetch();
    } catch (e) {
      setError(toMessage(e));
    }
  };

  if (!recs) return <Muted>추천을 불러오는 중...</Muted>;

  const voted = recs.myVote != null;

  return (
    <View style={{ gap: spacing.md }}>
      <Title>오늘의 추천</Title>
      {recs.candidates.map((c) => (
        <Card key={c.pickType} style={recs.myVote === c.pickType ? styles.pickedCard : undefined}>
          <Text style={styles.pickBadge}>
            {c.pickType === 'SAFE' ? '안정픽' : c.pickType === 'NOVEL' ? '새로운픽' : '절충안'}
          </Text>
          <Text style={styles.candidateTitle}>{c.title}</Text>
          <Muted>{c.description}</Muted>
          {c.reasons.map((r, i) => (
            <Muted key={i}>· {r}</Muted>
          ))}
          <Muted>
            예산 {c.constraints.budget} · 이동 {c.constraints.maxTravelMinutes}분 이내 ·{' '}
            {c.constraints.durationHours}시간
          </Muted>
          {c.stops.length > 0 && (
            <View style={{ gap: 4, marginTop: 4 }}>
              <Muted>이런 곳 어때요?</Muted>
              {c.stops.map((s, i) => (
                <Text key={i} style={[{ fontSize: 14, lineHeight: 20 }, { color: t.textPrimary }]}>
                  📍 {s.name}
                  {s.visitedBefore ? ' 💗 우리가 갔던 곳' : ''}
                  {s.categoryLabel ? `  · ${s.categoryLabel}` : ''}
                </Text>
              ))}
            </View>
          )}
          <Button
            testID={`vote-${c.pickType}`}
            label={recs.myVote === c.pickType ? '선택함 ✓' : '이걸로 할래요'}
            onPress={() => act(() => dateApi.vote(session.sessionId, c.pickType))}
          />
        </Card>
      ))}
      <Button
        testID="vote-EITHER"
        label={recs.myVote === 'EITHER' ? '둘 다 괜찮음 ✓' : '둘 다 괜찮아요'}
        onPress={() => act(() => dateApi.vote(session.sessionId, 'EITHER'))}
        variant="ghost"
      />
      {session.rerollCount < 1 && (
        <Button
          testID="reroll"
          label="다시 추천받기 (1회)"
          onPress={() => act(() => dateApi.reroll(session.sessionId))}
          variant="ghost"
        />
      )}
      {voted && result?.outcome === 'WAITING_PARTNER' && (
        <Muted>상대의 선택을 기다리고 있어요. 서로의 선택은 공개되지 않아요.</Muted>
      )}
      {result?.outcome === 'COMPROMISE_PROPOSED' && (
        <Muted>두 분의 선택이 달라서, 조건에 맞는 절충안을 새로 준비했어요.</Muted>
      )}
      <ErrorText message={error} />
    </View>
  );
}

/** 확정된 계획 + 비공개 피드백 (스펙 화면 15·16). */
function PlanSection({ planId, onChanged }: { planId: number; onChanged: () => void }) {
  const { t } = useTheme();
  const styles = make_styles(t);
  const { data: plan, refetch } = useQuery({
    queryKey: ['plan', planId],
    queryFn: () => dateApi.plan(planId),
  });
  const [error, setError] = useState<string | null>(null);

  if (!plan) return <Muted>불러오는 중...</Muted>;

  const sendFeedback = async (fitScore: string) => {
    setError(null);
    try {
      await dateApi.feedback(planId, fitScore, []);
      await refetch();
      onChanged();
    } catch (e) {
      setError(toMessage(e));
    }
  };

  return (
    <View style={{ gap: spacing.md }}>
      <Card>
        <Text style={styles.pickBadge}>데이트 확정 · {plan.scheduledFor}</Text>
        <Text style={styles.candidateTitle}>{plan.selected.title}</Text>
        <Muted>{plan.selected.description}</Muted>
        {plan.selected.reasons.map((r, i) => (
          <Muted key={i}>· {r}</Muted>
        ))}
      </Card>
      {!plan.myFeedbackSubmitted ? (
        <Card>
          <Muted>이번 추천 스타일, 내 취향에 맞았나요? 답변은 상대에게 공개되지 않아요.</Muted>
          <View style={styles.chipRow}>
            {[
              { v: 'PERFECT', l: '딱 내 취향' },
              { v: 'GOOD', l: '꽤 잘 맞았어' },
              { v: 'NEUTRAL', l: '보통이야' },
              { v: 'NOT_FOR_ME', l: '내 취향은 아니야' },
            ].map((o) => (
              <Pressable key={o.v} testID={`fb-${o.v}`} onPress={() => sendFeedback(o.v)} style={styles.chip}>
                <Text style={styles.chipLabel}>{o.l}</Text>
              </Pressable>
            ))}
          </View>
          <ErrorText message={error} />
        </Card>
      ) : (
        <Muted>피드백 감사해요! 다음 추천에 반영할게요.</Muted>
      )}
    </View>
  );
}

/** Date 탭 — 세션 상태에 따라 단계를 렌더링한다. */
/** Our Date DNA — 둘 다 좋아하는 것만 긍정 문구로. 점수·개인 취향은 노출하지 않는다. */
function OurDnaCard() {
  const { t } = useTheme();
  const { data } = useQuery({ queryKey: ['ourDna'], queryFn: dateApi.ourDna });
  if (!data?.loveTogether?.length && !data?.tryNext?.length) return null;
  return (
    <Card testID="ourDna">
      <Muted>우리 커플 DNA 💞 · 함께할수록 더 정확해져요</Muted>
      {data.loveTogether.length > 0 && (
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm }}>
          {data.loveTogether.map((item) => (
            <View
              key={item.category}
              style={{
                backgroundColor: t.accentSoft,
                borderRadius: radius.pill,
                paddingVertical: 6,
                paddingHorizontal: 12,
              }}
            >
              <Text style={[typography.caption, { color: t.textPrimary, fontWeight: '600' }]}>{item.title}</Text>
            </View>
          ))}
        </View>
      )}
      {data.tryNext.length > 0 && (
        <Muted>다음엔 이런 것도 🌱 {data.tryNext.map((i) => i.title).join(' · ')}</Muted>
      )}
    </Card>
  );
}

export function DateScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const queryClient = useQueryClient();
  const {
    data: session,
    error,
    refetch,
  } = useQuery({
    queryKey: ['activeSession'],
    queryFn: dateApi.activeSession,
    retry: false,
  });

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ['activeSession'] });
    refetch();
  };

  const noActive = error instanceof ApiError && error.status === 404;

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <OurDnaCard />
        {noActive ? (
          <CreateSessionForm onDone={refresh} />
        ) : !session ? (
          <Muted>불러오는 중...</Muted>
        ) : session.status === 'WAITING_SURVEYS' && !session.mySurveySubmitted ? (
          <SurveyForm session={session} onDone={refresh} />
        ) : session.status === 'WAITING_SURVEYS' ? (
          <Card>
            <Title>응답 대기 중</Title>
            <Muted>상대의 설문을 기다리고 있어요. 문항별 답변은 서로에게 공개되지 않아요.</Muted>
            <Button label="새로고침" onPress={refresh} variant="ghost" />
          </Card>
        ) : session.status === 'READY_TO_VOTE' ? (
          <VoteSection session={session} onChanged={refresh} />
        ) : session.status === 'PLANNED' && session.planId ? (
          <PlanSection planId={session.planId} onChanged={refresh} />
        ) : session.status === 'RECOMMENDATION_FAILED' ? (
          <Card>
            <Muted>추천 생성에 실패했어요. 조건을 조금 바꿔 다시 시도해주세요.</Muted>
          </Card>
        ) : (
          <Muted>진행 중인 데이트가 없어요.</Muted>
        )}
      </ScrollView>
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  chipRow: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm },
  chip: {
    borderWidth: 1,
    borderColor: t.border,
    borderRadius: radius.lg,
    paddingVertical: 8,
    paddingHorizontal: 14,
    backgroundColor: t.surface,
  },
  chipActive: { backgroundColor: t.primary, borderColor: t.primary },
  chipLabel: { color: t.textPrimary, fontSize: 14 },
  chipLabelActive: { color: '#fff', fontWeight: '600' },
  inlineRow: { flexDirection: 'row', gap: spacing.md },
  pickBadge: { color: t.primary, fontWeight: '700', fontSize: 13 },
  candidateTitle: { fontSize: 19, fontWeight: '700', color: t.textPrimary },
  pickedCard: { borderColor: t.primary, borderWidth: 2 },
});
