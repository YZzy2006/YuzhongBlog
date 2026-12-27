<template>
  <component :is="href ? 'a' : 'div'" class="library-poster" :tabindex="href ? undefined : -1" :href="href || undefined" :target="href ? '_blank' : undefined" :rel="href ? 'noopener noreferrer' : undefined">
    <img v-if="cover && !broken" :src="cover" alt="" loading="lazy" decoding="async" draggable="false" @load="loaded = true" @error="broken = true" />
    <div v-if="!cover || broken || !loaded" class="library-poster-fallback" aria-hidden="true"><span>🎮</span></div>
    <span v-if="game.status && gameStatuses.includes(game.status)" class="library-game-status" :class="game.status.toLowerCase()">{{ $t(`gameLibrary.status_${game.status}`) }}</span>
    <div class="library-poster-caption"><h2>{{ game.name }}</h2><p>{{ game.platform }}<span> · {{ hours === null ? $t('gameLibrary.unknownHours') : $t('gameLibrary.hours', { count: hours }) }}</span></p><p v-if="game.note" class="library-game-note">{{ game.note }}</p></div>
  </component>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { safeGameUrl, gameHours, gameStatuses } from '../utils/gameLibrary'
const props = defineProps({ game: { type: Object, required: true } })
const { locale } = useI18n(), broken = ref(false), loaded = ref(false)
const href = computed(() => safeGameUrl(props.game.linkUrl)), cover = computed(() => safeGameUrl(props.game.coverUrl, true))
const hours = computed(() => gameHours(props.game.playtimeMinutes, locale.value))
watch(() => props.game.coverUrl, () => { broken.value = false; loaded.value = false })
</script>
<style scoped>
.library-poster { position: relative; display: block; aspect-ratio: 2 / 3; min-width: 0; overflow: hidden; border-radius: 14px; background: #dfe7f5; border: 1px solid rgba(100,116,139,.16); color: #fff; text-decoration: none; isolation: isolate; }
.library-poster > img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .3s ease; }
.library-poster[href]:hover > img { transform: scale(1.035); }
.library-poster:focus { outline: 3px solid #818cf8; outline-offset: 3px; }
.library-poster-caption { position: absolute; inset: auto 0 0; padding: 46px 12px 12px; background: linear-gradient(transparent, rgba(8,15,30,.92)); }
.library-poster-caption h2 { margin: 0 0 6px; font-size: 15px; line-height: 1.4; color: #fff; display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; }
.library-poster-caption p { margin: 0; font-size: 11px; line-height: 1.6; color: #e2e8f0; }
.library-poster-caption .library-game-note { margin-top: 5px; display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; opacity: .8; }
.library-game-status { position: absolute; top: 9px; left: 9px; border: 1px solid rgba(255,255,255,.24); border-radius: 20px; padding: 4px 8px; background: rgba(15,23,42,.68); color: #fff; font-size: 10px; backdrop-filter: blur(8px); }
.library-game-status.playing { background: rgba(5,105,80,.88); } .library-game-status.completed { background: rgba(67,56,202,.88); }
.library-poster-fallback { position: absolute; inset: 0; width: 100%; height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16px; padding: 20px; background: radial-gradient(at top left, #b9ccfa, transparent 70%), linear-gradient(145deg,#dbeafe,#a5b4fc); color: #334155; text-align: center; }
.library-poster-fallback > span { font-size: 40px; }
:global(body.body-night .library-poster) { border-color: rgba(148,163,184,.18); background: #15243c; }
:global(body.body-night .library-poster-fallback) { background: radial-gradient(at top left,#3c477e,transparent 70%),linear-gradient(145deg,#203351,#161e39); color: #dbeafe; }
@media (max-width: 699px) { .library-poster-caption { padding: 36px 10px 10px; } .library-poster-caption h2 { font-size: 14px; } }
@media (prefers-reduced-motion: reduce) { .library-poster > img { transition: none; } }
@media (hover:hover) and (prefers-reduced-motion:no-preference) {
  .library-poster { transition:transform .4s,box-shadow .4s }
  .library-poster:hover { transform:perspective(800px) rotateY(-8deg) translateY(-5px); box-shadow:6px 10px 24px #09163044 }
}
</style>
