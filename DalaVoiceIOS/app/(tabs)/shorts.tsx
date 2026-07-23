import { View, Text } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Colors, Typography } from '../../src/theme';

export default function ShortsScreen() {
  return (
    <SafeAreaView style={{ flex: 1, backgroundColor: Colors.background, alignItems: 'center', justifyContent: 'center' }}>
      <Text style={{ fontSize: 64 }}>▶️</Text>
      <Text style={[Typography.h2, { marginTop: 16 }]}>Shorts</Text>
      <Text style={[Typography.body, { color: Colors.subtext, marginTop: 8 }]}>Coming soon</Text>
    </SafeAreaView>
  );
}
