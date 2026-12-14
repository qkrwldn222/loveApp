import React, { useMemo, useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { calendarApi, CalendarItem, expenseApi } from '../couple-home/api';
import { Button, Card, ErrorText, Input, Muted, Screen, SectionTitle } from '../../shared/components';
import { radius, spacing, typography, useTheme } from '../../shared/theme';

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'];

function ym(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

/** 캘린더: 약속을 남기고, 다녀온 약속은 추억으로 이어진다. */
/** 데이트 가계부 — 커플 공동 장부. 반반 정산은 참고용 제안일 뿐 강요하지 않는다. */
function ExpenseCard({ month }: { month: string }) {
  const { t } = useTheme();
  const queryClient = useQueryClient();
  const { data } = useQuery({
    queryKey: ['expenses', month],
    queryFn: () => expenseApi.month(month),
  });
  const [adding, setAdding] = useState(false);
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [payer, setPayer] = useState<'ME' | 'PARTNER'>('ME');
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    const amt = parseInt(amount.replace(/[^0-9]/g, ''), 10);
    if (!title.trim() || !amt || busy) return;
    setBusy(true);
    try {
      await expenseApi.add({ title: title.trim(), amount: amt, payerRole: payer });
      setTitle('');
      setAmount('');
      setAdding(false);
      await queryClient.invalidateQueries({ queryKey: ['expenses', month] });
    } finally {
      setBusy(false);
    }
  };

  const won = (n: number) => n.toLocaleString('ko-KR') + '원';

  return (
    <Card testID="expenseCard">
      <SectionTitle>💸 이번 달 데이트 가계부</SectionTitle>
      {data && data.total > 0 ? (
        <>
          <Text style={[typography.body, { color: t.textPrimary, fontWeight: '700' }]}>
            합계 {won(data.total)}
          </Text>
          <Muted>
            나 {won(data.myPaid)} · 상대 {won(data.partnerPaid)}
            {data.settlement ? ` · ${data.settlement}` : ''}
          </Muted>
          {data.items.slice(0, 5).map((e) => (
            <View key={e.expenseId} style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
              <Muted>
                {e.spentOn.slice(5).replace('-', '/')} {e.title} {e.paidByMe ? '· 내가 냄' : ''}
              </Muted>
              <Muted>{won(e.amount)}</Muted>
            </View>
          ))}
        </>
      ) : (
        <Muted>아직 기록이 없어요. 데이트 지출을 남기면 반반 정산까지 계산해드려요.</Muted>
      )}
      {!adding ? (
        <Button testID="addExpense" label="+ 지출 추가" onPress={() => setAdding(true)} variant="ghost" />
      ) : (
        <View style={{ gap: spacing.sm }}>
          <Input testID="expenseTitle" placeholder="무엇에 썼나요? (예: 저녁)" value={title} onChangeText={setTitle} />
          <Input
            testID="expenseAmount"
            placeholder="금액 (원)"
            value={amount}
            onChangeText={setAmount}
            keyboardType="number-pad"
          />
          <View style={{ flexDirection: 'row', gap: spacing.sm }}>
            {(['ME', 'PARTNER'] as const).map((role) => (
              <Pressable
                key={role}
                testID={`payer-${role}`}
                onPress={() => setPayer(role)}
                style={{
                  borderWidth: 1,
                  borderColor: payer === role ? t.primary : t.border,
                  backgroundColor: payer === role ? t.primary : 'transparent',
                  borderRadius: radius.pill,
                  paddingVertical: 6,
                  paddingHorizontal: 14,
                }}
              >
                <Text
                  style={[
                    typography.caption,
                    { color: payer === role ? t.onPrimary : t.textSecondary, fontWeight: '600' },
                  ]}
                >
                  {role === 'ME' ? '내가 냈어요' : '상대가 냈어요'}
                </Text>
              </Pressable>
            ))}
          </View>
          <Button testID="saveExpense" label="기록하기" onPress={submit} loading={busy} />
          <Button label="취소" onPress={() => setAdding(false)} variant="ghost" />
        </View>
      )}
    </Card>
  );
}

export function CalendarScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const queryClient = useQueryClient();

  const [cursor, setCursor] = useState(() => new Date());
  const [selected, setSelected] = useState<string | null>(null);
  const [adding, setAdding] = useState(false);
  const [title, setTitle] = useState('');
  const [memo, setMemo] = useState('');
  const [error, setError] = useState<string | null>(null);

  const month = ym(cursor);
  const { data, refetch } = useQuery({
    queryKey: ['calendar', month],
    queryFn: () => calendarApi.month(month),
  });

  const itemsByDate = useMemo(() => {
    const map = new Map<string, CalendarItem[]>();
    (data?.items ?? []).forEach((i) => {
      const list = map.get(i.date) ?? [];
      list.push(i);
      map.set(i.date, list);
    });
    return map;
  }, [data]);

  // 달력 그리드 (앞쪽 빈 칸 포함)
  const cells = useMemo(() => {
    const first = new Date(cursor.getFullYear(), cursor.getMonth(), 1);
    const daysInMonth = new Date(cursor.getFullYear(), cursor.getMonth() + 1, 0).getDate();
    const blanks = Array.from({ length: first.getDay() }, () => null);
    const days = Array.from({ length: daysInMonth }, (_, i) => i + 1);
    return [...blanks, ...days];
  }, [cursor]);

  const todayStr = new Date().toISOString().slice(0, 10);
  const dateStr = (day: number) => `${month}-${String(day).padStart(2, '0')}`;

  const moveMonth = (delta: number) => {
    setCursor(new Date(cursor.getFullYear(), cursor.getMonth() + delta, 1));
    setSelected(null);
    setAdding(false);
  };

  const addEvent = async () => {
    if (!title.trim() || !selected) {
      setError('약속 이름을 입력해주세요.');
      return;
    }
    setError(null);
    try {
      await calendarApi.create({ title: title.trim(), eventOn: selected, memo: memo.trim() || undefined });
      setTitle('');
      setMemo('');
      setAdding(false);
      await queryClient.invalidateQueries({ queryKey: ['calendar', month] });
      await queryClient.invalidateQueries({ queryKey: ['glance'] });
      refetch();
    } catch {
      setError('약속 저장에 실패했어요.');
    }
  };

  const selectedItems = selected ? (itemsByDate.get(selected) ?? []) : [];

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.lg }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        {/* 월 이동 */}
        <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
          <Pressable testID="prevMonth" onPress={() => moveMonth(-1)} style={{ padding: spacing.sm }}>
            <Text style={[typography.section, { color: t.primary }]}>‹</Text>
          </Pressable>
          <SectionTitle>
            {cursor.getFullYear()}년 {cursor.getMonth() + 1}월
          </SectionTitle>
          <Pressable testID="nextMonth" onPress={() => moveMonth(1)} style={{ padding: spacing.sm }}>
            <Text style={[typography.section, { color: t.primary }]}>›</Text>
          </Pressable>
        </View>

        {/* 요일 + 그리드 */}
        <Card style={{ padding: spacing.sm }}>
          <View style={{ flexDirection: 'row' }}>
            {WEEKDAYS.map((w, i) => (
              <Text
                key={w}
                style={[
                  typography.caption,
                  {
                    flex: 1,
                    textAlign: 'center',
                    color: i === 0 ? t.danger : t.textSecondary,
                    fontWeight: '600',
                  },
                ]}
              >
                {w}
              </Text>
            ))}
          </View>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap' }}>
            {cells.map((day, idx) => {
              if (day === null) return <View key={`b${idx}`} style={{ width: `${100 / 7}%`, height: 48 }} />;
              const d = dateStr(day);
              const has = itemsByDate.has(d);
              const isToday = d === todayStr;
              const isSelected = d === selected;
              return (
                <Pressable
                  key={d}
                  testID={`day-${day}`}
                  onPress={() => {
                    setSelected(d);
                    setAdding(false);
                  }}
                  style={{
                    width: `${100 / 7}%`,
                    height: 48,
                    alignItems: 'center',
                    justifyContent: 'center',
                  }}
                >
                  <View
                    style={{
                      width: 36,
                      height: 36,
                      borderRadius: 18,
                      alignItems: 'center',
                      justifyContent: 'center',
                      backgroundColor: isSelected ? t.primary : isToday ? t.accentSoft : 'transparent',
                    }}
                  >
                    <Text
                      style={[
                        typography.caption,
                        {
                          color: isSelected ? t.onPrimary : t.textPrimary,
                          fontWeight: isToday || isSelected ? '700' : '400',
                        },
                      ]}
                    >
                      {day}
                    </Text>
                  </View>
                  {has ? (
                    <View
                      style={{
                        width: 5,
                        height: 5,
                        borderRadius: 3,
                        backgroundColor: isSelected ? t.onPrimary : t.primary,
                        marginTop: -6,
                      }}
                    />
                  ) : null}
                </Pressable>
              );
            })}
          </View>
        </Card>

        {/* 선택한 날짜의 일정 */}
        {selected && (
          <Card>
            <Muted>{selected.slice(5).replace('-', '월 ')}일</Muted>
            {selectedItems.length === 0 && <Muted>아직 약속이 없어요.</Muted>}
            {selectedItems.map((item, i) => (
              <View key={i} style={{ gap: 4 }}>
                <Text style={[typography.body, { color: t.textPrimary, fontWeight: '600' }]}>
                  {item.type === 'EVENT' ? `📌 ${item.title}` : item.title}
                </Text>
                {item.memo ? <Muted>{item.memo}</Muted> : null}
                {item.type === 'EVENT' && item.status === 'PLANNED' && item.date < todayStr && (
                  <Button
                    testID={`recordEvent-${item.eventId}`}
                    label="✏️ 이 날의 추억 남기기"
                    onPress={() =>
                      navigation.navigate('MemoryCreate', {
                        eventId: item.eventId,
                        title: item.title,
                        occurredOn: item.date,
                      })
                    }
                    variant="ghost"
                  />
                )}
                {item.type === 'EVENT' && item.memoryId && (
                  <Pressable onPress={() => navigation.navigate('MemoryDetail', { memoryId: item.memoryId })}>
                    <Text style={[typography.caption, { color: t.primary }]}>📖 추억 보러 가기 →</Text>
                  </Pressable>
                )}
              </View>
            ))}

            {!adding ? (
              <Button testID="addEvent" label="+ 약속 추가" onPress={() => setAdding(true)} variant="ghost" />
            ) : (
              <View style={{ gap: spacing.sm }}>
                <Input testID="eventTitle" placeholder="어떤 약속인가요? (예: 성수동 데이트)" value={title} onChangeText={setTitle} />
                <Input testID="eventMemo" placeholder="메모 (선택)" value={memo} onChangeText={setMemo} />
                <ErrorText message={error} />
                <Button testID="saveEvent" label="약속 저장" onPress={addEvent} />
              </View>
            )}
          </Card>
        )}

        {!selected && <Muted>날짜를 눌러 약속을 확인하거나 추가해보세요.</Muted>}
        <ExpenseCard month={month} />
      </ScrollView>
    </Screen>
  );
}
