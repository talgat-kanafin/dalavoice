import { ScrollView, View, Text, StyleSheet, Image } from 'react-native';
import { SafeAreaView }   from 'react-native-safe-area-context';
import { Card }           from '../../src/components/ui';
import { Colors, Spacing, Radius, Typography } from '../../src/theme';

const STEPS = [
  { n: 1, title: 'Open Manga',        desc: 'Open any Manga page in Safari or another browser' },
  { n: 2, title: 'Share',             desc: 'Tap the Share button → choose DalaVoice' },
  { n: 3, title: 'Crop (optional)',   desc: 'Select only the area you want to read' },
  { n: 4, title: 'Start',             desc: 'Tap ▶ to begin voice-over with translation' },
  { n: 5, title: 'Listen',            desc: 'Hear translated text in your chosen voice' },
  { n: 6, title: 'Save to Library',   desc: 'Save your favorite titles for quick access' },
];

export default function HomeScreen() {
  return (
    <SafeAreaView style={styles.safe}>
      <ScrollView contentContainerStyle={styles.scroll} showsVerticalScrollIndicator={false}>

        {/* Logo + title */}
        <View style={styles.hero}>
          <View style={styles.logoWrap}>
            <Image
              source={require('../../assets/icon.png')}
              style={styles.logo}
              resizeMode="contain"
            />
          </View>

          <Text style={[Typography.h1, { textAlign: 'center', marginTop: Spacing.md }]}>
            DalaVoice
          </Text>
          <Text style={[Typography.body, { color: Colors.subtext, textAlign: 'center', marginTop: 6, lineHeight: 22 }]}>
            Real-time Manga & book voiceover{'\n'}with translation
          </Text>
        </View>

        {/* How to use card */}
        <Card style={styles.card}>
          <Text style={[Typography.h4, { marginBottom: Spacing.md }]}>How to use</Text>
          {STEPS.map((step, i) => (
            <View key={step.n}>
              <View style={styles.stepRow}>
                <View style={styles.stepBadge}>
                  <Text style={styles.stepNum}>{step.n}</Text>
                </View>
                <View style={styles.stepText}>
                  <Text style={[Typography.body, { fontWeight: '600' }]}>{step.title}</Text>
                  <Text style={[Typography.caption, { marginTop: 2, lineHeight: 18 }]}>{step.desc}</Text>
                </View>
              </View>
              {i < STEPS.length - 1 && <View style={styles.divider} />}
            </View>
          ))}
        </Card>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe:   { flex: 1, backgroundColor: Colors.background },
  scroll: { padding: Spacing.md, paddingBottom: Spacing.xxl },
  hero: {
    alignItems: 'center',
    paddingVertical: Spacing.xl,
  },
  logoWrap: {
    width: 100, height: 100,
    borderRadius: Radius.lg,
    overflow: 'hidden',
    backgroundColor: Colors.surface,
  },
  logo: { width: 100, height: 100 },
  card: { marginTop: Spacing.sm },
  stepRow: {
    flexDirection: 'row',
    alignItems:    'flex-start',
    paddingVertical: 12,
  },
  stepBadge: {
    width: 36, height: 36,
    borderRadius: 18,
    backgroundColor: `${Colors.blue}33`,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: Spacing.md,
  },
  stepNum: { color: Colors.blue, fontWeight: '700', fontSize: 14 },
  stepText: { flex: 1 },
  divider:  { height: 1, backgroundColor: Colors.divider, marginLeft: 52 },
});
