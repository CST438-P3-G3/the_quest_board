import { useCallback, useState } from 'react';
import { ActivityIndicator, Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useFocusEffect } from 'expo-router';
import { getAvailableHouseholds, getHouseholds, joinHousehold, type AvailableHousehold, type Household } from '@/api';

export default function HouseholdsScreen() {
  const [households, setHouseholds] = useState<Household[]>([]);
  const [availableHouseholds, setAvailableHouseholds] = useState<AvailableHousehold[]>([]);
  const [loading, setLoading] = useState(true);
  const [joiningId, setJoiningId] = useState<string | null>(null);
  const [error, setError] = useState('');

  const loadHouseholds = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const membership = await getHouseholds();
      setHouseholds(membership);
      setAvailableHouseholds(membership.length === 0 ? await getAvailableHouseholds() : []);
    }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not load households.'); }
    finally { setLoading(false); }
  }, []);
  useFocusEffect(useCallback(() => { void loadHouseholds(); }, [loadHouseholds]));

  async function joinExistingHousehold(householdId: string) {
    setJoiningId(householdId);
    setError('');
    try {
      const joined = await joinHousehold(householdId);
      setHouseholds([joined]);
      setAvailableHouseholds([]);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not join this household.');
    } finally {
      setJoiningId(null);
    }
  }

  return (
    <SafeAreaView style={styles.screen}>
      <ScrollView contentContainerStyle={styles.content} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => void loadHouseholds()} />}>
        <View style={styles.headingRow}>
          <View style={styles.headingCopy}>
            <Text style={styles.title}>Households</Text>
            <Text style={styles.subtitle}>{households.length > 0 ? 'Households you belong to on Quest Board.' : 'Join an existing household or create your own.'}</Text>
          </View>
          {households.length === 0 ? <Pressable accessibilityRole="button" onPress={() => router.push('/create-household' as never)} style={({ pressed }) => [styles.createButton, pressed && styles.pressed]}>
            <Text style={styles.createButtonText}>+ Create</Text>
          </Pressable> : null}
        </View>
        {loading && households.length === 0 ? <ActivityIndicator color="#2563eb" /> : null}
        {error ? <Text accessibilityRole="alert" style={styles.error}>{error}</Text> : null}
        {error.toLowerCase().includes('sign in again') ? <Pressable accessibilityRole="button" onPress={() => router.replace('/log-in')}><Text style={styles.signIn}>Sign in again</Text></Pressable> : null}
        {!loading && !error && households.length === 0 ? <View style={styles.sectionHeading}>
          <Text style={styles.sectionTitle}>Join a household</Text>
          <Text style={styles.sectionDescription}>Choose one of the existing households below.</Text>
        </View> : null}
        {!loading && !error && households.length === 0 && availableHouseholds.length === 0 ? <View style={styles.emptyCard}>
          <Text style={styles.emptyTitle}>No households to join yet</Text>
          <Text style={styles.emptyText}>Create a household and it will appear here for others to join.</Text>
        </View> : null}
        {households.length === 0 ? <View style={styles.list}>{availableHouseholds.map((household) => <View key={household.id} style={styles.card}>
          <View style={styles.cardHeading}><Text style={styles.orgName}>{household.name}</Text><Text style={styles.memberCount}>{household.memberCount} {household.memberCount === 1 ? 'member' : 'members'}</Text></View>
          {household.description ? <Text style={styles.description}>{household.description}</Text> : null}
          <Pressable accessibilityRole="button" disabled={joiningId !== null} onPress={() => void joinExistingHousehold(household.id)} style={({ pressed }) => [styles.joinButton, (pressed || joiningId === household.id) && styles.pressed, joiningId !== null && styles.disabled]}>
            <Text style={styles.joinButtonText}>{joiningId === household.id ? 'Joining…' : 'Join household'}</Text>
          </Pressable>
        </View>)}</View> : null}
        <View style={styles.list}>{households.map((household) => <Pressable key={household.id} accessibilityRole="button" onPress={() => router.push({ pathname: '/household-detail', params: { id: household.id } } as never)} style={({ pressed }) => [styles.card, pressed && styles.pressed]}>
          <View style={styles.cardHeading}><Text style={styles.orgName}>{household.name}</Text><Text style={styles.role}>{household.role.toLowerCase()}</Text></View>
          {household.description ? <Text style={styles.description}>{household.description}</Text> : null}
          <Text style={styles.openHint}>Open household ›</Text>
        </Pressable>)}</View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#f8fafc' },
  content: { width: '100%', maxWidth: 680, alignSelf: 'center', padding: 24, gap: 18 },
  headingRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  headingCopy: { flex: 1, gap: 5 },
  title: { color: '#0f172a', fontSize: 30, fontWeight: '700' },
  subtitle: { color: '#64748b', fontSize: 15 },
  sectionHeading: { gap: 5, marginTop: 4 },
  sectionTitle: { color: '#0f172a', fontSize: 20, fontWeight: '700' },
  sectionDescription: { color: '#64748b', fontSize: 14, lineHeight: 20 },
  createButton: { borderRadius: 10, backgroundColor: '#2563eb', paddingHorizontal: 16, paddingVertical: 12 },
  createButtonText: { color: '#fff', fontSize: 15, fontWeight: '700' },
  pressed: { opacity: 0.78 }, list: { gap: 12 },
  card: { gap: 8, borderRadius: 14, backgroundColor: '#fff', padding: 18, borderWidth: 1, borderColor: '#e2e8f0' },
  cardHeading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  orgName: { flex: 1, color: '#0f172a', fontSize: 18, fontWeight: '700' },
  role: { color: '#1d4ed8', backgroundColor: '#eff6ff', overflow: 'hidden', borderRadius: 20, paddingHorizontal: 10, paddingVertical: 4, fontSize: 12, fontWeight: '700' },
  memberCount: { color: '#64748b', fontSize: 13 },
  joinButton: { alignSelf: 'flex-start', borderRadius: 9, backgroundColor: '#2563eb', paddingHorizontal: 15, paddingVertical: 10, marginTop: 4 },
  joinButtonText: { color: '#fff', fontSize: 14, fontWeight: '700' },
  disabled: { opacity: 0.55 },
  description: { color: '#475569', fontSize: 15, lineHeight: 22 },
  openHint: { color: '#2563eb', fontSize: 14, fontWeight: '600', marginTop: 4 },
  emptyCard: { alignItems: 'center', gap: 8, borderRadius: 14, backgroundColor: '#fff', borderWidth: 1, borderColor: '#e2e8f0', padding: 26 },
  emptyTitle: { color: '#0f172a', fontSize: 18, fontWeight: '700' }, emptyText: { color: '#64748b', textAlign: 'center', lineHeight: 22 },
  error: { color: '#b91c1c', backgroundColor: '#fef2f2', borderRadius: 10, padding: 12 },
  signIn: { color: '#2563eb', fontSize: 16, fontWeight: '700' },
});
