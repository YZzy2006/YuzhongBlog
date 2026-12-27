<template>
  <el-card class="steam-library-settings" v-loading="loading">
    <template #header><div class="steam-settings-title"><strong>{{ $t('gameLibrary.steamSettings') }}</strong><el-tag :type="status.running ? 'warning' : 'info'">{{ status.running ? $t('gameLibrary.syncRunning') : $t('gameLibrary.syncIdle') }}</el-tag></div></template>
    <p class="steam-settings-help">{{ $t('gameLibrary.steamHelp') }} <a href="https://steamcommunity.com/dev/apikey" target="_blank" rel="noopener noreferrer">{{ $t('gameLibrary.getApiKey') }} ↗</a></p>
    <el-alert v-if="saved.environmentKeyConfigured" :title="$t('gameLibrary.environmentKeyNotice')" type="info" :closable="false" show-icon />
    <el-form label-position="top" @submit.prevent="save">
      <div class="steam-settings-fields">
        <el-form-item :label="$t('gameLibrary.steamIdentity')"><el-input v-model="form.steamIdentity" maxlength="200" :disabled="busy" placeholder="https://steamcommunity.com/profiles/..." autocomplete="off" /></el-form-item>
        <el-form-item :label="$t('gameLibrary.apiKey')"><el-input v-model="form.apiKey" type="password" show-password maxlength="64" :disabled="busy || saved.environmentKeyConfigured" :placeholder="saved.environmentKeyConfigured ? $t('gameLibrary.environmentKeyPlaceholder') : configured ? $t('gameLibrary.keyConfigured') : $t('gameLibrary.enterKey')" autocomplete="new-password" /></el-form-item>
        <el-form-item :label="$t('gameLibrary.autoSync')"><el-switch v-model="form.enabled" :disabled="busy" /><span class="steam-form-note">{{ $t('gameLibrary.autoSyncNote') }}</span></el-form-item>
        <el-form-item :label="$t('gameLibrary.interval')"><el-input-number v-model="form.intervalHours" :min="1" :max="168" :disabled="busy" /></el-form-item>
      </div>
      <div class="steam-settings-actions"><el-button type="primary" native-type="submit" :loading="saving" :disabled="testing || status.running">{{ $t('gameLibrary.saveSettings') }}</el-button><el-button :loading="testing" :disabled="busy || dirty || !configured || !saved.steamId" @click="test">{{ $t('gameLibrary.testConnection') }}</el-button><el-button :loading="status.running || submittingSync" :disabled="busy || dirty || !configured || !saved.steamId" @click="sync">{{ $t('gameLibrary.syncNow') }}</el-button><el-button :disabled="busy" @click="refreshStatus">{{ $t('gameLibrary.refreshStatus') }}</el-button><el-button v-if="saved.databaseKeyConfigured ?? configured" type="danger" text :disabled="busy" @click="clearKey">{{ $t(saved.environmentKeyConfigured ? 'gameLibrary.clearDatabaseKey' : 'gameLibrary.clearKey') }}</el-button></div>
    </el-form>
    <p class="steam-settings-help">{{ $t('gameLibrary.saveBeforeTest') }}</p>
    <el-alert v-if="testResult" :title="$t('gameLibrary.testSuccess', { count: testResult.gameCount })" type="success" :closable="false" show-icon />
    <el-alert v-if="status.errorCode" :title="errorMessage(status.errorCode)" type="warning" :closable="false" show-icon />
    <div v-if="coverStatus.enabled" class="steam-cover-cache">
      <p class="steam-settings-help">{{ $t('gameLibrary.coverCacheProgress', { stored: coverStatus.stored, total: coverStatus.total }) }}<span v-if="coverStatus.failed"> · {{ $t('gameLibrary.coverCacheFailed', { count: coverStatus.failed }) }}</span></p>
      <el-alert v-if="!coverStatus.storageConfigured" :title="$t('gameLibrary.coverStorageMissing')" type="warning" :closable="false" />
      <el-button v-if="coverStatus.downloadEnabled && coverStatus.storageConfigured" size="small" :loading="coverStatus.running" @click="retryCovers">{{ $t('gameLibrary.retryCoverCache') }}</el-button>
    </div>
    <p class="steam-settings-help">{{ $t('gameLibrary.lastSync') }}：{{ time(status.lastSuccessAt) }} · {{ $t('gameLibrary.lastAttempt') }}：{{ time(status.lastAttemptAt) }}</p>
  </el-card>
</template>
<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus/es/components/message/index.mjs'
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs'
import { getSteamSettings, saveSteamSettings, testSteamConnection, syncSteamLibrary, getSteamSyncStatus, getSteamCoverCacheStatus, retrySteamCoverCache } from '../../api/gameLibrary'
const emit = defineEmits(['changed']), { t, te, locale } = useI18n()
const form = reactive({ steamIdentity: '', apiKey: '', enabled: false, intervalHours: 6 }), saved = ref({}), status = ref({}), configured = ref(false), loading = ref(true), saving = ref(false), testing = ref(false), submittingSync = ref(false), testResult = ref(null)
const busy = computed(() => saving.value || testing.value || submittingSync.value || status.value.running)
const dirty = computed(() => Boolean(form.apiKey) || form.steamIdentity !== (saved.value.steamId || '') || form.enabled !== Boolean(saved.value.enabled) || form.intervalHours !== (saved.value.intervalHours || 6))
let timer, coverTimer, disposed = false
const coverStatus = ref({})
const time = n => n ? new Date(n).toLocaleString(locale.value === 'en-US' ? 'en-GB' : 'zh-CN', { hour12: false }) : t('gameLibrary.never')
const errorMessage = code => te(`gameLibrary.error_${code}`) ? t(`gameLibrary.error_${code}`) : t('gameLibrary.syncFailed')
async function loadSettings(prefill = false) {
  const data = await getSteamSettings(); if (disposed) return
  saved.value = data; configured.value = data.apiKeyConfigured
  Object.assign(form, { steamIdentity: data.steamId || (prefill ? '76561199743097983' : ''), apiKey: '', enabled: data.enabled, intervalHours: data.intervalHours })
}
async function refreshStatus() {
  try {
    const previous = status.value.running, data = await getSteamSyncStatus(); if (disposed) return
    status.value = data; clearTimeout(timer)
    if (data.running) timer = setTimeout(refreshStatus, 2000)
    else if (previous) { if (!dirty.value) await loadSettings(); emit('changed'); await refreshCovers() }
  } catch { if (!disposed) { clearTimeout(timer); ElMessage.error(t('gameLibrary.loadFailed')) } }
}
async function refreshCovers() {
  try { const data = await getSteamCoverCacheStatus(); if (disposed) return; coverStatus.value = data; clearTimeout(coverTimer); if (data.running || data.downloadEnabled && data.pending > 0 && data.storageConfigured) coverTimer = setTimeout(refreshCovers, 2000) } catch { clearTimeout(coverTimer) }
}
async function retryCovers() { try { await retrySteamCoverCache(); await refreshCovers() } catch { ElMessage.error(t('gameLibrary.coverCacheRetryFailed')) } }
async function save() {
  if (busy.value) return; saving.value = true
  try { await saveSteamSettings({ ...form, expectedVersion: saved.value.settingsVersion }); if (!disposed) { await loadSettings(); await refreshStatus(); testResult.value = null; emit('changed'); ElMessage.success(t('gameLibrary.saved')) } }
  catch (e) { if (!disposed) ElMessage.error(e.message || t('gameLibrary.saveFailed')) }
  finally { if (!disposed) saving.value = false }
}
async function test() {
  if (busy.value || dirty.value) return; testing.value = true; testResult.value = null
  try { const result = await testSteamConnection(); if (!disposed) testResult.value = result } catch (e) { if (!disposed) ElMessage.error(e.message || t('gameLibrary.syncFailed')) } finally { if (!disposed) testing.value = false }
}
async function sync() {
  if (busy.value || dirty.value) return
  submittingSync.value = true
  try { const data = await syncSteamLibrary(); if (!disposed) { status.value = data; if (data.running) { clearTimeout(timer); timer = setTimeout(refreshStatus, 1000) } else { await loadSettings(); emit('changed') } } } catch (e) { if (!disposed) { ElMessage.error(e.message || t('gameLibrary.syncFailed')); await refreshStatus() } } finally { if (!disposed) submittingSync.value = false }
}
async function clearKey() {
  try { await ElMessageBox.confirm(t(saved.value.environmentKeyConfigured ? 'gameLibrary.clearDatabaseKeyConfirm' : 'gameLibrary.clearKeyConfirm'), t(saved.value.environmentKeyConfigured ? 'gameLibrary.clearDatabaseKey' : 'gameLibrary.clearKey'), { type: 'warning' }) } catch { return }
  saving.value = true
  try { await saveSteamSettings({ steamIdentity: saved.value.steamId || '', clearApiKey: true, enabled: false, intervalHours: saved.value.intervalHours, expectedVersion: saved.value.settingsVersion }); if (!disposed) { await loadSettings(); await refreshStatus(); ElMessage.success(t('gameLibrary.saved')) } } catch (e) { if (!disposed) ElMessage.error(e.message || t('gameLibrary.saveFailed')) } finally { if (!disposed) saving.value = false }
}
onMounted(async () => { try { await loadSettings(true); await refreshStatus(); await refreshCovers() } catch { if (!disposed) ElMessage.error(t('gameLibrary.loadFailed')) } finally { if (!disposed) loading.value = false } })
onBeforeUnmount(() => { disposed = true; clearTimeout(timer); clearTimeout(coverTimer); form.apiKey = '' })
</script>
<style scoped>
.steam-library-settings { margin-bottom: 22px; }
.steam-settings-title, .steam-settings-actions { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.steam-settings-title { justify-content: space-between; }
.steam-settings-fields { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 0 20px; }
.steam-settings-help { font-size: 12px; line-height: 1.8; color: var(--el-text-color-secondary); margin: 12px 0; overflow-wrap: anywhere; }
.steam-settings-help a { color: #6366f1; }
.steam-form-note { margin-left: 10px; font-size: 12px; color: var(--el-text-color-secondary); }
.steam-settings-actions :deep(.el-button) { margin: 0; }
@media(max-width:700px){.steam-settings-fields{grid-template-columns:minmax(0,1fr);}.steam-form-note{margin-left:8px;}}
</style>
