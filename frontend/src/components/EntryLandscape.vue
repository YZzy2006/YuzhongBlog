<template>
  <svg viewBox="0 0 600 240" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient :id="id" x2="0" y2="1">
        <stop :stop-color="palette[0]"/>
        <stop offset=".43" :stop-color="palette[1]"/>
        <stop offset=".72" :stop-color="palette[2]"/>
        <stop offset="1" :stop-color="palette[0]"/>
      </linearGradient>
      <radialGradient :id="id+'sun'">
        <stop stop-color="#fff4d9" stop-opacity=".65"/>
        <stop offset="1" stop-color="#fff4d9" stop-opacity="0"/>
      </radialGradient>
      <path :id="id+'pine'" d="M0 0l-4 16 2-1-6 13 4-2-8 16 5-3-9 17h32L7 39l5 3-8-16 4 2-6-13 2 1Z"/>
    </defs>
    <path :fill="'url(#'+id+')'" d="M0 0h600v240H0z"/>
    <g v-if="scene === 0">
      <circle cx="425" cy="88" r="96" :fill="'url(#'+id+'sun)'"/>
      <circle cx="425" cy="88" r="46" fill="#fff8d1"/>
      <path d="M0 149Q62 124 125 135T245 130Q374 95 600 169V240H0" :fill="palette[3]" opacity=".28"/>
      <path d="M0 141Q106 119 297 160T600 138V240H0" :fill="palette[3]" opacity=".64"/>
      <g :fill="palette[3]">
        <path d="M0 171Q84 171 180 193T336 188Q437 149 600 148V240H0"/>
        <g v-for="(n,i) in [0,1,2]" :key="n" :transform="['translate(127 123) scale(.72)','translate(307 100)','translate(487 111) scale(.63)'][i]">
          <path d="M-2 0 2 0 6 101H-5Z"/>
          <g class="blades" :style="{animationDelay:(i*-1.6)+'s'}">
            <path v-for="j in 3" :key="j" :transform="'rotate('+(j*120)+')'" d="M0 0-5-29 1-76 3-29Z"/>
            <circle r="6"/>
          </g>
        </g>
      </g>
      <path d="M0 92q95-10 165 0Zm325-34q51-7 112 0Zm96 59q30-5 151 0Z" fill="#fff" opacity=".55"/>
      <path v-for="n in 30" :key="n" :d="'M'+(n*113%600)+' '+(192+n*17%50)+'l14-2'" stroke="#fbde92" stroke-width="2" opacity=".38"/>
    </g>
    <g v-else-if="scene === 2">
      <circle cx="190" cy="83" r="90" :fill="'url(#'+id+'sun)'"/>
      <circle cx="190" cy="83" r="32" fill="#fff5d7"/>
      <g :fill="palette[3]">
        <path d="M0 104 73 85 190 169 360 114 473 155 600 97V240H0Z" opacity=".34"/>
        <path d="M0 126Q143 106 240 200L600 130V240H0Z" opacity=".52"/>
        <path d="M0 159Q86 147 190 203T600 144V240H0"/>
        <path d="M-20 52Q320 162 630 16" fill="none" :stroke="palette[3]" stroke-width="3"/>
        <g v-for="(n,i) in [0,1]" :key="n" :transform="i ? 'translate(380 94)' : 'translate(140 89) scale(.67)'">
          <path d="M-2 0h4v21h19l7 15v20l-9 6h-38l-9-6V36l7-15h19Z"/>
          <path d="M-18 26h15v17h-21ZM3 26h15l6 17H3Z" fill="#ffe8a5"/>
        </g>
        <use v-for="n in 15" :key="n" :href="'#'+id+'pine'" :transform="'translate('+(600-n*12)+' '+(49+n*10+n%4*9)+') scale('+(2.7-n*.12)+')'"/>
      </g>
      <circle v-for="n in 50" :key="n" :cx="n*83%600" :cy="n*n*13.43%240" :r=".8+n%4*.55" fill="#fff" opacity=".56"/>
    </g>
    <g v-else :transform="reverse ? 'translate(600 0) scale(-1 1)' : ''">
      <circle cx="403" cy="99" r="112" :fill="'url(#'+id+'sun)'"/>
      <circle cx="403" cy="99" r="37" fill="#fff9db"/>
      <g fill="#ffffed">
        <circle v-for="n in 69" :key="n" :cx="n*179.17%600" :cy="n*n*17.71%113" :r="n%4*.27+.2" :opacity=".4+n%5*.1"/>
        <path opacity=".65" d="M158 6 280 71 274 70ZM265 -9l67 38-5-1Z"/>
        <path opacity=".43" d="M291 110q75-7 89-3l62 3-122 2ZM419 85q33-4 58-2l98 3-151 1ZM59 92l84-5 53 5Z"/>
      </g>
      <g :fill="palette[3]">
        <path opacity=".28" d="M0 96 45 79 103 123 146 108 191 121 225 99 235 100 277 79 299 98 311 101 368 135 411 119 435 131 505 91 600 133V168H0Z"/>
        <path opacity=".44" d="M0 96 80 137 141 127 224 157 298 125 345 147 405 143 427 147 535 105 600 133V168H0Z"/>
        <path opacity=".62" d="M0 112Q92 107 139 139T292 169H0ZM600 117 542 130 520 144 484 148 434 168H600Z"/>
        <g v-if="reverse">
          <path d="M0 75Q57 130 86 143T170 174L0 188ZM85 151l7-63h13l8 71ZM87 86v-6h23v6ZM88 78V64l10-10 11 10v14Z"/>
          <path fill="#ffedb4" d="M91 67h14v9H91zM98 105h3v7h-3Z"/>
        </g>
        <g v-else>
          <path d="M0 104Q73 161 201 179L0 190Z"/>
          <use v-for="n in 21" :key="n" :href="'#'+id+'pine'" :transform="'translate('+n*7+' '+(75+n*4-n%5*7)+') scale('+(1.7-n*.06+n%5*.13)+')'"/>
        </g>
        <path d="M600 155Q529 194 501 198T356 240H600ZM0 195Q144 203 280 240H0Z"/>
        <use v-for="n in 18" :key="n" :href="'#'+id+'pine'" :transform="'translate('+(600-n*11)+' '+(74+n*7+n%4*9)+') scale('+(2-n*.07)+')'"/>
        <path d="M320 184h26l-6 4h-15ZM334 181h-12l12-23Z"/>
      </g>
      <path v-for="n in 22" :key="n" :d="'M'+(363+n*23%53)+' '+(169+n*1.9)+'h'+(n*17%49)" stroke="#fff5d9" :opacity="1-n*.04"/>
      <path d="M312 85q6-1 9 4 2-6 8-7m-46 11q8 0 11 5 1-6 6-8m-1-19q4 0 7 3 1-4 5-5" :stroke="palette[3]" stroke-width="1.7" fill="none"/>
    </g>
  </svg>
</template>

<script setup>
import { computed, useId } from 'vue'
const props = defineProps({ seed: Number })
const id = useId()
const colors = [
  ['#174a71','#53a6bc','#f5e5b4','#102e47'],
  ['#343965','#d18c9a','#ffcf92','#292647'],
  ['#364c7b','#8f91c0','#ffdece','#1e2947'],
  ['#11626a','#68b7a4','#ffeabc','#0a3942'],
]
const palette = computed(() => colors[Math.floor(props.seed / 2) % colors.length])
const scene = computed(() => (props.seed + Math.floor(props.seed / 12)) % 4)
const reverse = computed(() => scene.value === 1)
</script>
<style scoped>
@media (prefers-reduced-motion:no-preference) {
  .blades { animation:turn 18s linear infinite; }
  @keyframes turn { to { transform:rotate(360deg) } }
}
</style>
