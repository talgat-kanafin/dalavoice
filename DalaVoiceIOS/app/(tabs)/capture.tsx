import { useState, useRef, useCallback, useEffect } from 'react';
import {
  View, Text, StyleSheet, TouchableOpacity,
  Alert, Dimensions, Modal, TextInput,
  ActivityIndicator, ScrollView,
} from 'react-native';
import { SafeAreaView, useSafeAreaInsets } from 'react-native-safe-area-context';
import { WebView }       from 'react-native-webview';
import * as FileSystem   from 'expo-file-system';
import * as Haptics      from 'expo-haptics';
import { useAppStore, TitleEntity } from '../../src/store/useAppStore';
import { findManga, MangaSearchResult } from '../../src/services/api';
import { usePipeline, BubbleOverlay } from '../../src/services/usePipeline';
import { Colors, Spacing, Typography, Radius } from '../../src/theme';

const { width: SW, height: SH } = Dimensions.get('window');

// ── JS injected into WebView for screenshot ───────────────────────
const CAPTURE_JS = `
(function() {
  var canvas = document.createElement('canvas');
  canvas.width  = window.innerWidth;
  canvas.height = window.innerHeight;
  var ctx = canvas.getContext('2d');
  // Draw visible area — works for static images
  var imgs = document.querySelectorAll('img');
  var loaded = 0;
  if (imgs.length === 0) {
    window.ReactNativeWebView.postMessage(JSON.stringify({type:'screenshot', data: canvas.toDataURL('image/jpeg', 0.85)}));
    return;
  }
  imgs.forEach(function(img) {
    try { ctx.drawImage(img, img.offsetLeft, img.offsetTop, img.width, img.height); } catch(e){}
    loaded++;
    if (loaded === imgs.length) {
      window.ReactNativeWebView.postMessage(JSON.stringify({type:'screenshot', data: canvas.toDataURL('image/jpeg', 0.85)}));
    }
  });
})();
`;

// ── Auto-scroll JS ────────────────────────────────────────────────
const SCROLL_DOWN_JS = `window.scrollBy({top: window.innerHeight * 0.85, behavior: 'smooth'}); true;`;
const TAP_RIGHT_JS   = `
(function(){
  var el = document.elementFromPoint(window.innerWidth * 0.85, window.innerHeight * 0.5);
  if (el) { el.click(); }
  window.ReactNativeWebView.postMessage(JSON.stringify({type:'tapped'}));
})();
`;

type CaptureMode = 'search' | 'browser';

export default function CaptureScreen() {
  const insets         = useSafeAreaInsets();
  const webViewRef     = useRef<any>(null);
  const addTitle       = useAppStore((s) => s.addTitle);
  const currentVoice   = useAppStore((s) => s.getCurrentVoice());
  const targetLang     = useAppStore((s) => s.targetLang);
  const { state, run, stop, reset } = usePipeline();

  const [mode,          setMode]          = useState<CaptureMode>('search');
  const [currentUrl,    setCurrentUrl]    = useState('');
  const [pageTitle,     setPageTitle]     = useState('');
  const [searchQuery,   setSearchQuery]   = useState('');
  const [searching,     setSearching]     = useState(false);
  const [searchResults, setSearchResults] = useState<MangaSearchResult[]>([]);
  const [autoScroll,    setAutoScroll]    = useState<'off' | 'down' | 'right'>('off');
  const [showAddModal,  setShowAddModal]  = useState(false);
  const [webviewSize,   setWebviewSize]   = useState({ w: SW, h: SH });

  const isRunning = state.status === 'speaking' || state.status === 'detecting'
                  || state.status === 'ocr' || state.status === 'translating';

  // ── After done: auto-advance if enabled ──────────────────────────
  useEffect(() => {
    if (state.status === 'done' && autoScroll !== 'off' && webViewRef.current) {
      setTimeout(() => {
        if (autoScroll === 'down') {
          webViewRef.current?.injectJavaScript(SCROLL_DOWN_JS);
        } else {
          webViewRef.current?.injectJavaScript(TAP_RIGHT_JS);
        }
        // Re-run after short delay
        setTimeout(() => handleCapture(), 1500);
      }, 800);
    }
  }, [state.status]);

  // ── Search Manga ──────────────────────────────────────────────────
  const handleSearch = async () => {
    if (!searchQuery.trim()) return;
    setSearching(true);
    setSearchResults([]);
    try {
      const result = await findManga(searchQuery.trim());
      if (result.found) {
        setSearchResults([result]);
      } else {
        setSearchResults([]);
        Alert.alert('Not found', 'Try a different title or spelling.');
      }
    } catch {
      Alert.alert('Error', 'Search failed. Check your connection.');
    } finally {
      setSearching(false);
    }
  };

  // ── Open URL in browser ───────────────────────────────────────────
  const openUrl = (url: string) => {
    setCurrentUrl(url);
    setMode('browser');
    reset();
  };

  // ── Capture current WebView page ──────────────────────────────────
  const handleCapture = useCallback(() => {
    if (!webViewRef.current) return;
    // Inject JS to get screenshot as base64
    webViewRef.current.injectJavaScript(CAPTURE_JS);
  }, []);

  // ── Handle messages from WebView ──────────────────────────────────
  const handleWebViewMessage = useCallback(async (event: any) => {
    try {
      const msg = JSON.parse(event.nativeEvent.data);

      if (msg.type === 'screenshot' && msg.data) {
        // data is "data:image/jpeg;base64,..."
        const base64 = msg.data.replace(/^data:image\/\w+;base64,/, '');
        const uri    = FileSystem.cacheDirectory + `capture_${Date.now()}.jpg`;
        await FileSystem.writeAsStringAsync(uri, base64, {
          encoding: FileSystem.EncodingType.Base64,
        });

        await Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Medium);

        run({
          imageUri:   uri,
          voiceId:    currentVoice.id,
          targetLang: targetLang,
          screenW:    webviewSize.w,
          screenH:    webviewSize.h,
        });
      }
    } catch { /* ignore parse errors */ }
  }, [currentVoice.id, targetLang, webviewSize, run]);

  // ── Add to library ────────────────────────────────────────────────
  const handleAddToLibrary = (withBookmark: boolean) => {
    const title: TitleEntity = {
      id:        Date.now().toString(),
      name:      pageTitle || currentUrl,
      sourceUrl: withBookmark ? currentUrl : currentUrl.split('/').slice(0, 4).join('/'),
      createdAt: Date.now(),
    };
    addTitle(title);
    setShowAddModal(false);
    Alert.alert(
      '✅ Added to Library',
      withBookmark
        ? 'Saved with current page bookmark.\n\n⚠️ Note: tracking new chapter releases will be added in a future update.'
        : 'Added to Library.\n\n⚠️ Note: tracking new chapter releases will be added in a future update.',
      [{ text: 'OK' }]
    );
  };

  // ── Render ────────────────────────────────────────────────────────
  return (
    <View style={styles.container}>
      {mode === 'search' ? (
        <SearchView
          query={searchQuery}
          setQuery={setSearchQuery}
          onSearch={handleSearch}
          searching={searching}
          results={searchResults}
          onOpen={openUrl}
          insets={insets}
        />
      ) : (
        <BrowserView
          webViewRef={webViewRef}
          currentUrl={currentUrl}
          setCurrentUrl={setCurrentUrl}
          setPageTitle={setPageTitle}
          onMessage={handleWebViewMessage}
          onCapture={handleCapture}
          onStop={stop}
          onBack={() => { setMode('search'); reset(); }}
          onAddToLibrary={() => setShowAddModal(true)}
          isRunning={isRunning}
          state={state}
          autoScroll={autoScroll}
          setAutoScroll={setAutoScroll}
          onLayout={(e: any) => {
            const { width, height } = e.nativeEvent.layout;
            setWebviewSize({ w: width, h: height });
          }}
          insets={insets}
        />
      )}

      {/* Bubble overlay */}
      {mode === 'browser' && state.bubbles.length > 0 && (
        <BubbleOverlayView
          bubbles={state.bubbles}
          activeIdx={state.activeBubbleIdx}
        />
      )}

      {/* Add to library modal */}
      <AddToLibraryModal
        visible={showAddModal}
        onClose={() => setShowAddModal(false)}
        onAdd={handleAddToLibrary}
      />
    </View>
  );
}

// ─────────────────────────────────────────────────────────────────
// SearchView
// ─────────────────────────────────────────────────────────────────
function SearchView({ query, setQuery, onSearch, searching, results, onOpen, insets }: any) {
  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.searchHeader}>
        <Text style={[Typography.h3]}>Capture</Text>
      </View>

      <View style={styles.searchRow}>
        <TextInput
          value={query}
          onChangeText={setQuery}
          placeholder="Search Manga title..."
          placeholderTextColor={Colors.subtext}
          style={styles.searchInput}
          returnKeyType="search"
          onSubmitEditing={onSearch}
        />
        <TouchableOpacity
          onPress={onSearch}
          disabled={searching || !query.trim()}
          style={styles.searchBtn}
        >
          {searching
            ? <ActivityIndicator color="#fff" size="small" />
            : <Text style={styles.searchBtnText}>🔍</Text>
          }
        </TouchableOpacity>
      </View>

      {results.length === 0 && !searching && (
        <View style={styles.searchHint}>
          <Text style={{ fontSize: 48, textAlign: 'center' }}>🔍</Text>
          <Text style={[Typography.h4, { textAlign: 'center', marginTop: Spacing.md }]}>
            Find your Manga
          </Text>
          <Text style={[Typography.body, { color: Colors.subtext, textAlign: 'center', marginTop: 8, lineHeight: 22 }]}>
            Search by title. We'll find the original source and open it for you.
          </Text>
        </View>
      )}

      <ScrollView contentContainerStyle={{ padding: Spacing.md }}>
        {results.map((r: MangaSearchResult, i: number) => (
          <MangaResultCard key={i} result={r} onOpen={onOpen} />
        ))}
      </ScrollView>
    </SafeAreaView>
  );
}

// ─────────────────────────────────────────────────────────────────
// MangaResultCard
// ─────────────────────────────────────────────────────────────────
function MangaResultCard({ result, onOpen }: { result: MangaSearchResult; onOpen: (url: string) => void }) {
  return (
    <View style={styles.resultCard}>
      <Text style={[Typography.h4]}>{result.title ?? result.originalTitle ?? 'Unknown'}</Text>
      {result.type   && <Text style={Typography.caption}>{result.type} · {result.status}</Text>}
      {result.description && (
        <Text style={[Typography.body, { color: Colors.subtext, marginTop: 6 }]} numberOfLines={3}>
          {result.description}
        </Text>
      )}

      {result.sources && result.sources.length > 0 && (
        <View style={{ marginTop: Spacing.md, gap: Spacing.sm }}>
          <Text style={[Typography.label]}>AVAILABLE ON</Text>
          {result.sources.map((src, i) => (
            <TouchableOpacity
              key={i}
              onPress={() => onOpen(src)}
              style={styles.sourceBtn}
            >
              <Text style={styles.sourceBtnText} numberOfLines={1}>
                🌐 {src.replace('https://', '').split('/')[0]}
              </Text>
              <Text style={{ color: Colors.blue }}>Open →</Text>
            </TouchableOpacity>
          ))}
        </View>
      )}
    </View>
  );
}

// ─────────────────────────────────────────────────────────────────
// BrowserView
// ─────────────────────────────────────────────────────────────────
function BrowserView({
  webViewRef, currentUrl, setCurrentUrl, setPageTitle,
  onMessage, onCapture, onStop, onBack, onAddToLibrary,
  isRunning, state, autoScroll, setAutoScroll, onLayout, insets,
}: any) {
  const [urlInput, setUrlInput] = useState(currentUrl);

  return (
    <View style={{ flex: 1 }}>
      {/* Top bar */}
      <SafeAreaView edges={['top']} style={styles.browserBar}>
        <TouchableOpacity onPress={onBack} style={styles.barBtn}>
          <Text style={{ color: Colors.blue, fontSize: 15 }}>← Back</Text>
        </TouchableOpacity>

        <TextInput
          value={urlInput}
          onChangeText={setUrlInput}
          onSubmitEditing={() => setCurrentUrl(urlInput)}
          style={styles.urlInput}
          keyboardType="url"
          autoCapitalize="none"
          autoCorrect={false}
          returnKeyType="go"
          selectTextOnFocus
        />

        <TouchableOpacity onPress={onAddToLibrary} style={styles.barBtn}>
          <Text style={{ fontSize: 20 }}>＋</Text>
        </TouchableOpacity>
      </SafeAreaView>

      {/* WebView */}
      <View style={{ flex: 1 }} onLayout={onLayout}>
        <WebView
          ref={webViewRef}
          source={{ uri: currentUrl }}
          style={{ flex: 1 }}
          onNavigationStateChange={(nav) => {
            setCurrentUrl(nav.url);
            setUrlInput(nav.url);
            setPageTitle(nav.title ?? '');
          }}
          onMessage={onMessage}
          javaScriptEnabled
          domStorageEnabled
          allowsInlineMediaPlayback
          mediaPlaybackRequiresUserAction={false}
          // Google Translate toolbar injection
          injectedJavaScript={`
            if (!document.getElementById('dv-translate-bar')) {
              var bar = document.createElement('div');
              bar.id = 'dv-translate-bar';
              bar.style = 'position:fixed;bottom:60px;right:10px;z-index:99999;background:#1565C0;color:white;padding:8px 14px;border-radius:20px;font-size:13px;cursor:pointer;box-shadow:0 2px 8px rgba(0,0,0,0.3)';
              bar.innerText = '🌐 Translate page';
              bar.onclick = function() {
                window.location.href = 'https://translate.google.com/translate?sl=auto&tl=en&u=' + encodeURIComponent(window.location.href);
              };
              document.body.appendChild(bar);
            }
            true;
          `}
        />
      </View>

      {/* Status bar */}
      {(isRunning || state.status === 'done' || state.status === 'error') && (
        <View style={styles.statusBar}>
          {state.status === 'error' ? (
            <Text style={{ color: Colors.error, fontSize: 13 }} numberOfLines={1}>
              ⚠️ {state.error}
            </Text>
          ) : state.status === 'done' ? (
            <Text style={{ color: Colors.success, fontSize: 13 }}>✅ Done</Text>
          ) : (
            <Text style={{ color: Colors.white, fontSize: 13 }} numberOfLines={1}>
              ⚙️ {state.message}  {Math.round(state.progress * 100)}%
            </Text>
          )}
        </View>
      )}

      {/* Bottom controls */}
      <SafeAreaView edges={['bottom']} style={styles.bottomBar}>
        {/* Auto-scroll toggle */}
        <TouchableOpacity
          onPress={() => setAutoScroll((s: string) =>
            s === 'off' ? 'down' : s === 'down' ? 'right' : 'off'
          )}
          style={styles.autoBtn}
        >
          <Text style={{ fontSize: 11, color: autoScroll === 'off' ? Colors.subtext : Colors.blue }}>
            {autoScroll === 'off' ? '⏸ Auto' : autoScroll === 'down' ? '↓ Auto' : '→ Auto'}
          </Text>
        </TouchableOpacity>

        {/* Main play/stop button */}
        {isRunning ? (
          <TouchableOpacity onPress={onStop} style={styles.stopBtn}>
            <Text style={styles.playBtnText}>⏹ Stop</Text>
          </TouchableOpacity>
        ) : (
          <TouchableOpacity onPress={onCapture} style={styles.playBtn}>
            <Text style={styles.playBtnText}>▶ Voiceover</Text>
          </TouchableOpacity>
        )}

        {/* Bookmark btn */}
        <TouchableOpacity onPress={onAddToLibrary} style={styles.autoBtn}>
          <Text style={{ fontSize: 18 }}>🔖</Text>
        </TouchableOpacity>
      </SafeAreaView>
    </View>
  );
}

// ─────────────────────────────────────────────────────────────────
// Bubble Overlay
// ─────────────────────────────────────────────────────────────────
function BubbleOverlayView({ bubbles, activeIdx }: {
  bubbles: BubbleOverlay[]; activeIdx: number;
}) {
  if (activeIdx < 0 || activeIdx >= bubbles.length) return null;
  const b = bubbles[activeIdx];

  // Fixed size highlight box centered on bubble
  const BOX_W = 120;
  const BOX_H = 60;
  const cx    = (b.x1 + b.x2) / 2;
  const cy    = (b.y1 + b.y2) / 2;

  return (
    <View style={StyleSheet.absoluteFill} pointerEvents="none">
      {/* Highlight box */}
      <View style={[
        styles.bubbleHighlight,
        {
          left:   cx - BOX_W / 2,
          top:    cy - BOX_H / 2,
          width:  BOX_W,
          height: BOX_H,
        },
      ]} />
      {/* Translation tooltip */}
      <View style={[styles.bubbleTooltip, { left: Math.max(8, cx - 120), top: cy + BOX_H / 2 + 4 }]}>
        <Text style={styles.bubbleTooltipText} numberOfLines={3}>{b.translated}</Text>
      </View>
    </View>
  );
}

// ─────────────────────────────────────────────────────────────────
// Add to Library Modal
// ─────────────────────────────────────────────────────────────────
function AddToLibraryModal({ visible, onClose, onAdd }: {
  visible: boolean; onClose: () => void; onAdd: (withBookmark: boolean) => void;
}) {
  return (
    <Modal visible={visible} transparent animationType="fade">
      <View style={styles.modalOverlay}>
        <View style={styles.modalBox}>
          <Text style={[Typography.h4, { marginBottom: Spacing.md }]}>Add to Library</Text>

          <TouchableOpacity style={styles.modalOption} onPress={() => onAdd(true)}>
            <Text style={{ fontSize: 24 }}>🔖</Text>
            <View style={{ flex: 1, marginLeft: Spacing.md }}>
              <Text style={[Typography.body, { fontWeight: '600' }]}>Save with bookmark</Text>
              <Text style={Typography.caption}>Remember current page</Text>
            </View>
          </TouchableOpacity>

          <TouchableOpacity style={styles.modalOption} onPress={() => onAdd(false)}>
            <Text style={{ fontSize: 24 }}>📚</Text>
            <View style={{ flex: 1, marginLeft: Spacing.md }}>
              <Text style={[Typography.body, { fontWeight: '600' }]}>Save title only</Text>
              <Text style={Typography.caption}>Start from beginning next time</Text>
            </View>
          </TouchableOpacity>

          <TouchableOpacity onPress={onClose} style={styles.modalCancel}>
            <Text style={{ color: Colors.subtext }}>Cancel</Text>
          </TouchableOpacity>
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  container:    { flex: 1, backgroundColor: Colors.background },
  safe:         { flex: 1, backgroundColor: Colors.background },
  searchHeader: { padding: Spacing.md },
  searchRow:    { flexDirection: 'row', paddingHorizontal: Spacing.md, gap: Spacing.sm, marginBottom: Spacing.md },
  searchInput:  {
    flex: 1, backgroundColor: Colors.surfaceVar,
    borderRadius: Radius.md, padding: 12,
    color: Colors.white, fontSize: 15,
  },
  searchBtn: {
    backgroundColor: Colors.blue, borderRadius: Radius.md,
    width: 48, alignItems: 'center', justifyContent: 'center',
  },
  searchBtnText: { fontSize: 20 },
  searchHint:    { flex: 1, alignItems: 'center', justifyContent: 'center', padding: Spacing.xl },
  resultCard: {
    backgroundColor: Colors.surface, borderRadius: Radius.md,
    padding: Spacing.md, marginBottom: Spacing.md,
  },
  sourceBtn: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
    backgroundColor: Colors.surfaceVar, borderRadius: Radius.sm,
    padding: 10,
  },
  sourceBtnText: { color: Colors.white, fontSize: 14, flex: 1 },
  // Browser
  browserBar: {
    backgroundColor: Colors.surface,
    flexDirection: 'row', alignItems: 'center',
    paddingHorizontal: Spacing.sm, paddingVertical: 6,
    borderBottomWidth: 1, borderBottomColor: Colors.divider,
  },
  barBtn:   { paddingHorizontal: Spacing.sm, minWidth: 50, alignItems: 'center' },
  urlInput: {
    flex: 1, backgroundColor: Colors.surfaceVar,
    borderRadius: Radius.sm, paddingHorizontal: 10, paddingVertical: 6,
    color: Colors.white, fontSize: 12,
  },
  statusBar: {
    backgroundColor: Colors.surface2, paddingHorizontal: Spacing.md,
    paddingVertical: 6, borderTopWidth: 1, borderTopColor: Colors.divider,
  },
  bottomBar: {
    backgroundColor: Colors.surface,
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    paddingHorizontal: Spacing.md, paddingVertical: Spacing.sm,
    borderTopWidth: 1, borderTopColor: Colors.divider,
  },
  playBtn: {
    backgroundColor: Colors.blue, borderRadius: Radius.full,
    paddingHorizontal: Spacing.xl, paddingVertical: 12,
  },
  stopBtn: {
    backgroundColor: Colors.surfaceVar, borderRadius: Radius.full,
    paddingHorizontal: Spacing.xl, paddingVertical: 12,
  },
  playBtnText: { color: '#fff', fontWeight: '700', fontSize: 15 },
  autoBtn: { padding: Spacing.sm, minWidth: 52, alignItems: 'center' },
  // Overlay
  bubbleHighlight: {
    position: 'absolute', borderWidth: 2, borderColor: Colors.blue,
    borderRadius: 8, backgroundColor: `${Colors.blue}22`,
  },
  bubbleTooltip: {
    position: 'absolute', backgroundColor: 'rgba(0,0,0,0.85)',
    borderRadius: Radius.sm, padding: 8, maxWidth: 240,
    borderWidth: 1, borderColor: Colors.blue,
  },
  bubbleTooltipText: { color: '#fff', fontSize: 12, lineHeight: 18 },
  // Modal
  modalOverlay: {
    flex: 1, backgroundColor: 'rgba(0,0,0,0.6)',
    alignItems: 'center', justifyContent: 'flex-end',
    paddingBottom: 40,
  },
  modalBox: {
    backgroundColor: Colors.surface, borderRadius: Radius.lg,
    padding: Spacing.lg, width: SW - 40,
  },
  modalOption: {
    flexDirection: 'row', alignItems: 'center',
    paddingVertical: Spacing.md,
    borderBottomWidth: 1, borderBottomColor: Colors.divider,
  },
  modalCancel: { alignItems: 'center', paddingTop: Spacing.md },
});
