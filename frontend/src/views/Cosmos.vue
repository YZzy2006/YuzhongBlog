<template>
  <section class="excursion" :class="{wide,postal,powered,lift,immersive:postal && !fallback && view!=='map'}">
    <div class="exhibit">
      <div class="model" ref="viewport" @pointerdown="start" @pointermove="move" @pointerup="end" @pointercancel="end"
        @keydown.left.prevent="turn(1)" @keydown.right.prevent="turn(-1)" tabindex="0" :aria-label="intro">
        <img v-if="fallback" :src="poster" class="poster" alt="" />
        <button v-for="(label,key) in types" :key="key" :ref="el=>assign(key,el)" class="pin"
          :class="{selected:active===key,lit:stamped(key)}" :aria-pressed="active===key"
          :aria-label="locationName(key)+' · '+t('nav.'+label)" :title="locationName(key)"
          v-show="!powered && !lift && !flat && (view==='map'||fallback) && !wide && count(key)>0"
          @pointerdown.stop @click.stop="pick(key)">
          <i></i><span>{{ locationName(key) }}</span>
        </button>
      </div>
      <div class="controls">
        <template v-if="!fallback">
          <template v-if="postal">
            <button v-for="id in ['map','bridge','street']" :key="id" :aria-pressed="view===id" @click="setView(id)">{{ t('realm.'+id) }}</button>
            <button class="fold" @click="toggleFold">{{ t(flat?'realm.unfold':'realm.fold') }}</button>
          </template>
          <template v-else>
            <button @click="turn(1)" :aria-label="t('realm.left')">↶</button>
            <button @click="resetView">{{ t('realm.reset') }}</button>
            <button class="lift" :aria-pressed="lift" @click="toggleLift">{{ t(lift?'realm.fleet':'realm.elevator') }}</button>
            <button class="boost" :aria-pressed="powered" @click="boost">{{ t(powered?'realm.cruise':'realm.surge') }}</button>
            <button @click="turn(-1)" :aria-label="t('realm.right')">↷</button>
          </template>
          <button @click="action('zoom',.85)" :aria-label="t('realm.zoomIn')">＋</button>
          <button @click="action('zoom',1.18)" :aria-label="t('realm.zoomOut')">−</button>
        </template>
        <button @click="wide=!wide" :aria-pressed="wide">{{ t(wide?'realm.exit':'realm.full') }}</button>
      </div>
    </div>
    <div class="dock" v-show="!wide">
      <h1 :class="{en:locale==='en-US'}">{{ t(postal?'realm.paperTitle':'realm.shipTitle') }}<small lang="zh-CN">灵境</small></h1>
      <p>{{ fallback?t('realm.static'):intro }}</p>
      <div v-if="postal" class="calendar">
        <button @click="cycle(-1)" :aria-label="t('lake.prev')">‹</button>
        <select v-model="month" :aria-label="t('realm.month')">
          <option value="">{{ t('realm.month') }}</option>
          <option v-for="m in months" :key="m" :value="m">{{ m }}</option>
        </select>
        <button @click="cycle(1)" :aria-label="t('lake.next')">›</button>
        <button class="compose" @click="$emit('write')">✉ {{ t('realm.time') }}</button>
      </div>
      <div class="catalog">
        <div class="destinations">
          <button v-for="(label,key) in types" :key="key" :aria-pressed="active===key" :disabled="!count(key)" @click="pick(key)">
            {{ t('nav.'+label) }} <small>{{ count(key) }}</small>
          </button>
        </div>
        <div class="drawer">
          <button class="summary" @click="expanded=!expanded" :aria-expanded="expanded">
            <b>{{ locationName(active) }} · {{ filtered.length }}</b>
            <span>{{ t(postal?(expanded?'realm.collapse':'realm.list'):(expanded?'realm.less':'realm.expand')) }} {{ expanded?'−':'＋' }}</span>
          </button>
          <div v-if="options.length>1" class="options">
            <button v-for="tag in ['',...options]" :key="tag" :aria-pressed="filter===tag" @click="filter=tag">{{ tag?t('cosmos.noticeType.'+tag,tag):t('cosmos.filterAll') }}</button>
          </div>
          <div class="letters" :class="{expanded}" :key="active+month+filter">
            <button v-for="node in (expanded?filtered:filtered.slice(0,3))" :key="node.id" class="entry" @click="read(node)">
              <time>{{ node.date ? String(node.date).slice(5,10).replace('-','.') : '—' }}</time>
              <span>{{ (locale==='en-US' && node.titleEn) || node.title || locationName(active) }}</span>
              <small v-if="visited.includes(node.id)" :title="t('realm.read')">✓</small><span v-else>↗</span>
            </button>
            <p v-if="!filtered.length">{{ t('cosmos.noItems') }}</p>
          </div>
        </div>
      </div>
      <div class="itinerary">
        <span>{{ t(postal?'realm.stamps':'realm.lit') }} {{ Object.keys(types).filter(stamped).length }} / {{ destinations.length }}</span>
        <button @click="deliver" :disabled="!items.length">{{ t(postal?'realm.random':'lake.roam') }} ↗</button>
      </div>
    </div>
  </section>
</template>
<script setup>
import {ref, computed, watch, onMounted, onBeforeUnmount} from 'vue'
import {useI18n} from 'vue-i18n'
import {mountStage} from '../cosmos/Stage'
import {paperScene} from '../cosmos/PaperScene'
import {starshipScene} from '../cosmos/StarshipScene'
const props=defineProps({mode:String,nodes:Array,visited:Array})
const emit=defineEmits(['select','write','discover'])
const {t,locale}=useI18n()
const postal=props.mode==='post'
const intro=computed(()=>t(postal?'realm.paperIntro':lift.value?'realm.liftIntro':'realm.shipIntro'))
const types={article:'articles',project:'projects',album:'photowall',moment:'moments',song:'music',notice:'notices'}
const active=ref('article'), month=ref(''), filter=ref(''), expanded=ref(false)
const byMonth=n=>/^\d{4}-\d\d/.test(n.date)?n.date.slice(0,7):''
const months=computed(()=>[...new Set(props.nodes.map(byMonth).filter(Boolean))].sort().reverse())
function cycle(step){
  const all=['',...months.value]
  month.value=all[(all.indexOf(month.value)+step+all.length)%all.length]
}
const items=computed(()=>props.nodes.filter(n=>!month.value||!byMonth(n)||byMonth(n)===month.value))
const current=computed(()=>items.value.filter(n=>n.type===active.value).sort((a,b)=>
  (Date.parse(b.date)||0)-(Date.parse(a.date)||0)||b.id.localeCompare(a.id,undefined,{numeric:true})))
const options=computed(()=>active.value==='notice'?[...new Set(current.value.map(n=>n.apiType).filter(Boolean))]:[])
const filtered=computed(()=>current.value.filter(n=>!filter.value||n.apiType===filter.value))
const count=k=>items.value.filter(n=>n.type===k).length
const destinations=computed(()=>Object.keys(types).filter(k=>props.nodes.some(n=>n.type===k)))
const stamped=k=>props.nodes.some(n=>n.type===k && props.visited.includes(n.id))
const locationName=k=>postal?t('realm.'+k):t('nav.'+types[k])
watch(items,()=>{
  filter.value=''
  if(!count(active.value)) active.value=items.value[0]?.type||'article'
},{immediate:true})
const view=ref('map'), wide=ref(false), flat=ref(false), fallback=ref(false), viewport=ref()
const posters=import.meta.glob('../assets/realm/preview-*.webp',{eager:true,import:'default'})
const poster=posters['../assets/realm/preview-'+props.mode+'.webp']
let scene
const labels=new Map()
function assign(key,el){ if(el) labels.set(key,el); else labels.delete(key) }
function action(...args){ scene?.action(...args) }
function setView(id){
  if(id==='bridge')emit('discover','crossedBridge')
  view.value=id
  action('view',id)
  if(flat.value){flat.value=false;action('flat',false)}
}
function toggleFold(){
  if(view.value!=='map')setView('map')
  flat.value=!flat.value
  action('flat',flat.value)
}
function pick(k){
  if(powered.value || lift.value)resetView()
  active.value=k
  filter.value=''
  expanded.value=true
  flat.value=false
  if(!postal)emit('discover','piloted')
  action('visit',k)
}
function read(node){ emit('select',node) }
function deliver(){
  const pool=items.value.filter(n=>!props.visited.includes(n.id))
  const list=pool.length?pool:items.value
  const node=list[Math.floor(Math.random()*list.length)]
  if(node){pick(node.type);read(node)}
}
let pointer
function start(e){
  if(fallback.value||!e.isPrimary) return
  pointer=[e.clientX,e.clientY]
  viewport.value.setPointerCapture(e.pointerId)
}
function move(e){
  if(!pointer||!e.isPrimary)return
  action('drag',e.clientX-pointer[0],e.clientY-pointer[1])
  pointer=[e.clientX,e.clientY]
}
function end(){pointer=null}
const powered=ref(false), lift=ref(false)
function toggleLift(){
  if(powered.value)boost()
  lift.value=!lift.value
  action('lift',lift.value)
}
function resetView(){
  if(lift.value)toggleLift()
  if(powered.value)boost()
  action('reset')
}
function boost(){
  if(lift.value)toggleLift()
  powered.value=!powered.value
  action('boost',powered.value)
}
function turn(step){action('drag',110*step,0)}
function exit(e){if(e.key==='Escape')wide.value=false}
function fail(){
  powered.value=false
  lift.value=false
  fallback.value=true
  flat.value=false
  view.value='map'
  scene?.destroy()
  scene=null
  const places=postal?[[30,34],[68,31],[21,52],[78,51],[28,76],[73,73]]:[[24,15],[61,32],[23,73],[59,89],[12,39],[87,48]]
  Object.keys(types).forEach((k,i)=>{
    const el=labels.get(k)
    if(el){el.hidden=false;el.style.left=places[i][0]+'%';el.style.top=places[i][1]+'%'}
  })
}
onMounted(()=>{
  window.addEventListener('keydown',exit)
  for(const label of labels.values()) label.hidden=true
  try{scene=mountStage(viewport.value,postal?paperScene:starshipScene,labels,fail)}
  catch(err){ console.warn(err);fail() }
})
onBeforeUnmount(()=>{
  window.removeEventListener('keydown',exit)
  scene?.destroy()
})
</script>
<style scoped src="../cosmos/excursion.css"></style>
