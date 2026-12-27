<template>
  <div v-if="images.length" class="prints" :class="{ group: images.length > 1 }">
    <button v-for="(src,i) in images.slice(0,4)" :key="src" type="button"
      :aria-label="(title || $t('moments.title')) + ' · ' + (i+1) + ' / ' + images.length"
      @click.stop="$emit('open', images, i)">
      <MomentImage :source="src" :fit-original="i===0" @broken="$emit('broken', $event)" />
      <span class="rest" v-if="i===3 && images.length>4">+{{ images.length-4 }}</span>
    </button>
  </div>
</template>
<script setup>
import MomentImage from './MomentImage.vue'
defineProps({ images:Array, title:String })
defineEmits(['open','broken'])
</script>
<style scoped>
.prints { display:grid; gap:5px; margin:14px 0 20px; aspect-ratio:2.28; border-radius:14px; overflow:hidden; grid-template-rows:100% }
.group { grid-template-columns:3.25fr 1fr; grid-auto-rows:minmax(0,1fr); grid-template-rows:none; aspect-ratio:2 }
.prints button { position:relative; padding:0; border:0; overflow:hidden; background:var(--glint); min-width:0; min-height:0; cursor:zoom-in }
.group button:first-child { grid-row:1 / span 3 }
.group button:nth-child(2):last-child { grid-row:1 / span 3 }
.group:has(button:nth-child(3):last-child) button:first-child { grid-row:1 / span 2 }
.prints .photo { transition:transform .55s }
.prints button:focus-visible { outline:3px solid var(--tint); outline-offset:-4px }
.prints .rest { position:absolute; inset:0; display:grid; place-items:center; color:white; background:#0b1c3388; font-size:18px; font-weight:600 }
@media (hover:hover) and (prefers-reduced-motion:no-preference) { button:hover .photo { transform:scale(1.055) } }
@media (max-width:640px) { .prints { aspect-ratio:1.6 } }
</style>
