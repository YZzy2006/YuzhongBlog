<template>
  <section class="stack">
    <div class="layers">
      <button v-for="(group,i) in groups" :key="group.id" :aria-pressed="active===i"
        :aria-label="$t('about.'+group.id)" @click="active=i" :style="{ '--level':i, '--accent':group.color }">
        <svg viewBox="0 0 260 125" aria-hidden="true" stroke-linejoin="round">
          <path d="M10 54 130 5 250 54V67L130 118 10 67Z" fill="#0c202d" stroke="currentColor"/>
          <path d="M10 54 130 5 250 54 130 105Z" fill="#1c3c4b" stroke="currentColor"/>
          <path d="M31 54 130 14 229 54 130 95Z" fill="currentColor" opacity=".18"/>
          <path d="M35 54H68L90 45H108M224 54H189L165 65H146M130 105V118" fill="none" stroke="currentColor"/>
          <circle v-for="x in [0,1,2]" :key="x" :cx="222+x*8" :cy="72-x*3.5" r="1.7" fill="currentColor"/>
          <text x="130" y="60" fill="currentColor" text-anchor="middle" font-size="20" font-weight="bold">{{ group.mark }}</text>
        </svg>
      </button>
    </div>
    <div class="editor">
      <div class="files">
        <button v-for="(group,i) in groups" :key="group.id" :aria-pressed="active===i" @click="active=i">{{ $t('about.'+group.id) }}</button>
      </div>
      <div class="lines" :key="active">
        <div><b>01</b><em>const</em> {{ groups[active].id }} = [</div>
        <div v-for="(tech,index) in groups[active].tools" :key="tech" class="tool">
          <b>0{{ index+2 }}</b><span>'{{ tech }}'</span>{{ index===groups[active].tools.length-1?'':',' }}
        </div>
        <div><b>0{{ groups[active].tools.length+2 }}</b>]<span class="caret"></span></div>
      </div>
    </div>
  </section>
</template>
<script setup>
import { ref } from 'vue'
const active = ref(0)
const groups = [
  { id:'frontend', color:'#83e3cf', mark:'</>', tools:['Vue 3','Vite','JavaScript','CSS3'] },
  { id:'backend', color:'#ffcd94', mark:'{ }', tools:['Java','Spring Boot','JPA / Hibernate','MySQL','Redis'] },
  { id:'tools', color:'#b4b2ff', mark:'>_', tools:['Git','Docker','Maven','npm'] }
]
</script>
<style scoped>
.stack { display:grid; grid-template-columns:42% 1fr; align-items:center; background:radial-gradient(ellipse at 20% 36%,#1f4355,transparent 53%),#0e202f; border-radius:16px; padding:22px; color:white; gap:14px }
.layers { position:relative; width:min(100%,300px); aspect-ratio:1.28; margin:auto; background:radial-gradient(#a4c9ee30 1px,transparent 1px) center/16px 16px }
button { padding:0; background:none; border:0; cursor:pointer }
.layers button { width:87%; left:6%; top:calc(var(--level) * 24%); position:absolute; color:var(--accent); z-index:calc(3 - var(--level)); clip-path:polygon(2% 43%,50% 0,98% 43%,98% 55%,50% 98%,2% 55%); opacity:.72 }
.layers button[aria-pressed=true] { transform:translateY(-11px); opacity:1; filter:brightness(1.25) }
.layers svg { display:block; width:100% }
.editor { border-radius:12px; background:#0b1926; border:1px solid #ffffff29; overflow:hidden; min-width:0 }
.files { display:flex; background:#ffffff09 }
.files button { color:#b7cedc; font-size:14px; flex:1; padding:12px 2px; border-top:2px solid transparent }
.files button[aria-pressed=true] { color:#affbe4; border-color:#86decb; background:#0b1926 }
.lines { min-height:226px; font:15px/1.83 Consolas,monospace; padding:17px 0 }
.lines b { color:#7f9caf; padding:0 18px; font-weight:400 }
.lines em { color:#dfb1fa; font-style:normal }
.tool span { margin-left:19px; color:#ffd398 }
.tool:hover { background:#88cddd15 }
.caret { border-right:2px solid #8fe2c6; margin-left:3px }
@media(prefers-reduced-motion:no-preference) {
  .layers button { transition:transform .5s,opacity .4s }
  .lines { animation:code .28s ease-out }
  @keyframes code { from { opacity:.25; translate:0 4px } }
}
@media(max-width:680px) { .stack { grid-template-columns:1fr; padding:12px } .layers { max-width:210px } .lines { font-size:13px; min-height:204px } .lines b { padding:0 10px } .files button { font-size:12px } }
</style>
