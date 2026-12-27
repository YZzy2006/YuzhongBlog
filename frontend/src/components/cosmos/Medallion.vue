<template>
  <span class="medallion" :class="{locked:!earned}" :style="{'--metal':metals[badge.rarity]}" aria-hidden="true">
    <svg viewBox="-54 -54 108 108" fill="none" stroke="currentColor">
      <circle r="43" stroke-width=".7"/>
      <circle r="47" stroke-width="1.1" :stroke-dasharray="trim" opacity=".75"/>
      <circle v-if="earned" r="35" stroke-width=".8" stroke-dasharray="5 6" opacity=".55"/>
      <circle r="39" stroke-dasharray="1 3" stroke-width="3"/>
      <path v-for="i in 8" :key="i" :transform="'rotate('+45*i+')'" d="M-4-40 0-49 4-40 0-36Z" fill="currentColor"/>
      <path d="M-26 16Q-34 5-26-13L-15-24 0-29 15-24 26-13Q34 5 26 16L0 32Z" fill="currentColor" fill-opacity=".1" stroke-opacity=".5"/>
      <path :d="symbol" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path v-for="n in rank" :key="'dot'+n" :transform="'rotate('+(n-(rank+1)/2)*12+')'" d="M-2 33 0 30 2 33 0 36Z" fill="currentColor"/>
      <g v-if="milestone" transform="translate(-29 29)">
        <circle r="14" fill="#102b40" stroke-width="1.5"/>
        <text x="0" y="5" text-anchor="middle" :font-size="milestone.length>3?10:13" font-weight="bold" fill="currentColor" stroke="none">{{ milestone }}</text>
      </g>
      <g v-if="!earned" transform="translate(29 27)" stroke-width="2"><circle r="13" fill="#142839"/><path d="M-5-1h10v8H-5ZM-3-1v-3a3 3 0 0 1 6 0v3"/></g>
    </svg>
  </span>
</template>
<script setup>
import {computed} from 'vue'
const props=defineProps({badge:Object,earned:Boolean})
const metals={common:'#ffcf9c',uncommon:'#7bf2c4',rare:'#82d9ff',epic:'#d2abff',legendary:'#ffe16c'}
const rank=computed(()=>Object.keys(metals).indexOf(props.badge.rarity)+1)
const milestone=computed(()=>props.badge.id.match(/-(\d+[km]?)$/)?.[1])
const trim=computed(()=>['2 5','12 8','20 3','6 3 22 3','3 4 3 4 36 4'][rank.value-1])
const symbol=computed(()=>paths[props.badge.id]||paths[props.badge.chain]||paths[props.badge.id.split('-')[0]]||paths[props.badge.group])
const paths={
  visit:'M-17-13H17V17H-17ZM-10-19V-9M10-19V-9M-17-4H17M-7 6l5 5L8 2',
  views:'M-21 0Q0-28 21 0 0 28-21 0ZM8 0A8 8 0 1 1-8 0 8 8 0 0 1 8 0',
  cat:'M-18-15H-4V-2H-18ZM4-15H18V-2H4ZM-18 4H-4V17H-18ZM4 4H18V17H4Z',
  tag:'M-18-15H0L19 4 3 20-18 0ZM-8-8a3 3 0 1 1-1 0Z',
  explore:'M0-20A20 20 0 1 1-1-20ZM11-11 3 3-11 11-3-3ZM-3-3 3 3',
  'art-streak':'M-16 8Q-9-4-6-1L-4 3Q5-14 17-16L12 4 2 5 4 8Q-4 14-11 11L-17 18ZM-11 11 8-6',
  'post-streak':'M4-19-15 3H-3L-7 20 16-5H3Z',
  comeback:'M-16-4a17 17 0 1 1 4 15M-18-15v12h13M0-10V0l8 4',
  'first-blood':'M-14 18 12-9 17-18 7-14-18 11M-19 3l15 15M-17-17l11 4L-1-7M6 2l11 12M6 17l13-13',

  level:'M0-20 5-6 19-4 9 6 12 20 0 13-12 20-9 6-19-4-5-6Z',
  article:'M0-9Q-9-17-19-14V12Q-8 10 0 17 8 10 19 12V-14Q9-17 0-9V17M-14-6l8 2m-8 5 8 2M6-4l8-2M6 3l8-2',
  project:'M0-21 19-10V10L0 21-19 10V-10ZM-19-10 0 0 19-10M0 0V21M-10-15 10-5',
  album:'M-19 15V-11H-8L-5-16H6L9-11H19V15ZM9 2A9 9 0 1 1-9 2 9 9 0 1 1 9 2M12-6h2',
  moment:'M-18 11V-13H18V11H2L-10 20V11ZM-10-4h20M-10 3H4',
  song:'M-8 11V-13L15-18V6M-8-6 15-11M-8 11a6 5 0 1 1-12 0 6 5 0 1 1 12 0M15 6a6 5 0 1 1-12 0 6 5 0 1 1 12 0',
  notice:'M-19-14H19V14H-19ZM-19-14 0 1 19-14M-19 14-6-4M19 14 6-4',
  special:'M-20 0Q-18-16 0-16T20 0Q15-5 10 0 5-5 0 0-5-5-10 0-15-5-20 0ZM0-21V13a5 5 0 0 0 10 0M0-16Q-8-12-10 0M0-16Q8-12 10 0',
  'rain-crossing':'M-20 9Q0-15 20 9V0Q0-25-20 0ZM0-11V-3M-12-6V1M12-6V1M-21 14q6-4 11 0t10 0 10 0 10 0',
  'rain-letter':'M-19-8H4V1H18V15H-19ZM-18-7 0 6 5 2M9-20V-4M1-12H17M5-16l8 8m-8 0 8-8',
  'rain-pilot':'M-19 4H19L12 15H-10ZM0 3V-20M-3-17-17-1H-3ZM5-12 15-2H5Z',
  'rain-atlas':'M-20-14-7-9 7-15 20-9V16L7 11-7 17-20 11ZM-7-9V17M7-15V11',
  'rain-time':'M-12-18H12Q12-6 0 0 12 6 12 18H-12Q-12 6 0 0-12-6-12-18ZM-16 18H16M-16-18H16M-7-10H7M-6 13 0 8 6 13Z'
}
</script>
<style scoped>
.medallion { position:relative; display:inline-block; width:100%; aspect-ratio:1; color:var(--metal); border-radius:50%; background:radial-gradient(circle at 48% 35%,color-mix(in srgb,currentColor 33%,#123046),#0b2235 56%,transparent 59%); filter:drop-shadow(0 0 7px color-mix(in srgb,currentColor 24%,transparent)) }
.medallion.locked { color:#92a6b5; filter:none }
svg { display:block; width:100%; height:100% }
</style>
