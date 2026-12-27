<script setup>
function cityName(city) {
  if (locale.value === 'en-US') return city.nameEn || city.name
  return city.name
}
function cityAdmin(city) {
  if (locale.value === 'en-US') return city.adminEn || city.admin
  return city.admin
}

const WMO_CODE_KEYS = {
  0: 'clear', 1: 'mostlyClear', 2: 'partlyCloudy', 3: 'overcast',
  45: 'fog', 48: 'rime',
  51: 'drizzleLight', 53: 'drizzleModerate', 55: 'drizzleHeavy',
  56: 'freezingDrizzleLight', 57: 'freezingDrizzleHeavy',
  61: 'rainLight', 63: 'rainModerate', 65: 'rainHeavy',
  66: 'freezingRainLight', 67: 'freezingRainHeavy',
  71: 'snowLight', 73: 'snowModerate', 75: 'snowHeavy', 77: 'snowGrains',
  80: 'showersLight', 81: 'showersModerate', 82: 'showersHeavy',
  85: 'snowShowersLight', 86: 'snowShowersHeavy',
  95: 'thunderstorm', 96: 'thunderstormHailLight', 99: 'thunderstormHailHeavy',
}

function getWeatherDesc(code) {
  const key = WMO_CODE_KEYS[code]
  return key ? t(`home.weatherDesc.${key}`) : t('home.weatherDesc.unknown')
}

const filteredCities = computed(() => {
  const q = citySearch.value.trim().toLowerCase()
  if (!q) return CITIES
  return CITIES.filter(c =>
    c.name.toLowerCase().includes(q) ||
    (c.nameEn && c.nameEn.toLowerCase().includes(q)) ||
    (c.admin && c.admin.toLowerCase().includes(q)) ||
    (c.adminEn && c.adminEn.toLowerCase().includes(q)) ||
    (c.country && c.country.toLowerCase().includes(q)) ||
    (c.countryEn && c.countryEn.toLowerCase().includes(q))
  )
})

import { computed, ref, nextTick, onMounted, onBeforeUnmount, onDeactivated, onActivated } from 'vue'
import { useI18n } from 'vue-i18n'
import CITIES from '../data/cities'
import SkyGlyph from './SkyGlyph.vue'

const { locale, t } = useI18n()
const emit = defineEmits(['weather'])
const fallback = CITIES.find(c => c.name === '广州')
const citySearch = ref('')
const dialog = ref()
const choosing = ref(false)
async function openPicker() {
  choosing.value = true
  await nextTick()
  dialog.value?.showModal()
}
const city = ref(fallback)
const mode = ref('defaultCity')
const data = ref(null)
const failed = ref(false)
const loading = ref(false)
const provider = ref({})
const days = computed(() => data.value?.daily.time.slice(0, 5).map((date, i) => ({
  date, label: new Date(date + 'T12:00:00').toLocaleDateString(locale.value, { weekday: 'short' }),
  code: data.value.daily.weather_code[i],
  min: Math.round(data.value.daily.temperature_2m_min[i]),
  max: Math.round(data.value.daily.temperature_2m_max[i]),
})) || [])
const code = computed(() => data.value?.current.weather_code ?? 0)
const tone = computed(() => code.value >= 51 ? 'rain' : code.value >= 3 ? 'cloud' : 'sun')
let controller
let lastLoad = 0

async function load(manual) {
  dialog.value?.close()
  citySearch.value = ''
  controller?.abort()
  controller = new AbortController()
  const { signal } = controller
  lastLoad = 0
  loading.value = true
  failed.value = false
  data.value = null
  let recommended
  if (signal.aborted) return
  city.value = manual || recommended || fallback
  mode.value = manual ? 'manualCity' : recommended ? 'ipCity' : 'defaultCity'
  try {
    const { lat, lon } = city.value
    const res = await fetch('/api/site/weather?lat='+lat+'&lon='+lon, {
      signal: AbortSignal.any([signal, AbortSignal.timeout(12000)])
    })
    if (!res.ok) throw new Error()
    const body = await res.json()
    if (signal.aborted) return
    const result = body.current && body.daily ? body : typeof body.raw === 'string' ? JSON.parse(body.raw) : body.raw
    if (!Number.isFinite(result?.current?.temperature_2m) || !result.daily?.time?.length ||
        !['temperature_2m_min','temperature_2m_max','weather_code'].every(key =>
          result.daily.time.slice(0,5).every((_, i) => Number.isFinite(result.daily[key]?.[i])))) throw new Error()
    provider.value = { name: body.providerName || 'Open-Meteo', url: /^https?:\/\//.test(body.providerUrl) ? body.providerUrl : 'https://open-meteo.com' }
    data.value = result
    emit('weather', result.current.weather_code ?? null)
    lastLoad = Date.now()
  } catch {
    if (!signal.aborted) {
      failed.value = true
      emit('weather', null)
    }
  } finally {
    if (!signal.aborted) loading.value = false
  }
}
function selectCity(choice) {
  if (choice) localStorage.setItem('weatherCity', JSON.stringify(choice))
  else localStorage.removeItem('weatherCity')
  load(choice)
}
function refresh() {
  if (loading.value || Date.now() - lastLoad < 900000) return
  let saved
  try { saved = JSON.parse(localStorage.getItem('weatherCity')) } catch {}
  load(CITIES.find(c => c.name === saved?.name && c.admin === saved?.admin))
}
onMounted(refresh)
onActivated(refresh)
onDeactivated(() => dialog.value?.close())
onBeforeUnmount(() => controller?.abort())
</script>

<template>
  <section class="weather-card" :class="tone" :aria-label="t('home.weatherTitle')" :aria-busy="loading">
    <svg class="hills" viewBox="0 0 340 95" preserveAspectRatio="none" aria-hidden="true">
      <path d="M0 50 48 33 92 56 125 44 170 50 206 27 229 30 256 10 302 31 340 13V95H0" fill="#bdf1f5" opacity=".24"/>
      <path d="M0 66 36 50 119 67 163 54 175 56 224 37 259 52 318 23 340 24V95H0" fill="#235979" opacity=".45"/>
      <path d="M0 43Q88 87 225 61T340 47V95H0" fill="#103857" opacity=".58"/>
      <path d="m160 30q4-1 8 3 2-6 7-6m-27-8q5-1 7 3 2-5 6-5" stroke="white" stroke-opacity=".75" stroke-width="1.6" fill="none"/>
    </svg>
    <button class="city" @click="openPicker" :title="t('home.selectCity')">
      <svg viewBox="0 0 24 24"><path d="M20 10q0 5-8 12Q4 15 4 10a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>
      {{ cityName(city) }}
      <svg viewBox="0 0 24 24"><path d="m6 9 6 6 6-6"/></svg>
      <small v-if="!loading">{{ t('home.'+mode) }}</small>
    </button>
    <template v-if="data">
      <SkyGlyph class="sky-icon" :code="code" />
      <div class="reading">
        <strong>{{ Math.round(data.current.temperature_2m) }}°</strong>
        <div>{{ getWeatherDesc(code) }}<br><span>{{ days[0].min }}° – {{ days[0].max }}°</span></div>
      </div>
      <div class="outlook">
        <div v-for="day in days.slice(1)" :key="day.date" :title="getWeatherDesc(day.code)">
          {{ day.label }}<SkyGlyph :code="day.code" /><span>{{ day.min }}° / {{ day.max }}°</span>
        </div>
      </div>
      <a class="credit" :href="provider.url" target="_blank" rel="noopener noreferrer">{{ provider.name }}</a>
    </template>
    <button class="status" v-else-if="failed" @click="refresh()">{{ t('home.weatherError') }}</button>
    <p class="status" v-else>{{ t('home.weatherLoading') }}</p>
    <dialog v-if="choosing" ref="dialog" @close="choosing = false" @keydown.stop :aria-label="t('home.selectCity')" @click.self="dialog.close()">
      <div class="picker">
        <header>{{ t('home.selectCity') }}<button :aria-label="t('home.closePanel')" @click="dialog.close()">×</button></header>
        <button class="use-ip" @click="selectCity()">{{ t('home.useIp') }} <span v-if="mode==='ipCity'"> · {{ cityName(city) }}</span></button>
        <small v-if="mode==='defaultCity' && !loading">{{ t('home.cityFallback') }}</small>
        <input v-model="citySearch" type="search" autofocus :aria-label="t('home.searchCity')" :placeholder="t('home.searchCity')"/>
        <div class="cities">
          <button v-for="c in filteredCities" :key="c.lat+'-'+c.lon" :aria-pressed="c.name===city.name && c.admin===city.admin" @click="selectCity(c)">
            {{ cityName(c) }}<small>{{ cityAdmin(c) || (locale === 'en-US' ? c.countryEn : c.country) }}</small>
          </button>
          <span v-if="!filteredCities.length">{{ t('home.noCity') }}</span>
        </div>
        <small v-if="provider.name">{{ t('home.weatherAttribution') }} <a :href="provider.url" target="_blank" rel="noopener">{{ provider.name }}</a></small>
      </div>
    </dialog>
  </section>
</template>

<style scoped>
.weather-card {
  position: relative; isolation:isolate; min-height:218px; overflow:hidden; border-radius:22px; color:white;
  background:radial-gradient(ellipse at 83% 19%,#f9e2b9,transparent 41%),linear-gradient(120deg,#1f6385,#67acbd);
  box-shadow:var(--lift),inset 0 0 0 1px #ffffff38;
}
.rain { background:linear-gradient(130deg,#203a5b,#54758f 56%,#a7bfce) }
.cloud { background:linear-gradient(130deg,#475777,#86a8b8) }
.hills { position:absolute; bottom:65px; left:0; width:100%; height:94px; z-index:-1 }
.sky-icon { position:absolute; top:18px; right:5%; width:25%; max-width:94px; filter:drop-shadow(0 4px 12px #30435926) }
button { cursor:pointer; color:inherit; border:0; font:inherit; background:none }
.city { margin:17px 19px 0; display:flex; align-items:center; gap:5px; font-weight:600; font-size:16px }
.city svg { width:17px; fill:none; stroke:currentColor; stroke-width:1.8 }
.city small { font-size:11px; font-weight:400; border-left:1px solid #ffffff66; padding-left:9px; margin-left:2px }
.reading { display:flex; align-items:center; gap:14px; margin:14px 21px 22px; text-shadow:0 1px 8px #12365755; font-size:14px }
.reading strong { font:400 52px/1.1 'Segoe UI',sans-serif; letter-spacing:-2px }
.reading span,.outlook { font-size:12px; font-variant-numeric:tabular-nums }
.outlook { display:flex; padding:10px 5px 13px; background:#103553ad; backdrop-filter:blur(16px) }
.outlook div { flex:1; display:grid; justify-items:center; gap:2px }
.outlook svg { width:26px; height:24px }
.weather-card .credit { display:block; padding:0 15px 7px; text-align:right; color:#e0f5ff !important; font-size:11px; background:#103553ad; text-decoration:none }
.credit:hover { text-decoration:underline }
.status { display:block; margin:50px auto; text-align:center }
dialog { margin:auto; width:min(92vw,440px); max-height:88dvh; padding:0; border:1px solid var(--edge); border-radius:24px; color:var(--ink); background:var(--paper); box-shadow:0 20px 80px #00122355 }
dialog::backdrop { background:#0416258c; backdrop-filter:blur(9px) }
.picker { display:grid; gap:12px; padding:22px; font-size:14px }
.picker header { display:flex; justify-content:space-between; align-items:center; font-weight:700; font-size:18px }
header button { font-size:24px; width:34px }
.picker input,.cities button,.use-ip { padding:11px 8px; border-radius:12px; background:var(--surface); color:inherit; border:1px solid var(--line); min-width:0 }
.picker input { font:inherit; padding-inline:12px }
.picker small { color:var(--muted); font-size:12px }
.cities { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:7px; max-height:39dvh; overflow:auto }
.cities span { grid-column:1/-1; text-align:center; padding:14px }
.cities button { font-size:13px; overflow-wrap:anywhere }
.cities small { display:block; opacity:.78; color:inherit }
.cities button[aria-pressed=true],.cities button:hover,.use-ip { background:#175962; color:white }
@media (prefers-reduced-motion:no-preference) {
  .sky-icon { animation:drift 6s ease-in-out infinite alternate }
  @keyframes drift { to { transform:translate(-6px,5px) rotate(5deg) } }
}
</style>
