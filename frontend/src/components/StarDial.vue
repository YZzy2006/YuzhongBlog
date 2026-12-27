<template>
  <svg class="dial" viewBox="-250 -250 500 500" aria-hidden="true" fill="none" stroke="currentColor">
    <circle r="209" stroke-dasharray="1 7" stroke-width="4"/>
    <circle r="201"/><circle r="184" opacity=".42"/>
    <path v-for="n in 24" :key="n" :transform="'rotate('+n*15+')'" d="M0 -186V-211"/>
    <g class="revolve">
      <path d="M-209 0a209 209 0 0 1 418 0" stroke-width="2"/>
      <g v-for="n in 4" :key="n" :transform="'rotate('+n*90+')'">
        <path d="M-8 -209 0 -234 8 -209 0 -184Z" fill="#f7b451"/>
        <path d="M0 -229V-189" stroke="#fff5c6" stroke-width="3"/>
      </g>
    </g>
    <g transform="rotate(-23)">
      <ellipse rx="246" ry="102" stroke-dasharray="5 6"/>
      <path d="M-246 0A246 102 0 0 0 246 0" stroke-width="1.5"/>
      <circle cx="-166" cy="75" r="6" fill="#fff7d5"/>
      <circle cx="225" cy="-41" r="9" fill="#ffd893"/><circle cx="225" cy="-41" r="15"/>
    </g>
  </svg>
</template>
<style scoped>
.dial { pointer-events:none; color:#ffe6ab; overflow:visible; filter:drop-shadow(0 0 5px #ffad45aa) }
@media(prefers-reduced-motion:no-preference) {
  .revolve { animation:spin 75s linear infinite }
  @keyframes spin { to { transform:rotate(360deg) } }
}
</style>
