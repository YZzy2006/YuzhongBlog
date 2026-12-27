<template>
  <dialog ref="box" class="treasury" @click.self="box.close()" @keydown="keys" :aria-label="t('cosmos.memoryCodex')">
    <section>
      <header>
        <div><h2>{{ t('cosmos.memoryCodex') }}</h2>
          <p>{{ t('realm.progress') }} · {{ earned.length }} / {{ BADGE_DEFS.length }}</p>
        </div>
        <div class="meter"><span :style="{width:earned.length/BADGE_DEFS.length*100+'%'}"></span></div>
        <button class="dismiss" @click="box.close()" :aria-label="t('home.closePanel')">×</button>
      </header>
      <div class="ledger">
        <aside :key="focus.id">
          <div class="aura" @pointermove="tilt" @pointerleave="reset">
            <i v-for="n in 24" :key="n" :style="{'--a':n*15+'deg','--d':-n*.18+'s'}"></i>
            <Medallion :badge="focus" :earned="owned(focus)"/>
          </div>
          <div class="details">
            <small>{{ t('cosmos.'+RARITY_CONFIG[focus.rarity].i18nKey) }} · {{ t(owned(focus)?'realm.owned':'realm.locked') }}</small>
            <h3>{{ name(focus) }}</h3>
            <p>{{ desc(focus) }}</p>
            <small v-if="profile.unlockedAt?.[focus.id]">{{ new Date(profile.unlockedAt[focus.id]).toLocaleDateString() }}</small>
            <div class="chain" v-if="chain.length>1" :aria-label="t('realm.steps')">
              <button v-for="(b,i) in chain" :key="b.id" :class="{filled:owned(b),current:b.id===focus.id}" :title="name(b)" @click="focus=b">{{ i+1 }}</button>
            </div>
            <p v-if="next">{{ t('realm.next') }} · {{ desc(next) }}</p>
            <button class="track" @click="$emit('track',focus.id)">{{ t(profile.track===focus.id?'realm.unpin':'realm.pin') }}</button>
          </div>
        </aside>
        <div class="list">
          <div class="query">
            <input ref="input" v-model="search" :placeholder="t('realm.find')" :aria-label="t('realm.find')" @keydown.enter.prevent="execute"/>
            <button :aria-label="t('realm.command')" :aria-pressed="help" @click="help=!help"> / ? </button>
          </div>
          <div v-if="help" class="help">
            <p>{{ t('realm.tips') }}</p>
            <button v-for="key in states" :key="key" @click="run(key)">/{{ t('realm.'+key) }}</button>
          </div>
          <div class="filters">
            <select v-model="group" :aria-label="t('cosmos.memoryCodex')">
              <option value="">{{ t('realm.groups') }}</option>
              <option v-for="c in BADGE_CATEGORIES" :key="c.id" :value="c.id">{{ t('cosmos.'+c.i18nKey) }} {{ count(c.id) }}</option>
            </select>
            <select v-model="rarity" :aria-label="t('cosmos.achievements')">
              <option value="">{{ t('realm.rarities') }}</option>
              <option v-for="(r,k) in RARITY_CONFIG" :key="k" :value="k">{{ t('cosmos.'+r.i18nKey) }}</option>
            </select>
            <select v-model="state" :aria-label="t('realm.progress')">
              <option v-for="k in states" :key="k" :value="k">{{ t('realm.'+k) }}</option>
            </select>
          </div>
          <div v-if="results.length" class="grid" ref="grid">
            <button v-for="(b,i) in results" :key="b.id" :aria-pressed="b.id===focus.id" :style="{'--delay':Math.min(i,12)*.024+'s'}"
              :title="desc(b)" @click="focus=b">
              <Medallion :badge="b" :earned="owned(b)"/>
              <span>{{ name(b) }}</span>
              <b v-if="b.id===profile.track">◆</b>
            </button>
          </div>
          <p v-else>{{ t('realm.noMatch') }}</p>
        </div>
      </div>
    </section>
  </dialog>
  <Transition name="reveal">
    <button class="unlocked" v-if="reward" @click="open(reward)" :key="reward.id">
      <Medallion :badge="reward" :earned="true"/>
      <span>{{ t('realm.unlocked') }} {{ bonus>1?' × '+bonus:'' }}<strong>{{ name(reward) }} ↗</strong></span>
    </button>
  </Transition>
  <button v-if="tracking && !reward" class="tracking" @click="open(tracking)">◆ {{ name(tracking) }} · {{ owned(tracking)?t('realm.owned'):desc(tracking) }}</button>
</template>
<script setup>
import {computed,ref,nextTick,onMounted,onBeforeUnmount,watch} from 'vue'
import {useI18n} from 'vue-i18n'
import {BADGE_DEFS,BADGE_CATEGORIES,RARITY_CONFIG,EVOLUTION_CHAINS} from '../../cosmos/CosmosLevels'
import Medallion from './Medallion.vue'
const props=defineProps({profile:Object})
defineEmits(['track'])
const {t}=useI18n()
const states=['all','recent','owned','locked','pinned']
const box=ref(), grid=ref(), input=ref(), help=ref(false)
const focus=ref(BADGE_DEFS[0]),state=ref('all'),group=ref(''),rarity=ref(''),search=ref('')
const byId=new Map(BADGE_DEFS.map(b=>[b.id,b]))
const earned=computed(()=>props.profile.badges.filter(id=>byId.has(id)))
const tracking=computed(()=>byId.get(props.profile.track))
const owned=b=>earned.value.includes(b.id)
const name=b=>t('cosmos.badges.'+b.id+'.name')
const desc=b=>t('cosmos.badges.'+b.id+'.desc')
const count=k=>{
  const all=BADGE_DEFS.filter(b=>b.group===k)
  return all.filter(owned).length+'/'+all.length
}
const chain=computed(()=>(EVOLUTION_CHAINS[focus.value.chain]||[]).map(k=>byId.get(k)))
const next=computed(()=>chain.value.slice(chain.value.findIndex(b=>b.id===focus.value.id)+1).find(b=>!owned(b)))
const results=computed(()=>{
  const list=state.value==='recent'?[...earned.value].reverse().map(id=>byId.get(id)):BADGE_DEFS
  const q=search.value.trim().toLowerCase()
  return list.filter(b=>{
    if(group.value && b.group!==group.value || rarity.value && b.rarity!==rarity.value)return false
    if(state.value==='owned'&&!owned(b)||state.value==='locked'&&owned(b)||state.value==='pinned'&&b.id!==props.profile.track)return false
    return !q || q.startsWith('/') || [name(b),desc(b),b.id].join(' ').toLowerCase().includes(q)
  })
})
watch([group,rarity,state,search],()=>{
  if(results.value.length && !results.value.some(b=>b.id===focus.value.id))focus.value=results.value[0]
  if(grid.value)grid.value.scrollTop=0
})
function run(key){
  group.value=rarity.value=search.value=''
  state.value=key
  help.value=false
  focus.value=results.value[0]||focus.value
}
function execute(){
  const query=search.value.trim().toLowerCase()
  if(!query.startsWith('/')){if(results.value.length)focus.value=results.value[0];return}
  const key=states.find(k=>[k,t('realm.'+k).toLowerCase()].includes(query.slice(1)))
  if(key)run(key)
  else help.value=true
}
function keys(e){
  if(e.target.tagName==='INPUT'||e.target.tagName==='SELECT'||e.metaKey||e.ctrlKey||e.altKey)return
  if(e.key==='/'){e.preventDefault();input.value.focus();help.value=true;return}
  if(!['ArrowLeft','ArrowRight','ArrowUp','ArrowDown'].includes(e.key)||!results.value.length)return
  e.preventDefault()
  const cols=getComputedStyle(grid.value).gridTemplateColumns.split(' ').length
  const step={ArrowLeft:-1,ArrowRight:1,ArrowUp:-cols,ArrowDown:cols}[e.key]
  const all=results.value
  focus.value=all[(all.findIndex(b=>b.id===focus.value.id)+all.length+step%all.length)%all.length]
  reveal()
}
function reveal(){nextTick(()=>grid.value?.querySelector('[aria-pressed=true]')?.scrollIntoView({block:'nearest'}))}
function open(b){
  reward.value=null
  run('all')
  focus.value=b||tracking.value||byId.get(earned.value.at(-1))||BADGE_DEFS[0]
  box.value.showModal()
  reveal()
}
function shortcut(e){
  if(e.repeat||e.altKey||e.metaKey||e.ctrlKey||e.isComposing||document.querySelector('dialog[open]')||e.target.closest('input,select,textarea,[contenteditable=true]'))return
  if(e.key.toLowerCase()==='a'||e.key==='/'){
    e.preventDefault()
    open()
    if(e.key==='/'){help.value=true;input.value.focus()}
  }
}
function tilt(e){
  if(matchMedia('(prefers-reduced-motion: reduce)').matches)return
  const el=e.currentTarget, r=el.getBoundingClientRect()
  el.style.transform='perspective(500px) rotateY('+((e.clientX-r.left)/r.width-.5)*36+'deg) rotateX('+(.5-(e.clientY-r.top)/r.height)*36+'deg)'
}
function reset(e){e.currentTarget.style.transform=''}
const reward=ref(null),bonus=ref(0)
let timer,observer
function celebrate(list){
  clearTimeout(timer)
  observer?.disconnect()
  const display=()=>{
    observer?.disconnect()
    reward.value=list.at(-1)
    bonus.value=list.length
    timer=setTimeout(()=>reward.value=null,3900)
  }
  if(!document.querySelector('dialog[open]'))display()
  else{
    observer=new MutationObserver(()=>{if(!document.querySelector('dialog[open]'))display()})
    observer.observe(document.body,{subtree:true,attributes:true,attributeFilter:['open'],childList:true})
  }
}
onMounted(()=>document.addEventListener('keydown',shortcut))
onBeforeUnmount(()=>{document.removeEventListener('keydown',shortcut);clearTimeout(timer);observer?.disconnect()})
defineExpose({open,celebrate})
</script>
<style scoped src="./treasury.css"></style>
