<template>
  <Teleport to="body">
    <dialog ref="modal" class="arcade-drawer" :class="{wide:game==='dash'}" aria-labelledby="arcade-name"
      @cancel.prevent="back" @click.self="close" @keydown.stop>
      <div class="shell">
        <header>
          <button type="button" v-if="game" @click="back" :aria-label="t('desk.back')">‹</button>
          <h2 id="arcade-name">{{ t('desk.'+(game || 'arcade')) }}</h2>
          <button type="button" @click="close" :aria-label="t('desk.close')">×</button>
        </header>
        <div v-if="!game" class="picks">
          <button class="pick dash" @click="game='dash'">
            <svg viewBox="0 0 64 64"><path fill="#fff6dd" d="M16 30Q-2 -4 15 3Q22 4 29 24H35Q42 4 49 3Q66 -4 48 30Z"/><rect x="6" y="19" width="52" height="43" rx="20" fill="#fff6dd"/><rect x="12" y="28" width="40" height="23" rx="11" fill="#173653"/><path stroke="#7dfce6" stroke-width="4" stroke-linecap="round" d="M25 36v6m14-6v6"/></svg>
            <span>{{ t('desk.dash') }}<small>{{ t('desk.challenge') }}</small></span>›
          </button>
          <router-link to="/games" class="pick legacy" @click="close">
            <svg viewBox="0 0 64 64"><path fill="#fbe6c7" d="M16 13H48Q58 14 61 43Q62 62 44 46L38 40H26L20 46Q2 62 3 43Q6 14 16 13"/><path stroke="#30355d" stroke-width="5" d="M12 28h16m-8-8v16"/><circle cx="42" cy="31" r="4" fill="#eb6281"/><circle cx="50" cy="24" r="4" fill="#4789b1"/></svg>
            <span>{{ t('desk.legacy') }}<small>{{ t('desk.old') }}</small></span>›
          </router-link>
          <button class="pick fish" @click="game='pond'">
            <svg viewBox="0 0 64 64"><path fill="#fff7dd" d="M6 32Q4 13 28 18L49 29L61 17L59 33L61 47L49 36Q7 61 6 32"/><path fill="#fa7e54" d="M16 19Q23 30 30 20L40 25L34 39L25 37L23 46Q10 47 9 38Q19 33 16 19"/><circle cx="12" cy="29" r="2" fill="#092a38"/></svg>
            <span>{{ t('desk.pond') }}<small>{{ t('desk.feed') }}</small></span>›
          </button>
        </div>
        <RainPond v-else-if="game==='pond'" :code="code" />
        <Suspense v-else>
          <SkySprint />
          <template #fallback><div role="status">{{ t('desk.loading') }}</div></template>
        </Suspense>
      </div>
    </dialog>
  </Teleport>
</template>
<script setup>
import { ref, onMounted, onBeforeUnmount, defineAsyncComponent, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
const RainPond = defineAsyncComponent(() => import('./RainPond.vue'))
const SkySprint = defineAsyncComponent(() => import('./SkySprint.vue'))
defineProps({ code:Number })
const emit = defineEmits(['close'])
const {t} = useI18n()
const game = ref('')
const modal = ref(null)
function close() {
  modal.value?.close()
  emit('close')
}
function back() {
  if (game.value) game.value = ''
  else close()
}
watch(game, async value => {
  await nextTick()
  modal.value?.querySelector(value ? 'header button' : '.pick')?.focus()
})
onMounted(() => modal.value.showModal())
onBeforeUnmount(() => modal.value?.close())
</script>
<style scoped>
:global(body:has(.arcade-drawer[open])) { overflow:hidden }
dialog { margin:auto; padding:0; width:min(92vw,452px); max-width:96vw; max-height:94dvh; border:1px solid #aee2ee54; color:#fff3d6; border-radius:24px; background:#0b1d32; box-shadow:0 22px 80px #010a21aa }
dialog.wide { width:min(94vw,920px) }
dialog::backdrop { background:#050f23b8; backdrop-filter:blur(8px) }
.shell { padding:clamp(12px,2vw,20px); background:radial-gradient(ellipse at 0 0,#17465b,transparent 80%) }
header,.pick { display:flex; align-items:center; gap:14px }
header { margin-bottom:14px }
h2 { font-size:18px; flex:1; margin:0; color:inherit }
button,.pick { color:inherit; border:1px solid #d6f2ff38; cursor:pointer; background:#0a172b61; font:inherit }
header button { border-radius:50%; width:36px; height:36px; font:24px/1 sans-serif }
.picks { display:grid; gap:12px }
.pick { text-decoration:none; width:100%; text-align:left; border-radius:16px; background:linear-gradient(115deg,#32518e,#52275a); padding:17px; font-size:24px }
.pick.dash { background:linear-gradient(125deg,#10697c,#215394 70%,#67347e) }
.pick.fish { background:linear-gradient(130deg,#13625e,#123350) }
.pick span { flex:1; font-weight:650; font-size:17px }
.pick small { display:block; font-size:13px; margin-top:4px; font-weight:400; color:#e2effb }
.pick svg { width:54px; filter:drop-shadow(0 4px 3px #10193144) }
.pick:hover,header button:hover { border-color:#ffe4a9; filter:brightness(1.16) }
</style>
