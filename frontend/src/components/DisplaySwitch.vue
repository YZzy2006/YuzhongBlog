<template>
  <div class="switch" role="group" :aria-label="$t('gallery.display')">
    <button v-for="item in options" :key="item" :aria-pressed="view===item" @click="view=item">
      <svg v-if="item==='cards'" viewBox="0 0 20 20"><path d="M2 2h6v6H2ZM12 2h6v6h-6ZM2 12h6v6H2ZM12 12h6v6h-6Z"/></svg>
      <svg v-else-if="item==='sky'" viewBox="0 0 20 20"><circle cx="10" cy="10" r="3"/><ellipse cx="10" cy="10" rx="10" ry="5" transform="rotate(-35 10 10)"/></svg>
      <svg v-else-if="item==='reel'" viewBox="0 0 20 20"><path d="M5 3h10v14H5ZM2 6v8M18 6v8"/></svg>
      <svg v-else viewBox="0 0 20 20"><path d="M2 3h16v14H2ZM8 3v14M2 8h6"/></svg>
      {{ $t('gallery.'+item) }}
    </button>
  </div>
</template>
<script setup>
defineProps({ options:Array })
const view = defineModel({ type:String })
</script>
<style scoped>
.switch { display:flex; width:max-content; max-width:100%; margin:16px auto 22px; padding:4px; border-radius:16px; background:var(--surface); border:1px solid var(--line) }
button { border:none; background:transparent; color:var(--muted); font:inherit; font-size:14px; padding:8px 18px; display:flex; align-items:center; gap:7px; border-radius:12px; cursor:pointer }
button[aria-pressed=true] { background:var(--tint); color:var(--surface) }
svg { fill:none; stroke:currentColor; stroke-width:1.5; stroke-linejoin:round; width:18px; flex:none }
@media(max-width:400px){button{font-size:13px;padding:8px 10px}}
</style>
