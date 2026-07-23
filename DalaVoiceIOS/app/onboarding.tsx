import { useState }                                from 'react';
import { View, Text, StyleSheet, TouchableOpacity } from 'react-native';
import { SafeAreaView }  from 'react-native-safe-area-context';
import { router }        from 'expo-router';
import { useAppStore }   from '../src/store/useAppStore';
import { Colors, Spacing, Radius, Typography } from '../src/theme';

const PAGES = [
  { emoji: '🎉', title: 'Welcome to DalaVoice!',
    desc: 'Your personal Manga reader with real-time voice translation.' },
  { emoji: '📤', title: 'Share from any app',
    desc: 'Open Manga in Safari, tap Share → DalaVoice. We receive the image and process it.' },
  { emoji: '✂️', title: 'Select the area',
    desc: 'After sharing, crop a specific region or use the whole page.' },
  { emoji: '🎙️', title: 'Choose your voice',
    desc: 'Male, Female, and premium voices with emotion detection per bubble.' },
  { emoji: '🚀', title: "You're ready!",
    desc: 'Set your languages in Account, then start capturing Manga!' },
];

export default function OnboardingScreen() {
  const [page,         setPage]         = useState(0);
  const setOnboarding = useAppStore((s) => s.setOnboardingDone);

  const isLast = page === PAGES.length - 1;
  const p      = PAGES[page];

  const finish = () => {
    setOnboarding(true);
    router.replace('/(tabs)');
  };

  return (
    <SafeAreaView style={styles.safe}>
      {/* Skip */}
      {!isLast && (
        <TouchableOpacity onPress={finish} style={styles.skip}>
          <Text style={{ color: Colors.subtext }}>Skip</Text>
        </TouchableOpacity>
      )}

      {/* Content */}
      <View style={styles.content}>
        <Text style={styles.emoji}>{p.emoji}</Text>
        <Text style={[Typography.h2, { textAlign: 'center', marginTop: Spacing.lg }]}>{p.title}</Text>
        <Text style={[Typography.bodyLg, { color: Colors.subtext, textAlign: 'center', marginTop: Spacing.md, lineHeight: 26 }]}>
          {p.desc}
        </Text>
      </View>

      {/* Dots */}
      <View style={styles.dots}>
        {PAGES.map((_, i) => (
          <View key={i} style={[styles.dot, i === page && styles.dotActive]} />
        ))}
      </View>

      {/* Buttons */}
      <View style={styles.btns}>
        {page > 0 && (
          <TouchableOpacity onPress={() => setPage(page - 1)} style={[styles.btn, styles.btnSecondary]}>
            <Text style={{ color: Colors.subtext, fontWeight: '500', fontSize: 16 }}>Back</Text>
          </TouchableOpacity>
        )}
        <TouchableOpacity
          onPress={isLast ? finish : () => setPage(page + 1)}
          style={[styles.btn, styles.btnPrimary, page === 0 && { flex: 1 }]}
        >
          <Text style={{ color: '#fff', fontWeight: '600', fontSize: 16 }}>
            {isLast ? 'Get Started' : 'Next'}
          </Text>
        </TouchableOpacity>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe:    { flex: 1, backgroundColor: Colors.background },
  skip:    { alignSelf: 'flex-end', padding: Spacing.md },
  content: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: Spacing.xl },
  emoji:   { fontSize: 90 },
  dots:    { flexDirection: 'row', justifyContent: 'center', gap: 8, marginBottom: Spacing.lg },
  dot:     { width: 8, height: 8, borderRadius: 4, backgroundColor: Colors.surfaceVar },
  dotActive: { width: 20, backgroundColor: Colors.blue },
  btns:    { flexDirection: 'row', gap: Spacing.sm, padding: Spacing.md, paddingBottom: Spacing.xl },
  btn:     { flex: 1, borderRadius: Radius.full, paddingVertical: 14, alignItems: 'center', justifyContent: 'center' },
  btnPrimary:   { backgroundColor: Colors.blue },
  btnSecondary: { backgroundColor: Colors.surfaceVar, maxWidth: 120 },
});
