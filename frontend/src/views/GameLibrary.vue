<template>
  <div class="game-library-page">
    <SectionShowcase scene="arcade" :title="$t('gameLibrary.nav')" :items="highlights" @open="openGame">
      <p>{{ $t('gameLibrary.subtitle') }}</p>
      <a v-if="profileUrl" :href="profileUrl" target="_blank" rel="noopener noreferrer" class="library-steam-link">Steam ↗</a>
    </SectionShowcase>
    <section class="library-surface" :aria-label="$t('gameLibrary.title')" v-loading="loading && !rows.length">
      <div class="library-stats"><span>{{ $t('gameLibrary.total', { count: summary.gameCount || 0 }) }}</span><span>{{ totalHours === null ? $t('gameLibrary.unknownHours') : $t('gameLibrary.publicHours', { count: totalHours }) }}</span><span v-if="summary.lastSuccessAt">{{ $t('gameLibrary.updated', { time: date(summary.lastSuccessAt) }) }}</span></div>
      <form class="search-bar library-search" role="search" @submit.prevent="submitSearch">
        <div class="search-inputs">
        <div class="cir-search" :class="{ 'ai-active': aiMode }">
          <svg class="cir-search__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="11" cy="11" r="8"></circle>
            <path d="m21 21-4.34-4.34"></path>
          </svg>
          <input v-model="searchText" class="cir-search__field" type="search" maxlength="150" :aria-label="$t('gameLibrary.searchPlaceholder')" :disabled="aiLoading"
            :placeholder="aiMode ? $t('gameLibrary.aiSearchPlaceholder') : $t('gameLibrary.searchPlaceholder')"
            @input="onKeywordInput" />
          <button class="ai-toggle" :class="{ active: aiMode }" type="button" @click.stop="toggleAiMode" :disabled="busy" :aria-pressed="aiMode" :aria-label="$t('articles.aiSearchTitle')" :title="$t('articles.aiSearchTitle')">
            <div class="articles-ai-loader">
              <svg width="100" height="100" viewBox="0 0 100 100">
                <defs>
                  <mask id="games-ai-clipping">
                    <polygon points="0,0 100,0 100,100 0,100" fill="black"></polygon>
                    <polygon points="25,25 75,25 50,75" fill="white"></polygon>
                    <polygon points="50,25 75,75 25,75" fill="white"></polygon>
                    <polygon points="35,35 65,35 50,65" fill="white"></polygon>
                    <polygon points="35,35 65,35 50,65" fill="white"></polygon>
                    <polygon points="35,35 65,35 50,65" fill="white"></polygon>
                    <polygon points="35,35 65,35 50,65" fill="white"></polygon>
                  </mask>
                </defs>
              </svg>
              <div class="articles-ai-loader-box"></div>
            </div>
          </button>
          <kbd class="cir-search__kbd">Enter</kbd>
        </div>
          <button type="button" class="filter-toggle" :class="{ active: showFilters || activeFilterCount > 0 }"
            :aria-label="$t('articles.filterTitle')" :title="$t('articles.filterTitle')" :aria-expanded="showFilters"
            aria-controls="game-library-filters" @click.stop="showFilters = !showFilters">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3" /></svg>
            <span v-if="activeFilterCount" class="filter-badge">{{ activeFilterCount }}</span>
          </button>
          <button class="search-btn" type="submit" :disabled="busy" :aria-label="aiMode ? $t('articles.aiSearch') : $t('articles.search')"><span class="search-label">{{ aiLoading ? $t('articles.parsing') : aiMode ? $t('articles.aiSearch') : $t('articles.search') }}</span><span class="search-short-label" aria-hidden="true">{{ aiLoading ? '…' : $t('gameLibrary.searchCompact') }}</span></button>
          <button v-if="hasFilter" class="clear-btn desktop-clear" type="button" :disabled="busy" @click.stop="clearSearch">{{ $t('articles.clear') }}</button>
          <div class="library-sort" :inert="busy" :aria-disabled="busy"><DropdownMenu v-model="filters.sort" :items="sortOptions" @change="reload" /></div>
        </div>
        <Transition name="filter-slide">
          <div v-if="showFilters" id="game-library-filters" class="filter-panel" :inert="busy">
            <div class="filter-row"><span class="filter-label">{{ $t('gameLibrary.sourceLabel') }}</span><DropdownMenu v-model="filters.source" :items="sourceOptions" @change="reload" /></div>
            <div class="filter-row"><span class="filter-label">{{ $t('gameLibrary.statusLabel') }}</span><DropdownMenu v-model="filters.status" :items="statusOptions" @change="reload" /></div>
            <button v-if="hasFilter" class="clear-btn mobile-clear" type="button" @click.stop="clearSearch">{{ $t('articles.clear') }}</button>
          </div>
        </Transition>
        <p v-if="searchNotice" class="ai-hint search-notice" :class="{ 'search-notice-error': aiFallback }" role="status">{{ searchNotice }}</p>
        <p v-else-if="aiMode" class="ai-hint">{{ $t('gameLibrary.aiHint') }}</p>
      </form>
      <div class="library-grid-heading"><span>{{ $t('gameLibrary.results', { count: total }) }}</span><el-button v-if="rows.length > columns * 2 || total > columns * 2" text @click="expanded = !expanded">{{ expanded ? $t('gameLibrary.collapse') : $t('gameLibrary.expand') }}</el-button></div>
      <el-result v-if="error && !rows.length" icon="warning" :title="$t('gameLibrary.loadFailed')"><template #extra><el-button @click="reload">{{ $t('gameLibrary.retry') }}</el-button></template></el-result>
      <el-empty v-else-if="!loading && !rows.length" :description="$t('gameLibrary.empty')" />
      <div v-else class="library-poster-grid"><GameLibraryCard v-for="game in displayed" :key="game.id" :game="game" :id="'poster-' + game.id" /></div>
      <div v-if="expanded && rows.length < total" class="library-more"><el-button :loading="loading" :disabled="busy" @click="loadMore">{{ error ? $t('gameLibrary.retry') : $t('gameLibrary.loadMore') }}</el-button></div>
    </section>
  </div>
</template>
<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionShowcase from '../components/SectionShowcase.vue'
import consoleRoom from '../assets/console-room.webp'
import GameLibraryCard from '../components/GameLibraryCard.vue'
import DropdownMenu from '../components/DropdownMenu.vue'
import { getGameLibrary, getGameLibrarySummary, parseGameSearch } from '../api/gameLibrary'
import { gameStatuses, gameHours, safeGameUrl } from '../utils/gameLibrary'
const { t, locale } = useI18n()
const rows = ref([]), total = ref(0), page = ref(0), summary = ref({}), expanded = ref(false), loading = ref(false), error = ref(false), columns = ref(6)
const filters = reactive({ keyword: '', source: '', status: '', sort: 'default' })
const searchText = ref(''), aiMode = ref(false), aiLoading = ref(false), showFilters = ref(false), searchNotice = ref(''), aiFallback = ref(false), mobileToolbar = ref(false)
const busy = computed(() => loading.value || aiLoading.value)
const activeFilterCount = computed(() => [filters.source, filters.status].filter(Boolean).length)
const hasFilter = computed(() => Boolean(searchText.value || filters.keyword || filters.source || filters.status || filters.sort !== 'default'))
const sortOptions = computed(() => [
  { value: 'default', label: t(mobileToolbar.value ? 'gameLibrary.sortCompactDefault' : 'gameLibrary.sortDefault') },
  { value: 'playtime', label: t(mobileToolbar.value ? 'gameLibrary.sortCompactPlaytime' : 'gameLibrary.sortPlaytime') },
  { value: 'name', label: t(mobileToolbar.value ? 'gameLibrary.sortCompactName' : 'gameLibrary.sortName') }
])
const sourceOptions = computed(() => [{ value: '', label: t('gameLibrary.allSources') }, { value: 'STEAM', label: 'Steam' }, { value: 'MANUAL', label: t('gameLibrary.manual') }])
const statusOptions = computed(() => [{ value: '', label: t('gameLibrary.allStatuses') }, ...gameStatuses.map(value => ({ value, label: t(`gameLibrary.status_${value}`) }))])
let sequence = 0, disposed = false, debounceTimer = null
const displayed = computed(() => expanded.value ? rows.value : rows.value.slice(0, columns.value * 2))
const artwork = { id:'console', src:consoleRoom }
const highlights = computed(() => displayed.value.map(game => ({
  id:game.id, label:game.name, src:safeGameUrl(game.coverUrl,true), art:artwork,
  external:safeGameUrl(game.linkUrl),
  race: /^(?:Forza Horizon\s*4|(?:极限竞速[：:]?\s*)?地平线\s*4)$/i.test(game.name.trim())
})))
function openGame(item) {
  if (item.external) window.open(item.external, '_blank', 'noopener,noreferrer')
  else document.getElementById('poster-' + item.id)?.focus()
}
const totalHours = computed(() => gameHours(summary.value.playtimeMinutes, locale.value)), profileUrl = computed(() => safeGameUrl(summary.value.steamProfileUrl))
const resize = () => { columns.value = innerWidth < 700 ? 2 : innerWidth < 1100 ? 4 : 6; mobileToolbar.value = innerWidth <= 768 }
const date = n => new Date(n).toLocaleString(locale.value === 'en-US' ? 'en-GB' : 'zh-CN', { hour12: false })
async function load(reset) {
  if (!reset && loading.value) return
  const id = ++sequence, next = reset ? 0 : page.value + 1
  loading.value = true; error.value = false
  try {
    const result = await getGameLibrary({ ...filters, page: next, size: 24 })
    if (disposed || id !== sequence) return
    rows.value = reset ? result.content : [...rows.value, ...result.content]; total.value = result.totalElements; page.value = next
    if (reset) { expanded.value = false; getGameLibrarySummary().then(data => { if (!disposed && id === sequence) summary.value = data }).catch(() => {}) }
  } catch { if (!disposed && id === sequence) error.value = true }
  finally { if (!disposed && id === sequence) loading.value = false }
}
const reload = () => load(true), loadMore = () => load(false)
function toggleAiMode() {
  if (busy.value) return
  clearTimeout(debounceTimer)
  const leavingAi = aiMode.value
  aiMode.value = !aiMode.value
  if (leavingAi) searchText.value = filters.keyword
  searchNotice.value = ''
}
function onKeywordInput() {
  clearTimeout(debounceTimer)
  searchNotice.value = ''
  if (!aiMode.value) debounceTimer = setTimeout(submitSearch, 300)
}
async function submitSearch() {
  clearTimeout(debounceTimer)
  if (aiLoading.value) return
  const query = searchText.value.trim()
  if (!aiMode.value || !query) {
    filters.keyword = query
    searchNotice.value = ''
    await reload()
    return
  }
  aiLoading.value = true
  try {
    const parsed = await parseGameSearch(query)
    if (disposed) return
    filters.keyword = parsed.keyword || ''
    if (parsed.source != null) filters.source = parsed.source
    if (parsed.status != null) filters.status = parsed.status
    if (parsed.sort != null) filters.sort = parsed.sort
    aiFallback.value = Boolean(parsed.fallback)
    searchNotice.value = t(parsed.fallback ? 'gameLibrary.aiFallback' : 'gameLibrary.aiApplied')
    await reload()
  } catch {
    if (!disposed) {
      filters.keyword = query
      aiFallback.value = true
      searchNotice.value = t('gameLibrary.aiFallback')
      await reload()
    }
  } finally { if (!disposed) aiLoading.value = false }
}
function clearSearch() {
  clearTimeout(debounceTimer)
  searchText.value = ''; searchNotice.value = ''
  Object.assign(filters, { keyword: '', source: '', status: '', sort: 'default' })
  reload()
}
onMounted(() => { resize(); addEventListener('resize', resize); reload() })
onBeforeUnmount(() => { disposed = true; sequence++; clearTimeout(debounceTimer); removeEventListener('resize', resize) })
</script>
<style scoped>
.game-library-page { padding-top: 40px; padding-bottom: 60px; max-width: 1280px; }
.library-steam-link { display:inline-block; color:#fff1cf; border-bottom:1px solid currentColor; text-decoration:none; padding-block:4px }
.library-surface { padding:clamp(14px,2vw,30px); border-radius:22px; border:1px solid var(--line); background:color-mix(in srgb,var(--surface) 90%,transparent) }
.library-stats { display: flex; flex-wrap: wrap; gap: 10px 22px; font-size: 12px; color: var(--muted); margin-bottom: 20px; }

.library-grid-heading { display: flex; justify-content: space-between; align-items: center; margin: 18px 0 14px; font-size: 12px; color: var(--muted); min-height: 32px; }
.library-poster-grid { display: grid; grid-template-columns: repeat(6,minmax(0,1fr)); gap: 12px; }
.library-more { display: flex; justify-content: center; margin-top: 25px; }
@media (max-width: 1099px) { .library-poster-grid { grid-template-columns: repeat(4,minmax(0,1fr)); } }
@media (max-width: 699px) { .library-poster-grid { grid-template-columns:repeat(2,minmax(0,1fr)) } }
/* ===== Search bar ===== */
.search-bar {
  margin-bottom: 1.5rem;
}
.search-inputs {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
/* Cir Search */
.cir-search {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  min-width: 200px;
  height: 44px;
  padding: 0 8px 0 16px;
  background: var(--color-bg, #fff);
  border: 1px solid var(--color-border, #e3e8ee);
  border-radius: 999px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
  transition: border-color 220ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 220ms cubic-bezier(0.22, 1, 0.36, 1);
}
.cir-search__icon {
  width: 16px;
  height: 16px;
  color: #5b6472;
  flex-shrink: 0;
}
.cir-search__field {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  font: inherit;
  font-size: 14px;
  color: var(--color-text, #0e1116);
}
.cir-search__field::placeholder {
  color: #8a93a3;
}
.cir-search__kbd {
  display: inline-flex;
  align-items: center;
  height: 26px;
  padding: 0 10px;
  background: #f3f6fa;
  border: 1px solid #eef2f6;
  border-radius: 999px;
  font-family: inherit;
  font-size: 11px;
  font-weight: 500;
  color: #5b6472;
  letter-spacing: 0.02em;
  flex-shrink: 0;
}
.cir-search:focus-within {
  border-color: var(--color-primary, #2e7def);
  box-shadow: 0 0 0 3px var(--color-primary-glow, rgba(46, 125, 239, 0.22));
}
.cir-search.ai-active {
  border-color: #3b82f6;
}
.cir-search.ai-active:focus-within {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(139, 92, 246, 0.15);
}
.ai-toggle {
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  color: var(--color-text-secondary);
  border-radius: 0;
  transition: all var(--transition-fast);
  display: flex;
  align-items: center;
  flex-shrink: 0;
}
.ai-toggle:hover {
  color: #3b82f6;
}
.ai-toggle.active {
  color: #3b82f6;
}

/* Articles AI Loader */
.articles-ai-loader {
  --color-one: #ffbf48;
  --color-two: #be4a1d;
  --color-three: #ffbf4780;
  --color-four: #bf4a1d80;
  --color-five: #ffbf4740;
  --time-animation: 2s;
  --size: 0.2;
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  transform: scale(var(--size));
  box-shadow:
    0 0 25px 0 var(--color-three),
    0 20px 50px 0 var(--color-four);
  animation: articles-colorize calc(var(--time-animation) * 3) ease-in-out infinite;
  flex-shrink: 0;
  pointer-events: none;
}
.articles-ai-loader::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  border-top: solid 1px var(--color-one);
  border-bottom: solid 1px var(--color-two);
  background: linear-gradient(180deg, var(--color-five), var(--color-four));
  box-shadow:
    inset 0 10px 10px 0 var(--color-three),
    inset 0 -10px 10px 0 var(--color-four);
}
.articles-ai-loader-box {
  width: 100px;
  height: 100px;
  background: linear-gradient(180deg, var(--color-one) 30%, var(--color-two) 70%);
  mask: url(#games-ai-clipping);
  -webkit-mask: url(#games-ai-clipping);
}
.articles-ai-loader svg { position: absolute; }
.articles-ai-loader svg #games-ai-clipping {
  filter: contrast(15);
  animation: articles-roundness calc(var(--time-animation) / 2) linear infinite;
}
.articles-ai-loader svg #games-ai-clipping polygon { filter: blur(7px); }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(1) { transform-origin: 75% 25%; transform: rotate(90deg); }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(2) { transform-origin: 50% 50%; animation: articles-rotation var(--time-animation) linear infinite reverse; }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(3) { transform-origin: 50% 60%; animation: articles-rotation var(--time-animation) linear infinite; animation-delay: calc(var(--time-animation) / -3); }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(4) { transform-origin: 40% 40%; animation: articles-rotation var(--time-animation) linear infinite reverse; }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(5) { transform-origin: 40% 40%; animation: articles-rotation var(--time-animation) linear infinite reverse; animation-delay: calc(var(--time-animation) / -2); }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(6) { transform-origin: 60% 40%; animation: articles-rotation var(--time-animation) linear infinite; }
.articles-ai-loader svg #games-ai-clipping polygon:nth-child(7) { transform-origin: 60% 40%; animation: articles-rotation var(--time-animation) linear infinite; animation-delay: calc(var(--time-animation) / -1.5); }
@keyframes articles-rotation { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
@keyframes articles-roundness { 0% { filter: contrast(15); } 20% { filter: contrast(3); } 40% { filter: contrast(3); } 60% { filter: contrast(15); } 100% { filter: contrast(15); } }
@keyframes articles-colorize { 0% { filter: hue-rotate(0deg); } 20% { filter: hue-rotate(-30deg); } 40% { filter: hue-rotate(-60deg); } 60% { filter: hue-rotate(-90deg); } 80% { filter: hue-rotate(-45deg); } 100% { filter: hue-rotate(0deg); } }

.ai-hint {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  font-size: 0.75rem;
  color: var(--color-text-secondary);
  margin-top: 0.5rem;
}
.search-btn {
  padding: 0.5rem 1.25rem;
  background: var(--color-primary);
  color: #fff;
  border: none;
  border-radius: var(--radius-sm);
  font-size: 0.875rem;
  cursor: pointer;
  transition: background var(--transition-fast);
}
.search-btn:hover:not(:disabled) { background: var(--color-primary-hover); }
.search-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.clear-btn {
  padding: 0.5rem 1rem;
  background: transparent;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  font-size: 0.875rem;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all var(--transition-fast);
}
.clear-btn:hover {
  border-color: var(--color-text-secondary);
  color: var(--color-text);
}
/* Filter toggle */
.filter-toggle {
  position: relative;
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  color: var(--color-text-secondary);
  transition: all var(--transition-fast);
  flex-shrink: 0;
}
.filter-toggle:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
.filter-toggle.active {
  border-color: var(--color-primary);
  color: var(--color-primary);
  background: var(--color-primary-glow, rgba(46, 125, 239, 0.08));
}
.filter-badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 16px;
  height: 16px;
  border-radius: 8px;
  background: var(--color-primary);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
}
/* Filter panel */
.filter-panel {
  display: flex;
  gap: 1rem;
  flex-wrap: wrap;
  margin-top: 0.75rem;
  padding: 1rem;
  background: var(--color-bg);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}
.filter-slide-enter-active,
.filter-slide-leave-active {
  transition: all 0.25s ease;
}
.filter-slide-enter-from,
.filter-slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
.filter-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.filter-label {
  font-size: 0.82rem;
  font-weight: 500;
  color: var(--color-text-secondary);
  white-space: nowrap;
  min-width: 56px;
}
.result-count {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  margin-top: 0.5rem;
}


:global(body.body-night .cir-search__icon) { color: #a0aec0; }
:global(body.body-night .cir-search__field) { color: #e0e0e0; }
:global(body.body-night .cir-search__field::placeholder) { color: #718096; }
:global(body.body-night .cir-search__kbd) {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.1);
  color: #a0aec0;
}
:global(body.body-night .cir-search) {
  border-color: rgba(255, 255, 255, 0.15);
  background: rgba(255, 255, 255, 0.05);
}
:global(body.body-night .cir-search:focus-within) {
  border-color: #5a9bff;
  box-shadow: 0 0 0 3px rgba(90, 155, 255, 0.15);
}
:global(body.body-night .cir-search.ai-active) {
  border-color: #60a5fa;
}
:global(body.body-night .cir-search.ai-active:focus-within) {
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px rgba(167, 139, 250, 0.2);
}

/* Filter night */
:global(body.body-night .filter-toggle) {
  border-color: rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.05);
  color: #a0aec0;
}
:global(body.body-night .filter-toggle:hover), :global(body.body-night .filter-toggle.active) {
  border-color: #5a9bff;
  color: #5a9bff;
  background: rgba(90, 155, 255, 0.1);
}
:global(body.body-night .filter-badge) { background: #5a9bff; }
:global(body.body-night .filter-panel) {
  background: rgba(15, 23, 42, 0.95);
  border-color: rgba(255, 255, 255, 0.08);
}
:global(body.body-night .filter-label) { color: #a0aec0; }

/* Buttons night */
:global(body.body-night .search-btn) { background: #2b78c8; }
:global(body.body-night .search-btn:hover:not(:disabled)) { background: #1e5eb6; }
:global(body.body-night .clear-btn) {
  border-color: rgba(255, 255, 255, 0.12);
  color: #a0aec0;
}
:global(body.body-night .clear-btn:hover) {
  border-color: #5a9bff;
  color: #e0e0e0;
}
/* Result / hint night */
:global(body.body-night .result-count) { color: #a0aec0; }
:global(body.body-night .ai-hint) { color: #a0aec0; }

.library-search { margin-bottom: 0; }
.search-inputs { align-items: center; }
.ai-toggle { width: 40px; height: 40px; justify-content: center; }
.library-sort { flex-shrink: 0; }
.mobile-clear, .search-short-label { display: none; }
.search-btn, .clear-btn { min-height: 44px; }
.filter-toggle { width: 44px; height: 44px; }
.ai-toggle:focus-visible, .filter-toggle:focus-visible, .search-btn:focus-visible, .clear-btn:focus-visible { outline: 2px solid var(--color-primary); outline-offset: 3px; }
@media (max-width: 768px) {
  .search-inputs { flex-wrap: nowrap; gap: 4px; }
  .cir-search { min-width: 0; flex: 1 1 0; gap: 4px; padding: 0 4px 0 10px; }
  .cir-search__icon { display: none; }
  .cir-search__field { font-size: 12px; }
  .ai-toggle { width: 28px; height: 40px; }
  .filter-toggle { width: 36px; }
  .desktop-clear, .search-label { display: none; }
  .mobile-clear, .search-short-label { display: inline-block; }
  .ai-hint:not(.search-notice-error) { display: none; }
  .library-sort :deep(.dropdown-trigger) { height: 44px; padding: 0 4px; gap: 2px; margin-bottom: 0; font-size: 12px; transition: background-color 160ms ease, border-color 160ms ease; }
  .library-sort :deep(.dropdown-arrow) { width: 8px; height: 8px; }
  .library-sort :deep(.dropdown-options) { min-width: 80px; left: auto; right: 0; }
  .library-sort :deep(.dropdown-item) { padding-inline: 8px; }
  .search-btn { min-width: 36px; flex-shrink: 0; padding: 0 6px; }
  .cir-search__kbd { display: none; }
  .search-btn, .clear-btn { font-size: 0.8rem; }
  .clear-btn { padding: 0.5rem 0.85rem; }
  .filter-panel { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); padding: 10px; gap: 8px; }
  .filter-row { min-width: 0; gap: 4px; }
  .filter-label { min-width: 0; flex-shrink: 0; font-size: 12px; }
  .filter-row :deep(.dropdown-menu) { flex: 1; min-width: 0; }
  .filter-row :deep(.dropdown-trigger) { height: 44px; margin-bottom: 0; padding: 0 6px; gap: 4px; font-size: 12px; transition: background-color 160ms ease, border-color 160ms ease; }
  .filter-row :deep(.dropdown-label) { min-width: 0; overflow: hidden; text-overflow: ellipsis; }
  .filter-row :deep(.dropdown-arrow) { width: 8px; height: 8px; flex-shrink: 0; }
  .filter-row :deep(.dropdown-options) { min-width: 112px; left: auto; right: 0; }
  .mobile-clear { grid-column: 1 / -1; justify-self: end; }
}
@media (max-width: 360px) {
  .search-inputs { gap: 3px; }
  .cir-search { padding: 0 3px 0 8px; gap: 3px; }
  .ai-toggle { width: 24px; }
  .filter-toggle { width: 32px; }
  .search-btn { min-width: 32px; padding: 0 3px; font-size: 12px; }
  .library-sort :deep(.dropdown-trigger) { padding-inline: 3px; gap: 1px; }
  .library-sort :deep(.dropdown-arrow) { width: 6px; }
}
@media (prefers-reduced-motion: reduce) {
  .articles-ai-loader, .articles-ai-loader svg #games-ai-clipping, .articles-ai-loader svg #games-ai-clipping polygon { animation: none; }
  .filter-slide-enter-active, .filter-slide-leave-active { transition: none; }
}
</style>
