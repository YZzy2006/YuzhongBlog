<template>
  <nav class="stops" :aria-label="$t('archive.title')">
    <div class="route" :style="{ '--stop': (batch.indexOf(month)+.5)/batch.length }">
      <svg class="train" viewBox="0 0 230 63" aria-hidden="true">
        <defs>
          <linearGradient id="carriage" x2="0" y2="1">
            <stop stop-color="#fdf1cd"/><stop offset=".55" stop-color="#eac689"/>
            <stop offset=".56" stop-color="#a24430"/><stop offset=".64" stop-color="#c56147"/>
            <stop offset=".65" stop-color="#257277"/><stop offset="1" stop-color="#113f4a"/>
          </linearGradient>
        </defs>
        <g fill="#132634" stroke="#ffdd93">
          <path d="M135 17 153 6 169 17M142 6H166M46 11H83V18H46Z"/>
          <g v-for="n in [0,1]" :key="n" :transform="'translate('+n*111+' 0)'">
            <circle v-for="x in [20,32,77,89]" :key="x" :cx="x" cy="54" r="5.5"/>
            <path d="M3 51V24Q3 16 12 16H98Q109 16 109 26V51Z" fill="url(#carriage)"/>
            <rect v-for="i in 8" :key="i" :x="12*i-4" y="22" width="10" height="10" rx="1" :fill="(i+n)%3?'#173543':'#ffda87'"/>
            <path d="M17 50V22H30V50M82 50V22H95V50" fill="none"/>
          </g>
          <circle cx="219" cy="40" r="3" fill="#fffcd8"/>
        </g>
      </svg>
      <button v-for="m in batch" :key="m" :aria-pressed="m===month" @click="select(m)">{{ m }}</button>
    </div>
  </nav>
</template>
<script setup>
import { computed } from 'vue'
const props = defineProps({ months:Array })
const month = defineModel({ type:String })
const emit = defineEmits(['choose'])
const batch = computed(() => {
  const start = Math.max(0,Math.min(props.months.indexOf(month.value)-2,props.months.length-5))
  return props.months.slice(start,start+5)
})
function select(m) {
  month.value = m
  emit('choose')
}
</script>
<style scoped>
.stops { position:absolute; left:0; right:0; bottom:clamp(44px,5vw,110px); color:#fff1c6 }
.route { display:flex; position:relative; margin:auto; max-width:1400px }
.route::before { content:''; position:absolute; left:-70vw; right:-70vw; top:0; height:7px; border-block:2px solid #f2c082; background:repeating-linear-gradient(105deg,#6a4835 0 4px,#192734 4px 11px); box-shadow:0 10px 14px #030c1d80 }
.train { position:absolute; bottom:calc(100% - 2px); width:clamp(85px,14vw,267px); left:calc(100% * var(--stop)); transform:translateX(-50%); filter:drop-shadow(0 3px 4px #0a2031aa); transition:left 1s cubic-bezier(.37,.04,.27,1) }
button { position:relative; flex:1; background:none; border:none; padding:24px 0 5px; font:600 clamp(12px,1.4vw,23px)/1.2 Georgia,serif; color:#fff6dc; text-shadow:0 2px 6px #02182a,0 0 5px #051224; cursor:pointer }
button::before { content:''; position:absolute; top:5px; left:50%; translate:-50% -50%; width:13px; height:13px; border:3px solid #ffda96; background:#103343; border-radius:50%; transition:.3s }
button:hover::before,button[aria-pressed=true]::before { background:white; box-shadow:0 0 14px 3px #ffba50; scale:1.25 }
button[aria-pressed=true] { color:#ffd282 }
</style>
