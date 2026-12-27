<template>
  <div class="admin-page">
    <div class="page-header">
      <h2>{{ $t('adminSubscribers.pageTitle') }}</h2>
      <div class="header-actions">
        <el-tag type="primary" effect="plain">{{ $t('adminSubscribers.activeCount', { n: activeCount }) }}</el-tag>
        <RefreshButton :onRefresh="loadSubscribers" />
        <el-button @click="exportCsv">
          <el-icon><Download /></el-icon> {{ $t('adminSubscribers.export') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索 + 状态筛选 -->
    <el-card style="margin-bottom: 16px">
      <el-input v-model="keyword" :placeholder="$t('adminSubscribers.searchPlaceholder')" clearable
                @input="onKeywordInput" style="width: 260px; margin-right: 8px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="statusFilter" style="width: 140px; margin-right: 8px" @change="loadSubscribers(1)">
        <el-option :label="$t('adminSubscribers.statusAll')" value="" />
        <el-option :label="$t('adminSubscribers.statusPending')" value="pending" />
        <el-option :label="$t('adminSubscribers.statusActive')" value="active" />
        <el-option :label="$t('adminSubscribers.statusUnsubscribed')" value="unsubscribed" />
      </el-select>
      <el-button type="primary" @click="loadSubscribers(1)">{{ $t('adminSubscribers.search') }}</el-button>
    </el-card>

    <!-- 订阅者列表 -->
    <el-card>
      <el-table :data="subscribers" row-key="id" stripe v-loading="loading" :empty-text="$t('adminSubscribers.emptyText')">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="email" :label="$t('adminSubscribers.email')" min-width="200" show-overflow-tooltip />
        <el-table-column :label="$t('adminSubscribers.status')" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : row.status === 'pending' ? 'warning' : 'info'" size="small">
              {{ row.status === 'active' ? $t('adminSubscribers.statusActive') : row.status === 'pending' ? $t('adminSubscribers.statusPending') : $t('adminSubscribers.statusUnsubscribed') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" :label="$t('adminSubscribers.subscribedAt')" width="170">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="unsubscribedAt" :label="$t('adminSubscribers.unsubscribedAt')" width="170">
          <template #default="{ row }">{{ formatDate(row.unsubscribedAt) }}</template>
        </el-table-column>
        <el-table-column :label="$t('adminSubscribers.action')" width="200">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'unsubscribed'" type="warning" size="small" @click="handleToggle(row)">
              {{ $t('adminSubscribers.unsubscribe') }}
            </el-button>
            <el-button v-else type="success" size="small" @click="handleToggle(row)">
              {{ $t('adminSubscribers.restore') }}
            </el-button>
            <el-button type="danger" size="small" @click="handleDelete(row)">
              {{ $t('adminSubscribers.delete') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination background layout="total, prev, pager, next, sizes"
                       :total="total" :page-size="pageSize" :current-page="currentPage"
                       :page-sizes="[10, 20, 50]"
                       @current-change="p => loadSubscribers(p)"
                       @size-change="s => { pageSize = s; loadSubscribers(1) }" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus/es/components/message/index.mjs'
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs'
import { Search, Download } from '@element-plus/icons-vue'
import request from '../../utils/request'
import RefreshButton from '../../components/RefreshButton.vue'

const { t } = useI18n()

const subscribers = ref([])
const loading = ref(false)
const keyword = ref('')
const statusFilter = ref('')
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const activeCount = ref(0)

let searchDebounceTimer = null
function onKeywordInput() {
  clearTimeout(searchDebounceTimer)
  searchDebounceTimer = setTimeout(() => { loadSubscribers(1) }, 300)
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

async function loadSubscribers(page = 1) {
  currentPage.value = page
  loading.value = true
  try {
    const params = { page: page - 1, size: pageSize.value }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (statusFilter.value) params.status = statusFilter.value
    const data = await request.get('/admin/subscribers', { params })
    subscribers.value = data.content
    total.value = data.totalElements
  } catch {
    ElMessage.error(t('adminSubscribers.loadFailed'))
  } finally {
    loading.value = false
  }
}

async function loadActiveCount() {
  try {
    const data = await request.get('/api/subscription/count')
    activeCount.value = data ?? 0
  } catch {
    // 静默失败，不影响列表
  }
}

async function handleToggle(row) {
  const isUnsub = row.status !== 'unsubscribed'
  try {
    await ElMessageBox.confirm(
      isUnsub ? t('adminSubscribers.unsubscribeConfirm', { email: row.email }) : t('adminSubscribers.restoreConfirm', { email: row.email }),
      isUnsub ? t('adminSubscribers.unsubscribe') : t('adminSubscribers.restore'),
      { type: 'warning' }
    )
    await request.put(`/admin/subscribers/${row.id}/toggle`)
    ElMessage.success(isUnsub ? t('adminSubscribers.unsubscribeSuccess') : t('adminSubscribers.restoreSuccess'))
    loadSubscribers(currentPage.value)
    loadActiveCount()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('adminSubscribers.operationFailed'))
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      t('adminSubscribers.deleteConfirm', { email: row.email }),
      t('adminSubscribers.delete'),
      { type: 'error' }
    )
    await request.delete(`/admin/subscribers/${row.id}`)
    ElMessage.success(t('adminSubscribers.deleteSuccess'))
    loadSubscribers(currentPage.value)
    loadActiveCount()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('adminSubscribers.operationFailed'))
  }
}

async function exportCsv() {
  try {
    const token = localStorage.getItem('accessToken')
    const response = await fetch('/admin/subscribers/export', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    if (!response.ok) throw new Error(t('adminSubscribers.exportFailed'))
    const blob = await response.blob()
    const downloadUrl = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = downloadUrl
    a.download = 'subscribers.csv'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(downloadUrl)
  } catch {
    ElMessage.error(t('adminSubscribers.exportFailed'))
  }
}

onMounted(() => {
  loadSubscribers(1)
  loadActiveCount()
})
</script>
