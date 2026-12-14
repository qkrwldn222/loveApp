import React, { useEffect } from 'react';
import { ActivityIndicator, Platform, Text, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import * as Linking from 'expo-linking';
import { NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useSession } from './src/shared/state/session';
import { DevLoginScreen } from './src/features/auth/DevLoginScreen';
import { ConnectionGateScreen } from './src/features/connection/ConnectionGateScreen';
import { HomeScreen } from './src/features/couple-home/HomeScreen';
import { MemoryListScreen } from './src/features/memories/MemoryListScreen';
import { MemoryCreateScreen } from './src/features/memories/MemoryCreateScreen';
import { MemoryDetailScreen } from './src/features/memories/MemoryDetailScreen';
import { MapListScreen } from './src/features/map/MapListScreen';
import { FilmPlayerScreen } from './src/features/films/FilmPlayerScreen';
import { StoryScreen } from './src/features/story/StoryScreen';
import { DateScreen } from './src/features/date/DateScreen';
import { DisconnectScreen } from './src/features/archive/DisconnectScreen';
import { ArchiveScreen } from './src/features/archive/ArchiveScreen';
import { PaywallScreen } from './src/features/billing/PaywallScreen';
import { ThemeScreen } from './src/features/settings/ThemeScreen';
import { MyScreen } from './src/features/settings/MyScreen';
import { CalendarScreen } from './src/features/calendar/CalendarScreen';
import { ProfileViewScreen } from './src/features/couple-home/ProfileViewScreen';
import { ThemeProvider, useTheme } from './src/shared/theme';

const queryClient = new QueryClient({
  defaultOptions: { queries: { retry: 1, staleTime: 30_000 } },
});

const Stack = createNativeStackNavigator();
const Tab = createBottomTabNavigator();

const TAB_ICONS: Record<string, string> = { Home: '🏠', Calendar: '📅', Date: '💘', Memory: '📷', My: '⚙️' };

function CoupleTabs() {
  const { t } = useTheme();
  return (
    <Tab.Navigator
      screenOptions={({ route }) => ({
        headerShown: false,
        tabBarActiveTintColor: t.primary,
        tabBarInactiveTintColor: t.textSecondary,
        tabBarStyle: { backgroundColor: t.surface, borderTopColor: t.border },
        tabBarIcon: () => <Text>{TAB_ICONS[route.name]}</Text>,
      })}
    >
      <Tab.Screen name="Home" component={HomeScreen} options={{ title: '홈' }} />
      <Tab.Screen name="Calendar" component={CalendarScreen} options={{ title: '캘린더' }} />
      <Tab.Screen name="Date" component={DateScreen} options={{ title: '데이트' }} />
      <Tab.Screen name="Memory" component={MemoryListScreen} options={{ title: '추억' }} />
      <Tab.Screen name="My" component={MyScreen} options={{ title: 'My' }} />
    </Tab.Navigator>
  );
}

function Root() {
  const { hydrated, me, hydrate, setPendingInvite } = useSession();
  const { t, syncFromServer } = useTheme();
  const url = Linking.useURL();

  useEffect(() => {
    hydrate();
  }, [hydrate]);

  // 로그인 상태가 확정되면 서버 테마 설정을 동기화한다 (스펙 36장)
  useEffect(() => {
    if (me) syncFromServer();
  }, [me, syncFromServer]);

  // 딥링크 /invite/{token} → 로그인/연결 화면에서 수락 (스펙 3.4)
  useEffect(() => {
    if (!url) return;
    const { path } = Linking.parse(url);
    const match = path?.match(/^invite\/(.+)$/);
    if (match) setPendingInvite(match[1]);
  }, [url, setPendingInvite]);

  if (!hydrated) {
    return (
      <View style={{ flex: 1, justifyContent: 'center', backgroundColor: t.background }}>
        <ActivityIndicator color={t.primary} size="large" />
      </View>
    );
  }

  // 세션 상태에 따른 3단 분기: 미로그인 → 미연결 → 커플 탭
  return (
    <Stack.Navigator screenOptions={{ headerShown: false }}>
      {!me ? (
        <Stack.Screen name="DevLogin" component={DevLoginScreen} />
      ) : !me.hasActiveCouple ? (
        <>
          <Stack.Screen name="ConnectionGate" component={ConnectionGateScreen} />
          <Stack.Screen name="Archive" component={ArchiveScreen} />
        </>
      ) : (
        <>
          <Stack.Screen name="Tabs" component={CoupleTabs} />
          <Stack.Screen
            name="MemoryCreate"
            component={MemoryCreateScreen}
            options={{ presentation: 'modal' }}
          />
          <Stack.Screen name="MemoryDetail" component={MemoryDetailScreen} />
          <Stack.Screen name="Story" component={StoryScreen} />
          <Stack.Screen name="MapList" component={MapListScreen} />
          <Stack.Screen
            name="FilmPlayer"
            component={FilmPlayerScreen}
            options={{ presentation: 'fullScreenModal' }}
          />
          <Stack.Screen name="Paywall" component={PaywallScreen} options={{ presentation: 'modal' }} />
          <Stack.Screen name="ThemeSettings" component={ThemeScreen} options={{ presentation: 'modal' }} />
          <Stack.Screen name="ProfileView" component={ProfileViewScreen} options={{ presentation: 'modal' }} />
          <Stack.Screen name="Disconnect" component={DisconnectScreen} />
          <Stack.Screen name="Archive" component={ArchiveScreen} />
        </>
      )}
    </Stack.Navigator>
  );
}

function ThemedApp() {
  const { t } = useTheme();
  const app = (
    <NavigationContainer>
      <Root />
      <StatusBar style={t.isDark ? 'light' : 'dark'} />
    </NavigationContainer>
  );
  // 웹(크롬 검증)에서만: 폰 프레임(최대 480px)으로 감싸 탭바·헤더·콘텐츠 폭을 일치시킨다.
  // 실제 앱에서는 뷰포트가 곧 화면이라 이 래퍼가 필요 없다.
  if (Platform.OS === 'web') {
    return (
      <View style={{ flex: 1, alignItems: 'center', backgroundColor: '#111' }}>
        <View style={{ flex: 1, width: '100%', maxWidth: 480 }}>{app}</View>
      </View>
    );
  }
  return app;
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider>
        <ThemedApp />
      </ThemeProvider>
    </QueryClientProvider>
  );
}
