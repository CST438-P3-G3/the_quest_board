import { useCallback, useState } from 'react';
import { ActivityIndicator, Pressable, RefreshControl, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useFocusEffect, useLocalSearchParams } from 'expo-router';
import { createHouseholdTask, deleteHousehold, deleteHouseholdTask, getHouseholdTasks, getHouseholds, leaveHousehold, updateHousehold, type Household, type HouseholdTask } from '@/api';

export default function HouseholdDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const householdId = Array.isArray(id) ? id[0] : id;
  const [household, setHousehold] = useState<Household | null>(null);
  const [tasks, setTasks] = useState<HouseholdTask[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [newTask, setNewTask] = useState('');
  const [adding, setAdding] = useState(false);
  const [confirmAction, setConfirmAction] = useState<'delete' | 'leave' | null>(null);
  const [editing, setEditing] = useState(false);
  const [editedName, setEditedName] = useState('');
  const [editedDescription, setEditedDescription] = useState('');
  const [confirmDeleteTaskId, setConfirmDeleteTaskId] = useState<string | null>(null);
  const [pendingDeleteTaskId, setPendingDeleteTaskId] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!householdId) return;
    setLoading(true); setError('');
    try {
      const [households, householdTasks] = await Promise.all([getHouseholds(), getHouseholdTasks(householdId)]);
      setHousehold(households.find((household) => household.id === householdId) ?? null);
      setTasks(householdTasks);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not load this household.'); }
    finally { setLoading(false); }
  }, [householdId]);

  useFocusEffect(useCallback(() => { void load(); }, [load]));

  async function submitTask() {
    const title = newTask.trim();
    if (!householdId || !title) return;
    setSaving(true); setError('');
    try {
      const task = await createHouseholdTask(householdId, title);
      setTasks((current) => [task, ...current]); setNewTask(''); setAdding(false);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not add the task.'); }
    finally { setSaving(false); }
  }

  async function finishMembershipAction() {
    if (!householdId || !confirmAction) return;
    setSaving(true); setError('');
    try {
      if (confirmAction === 'delete') await deleteHousehold(householdId);
      else await leaveHousehold(householdId);
      router.replace('/(tabs)/households' as never);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not update household membership.'); }
    finally { setSaving(false); setConfirmAction(null); }
  }

  async function saveHouseholdDetails() {
    if (!householdId || !editedName.trim()) return;
    setSaving(true); setError('');
    try {
      const updated = await updateHousehold(householdId, { name: editedName.trim(), description: editedDescription.trim() });
      setHousehold(updated); setEditing(false);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not save household details.'); }
    finally { setSaving(false); }
  }

  async function removeTask(taskId: string) {
    if (!householdId) return;
    setPendingDeleteTaskId(taskId); setError('');
    try {
      await deleteHouseholdTask(householdId, taskId);
      setTasks((current) => current.filter((task) => task.id !== taskId));
      setConfirmDeleteTaskId(null);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Could not delete this task.'); }
    finally { setPendingDeleteTaskId(null); }
  }

  const isOwner = household?.role.toUpperCase() === 'OWNER';

  return <SafeAreaView style={styles.screen}>
    <ScrollView contentContainerStyle={styles.content} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => void load()} />}>
      <Pressable accessibilityRole="button" onPress={() => router.back()}><Text style={styles.back}>‹  Back to Households</Text></Pressable>
      {loading && !household ? <ActivityIndicator color="#2563eb" /> : null}
      {error ? <Text accessibilityRole="alert" style={styles.error}>{error}</Text> : null}
      {household ? <>
        <View style={styles.heading}><View style={styles.headingCopy}><Text style={styles.title}>{household.name}</Text><Text style={styles.role}>You are {household.role.toLowerCase()}</Text></View>
          {isOwner ? <View style={styles.headerActions}>
            <Pressable accessibilityRole="button" onPress={() => { setAdding((value) => !value); setEditing(false); setConfirmAction(null); }} style={styles.primaryButton}><Text style={styles.primaryText}>{adding ? 'Cancel' : '+ Add task'}</Text></Pressable>
            <Pressable accessibilityRole="button" onPress={() => { setEditedName(household.name); setEditedDescription(household.description); setEditing((value) => !value); setAdding(false); setConfirmAction(null); }} style={styles.secondaryButton}><Text style={styles.secondaryText}>{editing ? 'Cancel edit' : 'Edit'}</Text></Pressable>
          </View> : null}
        </View>
        {household.description ? <Text style={styles.description}>{household.description}</Text> : null}
        {editing && isOwner ? <View style={styles.editForm}>
          <Text style={styles.inputLabel}>Household name</Text>
          <TextInput accessibilityLabel="Household name" maxLength={120} onChangeText={setEditedName} placeholder="Household name" placeholderTextColor="#94a3b8" style={styles.editInput} value={editedName} />
          <Text style={styles.inputLabel}>Description</Text>
          <TextInput accessibilityLabel="Household description" maxLength={1000} multiline onChangeText={setEditedDescription} placeholder="Description" placeholderTextColor="#94a3b8" style={[styles.editInput, styles.descriptionInput]} value={editedDescription} />
          <View style={styles.editActions}>
            <Pressable accessibilityRole="button" onPress={() => { setConfirmAction('delete'); setEditing(false); }} style={styles.dangerButton}><Text style={styles.dangerText}>Delete household</Text></Pressable>
            <Pressable accessibilityRole="button" disabled={saving || !editedName.trim()} onPress={() => void saveHouseholdDetails()} style={[styles.primaryButton, (saving || !editedName.trim()) && styles.disabled]}><Text style={styles.primaryText}>{saving ? 'Saving…' : 'Save changes'}</Text></Pressable>
          </View>
        </View> : null}
        {adding && isOwner ? <View style={styles.form}><TextInput accessibilityLabel="Task name" autoFocus maxLength={200} onChangeText={setNewTask} onSubmitEditing={() => void submitTask()} placeholder="What needs to be done?" placeholderTextColor="#94a3b8" returnKeyType="done" style={styles.input} value={newTask} />
          <Pressable accessibilityRole="button" disabled={saving || !newTask.trim()} onPress={() => void submitTask()} style={[styles.primaryButton, (saving || !newTask.trim()) && styles.disabled]}><Text style={styles.primaryText}>{saving ? 'Adding…' : 'Add task'}</Text></Pressable></View> : null}
        <Text style={styles.sectionTitle}>Household tasks</Text>
        {!loading && tasks.length === 0 ? <View style={styles.emptyCard}><Text style={styles.emptyText}>No tasks yet.</Text></View> : null}
        <View style={styles.list}>{tasks.map((task) => <View key={task.id} style={styles.taskCard}>
          <View style={styles.taskHeading}><Text style={styles.taskTitle}>{task.title}</Text>
            {isOwner ? <Pressable accessibilityRole="button" onPress={() => setConfirmDeleteTaskId(task.id)} style={styles.dangerButton}><Text style={styles.dangerText}>Delete</Text></Pressable> : null}
          </View>
          {isOwner && confirmDeleteTaskId === task.id ? <View style={styles.taskDeleteConfirm}>
            <Text style={styles.confirmText}>Delete this task?</Text>
            <View style={styles.confirmActions}><Pressable accessibilityRole="button" onPress={() => setConfirmDeleteTaskId(null)} style={styles.secondaryButton}><Text style={styles.secondaryText}>Cancel</Text></Pressable>
              <Pressable accessibilityRole="button" disabled={pendingDeleteTaskId === task.id} onPress={() => void removeTask(task.id)} style={styles.dangerButton}><Text style={styles.dangerText}>{pendingDeleteTaskId === task.id ? 'Deleting…' : 'Delete task'}</Text></Pressable></View>
          </View> : null}
        </View>)}</View>
        {!isOwner ? <View style={styles.membershipActions}><Pressable accessibilityRole="button" onPress={() => { setConfirmAction('leave'); setAdding(false); }} style={styles.dangerButton}><Text style={styles.dangerText}>Leave household</Text></Pressable></View> : null}
        {confirmAction ? <View style={styles.confirmCard}>
          <Text style={styles.confirmText}>{confirmAction === 'delete' ? 'Delete this household and its tasks for all members?' : 'Leave this household? It will no longer appear in your list or home tasks.'}</Text>
          <View style={styles.confirmActions}><Pressable accessibilityRole="button" onPress={() => setConfirmAction(null)} style={styles.secondaryButton}><Text style={styles.secondaryText}>Cancel</Text></Pressable>
            <Pressable accessibilityRole="button" disabled={saving} onPress={() => void finishMembershipAction()} style={styles.dangerButton}><Text style={styles.dangerText}>{saving ? 'Please wait…' : confirmAction === 'delete' ? 'Delete' : 'Leave'}</Text></Pressable></View>
        </View> : null}
      </> : null}
    </ScrollView>
  </SafeAreaView>;
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#f8fafc' }, content: { width: '100%', maxWidth: 680, alignSelf: 'center', padding: 24, gap: 16 },
  back: { color: '#2563eb', fontSize: 16, fontWeight: '600', marginBottom: 4 }, heading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 }, headingCopy: { flex: 1, gap: 5 }, headerActions: { alignItems: 'flex-end', gap: 8 },
  title: { color: '#0f172a', fontSize: 28, fontWeight: '700' }, role: { color: '#64748b', fontSize: 14 }, description: { color: '#475569', fontSize: 15, lineHeight: 22 }, sectionTitle: { color: '#0f172a', fontSize: 20, fontWeight: '700', marginTop: 8 },
  primaryButton: { alignSelf: 'flex-start', borderRadius: 9, backgroundColor: '#2563eb', paddingHorizontal: 16, paddingVertical: 11 }, primaryText: { color: '#fff', fontSize: 15, fontWeight: '700' }, form: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  input: { flex: 1, minHeight: 46, borderWidth: 1, borderColor: '#cbd5e1', borderRadius: 9, backgroundColor: '#fff', color: '#0f172a', fontSize: 16, paddingHorizontal: 12 }, disabled: { opacity: 0.55 }, list: { gap: 10 }, taskCard: { borderRadius: 11, backgroundColor: '#fff', padding: 16, borderWidth: 1, borderColor: '#e2e8f0' }, taskTitle: { color: '#0f172a', fontSize: 16, fontWeight: '600' },
  editForm: { gap: 10, borderWidth: 1, borderColor: '#cbd5e1', borderRadius: 11, backgroundColor: '#fff', padding: 16 }, inputLabel: { color: '#334155', fontSize: 14, fontWeight: '600' }, editInput: { minHeight: 44, borderWidth: 1, borderColor: '#cbd5e1', borderRadius: 8, color: '#0f172a', paddingHorizontal: 12, fontSize: 15 }, descriptionInput: { minHeight: 88, paddingVertical: 10, textAlignVertical: 'top' }, editActions: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, marginTop: 8 },
  taskHeading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 }, taskDeleteConfirm: { gap: 10, marginTop: 12, paddingTop: 12, borderTopWidth: 1, borderTopColor: '#fee2e2' },
  emptyCard: { borderRadius: 11, backgroundColor: '#fff', padding: 18 }, emptyText: { color: '#64748b' }, membershipActions: { marginTop: 12 }, dangerButton: { alignSelf: 'flex-start', borderRadius: 9, backgroundColor: '#fee2e2', paddingHorizontal: 14, paddingVertical: 10 }, dangerText: { color: '#b91c1c', fontSize: 14, fontWeight: '700' },
  confirmCard: { gap: 12, borderRadius: 11, borderWidth: 1, borderColor: '#fecaca', backgroundColor: '#fff', padding: 16 }, confirmText: { color: '#334155', fontSize: 15, lineHeight: 21 }, confirmActions: { flexDirection: 'row', justifyContent: 'flex-end', alignItems: 'center', gap: 10 }, secondaryButton: { borderRadius: 9, backgroundColor: '#e2e8f0', paddingHorizontal: 14, paddingVertical: 10 }, secondaryText: { color: '#334155', fontSize: 14, fontWeight: '600' },
  error: { color: '#b91c1c', backgroundColor: '#fef2f2', borderRadius: 10, padding: 12 },
});
