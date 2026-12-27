<template>
  <dialog class="realm-modal" ref="box" @click.self="box.close()" @close="$emit('close')" aria-labelledby="memo">
    <section>
      <header><span class="stamp">✓ {{ $t('realm.stamped') }} · +1 XP</span>
        <button @click="box.close()" :aria-label="$t('home.closePanel')">×</button>
      </header>
      <ArticleCover :custom="node.coverUrl" :preset="cover"/>
      <h2 id="memo">{{ ($i18n.locale==='en-US' && node.titleEn) || node.title }}</h2>
      <small>{{ String(node.date||'').slice(0,10) }} {{ node.apiTag }} {{ node.tags.join(' · ') }}</small>
      <p>{{ node.subtitle }}</p>
      <footer>
        <button @click="$emit('toggle')" :aria-pressed="saved">{{ $t(saved?'lake.uncollect':'lake.collect') }}</button>
        <router-link :to="node.link" class="gold">{{ $t('cosmos.viewDetail') }} ↗</router-link>
      </footer>
    </section>
  </dialog>
</template>
<script setup>
import { ref,onMounted } from 'vue'
import ArticleCover from '../ArticleCover.vue'
defineProps({ node: Object, cover:Object, saved:Boolean })
defineEmits(['close','toggle'])
const box=ref()
onMounted(()=>box.value.showModal())
</script>
<style scoped>
.article-cover { border-radius:12px; margin:16px 0 }
.stamp { font-weight:bold; color:#ffe0a6; font-size:14px }
small { color:#bdd5db }
footer { display:flex; justify-content:space-between; align-items:center; margin-top:20px }
</style>
<style>
dialog.realm-modal { margin:auto; padding:0; border:1px solid #e4fffc55; background:#0e2c3ef7; color:#f2fbfa; width:min(520px,94vw); max-height:89dvh; border-radius:23px; box-shadow:0 16px 64px #06192970; overscroll-behavior:contain; font:15px/1.6 "Segoe UI","Microsoft Yahei",sans-serif }
.realm-modal::backdrop { background:#0315259e; backdrop-filter:blur(10px) }
.realm-modal section { padding:clamp(16px,4vw,28px); overflow-wrap:anywhere }
.realm-modal header { display:flex; align-items:center; justify-content:space-between; gap:12px }
.realm-modal h2 { font-size:21px; margin:0; line-height:1.5 }
.realm-modal button,.realm-modal .gold { background:#ffffff16; border:0; cursor:pointer; font:inherit; padding:8px 16px; border-radius:24px; color:inherit; text-decoration:none }
.realm-modal button:hover { background:#fff3 }
.realm-modal header button { padding:0; width:36px; height:36px; font-size:23px; line-height:1; flex:none }
.realm-modal p { margin:14px 0; color:#c6dce8 }
.realm-modal .gold { background:#ffe2a8; color:#0a293c!important; font-weight:600 }
.realm-modal button:disabled { opacity:.55; cursor:default }
</style>
