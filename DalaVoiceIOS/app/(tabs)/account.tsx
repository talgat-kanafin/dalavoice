import { useState }                                                   from 'react';
import { ScrollView, View, Text, StyleSheet, TouchableOpacity, Alert } from 'react-native';
import { SafeAreaView }  from 'react-native-safe-area-context';
import { router }        from 'expo-router';
import { Card, SectionLabel, SelectableChip } from '../../src/components/ui';
import { useAppStore }   from '../../src/store/useAppStore';
import { purchasePro, restorePurchases } from '../../src/services/purchases';
import { Colors, Spacing, Typography, Radius } from '../../src/theme';

const SOURCE_LANGS = ['auto', 'en', 'ja', 'ko', 'zh'];
const TARGET_LANGS = ['RU', 'EN', 'ES', 'PT', 'DE', 'FR', 'ID', 'TH'];

export default function AccountScreen() {
  const user         = useAppStore((s) => s.user);
  const isEnglish    = useAppStore((s) => s.isEnglish);
  const sourceLang   = useAppStore((s) => s.sourceLang);
  const targetLang   = useAppStore((s) => s.targetLang);
  const voiceIndex   = useAppStore((s) => s.voiceIndex);
  const isPro        = useAppStore((s) => s.isPro);
  const setIsEnglish = useAppStore((s) => s.setIsEnglish);
  const setSource    = useAppStore((s) => s.setSourceLang);
  const setTarget    = useAppStore((s) => s.setTargetLang);
  const setVoiceIdx  = useAppStore((s) => s.setVoiceIndex);
  const setIsPro     = useAppStore((s) => s.setIsPro);
  const setUser      = useAppStore((s) => s.setUser);

  const voices = useAppStore((s) => s.getFilteredVoices());

  const [purchasing, setPurchasing] = useState(false);
  const [restoring,  setRestoring]  = useState(false);

  // ── Purchase ──────────────────────────────────────────────────
  const handleUpgrade = async () => {
    setPurchasing(true);
    const { success, isPro: newPro, error } = await purchasePro();
    setPurchasing(false);

    if (success) {
      setIsPro(newPro);
      if (newPro) {
        Alert.alert('🎉 Welcome to BubbleReader!', 'All premium voices are now unlocked.');
      }
    } else if (error) {
      Alert.alert('Purchase Failed', error);
    }
  };

  // ── Restore ───────────────────────────────────────────────────
  const handleRestore = async () => {
    setRestoring(true);
    const isPro = await restorePurchases();
    setRestoring(false);
    setIsPro(isPro);
    Alert.alert(
      isPro ? '✅ Restored' : 'No active subscription',
      isPro ? 'BubbleReader subscription restored.' : 'No previous purchase found for this Apple ID.'
    );
  };

  // ── Sign out ──────────────────────────────────────────────────
  const handleSignOut = () => {
    Alert.alert('Sign out', 'Are you sure you want to sign out?', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Sign out',
        style: 'destructive',
        onPress: () => {
          setUser(null);
          setIsPro(false);
          router.replace('/login');
        },
      },
    ]);
  };

  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.header}>
        <Text style={Typography.h3}>Account</Text>
      </View>

      <ScrollView contentContainerStyle={styles.scroll} showsVerticalScrollIndicator={false}>

        {/* Account info */}
        <Card style={styles.card}>
          <View style={styles.userRow}>
            <View style={styles.avatar}>
              <Text style={{ fontSize: 24 }}>🍎</Text>
            </View>
            <View style={{ flex: 1 }}>
              <Text style={[Typography.body, { fontWeight: '600' }]}>
                {user?.fullName ?? 'Apple User'}
              </Text>
              {user?.email ? (
                <Text style={Typography.caption}>{user.email}</Text>
              ) : (
                <Text style={Typography.caption}>Signed in with Apple</Text>
              )}
            </View>
            <TouchableOpacity onPress={handleSignOut}>
              <Text style={{ color: Colors.error, fontSize: 14 }}>Sign out</Text>
            </TouchableOpacity>
          </View>
        </Card>

        {/* Plan */}
        <Card style={styles.card}>
          <View style={styles.planRow}>
            <View>
              <Text style={[Typography.h4]}>{isPro ? 'BubbleReader' : 'Free Plan'}</Text>
              <Text style={[Typography.caption, { marginTop: 2 }]}>
                {isPro ? '500K chars/month · All voices' : '50K chars/month · 2 voices'}
              </Text>
            </View>
            {isPro && (
              <View style={styles.proBadge}>
                <Text style={styles.proBadgeText}>PRO</Text>
              </View>
            )}
          </View>

          {!isPro && (
            <TouchableOpacity
              style={[styles.upgradeBtn, purchasing && styles.disabledBtn]}
              activeOpacity={0.8}
              onPress={handleUpgrade}
              disabled={purchasing}
            >
              <Text style={styles.upgradeBtnText}>
                {purchasing ? 'Processing...' : '⭐ Upgrade to BubbleReader — $4.99/mo'}
              </Text>
            </TouchableOpacity>
          )}

          <TouchableOpacity
            onPress={handleRestore}
            disabled={restoring}
            style={{ marginTop: Spacing.sm, alignItems: 'center' }}
          >
            <Text style={{ color: Colors.subtext, fontSize: 13 }}>
              {restoring ? 'Restoring...' : 'Restore purchases'}
            </Text>
          </TouchableOpacity>
        </Card>

        {/* Interface Language */}
        <Card style={styles.card}>
          <SectionLabel text="Interface Language" />
          <View style={styles.chips}>
            <SelectableChip label="English" selected={isEnglish}  onPress={() => setIsEnglish(true)} />
            <SelectableChip label="Русский" selected={!isEnglish} onPress={() => setIsEnglish(false)} />
          </View>
        </Card>

        {/* Source Language */}
        <Card style={styles.card}>
          <SectionLabel text="Source Language" />
          <View style={styles.chips}>
            {SOURCE_LANGS.map((l) => (
              <SelectableChip key={l} label={l.toUpperCase()} selected={sourceLang === l}
                onPress={() => setSource(l)} />
            ))}
          </View>
        </Card>

        {/* Target Language */}
        <Card style={styles.card}>
          <SectionLabel text="Translation Language" />
          <View style={styles.chips}>
            {TARGET_LANGS.map((l) => (
              <SelectableChip key={l} label={l} selected={targetLang === l}
                onPress={() => setTarget(l)} />
            ))}
          </View>
        </Card>

        {/* Voice */}
        <Card style={styles.card}>
          <SectionLabel text="Voice" />
          {voices.map((voice, idx) => {
            const isSelected = voiceIndex === idx;
            const isLocked   = voice.isPremium && !isPro;
            return (
              <TouchableOpacity
                key={voice.id}
                onPress={() => {
                  if (isLocked) {
                    Alert.alert('Premium Voice', 'Upgrade to BubbleReader to unlock all voices.');
                  } else {
                    setVoiceIdx(idx);
                  }
                }}
                activeOpacity={0.7}
                style={[styles.voiceRow, isSelected && styles.voiceRowSelected]}
              >
                <Text style={{ fontSize: 18, marginRight: Spacing.sm }}>
                  {isSelected ? '🔊' : '🔈'}
                </Text>
                <Text style={[Typography.body, { flex: 1, opacity: isLocked ? 0.45 : 1 }]}>
                  {voice.name}
                </Text>
                {isSelected && <Text style={styles.checkmark}>✓</Text>}
              </TouchableOpacity>
            );
          })}
        </Card>

      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe:   { flex: 1, backgroundColor: Colors.background },
  header: { padding: Spacing.md },
  scroll: { padding: Spacing.md, paddingBottom: 100, gap: Spacing.md },
  card:   { marginBottom: 0 },
  chips:  { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.sm },
  userRow: {
    flexDirection: 'row', alignItems: 'center', gap: Spacing.md,
  },
  avatar: {
    width: 44, height: 44, borderRadius: 22,
    backgroundColor: Colors.surfaceVar,
    alignItems: 'center', justifyContent: 'center',
  },
  planRow: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
  },
  proBadge: {
    borderColor: Colors.gold, borderWidth: 1,
    borderRadius: Radius.sm, paddingHorizontal: 8, paddingVertical: 3,
  },
  proBadgeText: { color: Colors.gold, fontSize: 11, fontWeight: '700' },
  upgradeBtn: {
    marginTop: Spacing.md,
    backgroundColor: Colors.blue,
    borderRadius: Radius.full,
    padding: 12,
    alignItems: 'center',
  },
  disabledBtn: { opacity: 0.5 },
  upgradeBtnText: { color: '#fff', fontWeight: '600' },
  voiceRow: {
    flexDirection: 'row', alignItems: 'center',
    paddingVertical: 10, paddingHorizontal: Spacing.sm,
    borderRadius: Radius.sm,
  },
  voiceRowSelected: { backgroundColor: `${Colors.blue}22` },
  checkmark: { color: Colors.blue, fontWeight: '700', fontSize: 16 },
});
