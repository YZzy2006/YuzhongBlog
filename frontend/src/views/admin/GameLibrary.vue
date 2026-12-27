<template>
  <div class="admin-game-library">
    <SteamLibrarySettings @changed="search" />
    <el-card v-loading="loading">
      <template #header><div class="game-admin-heading"><strong>{{ $t('gameLibrary.manage') }}</strong><el-button type="primary" @click="edit()">{{ $t('gameLibrary.addGame') }}</el-button></div></template>
      <form class="game-admin-filters" @submit.prevent="search"><el-input v-model="filters.keyword" clearable maxlength="150" :placeholder="$t('gameLibrary.searchPlaceholder')" /><el-select :empty-values="[null, undefined]" v-model="filters.source" @change="search"><el-option :label="$t('gameLibrary.allSources')" value="" /><el-option label="Steam" value="STEAM" /><el-option :label="$t('gameLibrary.manual')" value="MANUAL" /></el-select><el-select :empty-values="[null, undefined]" v-model="filters.status" @change="search"><el-option :label="$t('gameLibrary.allStatuses')" value="" /><el-option v-for="s in gameStatuses" :key="s" :label="$t(`gameLibrary.status_${s}`)" :value="s" /></el-select><el-button native-type="submit">{{ $t('gameLibrary.search') }}</el-button></form>
      <el-table :data="rows" row-key="id" class="game-admin-table" stripe>
        <el-table-column :label="$t('gameLibrary.game')" min-width="250"><template #default="{ row }"><div class="game-admin-name"><el-image :src="safeGameUrl(row.coverUrl, true) || ''" fit="cover" class="game-admin-cover"><template #error><span>🎮</span></template></el-image><div><strong>{{ row.name }}</strong><p>{{ row.platform }} <span v-if="row.steamAppId">· AppID {{ row.steamAppId }}</span></p><el-tag v-if="row.missingFromLatest" size="small" type="warning">{{ $t('gameLibrary.missingLatest') }}</el-tag></div></div></template></el-table-column>
        <el-table-column :label="$t('gameLibrary.source')" width="100"><template #default="{ row }">{{ row.source === 'STEAM' ? 'Steam' : $t('gameLibrary.manual') }}</template></el-table-column>
        <el-table-column :label="$t('gameLibrary.playtime')" min-width="130"><template #default="{ row }">{{ gameHours(row.playtimeMinutes, locale) === null ? $t('gameLibrary.unknownHours') : $t('gameLibrary.hours', { count: gameHours(row.playtimeMinutes, locale) }) }}</template></el-table-column>
        <el-table-column :label="$t('gameLibrary.status')" min-width="110"><template #default="{ row }">{{ row.status ? $t(`gameLibrary.status_${row.status}`) : '—' }}</template></el-table-column>
        <el-table-column :label="$t('gameLibrary.visibility')" width="90"><template #default="{ row }"><el-tag :type="row.visible ? 'success' : 'info'" size="small">{{ row.visible ? $t('gameLibrary.visible') : $t('gameLibrary.hidden') }}</el-tag></template></el-table-column>
        <el-table-column :label="$t('gameLibrary.actions')" width="160" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="edit(row)">{{ $t('gameLibrary.edit') }}</el-button><el-button link type="danger" @click="remove(row)">{{ row.source === 'STEAM' ? $t('gameLibrary.hide') : $t('gameLibrary.delete') }}</el-button></template></el-table-column>
      </el-table>
      <el-pagination class="game-admin-pagination" layout="total,prev,pager,next" :page-size="20" :total="total" v-model:current-page="page" @current-change="load" />
    </el-card>
    <el-dialog v-model="dialog" :title="editing ? $t('gameLibrary.editGame') : $t('gameLibrary.addGame')" width="min(650px, 94vw)" destroy-on-close :close-on-click-modal="!saving">
      <el-form label-position="top" @submit.prevent="save">
        <el-form-item :label="$t('gameLibrary.displayName')"><el-input v-model="form.displayName" maxlength="250" :placeholder="original?.steamName || $t('gameLibrary.namePlaceholder')" /></el-form-item>
        <div class="game-form-columns"><el-form-item :label="$t('gameLibrary.platform')"><el-input v-model="form.platform" maxlength="100" placeholder="Steam / Switch / PlayStation / PC" /></el-form-item><el-form-item label="Steam AppID"><el-input-number v-model="form.steamAppId" :min="1" :max="2147483647" :controls="false" :disabled="Boolean(editing)" /></el-form-item></div>
        <el-form-item :label="$t('gameLibrary.cover')"><el-input v-model="form.coverUrl" maxlength="1024" :placeholder="$t('gameLibrary.overrideHint')" /><div class="game-cover-upload"><FileUpload endpoint="/admin/upload/cover" accept="image/*" @uploaded="res => form.coverUrl = res.url" /></div><img v-if="safeGameUrl(form.coverUrl, true)" :src="safeGameUrl(form.coverUrl, true)" class="game-form-cover-preview" alt="" /></el-form-item>
        <el-form-item :label="$t('gameLibrary.link')"><el-input v-model="form.linkUrl" maxlength="1024" :placeholder="$t('gameLibrary.linkPlaceholder')" /></el-form-item>
        <el-form-item :label="$t('gameLibrary.note')"><el-input v-model="form.note" type="textarea" :rows="3" maxlength="2000" show-word-limit /></el-form-item>
        <div class="game-form-columns"><el-form-item :label="$t('gameLibrary.status')"><el-select v-model="form.status" clearable><el-option v-for="s in gameStatuses" :key="s" :value="s" :label="$t(`gameLibrary.status_${s}`)" /></el-select></el-form-item><el-form-item :label="$t('gameLibrary.sortOrder')"><el-input-number v-model="form.sortOrder" :min="-1000000" :max="1000000" /></el-form-item></div>
        <el-form-item :label="$t('gameLibrary.visibility')"><el-switch v-model="form.visible" /></el-form-item>
        <el-checkbox v-if="original?.source === 'STEAM' || form.steamAppId" v-model="form.keepWhenMissing">{{ $t('gameLibrary.keepMissing') }}</el-checkbox>
        <p class="game-form-help">{{ $t('gameLibrary.manualHelp') }}</p>
        <div class="game-dialog-actions"><el-button :disabled="saving" @click="dialog = false">{{ $t('gameLibrary.cancel') }}</el-button><el-button type="primary" native-type="submit" :loading="saving">{{ $t('gameLibrary.saveGame') }}</el-button></div>
      </el-form>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus/es/components/message/index.mjs'
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs'
import SteamLibrarySettings from '../../components/admin/SteamLibrarySettings.vue'
import FileUpload from '../../components/FileUpload.vue'
import { getAdminGames, createGame, updateGame, deleteGame } from '../../api/gameLibrary'
import { gameStatuses, gameHours, gameRequest, safeGameUrl } from '../../utils/gameLibrary'
const { t, locale } = useI18n(), rows = ref([]), page = ref(1), total = ref(0), loading = ref(false), dialog = ref(false), saving = ref(false), editing = ref(null), original = ref(null)
const filters = reactive({ keyword: '', source: '', status: '' }), form = reactive({})
let disposed = false, sequence = 0
async function load() { const id = ++sequence; loading.value = true; try { const data = await getAdminGames({ ...filters, page: page.value - 1, size: 20 }); if (!disposed && id === sequence) { rows.value = data.content; total.value = data.totalElements } } catch { if (!disposed && id === sequence) ElMessage.error(t('gameLibrary.loadFailed')) } finally { if (!disposed && id === sequence) loading.value = false } }
function search() { page.value = 1; return load() }
function edit(row) { editing.value = row?.id || null; original.value = row || null; Object.assign(form, row ? { ...gameRequest(row), linkUrl: row.source === 'STEAM' && row.linkUrl === `https://store.steampowered.com/app/${row.steamAppId}/` ? '' : row.linkUrl || '' } : { displayName: '', coverUrl: '', platform: 'PC', linkUrl: '', note: '', status: '', visible: true, sortOrder: 0, steamAppId: null, keepWhenMissing: false }); dialog.value = true }
async function save() {
  if (saving.value) return
  if (!form.displayName?.trim() && !original.value?.steamName) return ElMessage.warning(t('gameLibrary.nameRequired'))
  if (form.linkUrl && !safeGameUrl(form.linkUrl)) return ElMessage.warning(t('gameLibrary.invalidLink'))
  if (form.coverUrl && !safeGameUrl(form.coverUrl, true)) return ElMessage.warning(t('gameLibrary.invalidLink'))
  saving.value = true
  try { const payload = { ...form, steamAppId: form.steamAppId || null }; if (editing.value) await updateGame(editing.value, payload); else await createGame(payload); if (!disposed) { dialog.value = false; ElMessage.success(t('gameLibrary.saved')); await load() } } catch (e) { if (!disposed) ElMessage.error(e.message || t('gameLibrary.saveFailed')) } finally { if (!disposed) saving.value = false }
}
async function remove(row) {
  try { await ElMessageBox.confirm(t(row.source === 'STEAM' ? 'gameLibrary.hideConfirm' : 'gameLibrary.deleteConfirm'), t('gameLibrary.confirm'), { type: 'warning' }) } catch { return }
  try { await deleteGame(row.id); if (!disposed) { ElMessage.success(t('gameLibrary.saved')); await load() } } catch (e) { if (!disposed) ElMessage.error(e.message || t('gameLibrary.saveFailed')) }
}
onMounted(load);onBeforeUnmount(() => { disposed = true; sequence++ })
</script>
<style scoped>
.admin-game-library { min-width: 0; }
.game-admin-heading { display: flex; justify-content: space-between; align-items: center; gap: 10px; }
.game-admin-filters { display: grid; grid-template-columns: minmax(100px,2fr) repeat(2,minmax(100px,1fr)) auto; gap: 10px; margin-bottom: 18px; }
.game-admin-name { display: flex; align-items: center; gap: 12px; } .game-admin-name p { margin: 6px 0; font-size: 11px; color: var(--el-text-color-secondary); }
.game-admin-cover { flex: 0 0 40px; width: 40px; height: 60px; border-radius: 6px; } .game-admin-cover :deep(.el-image__error) { font-size: 22px; }
.game-admin-pagination { margin-top: 18px; justify-content: flex-end; max-width: 100%; }
.game-form-columns { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 16px; }
.game-cover-upload { width: 100%; height: 125px; margin-top: 10px; } .game-cover-upload :deep(.upload-zone) { height: 100%; }
.game-form-cover-preview { max-height: 140px; max-width: 100%; border-radius: 8px; margin-top: 12px; }
.game-form-help { font-size: 12px; line-height: 1.8; color: var(--el-text-color-secondary); } .game-dialog-actions { display: flex; justify-content: flex-end; margin-top: 18px; }
@media(max-width:700px){.game-admin-filters,.game-form-columns{grid-template-columns:minmax(0,1fr);}.game-admin-pagination{justify-content:flex-start;}}
</style>
