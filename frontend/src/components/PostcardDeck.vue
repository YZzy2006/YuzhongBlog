<template>
  <div class="deck" @keydown.left.prevent="turn(-1)" @keydown.right.prevent="turn(1)">
    <div class="fan" @touchstart.passive="start=$event.touches[0].clientX" @touchend.passive="swipe">
      <button v-for="card in hand" :key="card.item.id" :class="['card',{ current:!card.offset, flipped:!card.offset && flipped }]"
        :style="{'--n':card.offset}" :aria-label="(card.item.title || card.item.entryDate)+' · '+(card.offset ? $t('about.viewProfile') : flipLabel)"
        :aria-pressed="!card.offset && flipped" @click="card.offset ? turn(card.offset) : flipped=!flipped">
        <span class="front">
          <MomentImage v-if="photosFor(card.item).length" :key="photosFor(card.item)[0]" :source="photosFor(card.item)[0]"
            loading="eager" fit-original @broken="$emit('broken', $event)" />
          <img v-else :src="art[card.index%art.length]" alt="" draggable="false">
          <time>{{ card.item.entryDate }}</time>
          <strong>{{ card.item.title || card.item.description }}</strong>
          <span class="postmark" aria-hidden="true">雨</span>
        </span>
        <span class="reverse">
          <time>{{ card.item.entryDate }}</time>
          <span>{{ card.item.description || card.item.title }}</span>
          <i aria-hidden="true">Yuzhon</i>
        </span>
      </button>
    </div>
    <div class="delivery">
      <button v-if="items.length>1" :aria-label="$t('photowall.prev')" @click="turn(-1)">‹</button>
      <button class="flip" @click="flipped=!flipped" :aria-pressed="flipped">⟳ {{ flipLabel }}</button>
      <router-link :to="'/moments/'+items[index].id">{{ $t('about.viewProfile') }} ↗</router-link>
      <button v-if="items.length>1" :aria-label="$t('photowall.next')" @click="turn(1)">›</button>
    </div>
  </div>
</template>
<script setup>
import MomentImage from './MomentImage.vue'
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { coverById } from '../utils/articleCovers'
const props = defineProps({ items:Array, photosFor:Function })
defineEmits(['broken'])
const { locale } = useI18n()
const flipLabel = computed(() => locale.value==='en-US' ? 'Flip' : '翻面')
const art = ['city-2','food-3','objects-1','animals-2','fantasy-1','city-3','people-1','animals-3','weather-3','seasons-1'].map(id=>coverById[id].src)
const index = ref(0)
const flipped = ref(false)
let start = 0
watch(() => props.items, () => { index.value=0; flipped.value=false }, { flush:'sync' })
const hand = computed(() => {
  const list = props.items
  return [0,1,-1].slice(0,list.length).map(offset => {
    const key = (index.value+offset+list.length)%list.length
    return {item:list[key], index:key, offset}
  })
})
function turn(delta) {
  flipped.value = false
  index.value = (index.value+delta+props.items.length)%props.items.length
}
function swipe(event) {
  const dx = event.changedTouches[0].clientX-start
  if (Math.abs(dx)>48 && props.items.length>1) turn(dx<0?1:-1)
}
</script>
<style scoped>
.deck { width:56%; text-align:center; flex:none; position:relative }
.fan { width:100%; aspect-ratio:2.65; perspective:1300px; position:relative; touch-action:pan-y; transform:translate(var(--dx),var(--dy)); transition:transform .6s ease-out }
.card { position:absolute; inset:0 22%; padding:0; border:0; color:#263d45; background:none; transform-style:preserve-3d; transition:transform .7s cubic-bezier(.17,.8,.21,1); cursor:pointer; transform:translate3d(calc(var(--n) * 39%),4%,-80px) rotate(calc(var(--n) * 15deg)) }
.card.current { z-index:3; transform:rotate(-4deg) translateY(-3%) }
.card.current:hover { transform:rotate(-1deg) translateZ(32px) }
.card:not(.current):hover { transform:translate3d(calc(var(--n) * 46%),0,-45px) rotate(calc(var(--n) * 16deg)) }
.card.current.flipped { transform:rotate(2deg) rotateY(180deg) }
.front,.reverse { position:absolute; inset:0; backface-visibility:hidden; display:flex; flex-direction:column; text-align:left; padding:3.2%; background:#fff9e9; box-shadow:0 3px 0 #bd9468,0 16px 28px #031a35a8; border-radius:3px }
.front :is(img,.photo) { width:100%; height:70%; object-fit:cover }
time { font:italic clamp(12px,1vw,24px) Georgia; color:#83542f; margin:3% 0 1% }
strong { font-size:clamp(14px,1.23vw,29px); max-width:83%; white-space:nowrap; text-overflow:ellipsis; overflow:hidden; line-height:1.4 }
.postmark { position:absolute; bottom:5%; right:5%; display:grid; place-items:center; border-radius:50%; border:3px double; width:13%; aspect-ratio:1; color:#a23b29; font:normal clamp(19px,1.95vw,42px)/1 SectionBrush,serif; rotate:-14deg; outline:1px dashed; outline-offset:2px }
.reverse { transform:rotateY(180deg); padding:5% 7%; font:clamp(14px,1.2vw,26px)/1.8 KaiTi,Georgia,serif; background:repeating-linear-gradient(transparent 0 calc(1.8em - 1px),#b4865a4d 1.8em),#fff4d7; overflow:hidden }
.reverse span { margin-top:3%; display:-webkit-box; -webkit-line-clamp:4; -webkit-box-orient:vertical; overflow:hidden; overflow-wrap:anywhere }
.reverse i { margin-top:auto; align-self:flex-end; color:#a74b33; font:italic bold 1.15em Georgia,serif }
.delivery { display:inline-flex; align-items:center; gap:6px; margin-top:clamp(36px,3.3vw,72px); border-radius:30px; padding:4px 8px; background:#0d253bea; box-shadow:0 7px 18px #1326444a; border:1px solid #f3db96a1 }
.delivery a,.delivery button { display:inline-grid; place-items:center; padding:0 12px; height:40px; background:none; color:#fff3d0!important; border:0; text-decoration:none; font:600 16px/1 system-ui; cursor:pointer }
.delivery button:not(.flip) { font:28px/1 Georgia; width:40px }
.delivery :is(button,a):hover { background:#ffffff26; border-radius:28px }
@media(max-width:740px) { .deck { width:min(100%,490px); margin:24px auto 0 } .fan { aspect-ratio:2.05 } .card { inset:0 16% } .front :is(img,.photo) { height:65% } .delivery { margin-top:30px } .delivery a,.delivery button { font-size:14px; padding:0 8px; height:34px } }
</style>
