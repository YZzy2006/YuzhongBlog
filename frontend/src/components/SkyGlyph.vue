<template>
  <svg viewBox="0 0 64 56" fill="none" stroke-linecap="round" stroke-width="3" aria-hidden="true">
    <g v-if="code < 3" :transform="code === 0 ? 'translate(1 0)' : 'translate(12 -4) scale(.83)'">
      <circle cx="31" cy="28" r="14" fill="#ffdb8d" stroke="#ffebae"/>
      <path v-for="i in 8" :key="i" d="M31 8V4" :transform="'rotate('+i*45+' 31 28)'" stroke="#ffdf97"/>
    </g>
    <g v-if="code > 0">
      <path d="M13 41C-1 40 1 20 15 21C17 4 42 4 45 20C63 16 65 41 50 41Z" fill="#e9f9ff" fill-opacity=".95"/>
      <path d="M11 41Q-1 39 5 28Q12 37 29 31T58 30Q61 40 49 41Z" fill="#accee4"/>
      <path v-if="code >= 95" d="M33 30 22 46h9l-3 10 15-17h-9l4-9" fill="#ffda7d"/>
      <path v-else-if="code===45 || code===48" d="M6 44h39m-24 6h36" stroke="#e0f4fa"/>
      <path v-else-if="(code>=71 && code<=77) || code===85 || code===86" d="M15 48h.1M28 52h.1M44 47h.1" stroke="white" stroke-width="6"/>
      <path v-else-if="code>=51" d="m20 45-3 6m16-6-3 6m16-6-3 6" stroke="#91e4ff" stroke-width="4"/>
    </g>
  </svg>
</template>
<script setup>
defineProps({ code: Number })
</script>
