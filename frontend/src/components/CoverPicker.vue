<template>
  <div class="cover-setting">
    <button type="button" class="preview" @click="open" :aria-label="t('pick')">
      <ArticleCover :custom="upload" :preset="sample" />
      <span>{{ upload ? t('uploaded') : label(value) }}</span>
    </button>
    <button type="button" class="choose" @click="open">{{ t('pick') }} <span>›</span></button>
    <small>{{ upload ? t('backup') + ' · ' + label(value) : t('priority') }}</small>
    <div class="upload-tools">
      <button type="button" @click="showUpload = !showUpload" :disabled="busy">{{ showUpload ? t('close') : upload ? t('replace') : t('upload') }}</button>
      <button v-if="upload" type="button" class="remove" @click="upload = ''" :disabled="busy">{{ t('remove') }}</button>
    </div>
    <FileUpload v-if="showUpload" endpoint="/admin/upload/cover" @uploaded="uploaded" @busy="onBusy" style="height:150px" />

    <dialog ref="modal" class="covers" @close="opened=false" @click.self="modal.close()" :aria-label="t('title')">
      <div v-if="opened" class="panel">
        <header>
          <div><h3>{{ t('title') }}</h3><p>{{ upload ? t('fallbackHint') : t('hint') }}</p></div>
          <button type="button" @click="modal.close()" :aria-label="t('close')">×</button>
        </header>
        <div class="groups">
          <button type="button" v-for="key in ['random',...coverGroups.map(g=>g.key)]" :key="key"
            :data-group="key" :aria-pressed="group===key" @click="group=key">{{ t(key) }}</button>
        </div>
        <div class="shelf" :key="group">
          <button type="button" :data-choice="group" class="shuffle" :aria-pressed="draft===group" @click="draft=group">
            <svg viewBox="0 0 24 24"><path d="M3 6h2c6 0 8 12 14 12h2m-3-3 3 3-3 3M3 18h2c2 0 3.5-1.5 5-3.5m4-5C15.5 7.5 17 6 19 6h2m-3-3 3 3-3 3"/></svg>
            {{ label(group) }}
          </button>
          <button type="button" v-for="c in choicesFor(group)" :key="c.id" class="tile" :data-choice="c.id"
            :aria-pressed="draft===c.id" @click="draft=c.id">
            <ArticleCover :preset="c" />
            <span>{{ label(c.id) }}</span>
          </button>
        </div>
        <footer>
          <span>{{ t('selected') }} · {{ label(draft) }}</span>
          <button type="button" class="apply" @click="value=draft; modal.close()">{{ t('apply') }}</button>
        </footer>
      </div>
    </dialog>
  </div>
</template>

<script setup>
import { computed, ref, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import FileUpload from './FileUpload.vue'
import ArticleCover from './ArticleCover.vue'
import { coverGroups, choicesFor, coverById } from '../utils/articleCovers'

const value = defineModel({ type: String, default: 'random' })
const upload = defineModel('upload', { type: String, default: '' })
const emit = defineEmits(['busy'])
const { t: translate } = useI18n()
const t = key => translate('coverLibrary.' + key)
const modal = ref()
const opened = ref(false)
const draft = ref('random')
const group = ref('random')
const busy = ref(false)
const showUpload = ref(false)
const sample = computed(() => coverById[value.value] || choicesFor(value.value)[0])
function label(key) {
  return coverById[key] ? t(key) : key==='random' ? t('shuffleAll') : t(key) + ' · ' + t('shuffle')
}
async function open() {
  draft.value = value.value
  group.value = value.value.split('-')[0]
  opened.value = true
  await nextTick()
  modal.value?.showModal()
}
function onBusy(status) {
  busy.value = status
  emit('busy',status)
}
function uploaded(result) {
  upload.value = result.url
  showUpload.value = false
}
</script>

<style scoped>
.cover-setting { display:grid; gap:9px; color:var(--el-text-color-primary,#143145); font-size:13px }
button { cursor:pointer; background:none; border:0; font:inherit; color:inherit; padding:0 }
button:focus-visible { outline:3px solid #e5a857; outline-offset:2px }
.preview { position:relative; overflow:hidden; border-radius:10px }
.preview span { position:absolute; bottom:6px; left:6px; padding:3px 9px; font-size:12px; background:#071925bf; color:white; border-radius:12px }
.choose, .upload-tools { display:flex; align-items:center; justify-content:space-between }
.choose { color:#176762; font-weight:600 }
.choose span { font-size:21px }
small { line-height:1.6; color:#667686; font-size:12px }
.upload-tools button { border:1px solid #d5dee4; border-radius:7px; padding:7px 12px }
.upload-tools .remove { color:#af3f42; border:none }
.covers { margin:auto; width:min(920px,94vw); max-width:none; padding:0; border:0; background:#f5f9fa; color:#13313f; border-radius:22px; box-shadow:0 30px 110px #041a3055 }
.covers::backdrop { background:#061b2cbc; backdrop-filter:blur(8px) }
.panel { display:flex; flex-direction:column; max-height:88dvh; font-size:14px }
header,footer { display:flex; justify-content:space-between; align-items:center; gap:12px; padding:20px 26px }
h3 { font-size:22px; margin:0 }
p { color:#536d79; margin:5px 0 0; font-size:13px }
header button { font:24px/34px sans-serif; min-width:34px; border-radius:50%; background:#e3edf0 }
.groups { display:flex; flex-wrap:wrap; gap:6px; padding:0 24px 15px }
.groups button, .apply { padding:7px 12px; border-radius:22px; background:#e3edef; font-weight:500 }
.groups [aria-pressed=true], .apply { background:#175962; color:white }
.shelf { display:grid; grid-auto-rows:max-content; align-content:start; grid-template-columns:repeat(3,minmax(0,1fr)); gap:15px; overflow:auto; padding:8px 25px 20px; overscroll-behavior:contain }
.shelf button { min-width:0; border-radius:13px; background:white; overflow:hidden; border:1px solid #dae4ea; position:relative }
.shelf [aria-pressed=true] { box-shadow:0 0 0 3px #1d8e87 }
.shelf [aria-pressed=true]::after { content:'✓'; position:absolute; top:6px; right:6px; background:#13635f; color:white; border:2px solid white; width:23px; height:23px; line-height:22px; border-radius:50% }
.tile span { display:block; line-height:1.4; padding:8px 11px; text-align:left; font-weight:500 }
.shelf .shuffle { background:linear-gradient(145deg,#cdeae9,#e1eff7); color:#155b63; display:grid; place-content:center; justify-items:center; gap:10px; font-weight:600; min-height:80px }
.shuffle svg { width:28px; stroke:currentColor; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round; fill:none }
footer { border-top:1px solid #dae5eb; background:white; font-size:14px; margin-top:auto }
.apply { padding:11px 25px; flex:none }
@media (max-width:680px) {
  .shelf { grid-template-columns:repeat(2,minmax(0,1fr)); gap:10px; padding:6px 14px 16px }
  header,footer { padding:15px }
  .groups { padding:0 14px 10px; gap:4px }
  .groups button { padding:5px 9px; font-size:12px }
  .tile span { font-size:12px; padding:6px }
}
</style>
