<template>
  <el-card class="dashboard-card traffic-overview" v-loading="loading">
    <template #header>
      <div class="traffic-heading"><div><strong>{{ $t('traffic.title') }}</strong><p>{{ $t('traffic.coverage') }}</p></div>
        <el-button size="small" :loading="loading" @click="refresh">{{ $t('traffic.refresh') }}</el-button>
      </div>
    </template>
    <el-alert v-if="loadError" :title="$t('traffic.loadFailed')" type="error" :closable="false" show-icon />
    <el-alert v-if="summary && !summary.collector.enabled" :title="$t('traffic.disabled')" type="warning" :closable="false" show-icon />
    <el-alert v-if="summary && (!summary.collector.writeHealthy || !summary.collector.maintenanceHealthy)" :title="$t('traffic.workerError')" type="error" :closable="false" show-icon />
    <el-alert v-if="summary?.collector.dropped" :title="$t('traffic.droppedNotice', { count: summary.collector.dropped })" type="warning" :closable="false" show-icon />
    <el-alert v-if="summary && (!summary.geo.ipv4 || !summary.geo.ipv6)" :title="$t('traffic.geoMissing')" type="info" :closable="false" show-icon />
    <form class="traffic-range" @submit.prevent="refresh">
      <el-date-picker v-model="dates" type="daterange" value-format="YYYY-MM-DD" :start-placeholder="$t('traffic.from')" :end-placeholder="$t('traffic.to')" :disabled="loading" clearable />
      <el-button native-type="submit" type="primary" :loading="loading">{{ $t('traffic.applyRange') }}</el-button>
      <span class="traffic-muted">{{ $t('traffic.defaultRange') }} · {{ summary?.zone || 'Asia/Shanghai' }}</span>
    </form>
    <div class="traffic-metrics">
      <div v-for="item in metrics" :key="item.key" class="traffic-metric" :data-metric="item.key"><span>{{ $t(`traffic.${item.key}`) }}</span><strong>{{ item.value.toLocaleString() }}</strong></div>
    </div>
    <el-tabs v-model="view">
      <el-tab-pane :label="$t('traffic.overview')" name="overview">
        <div class="traffic-overview-grid">
          <div class="traffic-subcard"><h3>{{ $t('traffic.trend') }}</h3>
            <div v-if="summary?.requests" class="traffic-trend" :aria-label="$t('traffic.trend')">
              <div v-for="point in summary.trend" :key="point.day" class="traffic-trend-point" :title="`${point.day}: ${point.requests}`">
                <span class="traffic-trend-count">{{ point.requests }}</span><div class="traffic-trend-track"><span :style="{ height: `${point.requests / peak * 100}%` }"></span></div><span>{{ point.day.slice(5) }}</span>
              </div>
            </div>
            <el-empty v-else :description="$t('traffic.noData')" :image-size="64" />
          </div>
          <div class="traffic-subcard"><h3>{{ $t('traffic.topIps') }}</h3>
            <el-table :data="summary?.topIps || []" size="small" max-height="260" :empty-text="$t('traffic.noData')">
              <el-table-column prop="ip" label="IP" min-width="140"><template #default="{ row }"><el-button link type="primary" :disabled="logsLoading" @click="applyIp(row.ip)">{{ row.ip }}</el-button></template></el-table-column>
              <el-table-column prop="requests" :label="$t('traffic.requests')" width="90" />
              <el-table-column :label="$t('traffic.recentMinute')" width="110"><template #default="{ row }"><el-tag :type="row.recentRequests >= 60 ? 'danger' : 'info'" size="small">{{ row.recentRequests }}</el-tag></template></el-table-column>
            </el-table>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane :label="$t('traffic.logs')" name="logs" lazy>
        <form class="traffic-filters" @submit.prevent="searchLogs">
          <el-input v-model="filters.ip" :placeholder="$t('traffic.ipPlaceholder')" clearable :disabled="logsLoading" maxlength="64" />
          <el-input v-model="filters.path" :placeholder="$t('traffic.pathPlaceholder')" clearable :disabled="logsLoading" maxlength="256" />
          <el-select v-model="filters.status" :placeholder="$t('traffic.allStatuses')" clearable :disabled="logsLoading">
            <el-option :label="$t('traffic.errors')" value="errors" /><el-option label="4xx" value="4xx" /><el-option label="5xx" value="5xx" /><el-option label="403" value="403" /><el-option label="429" value="429" />
          </el-select>
          <div class="traffic-filter-buttons"><el-button type="primary" native-type="submit" :loading="logsLoading">{{ $t('traffic.search') }}</el-button><el-button :disabled="logsLoading" @click="resetLogs">{{ $t('traffic.reset') }}</el-button></div>
        </form>
        <el-table class="traffic-log-table" :data="rows" v-loading="logsLoading" row-key="id" size="small" stripe max-height="440" :empty-text="$t('traffic.noData')">
          <el-table-column type="expand"><template #default="{ row }"><dl class="traffic-details">
            <dt>{{ $t('traffic.site') }}</dt><dd>{{ row.siteHost }}</dd><dt>{{ $t('traffic.peer') }}</dt><dd>{{ row.peerIp }} · {{ row.ipSource }}</dd>
            <dt>{{ $t('traffic.referrer') }}</dt><dd>{{ row.referrerOrigin || '—' }}</dd><dt>User-Agent</dt><dd>{{ row.userAgent || '—' }}</dd>
          </dl></template></el-table-column>
          <el-table-column :label="$t('traffic.time')" min-width="175"><template #default="{ row }">{{ time(row.occurredAt) }}</template></el-table-column>
          <el-table-column prop="ipAddress" label="IP" min-width="180"><template #default="{ row }"><div class="traffic-ip"><span>{{ row.ipAddress }}</span><CopyButton :text="row.ipAddress" :size="26" /></div></template></el-table-column>
          <el-table-column :label="$t('traffic.location')" min-width="190"><template #default="{ row }">{{ location(row) }}</template></el-table-column>
          <el-table-column :label="$t('traffic.device')" min-width="220"><template #default="{ row }"><div>{{ $t(`traffic.device_${row.deviceType.toLowerCase()}`) }} · {{ row.deviceModel || $t('traffic.unknownModel') }}</div><span class="traffic-muted">{{ [row.os, row.browser].filter(Boolean).join(' / ') || $t('traffic.unknown') }}</span></template></el-table-column>
          <el-table-column :label="$t('traffic.path')" min-width="230" show-overflow-tooltip><template #default="{ row }">{{ row.method }} {{ row.path }}</template></el-table-column>
          <el-table-column :label="$t('traffic.status')" width="90"><template #default="{ row }"><el-tag :type="row.status >= 500 || row.status === 403 || row.status === 429 ? 'danger' : row.status >= 400 ? 'warning' : 'success'" size="small">{{ row.status }}</el-tag></template></el-table-column>
          <el-table-column prop="durationMs" :label="$t('traffic.duration')" width="100" />
        </el-table>
        <el-pagination class="traffic-pagination" small layout="total, prev, pager, next" :total="total" :page-size="20" v-model:current-page="page" :disabled="logsLoading" @current-change="loadRows" />
        <p class="traffic-muted traffic-explanation">{{ $t('traffic.identificationNote') }}</p>
      </el-tab-pane>
    </el-tabs>
    <p v-if="summary" class="traffic-footer">{{ $t('traffic.collectorStatus', { queued: summary.collector.queued, capacity: summary.collector.capacity, written: summary.collector.written, days: summary.collector.retentionDays, max: summary.collector.maxRecords }) }}</p>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus/es/components/message/index.mjs'
import { getTrafficSummary, getTrafficLogs } from '../../api/traffic'
import CopyButton from '../CopyButton.vue'
const { t, locale } = useI18n()
const summary = ref(null), rows = ref([]), total = ref(0), page = ref(1), dates = ref([]), view = ref('overview')
const loading = ref(false), logsLoading = ref(false), loadError = ref(false)
const filters = reactive({ ip: '', path: '', status: '' })
const activeWindow = ref({})
let disposed = false, sequence = 0
onBeforeUnmount(() => { disposed = true; sequence++ })
const metrics = computed(() => ['requests', 'uniqueIps', 'errors', 'blocked'].map(key => ({ key, value: Number(summary.value?.[key] || 0) })))
const peak = computed(() => Math.max(1, ...(summary.value?.trend || []).map(point => point.requests)))
function time(value) { return value ? new Date(value).toLocaleString(locale.value === 'en-US' ? 'en-GB' : 'zh-CN', { timeZone: summary.value?.zone || 'Asia/Shanghai', hour12: false }) : '—' }
function location(row) { return row.location || t(row.locationKind === 'LOCAL' ? 'traffic.local' : row.locationKind === 'RESERVED' ? 'traffic.reserved' : 'traffic.unknown') }
async function loadRows() {
  const id = ++sequence; logsLoading.value = true
  try {
    const result = await getTrafficLogs({ ...activeWindow.value, ip: filters.ip || undefined, path: filters.path || undefined, status: filters.status || undefined, page: page.value - 1, size: 20 })
    if (!disposed && id === sequence) { rows.value = result.content || []; total.value = result.totalElements || 0 }
  } catch {
    if (!disposed && id === sequence) { rows.value = []; total.value = 0; ElMessage.error(t('traffic.loadFailed')) }
  } finally { if (!disposed && id === sequence) logsLoading.value = false }
}
async function refresh() {
  if (loading.value) return
  loading.value = true; loadError.value = false; page.value = 1
  try {
    const params = dates.value?.length === 2 ? { from: dates.value[0], to: dates.value[1] } : {}
    const result = await getTrafficSummary(params)
    if (disposed) return
    summary.value = result; activeWindow.value = { from: result.from, to: result.to }; await loadRows()
  } catch {
    if (!disposed) { loadError.value = true; ElMessage.error(t('traffic.loadFailed')) }
  } finally { if (!disposed) loading.value = false }
}
function searchLogs() { page.value = 1; return loadRows() }
function resetLogs() { Object.assign(filters, { ip: '', path: '', status: '' }); return searchLogs() }
function applyIp(ip) { filters.ip = ip; view.value = 'logs'; return searchLogs() }
onMounted(refresh)
defineExpose({ refresh })
</script>

<style scoped>
.traffic-overview { margin-bottom: 20px; min-width: 0; }
.traffic-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.traffic-heading p { margin: 7px 0 0; color: var(--el-text-color-secondary); font-size: 12px; font-weight: 400; }
.traffic-range { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin: 18px 0; }
.traffic-range :deep(.el-date-editor) { max-width: 100%; flex: 0 1 340px; }
.traffic-muted { color: var(--el-text-color-secondary); font-size: 12px; }
.traffic-metrics { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin-bottom: 20px; }
.traffic-metric { padding: 14px 16px; border: 1px solid var(--el-border-color-light); border-radius: 13px; background: var(--el-fill-color-lighter); }
.traffic-metric span { font-size: 12px; color: var(--el-text-color-secondary); }
.traffic-metric strong { display: block; font-size: 26px; color: #6366f1; margin-top: 4px; }
.traffic-overview-grid { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 18px; }
.traffic-subcard { min-width: 0; padding: 16px; border: 1px solid var(--el-border-color-light); border-radius: 13px; }
.traffic-subcard h3 { margin: 0 0 14px; font-size: 14px; }
.traffic-trend { display: flex; gap: 12px; overflow-x: auto; align-items: flex-end; min-height: 190px; }
.traffic-trend-point { flex: 1 0 34px; max-width: 90px; text-align: center; font-size: 11px; color: var(--el-text-color-secondary); }
.traffic-trend-count { display: block; margin-bottom: 5px; }
.traffic-trend-track { display: flex; align-items: flex-end; height: 135px; padding: 0 8px; }
.traffic-trend-track span { width: 100%; min-width: 8px; border-radius: 5px 5px 0 0; background: linear-gradient(#818cf8, #6366f1); }
.traffic-filters { display: grid; grid-template-columns: minmax(100px, 1fr) minmax(100px, 1.3fr) minmax(100px, .8fr) auto; gap: 10px; margin: 8px 0 16px; }
.traffic-filter-buttons, .traffic-ip { display: flex; align-items: center; gap: 8px; }
.traffic-ip span { word-break: break-all; }
.traffic-pagination { display: flex; justify-content: flex-end; margin-top: 16px; max-width: 100%; }
.traffic-details { display: grid; grid-template-columns: 110px minmax(0, 1fr); gap: 10px; margin: 10px 24px; font-size: 12px; }
.traffic-details dt { color: var(--el-text-color-secondary); }
.traffic-details dd { margin: 0; overflow-wrap: anywhere; }
.traffic-footer, .traffic-explanation { margin: 16px 0 0; line-height: 1.7; font-size: 12px; color: var(--el-text-color-secondary); }
.traffic-overview :deep(.el-alert) { margin-bottom: 8px; }
:global(body.body-night .traffic-metric strong) { color: #a5b4fc; }
@media (max-width: 900px) { .traffic-overview-grid { grid-template-columns: minmax(0, 1fr); } .traffic-filters { grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); } }
@media (max-width: 600px) {
  .traffic-metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .traffic-range { align-items: stretch; }
  .traffic-range :deep(.el-date-editor) { flex: 1 1 100%; width: 100%; min-width: 0; }
  .traffic-filters { grid-template-columns: minmax(0, 1fr); }
  .traffic-details { grid-template-columns: minmax(0, 1fr); margin: 10px; }
}
</style>
