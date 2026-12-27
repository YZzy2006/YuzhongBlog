<template>
  <div class="backgrounds" v-loading="loading">
    <div class="toolbar">
      <div>
        <h2>{{ label('title') }}</h2>
        <p>{{ label('help') }}</p>
      </div>
      <div class="actions">
        <span v-if="dirty">{{ label('dirty') }}</span>
        <el-button :disabled="blocked" @click="reload">{{ label('reload') }}</el-button>
        <el-button type="primary" :disabled="!dirty || blocked" :loading="saving" @click="save">{{ label('save') }}</el-button>
      </div>
    </div>
    <el-alert v-if="error" type="error" :closable="false" :title="error" />
    <template v-if="gallery">
      <section class="add">
        <div>
          <h3>{{ label('add') }}</h3>
          <p>{{ label('hint') }} {{ label('storage') }}</p>
          <label class="seconds">{{ label('seconds') }}
            <el-input-number v-model="gallery.seconds" :min="5" :max="300" :precision="0" :value-on-clear="12" :disabled="blocked" />
          </label>
        </div>
        <FileUpload class="batch" endpoint="/admin/upload/image" multiple :remaining="100 - gallery.images.length"
          :inert="saving" @limit="limit" @busy="startBatch" @file-result="receiveFile" />
      </section>
      <el-alert v-if="failures.length" :title="label('failed') + ' · ' + failures.join('、')" type="warning" />
      <div class="summary">
        <strong>{{ t('homeGallery.enabledCount', { on: enabled.length, total: gallery.images.length }) }}</strong>
        <el-button v-if="missing.length" text type="primary" :disabled="blocked" @click="restore">{{ label('restore') }}</el-button>
      </div>
      <el-alert v-if="!enabled.length" type="info" :title="label('empty')" :closable="false" />
      <div class="items">
        <article v-for="(image, i) in gallery.images" :key="image.source">
          <div class="preview">
            <img :src="backgroundUrl(image.source)" :alt="image.name" :style="backgroundStyle(image)" loading="lazy" />
            <span v-if="image === enabled[0]">{{ label('leading') }}</span>
          </div>
          <div class="row">
            <strong :title="image.name">{{ image.name }}</strong>
            <el-switch v-model="image.enabled" :disabled="blocked" :aria-label="label('enabled') + ' ' + image.name" />
          </div>
          <div class="row tools">
            <button :disabled="blocked || !i" :aria-label="label('up')" :title="label('up')" @click="move(i, i - 1)">↑</button>
            <button :disabled="blocked || i === gallery.images.length - 1" :aria-label="label('down')" :title="label('down')" @click="move(i, i + 1)">↓</button>
            <button :disabled="blocked || image === enabled[0]" @click="first(i)">{{ label('first') }}</button>
            <button :disabled="blocked" @click="edit(image)">{{ label('edit') }}</button>
            <button class="remove" :disabled="blocked" @click="remove(image)">{{ label('remove') }}</button>
          </div>
        </article>
      </div>
    </template>

    <el-dialog v-model="editing" :title="label('edit')" width="min(560px, 94vw)" destroy-on-close
      :close-on-click-modal="false" :close-on-press-escape="!uploading" :show-close="!uploading">
      <div v-if="draft" class="editor">
        <div class="preview"><img :src="backgroundUrl(draft.source)" alt="" :style="backgroundStyle(draft)" /></div>
        <label>{{ label('name') }}<el-input v-model="draft.name" maxlength="80" show-word-limit /></label>
        <label>{{ label('x') }}<el-slider v-model="draft.x" /></label>
        <label>{{ label('y') }}<el-slider v-model="draft.y" /></label>
        <span>{{ label('replace') }}</span>
        <FileUpload class="single" endpoint="/admin/upload/image" @busy="uploading = $event" @uploaded="draft.source = $event.url" />
      </div>
      <template #footer>
        <el-button :disabled="uploading" @click="editing = false">{{ label('cancel') }}</el-button>
        <el-button type="primary" :disabled="uploading" @click="applyEdit">{{ label('done') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { onBeforeRouteLeave } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import FileUpload from '../../components/FileUpload.vue'
import { backgroundUrl, backgroundStyle, defaultGallery } from '../../utils/homeBackgrounds'
import request from '../../utils/request'

const endpoint = '/admin/settings/backgrounds'
const { t } = useI18n()
const label = key => t('homeGallery.' + key)
const gallery = ref(null)
const snapshot = ref('')
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const error = ref('')
const failures = ref([])
const editing = ref(false)
const draft = ref(null)
let original
const blocked = computed(() => loading.value || saving.value || uploading.value)
const dirty = computed(() => !!gallery.value && JSON.stringify(gallery.value) !== snapshot.value)
const enabled = computed(() => gallery.value.images.filter(img => img.enabled))
const missing = computed(() => defaultGallery().images.filter(img => !gallery.value.images.some(item => item.source === img.source)))

function accept(value) {
  gallery.value = value
  snapshot.value = JSON.stringify(value)
  error.value = ''
}

async function confirm(message) {
  try {
    await ElMessageBox.confirm(message, label('title'), { type: 'warning' })
    return true
  } catch { return false }
}

async function canLeave() {
  if (saving.value || uploading.value) {
    ElMessage.warning(label('wait'))
    return false
  }
  return (!dirty.value && !editing.value) || await confirm(label('leave'))
}
onBeforeRouteLeave(canLeave)
function beforeUnload(e) {
  if (dirty.value || uploading.value || editing.value) {
    e.preventDefault()
    e.returnValue = ''
  }
}
onMounted(() => {
  window.addEventListener('beforeunload', beforeUnload)
  reload()
})
onBeforeUnmount(() => window.removeEventListener('beforeunload', beforeUnload))

async function reload() {
  if (blocked.value || !(await canLeave())) return
  loading.value = true
  try {
    accept(await request.get(endpoint) ?? defaultGallery())
    failures.value = []
  } catch (e) {
    error.value = e.message || label('loadError')
  } finally { loading.value = false }
}

async function save() {
  if (blocked.value || !dirty.value) return
  gallery.value.seconds ??= 12
  saving.value = true
  try {
    accept(await request.put(endpoint, gallery.value))
    ElMessage.success(label('saved'))
  } catch (e) {
    error.value = e.message || label('saveError')
    ElMessage.error(error.value)
  } finally { saving.value = false }
}

function startBatch(busy) {
  uploading.value = busy
  if (busy) failures.value = []
}
function receiveFile(name, result) {
  if (!result?.url) return failures.value.push(name)
  gallery.value.images.push({ source: result.url, name: name.trim().slice(0, 80), enabled: true, x: 50, y: 50 })
}
function limit() { ElMessage.warning(label('limit')) }
function restore() {
  if (gallery.value.images.length + missing.value.length > 100) return limit()
  gallery.value.images.push(...missing.value)
}
function move(from, to) {
  const list = gallery.value.images
  list.splice(to, 0, list.splice(from, 1)[0])
}
function first(i) {
  gallery.value.images[i].enabled = true
  move(i, 0)
}
function edit(image) {
  original = image
  draft.value = { ...image }
  editing.value = true
}
function applyEdit() {
  if (!draft.value.name.trim()) return ElMessage.warning(label('required'))
  Object.assign(original, draft.value, { name: draft.value.name.trim() })
  editing.value = false
}
async function remove(image) {
  if (await confirm(t('homeGallery.removeAsk', { name: image.name }))) {
    gallery.value.images = gallery.value.images.filter(item => item !== image)
  }
}
</script>

<style scoped>
.backgrounds { color: #20334a; min-height: 200px; }
.backgrounds p { margin: 5px 0; line-height: 1.7; font-size: 14px; color: #53667c; }
.toolbar, .summary, .row, .actions, .seconds {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: space-between;
}
.actions { color: #92550c; font-size: 13px; }
.actions .el-button { margin: 0; }
.add, article { background: white; border-radius: 14px; border: 1px solid #dbe4ee; }
.add { display: grid; grid-template-columns: 1fr 1.2fr; align-items: center; padding: 18px; gap: 20px; margin: 18px 0; }
.seconds { justify-content: flex-start; font-size: 14px; margin-top: 16px; }
.summary { margin: 20px 0 10px; }
.backgrounds :deep(.file-upload-footer svg:last-child) { visibility: hidden; }
.batch, .single { height: 155px; box-shadow: none; }
.single { height: 130px; }
.backgrounds :deep(.file-upload-header svg) { height: 36px; }
.items { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 290px), 1fr)); gap: 16px; }
article { overflow: hidden; }
.preview { display: flex; justify-content: center; position: relative; aspect-ratio: 2.72; overflow: hidden; background: #0b2834; }
.preview img {
  flex: none;
  width: var(--image-width);
  max-width: none;
  height: 100%;
  object-fit: cover;
  object-position: var(--focus);
  transform: scaleX(var(--image-direction));
}
.preview span { position: absolute; left: 10px; top: 10px; font-size: 12px; color: white; background: #14665c; padding: 3px 9px; border-radius: 6px; }
.row { padding: 8px 12px; flex-wrap: nowrap; }
.row strong { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 14px; }
.tools { gap: 4px; flex-wrap: wrap; padding: 0 8px 10px; }
.tools button { background: transparent; border: none; color: #23609c; border-radius: 6px; padding: 7px; cursor: pointer; font-size: 14px; }
.tools button:hover { background: #edf4fd; }
.tools .remove { color: #b73333; }
.tools button:disabled { color: #9caabe; cursor: default; }
.editor { display: grid; gap: 10px; }
@media (max-width: 820px) {
  .add { grid-template-columns: minmax(0, 1fr); }
}
</style>
