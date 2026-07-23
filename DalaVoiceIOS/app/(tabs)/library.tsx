import { useState }                                        from 'react';
import { View, Text, StyleSheet, FlatList, TouchableOpacity,
         TextInput, Linking, Alert, Modal }                from 'react-native';
import { SafeAreaView }   from 'react-native-safe-area-context';
import { useAppStore, TitleEntity } from '../../src/store/useAppStore';
import { findManga, MangaSearchResult } from '../../src/services/api';
import { Card, PrimaryButton, SecondaryButton, EmptyState } from '../../src/components/ui';
import { Colors, Spacing, Typography, Radius } from '../../src/theme';

export default function LibraryScreen() {
  const library     = useAppStore((s) => s.DalaLibrary);
  const addTitle    = useAppStore((s) => s.addTitle);
  const removeTitle = useAppStore((s) => s.removeTitle);

  const [search,      setSearch]      = useState('');
  const [showAdd,     setShowAdd]     = useState(false);
  const [showAISearch, setShowAISearch] = useState(false);

  const filtered = search
    ? library.filter((t) => t.name.toLowerCase().includes(search.toLowerCase()))
    : library;

  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.header}>
        <Text style={Typography.h3}>Library</Text>
        <View style={styles.headerBtns}>
          <TouchableOpacity onPress={() => setShowAISearch(true)} style={styles.iconBtn}>
            <Text style={{ fontSize: 20 }}>🔍</Text>
          </TouchableOpacity>
          <TouchableOpacity onPress={() => setShowAdd(true)} style={styles.iconBtn}>
            <Text style={{ fontSize: 22, color: Colors.blue }}>＋</Text>
          </TouchableOpacity>
        </View>
      </View>

      {library.length > 0 && (
        <View style={styles.searchWrap}>
          <TextInput
            value={search}
            onChangeText={setSearch}
            placeholder="Search library..."
            placeholderTextColor={Colors.subtext}
            style={styles.searchInput}
          />
        </View>
      )}

      {filtered.length === 0
        ? <EmptyState emoji="📚" title="No titles yet" subtitle="Add Manga or books to your library." />
        : (
          <FlatList
            data={filtered}
            keyExtractor={(i) => i.id}
            numColumns={2}
            contentContainerStyle={styles.grid}
            columnWrapperStyle={{ gap: Spacing.md }}
            ItemSeparatorComponent={() => <View style={{ height: Spacing.md }} />}
            renderItem={({ item }) => (
              <TitleCard title={item}
                onPress={() => item.sourceUrl && Linking.openURL(item.sourceUrl)}
                onDelete={() => {
                  Alert.alert('Remove', `Remove "${item.name}"?`, [
                    { text: 'Cancel', style: 'cancel' },
                    { text: 'Remove', style: 'destructive', onPress: () => removeTitle(item.id) },
                  ]);
                }}
              />
            )}
          />
        )
      }

      <AddTitleModal visible={showAdd} onClose={() => setShowAdd(false)} onAdd={addTitle} />
      <AISearchModal visible={showAISearch} onClose={() => setShowAISearch(false)} />
    </SafeAreaView>
  );
}

function TitleCard({ title, onPress, onDelete }: {
  title: TitleEntity; onPress: () => void; onDelete: () => void;
}) {
  return (
    <TouchableOpacity style={styles.titleCard} onPress={onPress} onLongPress={onDelete} activeOpacity={0.8}>
      <View style={styles.titleImg}>
        <Text style={{ fontSize: 36 }}>📖</Text>
      </View>
      <Text style={[Typography.body, { fontSize: 13, fontWeight: '500', marginTop: 6 }]}
            numberOfLines={2}>
        {title.name}
      </Text>
    </TouchableOpacity>
  );
}

function AddTitleModal({ visible, onClose, onAdd }: {
  visible: boolean; onClose: () => void; onAdd: (t: TitleEntity) => void;
}) {
  const [name, setName] = useState('');
  const [url,  setUrl]  = useState('');

  const handleAdd = () => {
    if (!name.trim()) return;
    onAdd({ id: Date.now().toString(), name: name.trim(), sourceUrl: url.trim(), createdAt: Date.now() });
    setName(''); setUrl('');
    onClose();
  };

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet">
      <SafeAreaView style={{ flex: 1, backgroundColor: Colors.background }}>
        <View style={styles.modalHeader}>
          <Text onPress={onClose} style={{ color: Colors.subtext, fontSize: 15 }}>Cancel</Text>
          <Text style={Typography.h4}>Add Title</Text>
          <Text onPress={handleAdd} style={{ color: name ? Colors.blue : Colors.subtext, fontSize: 15, fontWeight: '600' }}>Add</Text>
        </View>
        <View style={{ padding: Spacing.md, gap: Spacing.md }}>
          <TextInput value={name} onChangeText={setName} placeholder="Title name"
            placeholderTextColor={Colors.subtext} style={styles.input} />
          <TextInput value={url} onChangeText={setUrl} placeholder="URL (optional)"
            placeholderTextColor={Colors.subtext} style={styles.input}
            keyboardType="url" autoCapitalize="none" autoCorrect={false} />
        </View>
      </SafeAreaView>
    </Modal>
  );
}

function AISearchModal({ visible, onClose }: { visible: boolean; onClose: () => void }) {
  const [query,   setQuery]   = useState('');
  const [loading, setLoading] = useState(false);
  const [result,  setResult]  = useState<MangaSearchResult | null>(null);
  const [error,   setError]   = useState('');

  const handleSearch = async () => {
    if (!query.trim()) return;
    setLoading(true); setError(''); setResult(null);
    try {
      const r = await findManga(query.trim());
      setResult(r);
    } catch (e: any) {
      setError(e.message ?? 'Search failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet">
      <SafeAreaView style={{ flex: 1, backgroundColor: Colors.background }}>
        <View style={styles.modalHeader}>
          <Text onPress={onClose} style={{ color: Colors.subtext, fontSize: 15 }}>Close</Text>
          <Text style={Typography.h4}>AI Search</Text>
          <View style={{ width: 50 }} />
        </View>
        <View style={{ padding: Spacing.md, gap: Spacing.md }}>
          <TextInput value={query} onChangeText={setQuery} placeholder="Search manga..."
            placeholderTextColor={Colors.subtext} style={styles.input}
            returnKeyType="search" onSubmitEditing={handleSearch} />
          <PrimaryButton label={loading ? 'Searching...' : '🔍  Search'} onPress={handleSearch}
            disabled={!query.trim() || loading} loading={loading} />
          {result && (
            <Card>
              <Text style={[Typography.h4]}>{result.title ?? 'Unknown'}</Text>
              {result.description && (
                <Text style={[Typography.caption, { marginTop: 6, lineHeight: 18 }]} numberOfLines={4}>
                  {result.description}
                </Text>
              )}
              {result.sources?.map((src) => (
                <Text key={src} onPress={() => Linking.openURL(src)}
                  style={[Typography.caption, { color: Colors.blue, marginTop: 4 }]} numberOfLines={1}>
                  {src}
                </Text>
              ))}
            </Card>
          )}
          {error ? <Text style={{ color: Colors.error }}>{error}</Text> : null}
        </View>
      </SafeAreaView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  safe:        { flex: 1, backgroundColor: Colors.background },
  header:      { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', padding: Spacing.md },
  headerBtns:  { flexDirection: 'row', gap: Spacing.sm },
  iconBtn:     { padding: 6 },
  searchWrap:  { paddingHorizontal: Spacing.md, paddingBottom: Spacing.sm },
  searchInput: {
    backgroundColor: Colors.surfaceVar, borderRadius: Radius.md,
    padding: 10, color: Colors.white,
  },
  grid: { padding: Spacing.md, paddingBottom: 100 },
  titleCard: {
    flex: 1, backgroundColor: Colors.surface,
    borderRadius: Radius.md, padding: Spacing.sm,
  },
  titleImg: {
    height: 90, backgroundColor: Colors.surfaceVar,
    borderRadius: Radius.sm, alignItems: 'center', justifyContent: 'center',
  },
  modalHeader: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
    padding: Spacing.md, borderBottomWidth: 1, borderBottomColor: Colors.divider,
  },
  input: {
    backgroundColor: Colors.surfaceVar, borderRadius: Radius.md,
    padding: 12, color: Colors.white, fontSize: 15,
  },
});
