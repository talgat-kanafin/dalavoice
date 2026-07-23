import { useEffect }  from 'react';
import { Stack }      from 'expo-router';
import { StatusBar }  from 'expo-status-bar';
import { GestureHandlerRootView } from 'react-native-gesture-handler';
import { useAppStore }            from '../src/store/useAppStore';
import { initRevenueCat, checkProStatus } from '../src/services/purchases';
import { Colors }                 from '../src/theme';

export default function RootLayout() {
  const user           = useAppStore((s) => s.user);
  const onboardingDone = useAppStore((s) => s.onboardingDone);
  const setIsPro       = useAppStore((s) => s.setIsPro);

  // При старте: если пользователь уже авторизован — обновляем статус подписки
  useEffect(() => {
    if (user?.appleUserId) {
      initRevenueCat(user.appleUserId)
        .then(() => checkProStatus())
        .then((isPro) => setIsPro(isPro))
        .catch(() => {}); // не блокируем если нет сети
    }
  }, [user?.appleUserId]);

  // Определяем начальный экран
  const initialRoute = !user
    ? 'login'
    : !onboardingDone
      ? 'onboarding'
      : '(tabs)';

  return (
    <GestureHandlerRootView style={{ flex: 1, backgroundColor: Colors.background }}>
      <StatusBar style="light" />
      <Stack
        initialRouteName={initialRoute}
        screenOptions={{ headerShown: false, contentStyle: { backgroundColor: Colors.background } }}
      >
        <Stack.Screen name="login"      />
        <Stack.Screen name="onboarding" />
        <Stack.Screen name="(tabs)"     />
      </Stack>
    </GestureHandlerRootView>
  );
}
