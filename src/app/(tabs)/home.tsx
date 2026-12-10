import { useCallback, useState } from 'react';
import { ActivityIndicator, Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect } from 'expo-router';
import { getMyTasks, getHouseholds, setTaskCompletion, type Household, type HouseholdTask } from '@/api';

export default function TasksScreen() {
  const [tasks, setTasks] = useState<HouseholdTask[]>([]);
  const [households, setHouseholds] = useState<Household[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [pendingTaskId, setPendingTaskId] = useState<string | null>(null);

  const loadTasks = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [householdList, taskList] = await Promise.all([getHouseholds(), getMyTasks()]);
      setHouseholds(householdList); setTasks(taskList);
    }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not load tasks.'); }
    finally { setLoading(false); }
  }, []);

  useFocusEffect(useCallback(() => { void loadTasks(); }, [loadTasks]));

  const groupedTasks = households.map((household) => ({
    id: household.id,
    name: household.name,
    tasks: tasks.filter((task) => task.householdId === household.id),
  }));

  async function toggleTask(task: HouseholdTask) {
    const completed = !task.completed;
    setTasks((current) => current.map((item) => item.id === task.id ? { ...item, completed } : item));
    setPendingTaskId(task.id); setError('');
    try { await setTaskCompletion(task.id, completed); }
    catch (cause) {
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, completed: task.completed } : item));
      setError(cause instanceof Error ? cause.message : 'Could not update this task.');
    } finally { setPendingTaskId(null); }
  }

  return (
    <SafeAreaView style={styles.screen}>
      <ScrollView contentContainerStyle={styles.content} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => void loadTasks()} />}>
        <Text style={styles.title}>Home</Text>
        {loading && tasks.length === 0 ? <ActivityIndicator color="#2563eb" /> : null}
        {error ? <Text accessibilityRole="alert" style={styles.error}>{error}</Text> : null}
        {!loading && !error && households.length === 0 ? <View style={styles.emptyCard}>
          <Text style={styles.emptyTitle}>No tasks yet</Text>
          <Text style={styles.emptyText}>Join or create a household to see its tasks here.</Text>
        </View> : null}
        <View style={styles.householdList}>{groupedTasks.map((group) => <View key={group.id} style={styles.householdCard}>
          <View style={styles.householdHeader}><Text style={styles.householdTitle}>{group.name}</Text></View>
          <View style={styles.taskList}>{group.tasks.map((task, index) => <View key={task.id}>
            <View style={[styles.taskRow, index < group.tasks.length - 1 && styles.taskDivider]}>
              <Pressable accessibilityRole="checkbox" accessibilityLabel={`${task.completed ? 'Mark' : 'Complete'} ${task.title}`} accessibilityState={{ checked: task.completed, disabled: pendingTaskId === task.id }} disabled={pendingTaskId === task.id} onPress={() => void toggleTask(task)} style={styles.checkTarget}>
                <View style={[styles.checkCircle, task.completed && styles.checkedCircle]}>{task.completed ? <Text style={styles.checkMark}>✓</Text> : null}</View>
              </Pressable>
              <Text style={[styles.taskText, task.completed && styles.completedTask]}>{task.title}</Text>
            </View>
          </View>)}</View>
        </View>)}</View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    backgroundColor: '#f8fafc',
  },
  content: { width: '100%', maxWidth: 640, alignSelf: 'center', padding: 24, gap: 16 },
  title: {
    color: '#0f172a',
    fontSize: 32,
    fontWeight: '700',
  },
  householdList: { gap: 12 },
  householdCard: { gap: 8, borderRadius: 14, backgroundColor: '#fff', padding: 18, borderWidth: 1, borderColor: '#e2e8f0' },
  householdHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, paddingBottom: 8 },
  householdTitle: { flex: 1, color: '#0f172a', fontSize: 18, fontWeight: '700' },
  taskList: { gap: 0 },
  taskRow: { flexDirection: 'row', alignItems: 'center', gap: 8, minHeight: 42 },
  taskDivider: { borderBottomWidth: 1, borderBottomColor: '#f1f5f9' },
  checkTarget: { width: 30, height: 30, alignItems: 'center', justifyContent: 'center' },
  checkCircle: { width: 17, height: 17, borderWidth: 1.5, borderColor: '#0f172a', borderRadius: 99, alignItems: 'center', justifyContent: 'center', backgroundColor: '#fff' },
  checkedCircle: { backgroundColor: '#2563eb', borderColor: '#1d4ed8' },
  checkMark: { color: '#fff', fontSize: 12, lineHeight: 14, fontWeight: '700' },
  taskText: { flex: 1, color: '#0f172a', fontSize: 16 },
  completedTask: { textDecorationLine: 'line-through', color: '#475569' },
  emptyCard: { alignItems: 'center', gap: 8, borderRadius: 14, backgroundColor: '#fff', borderWidth: 1, borderColor: '#e2e8f0', padding: 26 },
  emptyTitle: { color: '#0f172a', fontSize: 18, fontWeight: '700' },
  emptyText: { color: '#64748b', textAlign: 'center' },
  error: { color: '#b91c1c', backgroundColor: '#fef2f2', borderRadius: 10, padding: 12 },
});
