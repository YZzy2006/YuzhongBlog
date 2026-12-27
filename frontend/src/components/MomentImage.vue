<template>
  <span class="photo" :class="{ framed }">
    <img v-if="framed" class="backdrop" :src="source" alt="" aria-hidden="true">
    <img :key="source" :src="source" alt="" draggable="false" decoding="async" :loading="loading"
      @load="fit" @error="failed">
  </span>
</template>
<script setup>
import { ref, watch } from 'vue'
const props = defineProps({ source:String, loading:{type:String,default:'lazy'}, fitOriginal:Boolean })
const emit = defineEmits(['broken'])
const framed = ref(false)
watch(() => props.source, () => { framed.value=false })
function fit({target}) {
  if (!props.fitOriginal) return
  const ratio = target.naturalWidth / target.naturalHeight
  framed.value = ratio > 2.3 || ratio < 1.1
}
function failed({target}) {
  // The site's capture listener may already have switched this element to a replica.
  // A second error from a detached thumbnail must not discard the next photo.
  if (!target.isConnected || !target.complete) return
  emit('broken',props.source)
}
</script>
<style scoped>
.photo { position:relative; display:block; width:100%; height:100%; overflow:hidden; background:#152637 }
.photo img { position:absolute; inset:0; width:100%; height:100%; object-fit:cover }
.photo .backdrop { filter:blur(11px); opacity:.62; transform:scale(1.15) }
.framed img:last-child { object-fit:contain }
</style>
