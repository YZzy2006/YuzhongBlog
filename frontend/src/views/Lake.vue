<template>
  <div class="lake" :class="mode">
    <div class="shore" aria-hidden="true"></div>
    <div class="room">
      <div class="navigation">
        <ModeSwitcher :mode="mode"/>
        <div class="tools">
          <button class="rain-toggle" v-if="!classic && mode!=='starship'" :aria-label="t(raining?'realm.quiet':'realm.rain')" :title="t(raining?'realm.quiet':'realm.rain')" @click="raining=!raining">
            <svg viewBox="0 0 24 24"><path d="M6 14C0 13 2 6 7 6a6 6 0 0 1 11 2c5 0 5 6 1 6M9 12l-3 7m8-7-4 10m9-10-3 7"/><path v-if="!raining" d="M3 3l18 18"/></svg>
          </button>
          <button class="award" :aria-label="t('cosmos.achievements')" :title="t('realm.tips')" @click="codex.open()">
            <svg viewBox="0 0 24 24"><path d="M6 4h12v5a6 6 0 0 1-12 0Zm0 2H2q0 7 6 7m10-7h4q0 7-6 7m-4 2v5m-5 0h10"/></svg>
            <span>{{ t('cosmos.achievements') }}</span><i v-if="profile.track"></i>
          </button>
          <button class="passport" :aria-label="t('lake.history')" @click="trail.showModal()">
            <svg viewBox="0 0 24 24"><path d="m12 2 3 6 7 1-5 5 1 7-6-3-6 3 1-7-5-5 7-1Z"/></svg>
            <span>Lv.{{ level }} · {{ t('lake.history') }}</span>
          </button>
        </div>
      </div>
      <div v-if="mode!=='lake'" class="world">
        <div v-if="classic" class="classic-stage">
          <component :is="mode==='alchemy'?AlchemyLab:StarshipMode" v-if="!loading" :nodes="nodes" :planets="planets" @select-node="preview"/>
        </div>
        <Cosmos v-else @discover="discover" :mode="mode" :key="mode" :nodes="nodes" :visited="profile.visitedNodes" @select="preview" @write="capsule.showModal()"/>
        <div v-if="loading" class="pending">{{ t('cosmos.loading') }}</div>
        <button v-else-if="error" class="pending" @click="load">{{ t('cosmos.loadError') }} · {{ t('lake.retry') }}</button>
      </div>
      <template v-else>
      <section class="welcome">
        <h1 :class="{ english: locale === 'en-US' }">{{ t('lake.title') }}<small :aria-label="t('nav.cosmos')" lang="zh-CN">灵境</small></h1>
        <p>{{ t('lake.intro') }}</p>
        <div class="actions">
          <button class="wander" @click="wander" :disabled="!nodes.length">
            <svg viewBox="0 0 24 24"><path d="M3 6h2c6 0 8 12 14 12h2m-3-3 3 3-3 3M3 18h2c2 0 3.5-1.5 5-3.5m4-5C15.5 7.5 17 6 19 6h2m-3-3 3 3-3 3"/></svg>
            {{ t('lake.roam') }}
          </button>
          <button @click="capsule.showModal()">
            <svg viewBox="0 0 24 24"><path d="M2 5h20v14H2ZM2 5l10 8L22 5"/></svg>
            {{ t('realm.time') }}
          </button>
        </div>
      </section>

      <section class="shelf" :aria-label="t('lake.browse')" @keydown.left.prevent="move(-1)" @keydown.right.prevent="move(1)">
        <div class="shelf-head">
          <div class="tabs">
            <button v-for="tab in tabs" :key="tab.id" :aria-pressed="active===tab.id" @click="select(tab.id)">
              <svg v-if="tab.id==='saved'" viewBox="0 0 24 24"><path d="M6 3h12v18l-6-4-6 4Z"/></svg>
              {{ t(tab.label) }}
            </button>
          </div>
          <div class="stepper" v-if="pages > 1">
            <span aria-live="polite">{{ page+1 }} / {{ pages }}</span>
            <button @click="move(-1)" :aria-label="t('lake.prev')"><svg viewBox="0 0 24 24"><path d="m15 5-7 7 7 7"/></svg></button>
            <button @click="move(1)" :aria-label="t('lake.next')"><svg viewBox="0 0 24 24"><path d="m9 5 7 7-7 7"/></svg></button>
          </div>
        </div>
        <div v-if="loading" class="message">{{ t('cosmos.loading') }}</div>
        <button v-else-if="error" class="message" @click="load">{{ t('cosmos.loadError') }} · {{ t('lake.retry') }}</button>
        <p v-else-if="!visible.length" class="message">{{ t(active==='saved' ? 'lake.noSaved' : 'lake.empty') }}</p>
        <div v-else class="pages" :key="active+page" :style="{ '--side':dir }" @touchstart.passive="start=$event.touches[0]" @touchend.passive="swipe">
          <article class="page-card" v-for="(node,i) in visible" :key="node.id" :style="{'--delay':i*45+'ms'}">
            <router-link :to="node.link" @click="remember(node)">
              <ArticleCover :custom="node.coverUrl" :preset="illustrations.get(node.id)" />
              <div class="summary">
                <div class="meta"><span>{{ t('nav.'+kinds[node.type]) }}</span><time v-if="node.date">{{ date(node.date) }}</time></div>
                <h2>{{ title(node) }}</h2>
              </div>
            </router-link>
            <button class="save" :aria-pressed="saved.includes(node.id)" :aria-label="t(saved.includes(node.id)?'lake.uncollect':'lake.collect')+' '+title(node)" @click="toggle(node.id)">
              <svg viewBox="0 0 24 24"><path d="M6 3h12v18l-6-4-6 4Z"/></svg>
            </button>
          </article>
        </div>
      </section>
      </template>
      <Rainfall v-if="raining && !classic && mode!=='starship'" :mode="mode" class="rain"/>
    </div>
    <TimeCapsule ref="capsule" @sealed="discover('sealedLetter')"/>
    <AchievementPanel ref="codex" :profile="profile" @track="track"/>

    <ContentCard v-if="selected" :key="selected.id" :node="selected" :cover="illustrations.get(selected.id)"
      :saved="saved.includes(selected.id)" @toggle="toggle(selected.id)" @close="selected=null"/>
    <dialog ref="trail" :aria-label="t('lake.log')" @click.self="trail.close()" @keydown.stop>
      <div class="log">
        <header><h2>{{ t('lake.log') }}</h2><button @click="trail.close()" :aria-label="t('home.closePanel')">×</button></header>
        <div class="stats">
          <span v-for="[key,num] in counts" :key="key"><strong>{{ num }}</strong>{{ t('lake.'+key) }}</span>
        </div>
        <h3 v-if="recent.length">{{ t('lake.earlier') }}</h3>
        <router-link v-for="node in recent" :key="node.id" :to="node.link" @click="remember(node)">{{ title(node) }} <b>↗</b></router-link>
        <div class="progress">{{ tm('cosmos.levelNames')[getTier(level)] }} · {{ experience.currentXP }} / {{ experience.neededXP }} XP
          <progress :value="experience.percentage" max="100"></progress>
          {{ t('cosmos.checkedIn') }} +20 XP
        </div>
        <button class="open-book" @click="capsule.showModal()">{{ t('realm.time') }} ↗</button>
        <button class="open-book" @click="codex.open()">{{ t('cosmos.memoryCodex') }} ↗</button>
      </div>
    </dialog>
  </div>
</template>

<script setup>
import { defineAsyncComponent, ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter, useRoute } from 'vue-router'
import { useCosmosData } from '../composables/useCosmosData'
import { getTier, checkBadges, levelFromXP, loadProfile, recordVisit, saveProfile } from '../cosmos/CosmosLevels'
import { createCoverPicker } from '../utils/articleCovers'
import ModeSwitcher from '../cosmos/ModeSwitcher.vue'
import Rainfall from '../cosmos/Rainfall.vue'
import TimeCapsule from '../cosmos/TimeCapsule.vue'
import ContentCard from '../components/cosmos/ContentCard.vue'
import AchievementPanel from '../components/cosmos/AchievementPanel.vue'
import ArticleCover from '../components/ArticleCover.vue'
const Cosmos = defineAsyncComponent(() => import('./Cosmos.vue'))

const AlchemyLab=defineAsyncComponent(()=>import('../cosmos/AlchemyLab.vue'))
const StarshipMode=defineAsyncComponent(()=>import('../cosmos/StarshipMode.vue'))
const codex=ref()
const router = useRouter()
const route = useRoute()
const mode = computed(() => ['post','starship','alchemy','classicShip'].includes(route.query.scene) ? route.query.scene : 'lake')
const classic=computed(()=>['alchemy','classicShip'].includes(mode.value))
const raining = ref(true)
const selected = ref(null)
const capsule = ref()
const { t, tm, locale } = useI18n()
const { nodes, planets, totalXP, stats, error, loading, fetchAll } = useCosmosData()
const trail = ref()
watch(mode, () => { selected.value=null; trail.value?.close() })
const profile = ref(loadProfile())
const saved = computed(() => profile.value.saved || [])
const experience = computed(() => levelFromXP(profile.value.xp + totalXP.value))
const level = computed(() => experience.value.level)
const counts = computed(() => [
  ['level', level.value],
  ['days', profile.value.visitDays?.length || 0],
  ['visited', profile.value.visitedNodes?.length || 0],
  ['badges', profile.value.badges?.length || 0]
])
const kinds = { article:'articles', project:'projects', album:'photowall', moment:'moments', song:'music', notice:'notices' }
const title = node => (locale.value==='en-US' && node.titleEn) || node.title || t('nav.' + kinds[node.type])
const date = value => String(value).slice(0,10).replaceAll('-', '.')
const pick = createCoverPicker()
const illustrations = computed(() => pick(nodes.value))
const byId = computed(() => new Map(nodes.value.map(n => [n.id,n])))
const recent = computed(() => (profile.value.recent || []).map(id => byId.value.get(id)).filter(Boolean))
const tabs = computed(() => [
  {id:'all',label:'lake.all'},
  ...Object.keys(kinds).filter(type => nodes.value.some(n => n.type===type)).map(type => ({ id:type, label:'nav.'+kinds[type] })),
  {id:'saved',label:'lake.saved'}
])
const active = ref('all')
const page = ref(0)
const dir = ref(1)
const width = ref(window.innerWidth)
const perPage = computed(() => width.value < 560 ? 1 : width.value < 850 ? 2 : width.value < 1150 ? 3 : 4)
const display = computed(() => {
  if (active.value === 'saved') return saved.value.map(id => byId.value.get(id)).filter(Boolean)
  if (active.value !== 'all') return nodes.value.filter(node => node.type === active.value)
  // Put different sections next to one another, including when one section dominates the archive.
  const groups = Object.keys(kinds).map(kind => nodes.value.filter(node => node.type === kind))
  const result = []
  for (let i=0; i<Math.max(...groups.map(group => group.length)); i++) {
    for (const group of groups) if (group[i]) result.push(group[i])
  }
  return result
})
const pages = computed(() => Math.ceil(display.value.length / perPage.value))
const visible = computed(() => display.value.slice(page.value*perPage.value,(page.value+1)*perPage.value))
watch(pages, n => { page.value = Math.max(0, Math.min(page.value, n-1)) })
function move(step) {
  if (pages.value < 2) return
  dir.value = step
  page.value = (page.value + step + pages.value) % pages.value
}
function select(id) { active.value = id; page.value = 0; dir.value = 1 }
let start
function swipe(e) {
  if (!start) return
  const dx = e.changedTouches[0].clientX-start.clientX
  if (Math.abs(dx) > Math.max(45, Math.abs(e.changedTouches[0].clientY-start.clientY)*2)) move(dx<0?1:-1)
  start = null
}
function toggle(id) {
  profile.value.saved = saved.value.includes(id) ? saved.value.filter(n => n!==id) : [id,...saved.value]
  saveProfile(profile.value)
}
function track(id){
  profile.value.track=profile.value.track===id?null:id
  saveProfile(profile.value)
}
function discover(key){
  const data=profile.value
  if(!data[key]){data[key]=true;updateBadges()}
}
watch(mode,scene=>{
  const data=profile.value
  data.realms ||= []
  if(!data.realms.includes(scene)) data.realms.push(scene)
  if(!loading.value) updateBadges()
},{immediate:true})
function updateBadges() {
  const data = profile.value
  const earned = checkBadges(data, {
    realms:data.realms.length, sealedLetter:data.sealedLetter, crossedBridge:data.crossedBridge, piloted:data.piloted,
    ...stats, level:level.value,
    comeback:data.visitDays.some((date,i,days) => i>0 && Date.parse(date)-Date.parse(days[i-1])>=30*86400000),
    visitDays:data.visitDays.length, uniqueNodesVisited:data.visitedNodes.length,
    typesVisited:new Set(data.visitedNodes.map(id => byId.value.get(id)?.type).filter(Boolean)).size,
  })
  if(earned.length){
    data.unlockedAt ||= {}
    for(const badge of earned)data.unlockedAt[badge.id]=Date.now()
    codex.value?.celebrate(earned)
  }
  saveProfile(data)
}
function preview(node) {
  selected.value = node
  remember(node, true)
}
function remember(node, opened=false) {
  const data = profile.value
  const first = !data.visitedNodes.includes(node.id)
  if (first) data.visitedNodes.push(node.id)
  if (opened || first) data.xp++
  data.recent = [node.id,...(data.recent || []).filter(id => id!==node.id)].slice(0,6)
  updateBadges()
}
function wander() {
  const pool = display.value.length ? display.value : nodes.value
  const fresh = pool.filter(node => !profile.value.visitedNodes.includes(node.id))
  const items = fresh.length ? fresh : pool
  if (!items.length) return
  const node = items[Math.floor(Math.random()*items.length)]
  remember(node)
  router.push(node.link)
}
async function load() {
  await fetchAll()
  if (!error.value) updateBadges()
}

function resize() { width.value = window.innerWidth }
onMounted(() => {
  const data = profile.value
  data.xp ||= 0
  data.visitedNodes ||= []
  data.badges ||= []
  recordVisit(data)
  load()
  window.addEventListener('resize', resize)
})
onBeforeUnmount(() => window.removeEventListener('resize', resize))
</script>

<style scoped>
@font-face { font-family:LakeBrush; src:url(../assets/lettering/WorldBrush.woff2) format('woff2'); font-display:swap }
.lake { position:relative; isolation:isolate; overflow:hidden; background:#071e30; color:white; --gold:#ffe3ae; --scene:clamp(492px,63svh,810px) }
.lake::before {
  content:""; position:absolute; inset:-28px; z-index:-2; pointer-events:none;
  background:linear-gradient(#071e30aa,#071e30ed),url(../assets/realm/inn.webp) center/cover;
  filter:blur(24px);
}
.shore { mask-image:linear-gradient(#000 66%,transparent); position:absolute; inset:0; height:calc(var(--scene)*1.3); pointer-events:none; z-index:-1;
 background:linear-gradient(#02183098,transparent 35%,transparent 73%,#071e30),linear-gradient(90deg,#031e35a3,transparent 63%),url(../assets/realm/inn.webp) 68% 72% / cover }
.starship .shore { mask-image:none; height:100%; background:url(../assets/realm/orbit.webp) center/cover }
.post .shore { mask-image:none; height:100%; background:linear-gradient(#02192d99,transparent 34%),url(../assets/realm/port.webp) center/cover }
.post .shore { filter:saturate(.65) }
@media(max-width:850px){
  .starship .shore {
    height:clamp(536px,103vw,730px); background-position:58% top;
    mask-image:linear-gradient(#000 70%,transparent)
  }
  .starship:has(.excursion.wide) .shore { height:100%; mask-image:none }
}
.night .shore { filter:brightness(.76) }
.room { min-height:100svh; width:min(var(--measure),100% - var(--gutter)*2); margin:auto; padding-bottom:32px }
.navigation,.tools,.tools button { display:flex; align-items:center; gap:9px }
.navigation { position:absolute; top:96px; justify-content:space-between; z-index:4; width:inherit }
.tools button,.open-book { color:white; border:1px solid #e5f0f455; background:#0b263b99; backdrop-filter:blur(15px); border-radius:30px; font-size:14px; height:40px; padding:0 16px }
.tools .rain-toggle { width:40px; padding:0 }
.tools .passport svg { color:var(--gold); fill:#ffd08859 }
.welcome { height:var(--scene); display:flex; flex-direction:column; justify-content:center; padding-top:132px }
.world { min-height:100svh }
.post .room,.starship .room { padding-bottom:0 }
.pending { position:absolute; bottom:5%; left:50%; transform:translateX(-50%); padding:12px; background:#092840; border-radius:16px }
.rain { height:calc(var(--scene)*1.24); z-index:2 }
.post .rain { height:100%; opacity:.68 }
.progress { font-size:13px; color:#ffe3ae; margin:16px 0 }
progress { display:block; width:100%; height:7px; margin:8px 0; accent-color:#ffd68e }
.open-book { width:100% }
h1 { display:flex; align-items:center; gap:.16em; font:400 clamp(68px,7.5vw,116px)/1.15 LakeBrush,'KaiTi',Georgia,serif; margin-left:-.06em; text-shadow:0 6px 20px #08193061 }
h1.english { font:400 clamp(32px,7vw,98px)/1.1 Georgia,serif; letter-spacing:-.035em }
h1.english small { font-size:clamp(15px,1.7vw,24px) }
h1 small { font:400 .23em/1 LakeBrush,serif; writing-mode:vertical-rl; padding:.23em .15em; border:1px solid #ffeac5cc; outline:2px solid #913e30; border-radius:.18em; background:#a74b39; color:#fff3da; letter-spacing:.06em }
.welcome p { font-size:clamp(15px,1.3vw,20px); text-shadow:0 1px 6px #042130; letter-spacing:.08em; margin:13px 0 30px 4px }
.actions,button,.stepper,.tabs,.shelf-head,.meta,header,.stats { display:flex; align-items:center }
button { background:none; color:inherit; cursor:pointer; font:inherit; border:0; justify-content:center; gap:8px; transition:background .3s,color .3s }
button:disabled { cursor:default; opacity:.56 }
a { text-decoration:none; color:inherit!important }
svg { width:18px; stroke:currentColor; fill:none; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round }
.actions { gap:14px }
.actions button,.stepper button,.save { border:1px solid #ffffff67; background:#0c253c60; backdrop-filter:blur(14px); border-radius:30px }
.actions button { padding:0 22px; height:46px; font-size:15px; font-weight:600 }
.actions .wander { background:var(--gold); color:#1b3344; border-color:transparent }
button:hover { background:#ffffff35 }
.wander:hover { background:white }
.shelf-head,.meta,header { justify-content:space-between }
.shelf-head { gap:16px; margin-bottom:16px }
.tabs { gap:4px; padding:5px; border-radius:26px; border:1px solid #ffffff40; backdrop-filter:blur(22px); background:#091d30a8 }
.tabs button { height:35px; padding-inline:17px; border-radius:22px; font-size:14px; white-space:nowrap }
.tabs button[aria-pressed=true] { background:#f5f5ea; color:#123546; font-weight:600 }
.tabs svg { width:15px }
.stepper { gap:9px; font:15px/1.2 Georgia,serif; text-shadow:0 2px 4px #062333; flex:none }
.stepper span { margin-right:7px }
.stepper button,.save { width:38px; height:38px }
.pages { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:18px; touch-action:pan-y pinch-zoom }
.page-card { position:relative; background:linear-gradient(115deg,#244b5c9c,#102739c7); border:1px solid #ffffff5c; backdrop-filter:blur(18px); border-radius:19px; box-shadow:0 10px 32px #04172640 }
.page-card a { display:block; border-radius:inherit; overflow:hidden }
.page-card .article-cover { aspect-ratio:2.14; transition:filter .35s }
.page-card:hover .article-cover { filter:brightness(1.1) }
.summary { padding:14px 17px 17px }
.meta { gap:5px; font-size:12px; color:#d3e6ee }
.meta span { color:var(--gold); font-weight:600 }
.summary h2 { min-height:3.04em }
h2 { font-size:17px; margin:6px 0 0; line-height:1.52; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; overflow-wrap:anywhere }
.save { position:absolute; top:11px; right:11px; width:33px; height:33px; background:#0d2136a8 }
.save[aria-pressed=true] svg { fill:var(--gold); stroke:var(--gold) }
.message { display:grid; place-content:center; width:100%; color:#e2eff6; min-height:210px; background:#051b3290; border-radius:20px; text-align:center }
dialog { margin:auto; padding:0; width:min(430px,92vw); color:#ecf5fa; background:#112e42ef; backdrop-filter:blur(19px); border-radius:24px; border:1px solid #ffffff46 }
dialog::backdrop { background:#061b2ca6; backdrop-filter:blur(6px) }
.log { padding:24px }
header button { width:34px; height:34px; border-radius:50%; font-size:22px; background:#ffffff15 }
header h2 { margin:0; font-size:21px }
.stats { color:#d5e9ef; font-size:13px; margin:22px 0; gap:8px }
.stats span { flex:1 }
.stats strong { display:block; font:32px/1.4 Georgia,serif; color:var(--gold) }
h3 { font-size:14px; color:var(--gold); margin-bottom:8px }
.log a { display:flex; align-items:center; justify-content:space-between; gap:8px; font-size:14px; padding:12px 0; border-top:1px solid #ffffff28; overflow-wrap:anywhere }
.log a:hover { color:var(--gold)!important }
:focus-visible { outline:3px solid #ffdda4; outline-offset:3px }
@media (prefers-reduced-motion:no-preference) {
  .welcome { animation:arrive .85s ease-out both }
  .page-card { animation:turn .56s cubic-bezier(.21,.68,.2,1) var(--delay) both; transition:translate .32s }
  .page-card:hover { translate:0 -5px }
  @keyframes arrive { from { opacity:0; transform:translateY(12px) } }
  @keyframes turn { from { opacity:0; transform:perspective(680px) translateX(calc(28px * var(--side))) rotateY(calc(16deg * var(--side))) } }
}
@media(max-width:1149px) {
  .pages { grid-template-columns:repeat(3,minmax(0,1fr)) }
  .tabs button { padding-inline:11px }
}
@media(max-width:849px) {
  .pages { grid-template-columns:repeat(2,minmax(0,1fr)) }
  .shelf-head { flex-wrap:wrap; gap:12px }
  .tabs { max-width:100%; overflow:auto; scrollbar-width:none }
  .stepper { margin-left:auto }
  .navigation { top:76px }
}
@media(max-width:559px) {
  .pages { grid-template-columns:minmax(0,1fr) }
  .room { padding-bottom:28px }
  .shore { background-position:center,center,69% 50% }
  .lake { --scene:555px }
  .welcome { justify-content:flex-start; padding-top:146px }
  .lake:not(.post,.starship) .shore { top:145px; height:510px; mask-image:linear-gradient(transparent,#000 29% 66%,transparent); background-image:linear-gradient(#071e30,transparent 36%,transparent 78%,#071e30),url(../assets/realm/inn.webp); background-position:center,65% 70% }
  .welcome h1 { font-size:46px }
  .welcome p { margin:6px 0 14px; font-size:13px; letter-spacing:0 }
  .welcome .actions button { height:37px; font-size:12px; padding:0 12px }
  .actions { gap:7px }
  h1 { font-size:clamp(44px,13.6vw,70px) }


  .tabs { width:100%; border-radius:18px; display:grid; grid-template-columns:repeat(4,1fr); gap:0 }
  .tabs button { font-size:12px; padding-inline:4px; gap:3px }
  .stepper { width:100%; justify-content:space-between }
  .log { padding:17px }
  .stats { font-size:12px }
  .stepper span { order:1; margin:0 }
  .stepper button:last-child { order:2 }
  .page-card .article-cover { aspect-ratio:2.48 }
}
@media(max-width:825px) {
  .tools span { display:none }
  .tools button,.tools button:first-child { padding:0; width:35px; height:35px }
  .tools { gap:5px }
}
@media(min-width:560px) and (max-width:950px) {
  .welcome h1 { font-size:58px }
  .actions button { padding:0 14px }
  .lake:not(.post,.starship) .shore { background-position:center,center,52% center }
}
.classic-stage { padding-top:155px; margin:0 calc((100% - 100vw)/2); min-height:100svh; background:#0f0f0f }
.alchemy .classic-stage { background:#1a110b }
.classic-stage :deep(.alchemy-lab) { padding-top:24px }
.navigation { z-index:52 }
.tools .award svg { color:#ffdb81 }
.tools .award i { width:6px; height:6px; border-radius:50%; background:#ffca70 }
.log .open-book { margin-top:8px }
@media(max-width:825px){ .tools .award i { display:none } .classic-stage { padding-top:123px } }
@media(max-width:400px){.tools button,.tools button:first-child { width:30px;height:32px } .navigation { gap:3px } }
</style>
