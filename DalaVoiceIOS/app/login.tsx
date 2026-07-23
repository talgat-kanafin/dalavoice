import { View, Text, StyleSheet, Image, ActivityIndicator } from 'react-native';
import { SafeAreaView }          from 'react-native-safe-area-context';
import * as AppleAuthentication  from 'expo-apple-authentication';
import { router }                from 'expo-router';
import { useState }              from 'react';
import { useAppStore }           from '../src/store/useAppStore';
import { initRevenueCat, checkProStatus } from '../src/services/purchases';
import { Colors, Spacing, Typography } from '../src/theme';

export default function LoginScreen() {
  const setUser  = useAppStore((s) => s.setUser);
  const setIsPro = useAppStore((s) => s.setIsPro);
  const [loading, setLoading] = useState(false);
  const [error,   setError]   = useState('');

  const handleSignIn = async () => {
    setLoading(true);
    setError('');

    try {
      const credential = await AppleAuthentication.signInAsync({
        requestedScopes: [
          AppleAuthentication.AppleAuthenticationScope.FULL_NAME,
          AppleAuthentication.AppleAuthenticationScope.EMAIL,
        ],
      });

      // Apple возвращает email и имя ТОЛЬКО при первом входе.
      // При повторном входе — только user (stable ID).
      const user = {
        appleUserId: credential.user,
        email:       credential.email ?? null,
        fullName:    credential.fullName?.givenName
                       ? `${credential.fullName.givenName} ${credential.fullName.familyName ?? ''}`.trim()
                       : null,
      };

      setUser(user);

      // Инициализируем RevenueCat с Apple User ID
      await initRevenueCat(credential.user);

      // Проверяем подписку
      const isPro = await checkProStatus();
      setIsPro(isPro);

      // Переход в приложение
      const onboardingDone = useAppStore.getState().onboardingDone;
      router.replace(onboardingDone ? '/(tabs)' : '/onboarding');

    } catch (e: any) {
      if (e?.code === 'ERR_REQUEST_CANCELED') {
        // Пользователь отменил — не показываем ошибку
      } else {
        setError('Sign in failed. Please try again.');
        console.error('Apple Sign In error:', e);
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.content}>

        {/* Logo */}
        <View style={styles.logoWrap}>
          <Image
            source={require('../assets/icon.png')}
            style={styles.logo}
            resizeMode="contain"
          />
        </View>

        <Text style={[Typography.h1, { textAlign: 'center', marginTop: Spacing.lg }]}>
          DalaVoice
        </Text>
        <Text style={[Typography.body, { color: Colors.subtext, textAlign: 'center', marginTop: 8, lineHeight: 22 }]}>
          Manga voiceover with real-time translation
        </Text>

        {/* Features */}
        <View style={styles.features}>
          {[
            '🎙️  Voice-over any Manga page',
            '🌍  Translate to your language',
            '📚  Build your Manga library',
          ].map((f) => (
            <Text key={f} style={[Typography.body, { color: Colors.subtext, marginBottom: 6 }]}>
              {f}
            </Text>
          ))}
        </View>
      </View>

      <View style={styles.bottom}>
        {error ? (
          <Text style={styles.errorText}>{error}</Text>
        ) : null}

        {loading ? (
          <ActivityIndicator color={Colors.blue} size="large" style={{ marginBottom: Spacing.md }} />
        ) : (
          <AppleAuthentication.AppleAuthenticationButton
            buttonType={AppleAuthentication.AppleAuthenticationButtonType.SIGN_IN}
            buttonStyle={AppleAuthentication.AppleAuthenticationButtonStyle.WHITE}
            cornerRadius={50}
            style={styles.appleBtn}
            onPress={handleSignIn}
          />
        )}

        <Text style={[Typography.caption, { textAlign: 'center', marginTop: Spacing.md, lineHeight: 18 }]}>
          By signing in you agree to our Terms of Service.{'\n'}
          Your Apple ID is used only for account identification.{'\n'}
          No password is stored.
        </Text>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe:    { flex: 1, backgroundColor: Colors.background },
  content: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: Spacing.xl },
  logoWrap: {
    width: 110, height: 110,
    borderRadius: 22,
    overflow: 'hidden',
    backgroundColor: Colors.surface,
  },
  logo:     { width: 110, height: 110 },
  features: {
    marginTop: Spacing.xl,
    alignSelf: 'flex-start',
    paddingHorizontal: Spacing.md,
  },
  bottom: {
    padding:       Spacing.xl,
    paddingBottom: Spacing.xxl,
    alignItems:    'center',
  },
  appleBtn: {
    width:  '100%',
    height: 52,
  },
  errorText: {
    color:        Colors.error,
    marginBottom: Spacing.md,
    textAlign:    'center',
  },
});
