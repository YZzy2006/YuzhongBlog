<template>
  <div class="article-cover" :data-cover="custom && !customFailed ? 'upload' : preset.id">
    <img v-if="custom && !customFailed" :key="custom" :src="original ? custom : ossImg(custom)" alt="" loading="lazy" @error="onError"/>
    <img v-else-if="preset.src && !presetFailed" :key="preset.id" class="preset-art" :src="preset.src" alt="" loading="lazy" @error="presetFailed = true"/>
    <EntryLandscape v-else :seed="preset.seed" />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ossImg } from '../utils/oss'
import EntryLandscape from './EntryLandscape.vue'
const props = defineProps({ custom: String, preset: { type: Object, required: true } })
const customFailed = ref(false)
const original = ref(false)
function onError({ target }) {
  if (!target.isConnected) return
  if (!original.value && ossImg(props.custom) !== props.custom) {
    original.value = true
  } else if (target.complete) {
    customFailed.value = true
  }
}
const presetFailed = ref(false)
watch(() => props.custom, () => { customFailed.value = false; original.value = false })
watch(() => props.preset.id, () => { presetFailed.value = false })
</script>

<style scoped>
.article-cover { aspect-ratio:2.48; overflow:hidden; background:#183b50; }
.article-cover > * { display:block; width:100%; height:100%; object-fit:cover; }
</style>
