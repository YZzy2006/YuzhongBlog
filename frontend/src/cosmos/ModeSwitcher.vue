<template>
  <nav class="worlds" :lang="$i18n.locale" :aria-label="$t('realm.select')">
    <router-link v-for="(name,key) in labels" :key="key" :to="{name:'Cosmos',query:key==='lake'?{}:{scene:key}}"
      :class="{ chosen:mode===key }" :aria-current="mode===key?'page':null">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path v-if="key==='lake'" d="M12 7Q7 3 2 5v14q5-2 10 2 5-4 10-2V5q-5-2-10 2v14"/>
        <path v-if="key==='post'" d="M2 21h20M5 21V10h14v11M2 9q7-1 10-7 3 6 10 7H2ZM9 21v-6h6v6m-12-8h18M12 1v3"/>
        <path v-if="key==='starship'" d="M12 2 9 8 3 14 2 19 9 16 10 19h4l1-3 7 3-1-5-6-6ZM12 9v5m-3 6-1 2m8 0-1-2"/>
      </svg>
      {{ $t('realm.'+name) }}
    </router-link>
    <details ref="menu" @keydown.esc="menu.open=false" @focusout="hideOutside">
      <summary :class="{ chosen:classic }" :title="$t('realm.classic')" :aria-label="$t('realm.classic')">
        <svg viewBox="0 0 24 24"><path d="M3 11a9 9 0 1 1 2 7M3 4v7h7m2-4v6l4 2"/></svg>
        <span>{{ $t('realm.classic') }}</span>
      </summary>
      <div>
        <router-link v-for="(label,key) in old" :key="key" :to="{name:'Cosmos',query:{scene:key}}"
          :class="{chosen:mode===key}" @click="menu.open=false">{{ $t('cosmos.'+label) }}</router-link>
      </div>
    </details>
  </nav>
</template>
<script setup>
import {computed,ref,onMounted,onBeforeUnmount} from 'vue'
const props=defineProps({ mode: String })
const menu=ref()
const old={alchemy:'alchemyLab',classicShip:'starship'}
const classic=computed(()=>Object.hasOwn(old,props.mode))
function hideOutside(e){ if(e.relatedTarget && !menu.value.contains(e.relatedTarget)) menu.value.open=false }
function dismiss(e){if(!menu.value.contains(e.target))menu.value.open=false}
onMounted(()=>document.addEventListener('pointerdown',dismiss))
onBeforeUnmount(()=>document.removeEventListener('pointerdown',dismiss))
const labels = { lake:'book', post:'post', starship:'ship' }
</script>
<style scoped>
.worlds { display:flex; background:#061f30a6; padding:5px; border-radius:32px; backdrop-filter:blur(18px); border:1px solid #d6efe746; gap:2px; width:fit-content }
.worlds a { display:flex; align-items:center; justify-content:center; color:#edf7f9!important; font-size:15px; font-weight:550; gap:9px; height:39px; padding:0 21px; border-radius:40px; text-decoration:none; transition:background .3s }
.worlds a:not(.chosen):hover { background:#fff2 }
.worlds .chosen { background:#ffe5b1; color:#153345!important }
svg { width:20px; fill:none; stroke:currentColor; stroke-width:1.6; stroke-linejoin:round; stroke-linecap:round }
@media(max-width:825px){
 .worlds { padding:3px; gap:0 }
 .worlds a { font-size:13px; height:34px; gap:4px; padding:0 clamp(6px,2.8vw,16px) }
 svg { width:16px }
}
@media(max-width:375px){svg { display:none }}
details { position:relative }
summary { cursor:pointer; display:flex; gap:6px; align-items:center; justify-content:center; height:39px; padding:0 16px; border-radius:23px; font-size:14px; list-style:none; color:#f8e6c9 }
summary::-webkit-details-marker { display:none }
summary:hover { background:#fff2 }
details div { position:absolute; right:0; top:calc(100% + 9px); background:#0b2c40fa; padding:6px; border-radius:19px; border:1px solid #fff4; box-shadow:0 14px 40px #00152669; width:max-content; min-width:158px }
@media(max-width:825px){summary { padding:0 9px; height:34px } summary span { display:none } summary svg { display:block } }
@media(max-width:445px){.worlds a { padding-inline:8px } .worlds a svg { width:14px }}
@media(max-width:375px){ .worlds a { font-size:12px; padding:0 5px } }
@media(max-width:445px){.worlds:lang(en) a svg { display:none }}
</style>
