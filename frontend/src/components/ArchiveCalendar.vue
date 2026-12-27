<template>
  <section v-if="month" class="calendar">
    <div class="sheet">
      <div class="rings" aria-hidden="true"><i v-for="n in 7" :key="n"></i></div>
      <header>
        <button @click="month=months[page+1]" :disabled="page===months.length-1" :aria-label="$t('photowall.prev')">‹</button>
        <strong>{{ month }}</strong>
        <button @click="month=months[page-1]" :disabled="page===0" :aria-label="$t('photowall.next')">›</button>
      </header>
      <div class="days" :key="month">
        <small v-for="name in names" :key="name">{{ name }}</small>
        <button v-for="day in days" :key="day" :disabled="!dates.has(day)" :aria-pressed="day===selected"
          :style="day===1 ? { gridColumnStart: first } : null" @click="selected=day">
          {{ day }}<i v-if="dates.has(day)"></i>
        </button>
      </div>
    </div>
    <div class="notes" :key="month+selected">
      <time><b>{{ String(selected).padStart(2,'0') }}</b>{{ month }}</time>
      <svg class="stamp" viewBox="0 0 132 76" aria-hidden="true">
        <circle cx="39" cy="38" r="35"/><circle cx="39" cy="38" r="30" stroke-dasharray="2 3"/>
        <path d="M22 49H56M23 58L32 48M55 58L46 48M26 44V26Q25 20 39 20T52 26V44ZM26 35H52M39 21V35M31 40H35M43 40H47"/>
        <path v-for="n in 4" :key="n" :transform="'translate(0 '+n*7+')'" d="M58 19Q76 7 94 19T130 19"/>
      </svg>
      <router-link v-for="article in dates.get(selected)" :key="article.id" :to="'/articles/'+(article.slug || article.id)">
        <small>{{ article.categoryName }}</small>
        <strong>{{ locale==='en-US' && article.titleEn || article.title }}</strong>
        <span>↗</span>
      </router-link>
    </div>
  </section>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
const props = defineProps({ articles:Array })
const { locale } = useI18n()
const month = defineModel({ type:String })
const selected = ref(1)
const groups = computed(() => {
  const map = new Map()
  for (const a of props.articles) {
    const month = a.createdAt?.slice(0,7)
    const day = Number(a.createdAt?.slice(8,10))
    if (!month || !day) continue
    if (!map.has(month)) map.set(month, new Map())
    const dates = map.get(month)
    if (!dates.has(day)) dates.set(day, [])
    dates.get(day).push(a)
  }
  return map
})
const months = computed(() => [...groups.value.keys()].sort().reverse())
const page = computed(() => months.value.indexOf(month.value))
const dates = computed(() => groups.value.get(month.value) || new Map())
const first = computed(() => new Date(month.value+'-01T12:00:00').getDay()+1)
const days = computed(() => {
  const [y,m] = month.value.split('-').map(Number)
  return new Date(y,m,0).getDate()
})
const names = computed(() => locale.value==='en-US' ? ['Su','Mo','Tu','We','Th','Fr','Sa'] : [...'日一二三四五六'])

watch(dates, map => { selected.value = Math.max(1,...map.keys()) }, { immediate:true })
</script>
<style scoped>
header { display:flex; align-items:center; justify-content:space-between; font:22px Georgia,serif; margin-bottom:16px }
button { color:inherit; font:inherit; border:0; background:none; border-radius:10px; position:relative; padding:9px 0 }
header button { width:36px; padding:3px; background:#fff2 }
.days { display:grid; grid-template-columns:repeat(7,1fr); gap:5px; text-align:center; font:15px/1.4 'Segoe UI',sans-serif }
button:disabled { opacity:.42 }
small { color:#8dd9ca }
.days button:enabled { background:#7ddac430 }
.days button i { position:absolute; width:4px; height:4px; left:calc(50% - 2px); bottom:4px; border-radius:50%; background:currentColor }
.days button:is([aria-pressed=true],:enabled:hover) { background:#ffddad; color:#32201c }
.notes a { display:grid; grid-template-columns:1fr auto; gap:6px; margin-top:18px; padding:12px 0; line-height:1.6; overflow-wrap:anywhere }
.notes strong { grid-column:1 }
@media(prefers-reduced-motion:no-preference) { .days { animation:page .34s ease-out } @keyframes page { from { opacity:.4; transform:translateX(6px) } } }
.calendar { display:grid; margin:36px auto; perspective:1400px; align-items:start; gap:2%; grid-template-columns:45% 53% }
.sheet,.notes { position:relative; border-radius:8px; transform-origin:top; box-shadow:0 4px #d2bda1,0 8px #866749,0 21px 36px #05162830 }
.sheet { padding:clamp(16px,2.3vw,30px); color:#fffcf4; background:linear-gradient(139deg,#245960,#0d3040); border:1px solid #caa771; transform:rotate(-1.4deg); padding-top:36px }
.rings { position:absolute; inset:-15px 9% auto; display:flex; justify-content:space-between }
.rings i { width:10px; height:30px; border-radius:10px; background:linear-gradient(90deg,#b18248,#ffebbc,#bd8447); box-shadow:0 2px 2px #0009 }
.notes { background:linear-gradient(115deg,#fff4d9ed,#ffe5b2bc),url('../assets/covers/objects-1.webp') center/cover; color:#443521; min-height:100%; transform:rotate(1deg); padding:clamp(24px,3vw,54px); border:1px solid #c1975c }
time { font:italic 22px Georgia; color:#784535; display:flex; align-items:baseline; gap:14px }
time b { font:normal clamp(54px,5vw,90px)/1 Georgia; color:#ab4731 }
.stamp { position:absolute; right:5%; top:25px; width:25%; max-width:150px; fill:none; stroke:#9d392ac7; stroke-width:1.8; transform:rotate(-13deg) }
.notes a { border-top:1px dashed #86633691; font-size:clamp(16px,1.3vw,23px); color:#2d281f!important }
.notes a:hover,.notes a small { color:#8d3b24!important }
.notes a span { transition:transform .25s }
.notes a:hover span { transform:translate(4px,-4px) }
@media(min-width:1100px) { .days button { font-size:clamp(16px,1.16vw,23px); padding-block:12px } }
@media(max-width:740px){ .calendar { grid-template-columns:1fr; gap:26px } .notes { min-height:220px } }
@media(prefers-reduced-motion:no-preference) { .notes { animation:flip .55s ease-out } @keyframes flip { from { opacity:.4; transform:rotateX(-42deg) rotate(2deg) } } }
</style>
