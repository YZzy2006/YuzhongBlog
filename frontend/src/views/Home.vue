<template>
  <div class="home gallery-home">
    <GalleryHero :total="articleCount" @browse="browse">
      <button v-if="topNotice" type="button" class="bulletin" :data-level="topNotice.level" @click="showNotice(topNotice)">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path v-if="topNotice.displayStyle === 'alert'" d="M12 7v6m0 4h.01M12 2a10 10 0 1 0 .01 0Z"/>
          <path v-else d="M3 9h5l10-5v15L8 14H3ZM8 9v5m-3 0 2 6h3l-2-6m13-5v5"/>
        </svg>
        <span>{{ noticeTitle(topNotice) }}</span><b>›</b>
      </button>
    </GalleryHero>

    <!-- Main + Sidebar -->
    <div class="content-grid" ref="feed">
      <!-- Left: Articles -->
      <div class="main-col">
        <div class="feed-tools">
          <h2>
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3 21 13-13M6 18c-1-5 0-9 4-12C14 3 18 3 22 2l-3 8-5 1 3 1q-3 5-11 6Z"/></svg>
            {{ $t('home.journal') }}
          </h2>
          <div class="feed-tabs" :class="articleSort">
            <button v-for="tab in ['latest', 'popular', 'featured']" :key="tab"
              :aria-pressed="articleSort === tab" @click="articleSort = tab">{{ $t('home.' + tab) }}</button>
          </div>
          <button v-if="aiEnabled" class="assistant-toggle" :aria-label="$t('home.aiAssistant')" :aria-expanded="showAssistant" @click="toggleAssistant">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="m10 4 2.4 6.6L19 13l-6.6 2.4L10 22l-2.4-6.6L1 13l6.6-2.4ZM19 1v7m-3.5-3.5h7"/>
            </svg>
            <span>{{ $t('home.aiAssistant') }}</span>
          </button>
          <button class="feed-view" type="button" :title="nextView" :aria-label="nextView" @click="toggleFeedView">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true">
              <path v-if="compact" d="M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z"/>
              <path v-else d="M3 5h1m4 0h13M3 12h1m4 0h13M3 19h1m4 0h13"/>
            </svg>
          </button>
          <router-link to="/articles">{{ $t('home.viewAll') }} &rarr;</router-link>
        </div>
        <!-- AI Search -->
        <section v-if="aiEnabled && showAssistant" class="ai-search-section" :class="ready ? 'fade-in-up fade-in-up-delay-2' : ''">
          <div class="ai-search-header">
            <div class="ai-header-left">
              <div class="ai-loader">
                <svg width="50" height="50" viewBox="0 0 100 100">
                  <defs>
                    <mask id="ai-clipping">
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
                <div class="ai-loader-box"></div>
              </div>
              <span>{{ $t('home.aiAssistant') }}</span>
            </div>
            <div class="ai-mode-toggle">
              <button class="ai-mode-btn" :class="{ active: aiMode === 'chat' }" @click="switchAiMode('chat')">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
                {{ $t('home.chat') }}
              </button>
              <button class="ai-mode-btn" :class="{ active: aiMode === 'search' }" @click="switchAiMode('search')">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/></svg>
                {{ $t('home.searchMode') }}
              </button>
            </div>
          </div>
          <div class="ask-ai-wrapper">
            <div class="ai-input-container">
              <span class="underline-effect"></span>
              <span class="ripple-circle"></span>
              <span class="bg-fade"></span>
              <span class="floating-dots">
                <span></span><span></span><span></span><span></span>
              </span>
              <input v-model="aiQuery" @keyup.enter="handleAiSubmit"
                :placeholder="aiMode === 'search' ? $t('home.searchArticles') : (aiLoading ? $t('home.thinking') : $t('home.askAi'))"
                :disabled="aiLoading || searchLoading" class="ai-input" type="text" />
              <span class="icon-container" @click="handleAiSubmit">
                <div v-if="aiLoading || searchLoading" class="ai-loading-bars">
                  <span></span><span></span><span></span><span></span><span></span>
                </div>
                <svg v-else viewBox="0 0 24 24" height="24" width="24" xmlns="http://www.w3.org/2000/svg" class="ai-icon-svg">
                  <path color="currentColor" d="M7.94 3.078h8.11c1.37 0 2.47 0 3.34.12c.9.12 1.66.38 2.26.98s.86 1.36.98 2.26c.12.87.12 1.97.12 3.34v2.05c0 .41-.34.75-.75.75s-.75-.34-.75-.75v-2c0-1.43 0-2.44-.1-3.19c-.1-.73-.28-1.12-.56-1.4s-.66-.46-1.4-.56c-.76-.1-1.76-.1-3.19-.1H8c-1.43 0-2.44 0-3.19.1c-.73.1-1.12.28-1.4.56s-.46.67-.56 1.4c-.1.76-.1 1.76-.1 3.19s0 2.44.1 3.19c.1.73.28 1.12.56 1.4s.66.46 1.4.56c.76.1 1.76.1 3.19.1h3c.41 0 .75.34.75.75s-.34.75-.75.75H7.95c-1.37 0-2.47 0-3.34-.12c-.9-.12-1.66-.38-2.26-.98s-.86-1.36-.98-2.26c-.12-.87-.12-1.97-.12-3.34v-.11c0-1.37 0-2.47.12-3.34c.12-.9.38-1.66.98-2.26s1.36-.86 2.26-.98c.87-.12 1.97-.12 3.34-.12zm8.76 10.88l-.04.09a4.34 4.34 0 0 1-2.45 2.45l-.09.04c-1.17.46-1.17 2.12 0 2.58l.09.04c1.12.44 2.01 1.33 2.45 2.45l.04.09c.46 1.17 2.12 1.17 2.58 0l.04-.09a4.34 4.34 0 0 1 2.45-2.45l.09-.04c1.17-.46 1.17-2.12 0-2.58l-.09-.04a4.34 4.34 0 0 1-2.45-2.45l-.04-.09c-.46-1.17-2.12-1.17-2.58 0m1.29.81a5.83 5.83 0 0 0 3.06 3.06a5.83 5.83 0 0 0-3.06 3.06a5.83 5.83 0 0 0-3.06-3.06a5.83 5.83 0 0 0 3.06-3.06M6.74 8.828c0-.41-.34-.75-.75-.75s-.75.34-.75.75v2c0 .41.34.75.75.75s.75-.34.75-.75zm8.25-1.75c.41 0 .75.34.75.75v4c0 .41-.34.75-.75.75s-.75-.34-.75-.75v-4c0-.41.34-.75.75-.75m-2.25 2.25c0-.41-.34-.75-.75-.75s-.75.34-.75.75v1c0 .41.34.75.75.75s.75-.34.75-.75zm5.25-.75c.41 0 .75.34.75.75v1c0 .41-.34.75-.75.75s-.75-.34-.75-.75v-1c0-.41.34-.75.75-.75m-8.25-.75c0-.41-.34-.75-.75-.75s-.75.34-.75.75v4c0 .41.34.75.75.75s.75-.34.75-.75z" fill-rule="evenodd" fill="currentColor"></path>
                </svg>
              </span>
            </div>
          </div>

          <!-- Intent Navigation Cards -->
          <div v-if="aiNavIntents.length" class="ai-nav-cards">
            <router-link v-for="nav in aiNavIntents" :key="nav.to" :to="nav.to" class="ai-nav-card">
              <span class="ai-nav-icon">{{ nav.icon }}</span>
              <span class="ai-nav-label">{{ nav.label }}</span>
              <svg class="ai-nav-arrow" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14M12 5l7 7-7 7"/></svg>
            </router-link>
          </div>

          <!-- Chat Thinking -->
          <div v-if="aiMode === 'chat' && aiThinking" class="ai-thinking">
            <div class="ai-thinking-header" @click="thinkingExpanded = !thinkingExpanded">
              <span class="thinking-icon">&#129504;</span>
              <span class="thinking-label">{{ $t('home.thinkingProcess') }}</span>
              <span class="thinking-pulse"></span>
              <span class="thinking-toggle">{{ thinkingExpanded ? $t('home.collapse') : $t('home.expand') }}</span>
            </div>
            <Transition name="thinking-slide">
              <div v-show="thinkingExpanded" class="ai-thinking-content">
                <MdPreview :modelValue="aiThinking" previewTheme="github" :codeFoldable="false" />
              </div>
            </Transition>
          </div>

          <!-- Chat Response -->
          <div v-if="aiMode === 'chat' && aiResponse" class="ai-response">
            <div class="ai-response-header">
              <svg class="ai-response-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2a4 4 0 0 1 4 4v1a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V6a4 4 0 0 1 4-4z"/><path d="M10 10v4"/><path d="M14 10v4"/><path d="M8 18h8"/><path d="M7 22h10"/><path d="M9 14h6v4H9z"/></svg>
              <span>{{ $t('home.aiAnswer') }}</span>
            </div>
            <div class="ai-response-body">
              <MdPreview :modelValue="aiResponse" previewTheme="github" :codeFoldable="false" />
            </div>
          </div>

          <div v-if="aiError" class="ai-error">
            <svg class="ai-error-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M12 8v4"/><path d="M12 16h.01"/></svg>
            <span>{{ aiError }}</span>
          </div>
        </section>

        <section class="section journal-stream" ref="stream" tabindex="0" :aria-label="$t('home.journal')"
          :aria-busy="loading || appending">
          <!-- Search Tab Content -->
          <div v-if="articleSort === 'search'" class="article-list">
            <div v-if="!searchResults.length" class="search-empty-state">
              <svg class="search-empty-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
              </svg>
              <template v-if="aiError">
                <p class="search-empty-text">{{ aiError }}</p>
                <p class="search-empty-hint">{{ $t('home.searchEmptyHint') }}</p>
              </template>
              <template v-else>
                <p class="search-empty-text">{{ $t('home.searchEmptyText') }}</p>
                <p class="search-empty-hint">{{ $t('home.searchEmptyHint') }}</p>
              </template>
            </div>
            <template v-else>
              <div class="search-results-header">
                <span>{{ $t('home.foundArticles', { count: searchResults.length }) }}</span>
                <button class="search-clear-btn" @click="clearSearchResults">{{ $t('home.clearResults') }}</button>
              </div>
              <div class="gallery-entries" :class="{ compact }">
                <HomeEntry v-for="article in searchResults" :key="article.id" :article="article" :preset="presets.get(article.id)" :compact="compact"
                  :title="articleTitle(article)" :summary="stripMarkdown(articleSummary(article))" />
              </div>
            </template>
          </div>

          <!-- Normal Tabs Content (latest/popular/featured) -->
          <template v-else>
            <!-- Skeleton loading -->
            <div v-if="loading" class="gallery-entries" :class="{ compact }" aria-busy="true">
              <div v-for="n in 4" :key="n" class="skeleton" :style="{ height: compact ? '54px' : '176px' }"></div>
            </div>
            <ResourceError v-else-if="articleError" :message="$t('home.loadError')" @retry="loadHomeArticles()" />
            <div v-else class="gallery-entries" :class="{ compact }">
              <HomeEntry v-for="article in articles" :key="article.id" :article="article" :preset="presets.get(article.id)" :compact="compact"
                :title="articleTitle(article)" :summary="stripMarkdown(articleSummary(article))" />
              <p v-if="!articles.length" class="empty">{{ $t('home.noArticles') }}</p>
            </div>
            <div class="stream-tail" v-if="!articleError && articles.length">
              <button v-if="moreFailed" @click="loadHomeArticles(true)">{{ $t('home.moreRetry') }}</button>
              <button v-else-if="hasMore" :key="nextPage" ref="more" :disabled="appending" @click="loadHomeArticles(true)">
                {{ appending ? $t('article.loading') : $t('home.readMorePosts') }} ↓
              </button>
              <button v-else-if="articles.length > 4" @click="rewind">{{ $t('home.firstPost') }} ↑</button>
            </div>
          </template>
        </section>
      </div>

      <!-- Right: Sidebar -->
      <aside class="sidebar-col">
        <ShowcaseDeck />
        <RecordCard />
        <WeatherCard @weather="weatherCode = $event" />
        <FocusDesk :code="weatherCode" />
      </aside>
    </div>
    <!-- Notice Detail Modal -->
    <Teleport to="body">
      <Transition name="modal">
        <div v-if="noticeDetail" class="notice-modal-mask" @mousedown.self="onNoticeMaskMouseDown" @keydown.esc="noticeDetail = null" tabindex="0" ref="modalRef">
          <div class="notice-modal" role="dialog" aria-modal="true">
            <button class="notice-modal-close" @click="noticeDetail = null">&times;</button>
            <div class="notice-modal-header">
              <div class="notice-modal-icon" :class="noticeDetail.type">
                {{ noticeDetail.type === 'feature' ? '&#10024;' : noticeDetail.type === 'update' ? '&#128640;' : '&#128161;' }}
              </div>
              <div class="notice-modal-title-wrap">
                <h3 class="notice-modal-title">{{ noticeTitle(noticeDetail) }}</h3>
                <p class="notice-modal-subtitle">
                  <span class="notice-modal-tag" :class="noticeDetail.type">{{ noticeTag(noticeDetail) }}</span>
                  <span v-if="noticeDetail.createdAt" class="notice-modal-date">{{ relativeDate(noticeDetail.createdAt) }}</span>
                </p>
              </div>
            </div>
            <div class="notice-modal-body">
              <p>{{ noticeContent(noticeDetail) }}</p>
            </div>
            <div class="notice-modal-footer">
              <router-link to="/announcements" @click="noticeDetail = null">{{ $t('home.noticeViewAll') }}</router-link>
              <button class="notice-modal-btn" @click="noticeDetail = null">{{ $t('home.noticeClose') }}</button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>


  </div>
</template>

<script setup>
import { ref, shallowRef, computed, onActivated, onDeactivated, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import request from '../utils/request'
import { cachedFetch } from '../utils/cache'
import { checkAiStatus, aiChatStream, smartSearch } from '../utils/ai'
import { useRouter } from 'vue-router'
import { relativeDate } from '../utils/date'
import { stripMarkdown } from '../utils/stripMarkdown'

import MdPreview from '../components/LazyPreview'
import { gsap } from 'gsap'
import { Flip } from 'gsap/Flip'
import FocusDesk from '../components/FocusDesk.vue'
import WeatherCard from '../components/WeatherCard.vue'
import ShowcaseDeck from '../components/ShowcaseDeck.vue'
import RecordCard from '../components/RecordCard.vue'
import GalleryHero from '../components/GalleryHero.vue'
import { createCoverPicker } from '../utils/articleCovers'
import HomeEntry from '../components/HomeEntry.vue'
import ResourceError from '../components/ResourceError.vue'

const { t, locale } = useI18n()
const weatherCode = ref(null)

const compact = ref(localStorage.getItem('home_feed') === 'list')
const nextView = computed(() => t(compact.value ? 'archive.cardMode' : 'archive.listMode'))
gsap.registerPlugin(Flip)
const feed = ref(null)
const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
function browse() {
  feed.value?.scrollIntoView({ behavior: reduceMotion.matches ? 'instant' : 'smooth' })
}
let flip
onBeforeUnmount(() => flip?.kill())
async function toggleFeedView() {
  flip?.progress(1)
  const cards = [...feed.value.querySelectorAll('.entry')]
  const state = !reduceMotion.matches && cards.length && Flip.getState(cards)
  compact.value = !compact.value
  localStorage.setItem('home_feed', compact.value ? 'list' : 'cards')
  await nextTick()
  if (state && feed.value) {
    flip = Flip.from(state, { duration: .55, stagger: { amount: .09 }, ease: 'power3.inOut' })
  }
}

const showAssistant = ref(false)
function toggleAssistant() {
  showAssistant.value = !showAssistant.value
  if (!showAssistant.value && articleSort.value === 'search') articleSort.value = 'latest'
}

const articles = ref([])
const articleError = ref(false)
const stream = ref(null)
const more = ref(null)
const appending = ref(false)
const moreFailed = ref(false)
const hasMore = ref(false)
const nextPage = ref(0)
const articleCount = ref(0)
const ready = ref(false)
const loading = ref(true)

// Article sort tabs
const articleSort = ref('latest')

// watch sort change -> reload (skip initial fire, onMounted handles it)
watch(articleSort, (val) => {
  if (!ready.value) return
  homeLoadRequestId++
  stream.value?.scrollTo({ top: 0, behavior: 'instant' })
  if (val === 'search') {
    loading.value = appending.value = false
    showAssistant.value = true
    // Switch AI to search mode when search tab is selected
    aiMode.value = 'search'
    aiResponse.value = ''
    aiThinking.value = ''
    aiError.value = ''
    aiNavIntents.value = []
    return
  }
  // Switch AI back to chat mode when leaving search tab
  if (aiMode.value === 'search') {
    aiMode.value = 'chat'
  }
  loadHomeArticles()
})

let homeLoadRequestId = 0
let sentinel
function observeMore() {
  sentinel?.disconnect()
  if (!more.value || !stream.value || !stream.value.isConnected || !window.IntersectionObserver) return
  const target = more.value
  sentinel = new IntersectionObserver(([entry]) => {
    if (entry.isIntersecting && target === more.value && target.isConnected) loadHomeArticles(true)
  }, { root: stream.value, rootMargin: '0px 0px 160px' })
  sentinel.observe(target)
}
watch(more, observeMore, { flush: 'post' })
onActivated(observeMore)
onDeactivated(() => sentinel?.disconnect())
onBeforeUnmount(() => { homeLoadRequestId++; sentinel?.disconnect() })

function rewind() {
  const behavior = reduceMotion.matches ? 'instant' : 'smooth'
  stream.value?.scrollTo({ top: 0, behavior })
  browse()
}

async function loadHomeArticles(append = false) {
  if (articleSort.value === 'search' || (append && (loading.value || appending.value || !hasMore.value))) return
  const id = ++homeLoadRequestId
  const sort = articleSort.value === 'latest' ? 'recent' : articleSort.value
  const page = append ? nextPage.value : 0
  moreFailed.value = articleError.value = false
  loading.value = !append
  appending.value = append
  if (!append) {
    articles.value = []
    hasMore.value = false
  }
  try {
    const data = await request.get(`/api/articles?page=${page}&size=6&sort=${sort}`)
    // Random reading still needs the total if the visitor opened Featured mid-load.
    if (sort !== 'featured' && (id === homeLoadRequestId || !articleCount.value)) {
      articleCount.value = data.totalElements || 0
    }
    if (id !== homeLoadRequestId) return
    // A new publication can move a row to the next page while someone is reading.
    const seen = new Set(articles.value.map(a => a.id))
    const rows = data.content || []
    articles.value.push(...rows.filter(a => !seen.has(a.id)))
    nextPage.value = page + 1
    hasMore.value = rows.length > 0 && nextPage.value < data.totalPages
  } catch {
    if (id !== homeLoadRequestId) return
    if (append) moreFailed.value = true
    else articleError.value = true
  } finally {
    if (id === homeLoadRequestId) loading.value = appending.value = false
  }
}

// Announcements
const notices = ref([])
const topNotice = computed(() => notices.value?.[0] || null)
const isEn = computed(() => locale.value === 'en-US')
function noticeTitle(n) { return n && isEn.value && n.titleEn ? n.titleEn : (n?.title || '') }
function noticeContent(n) { return n && isEn.value && n.contentEn ? n.contentEn : (n?.content || '') }
function noticeTag(n) { return n && isEn.value && n.tagEn ? n.tagEn : (n?.tag || '') }
function articleTitle(a) { return a && isEn.value && a.titleEn ? a.titleEn : (a?.title || '') }
function articleSummary(a) { return a && isEn.value && a.summaryEn ? a.summaryEn : (a?.summary || '') }

// AI state
const aiEnabled = ref(false)
const aiQuery = ref('')
const aiResponse = ref('')
const aiThinking = ref('')
const thinkingExpanded = ref(false)
const aiError = ref('')
const aiLoading = ref(false)
const aiMode = ref('chat') // 'chat' | 'search'
const aiNavIntents = ref([])
const searchResults = ref([])
const pickCovers = shallowRef(createCoverPicker())
// The home route is cached. Draw again on a new visit, keeping the same set while browsing.
onActivated(() => { pickCovers.value = createCoverPicker() })
const presets = computed(() => pickCovers.value(articleSort.value === 'search' ? searchResults.value : articles.value))
const searchLoading = ref(false)
const router = useRouter()

onMounted(async () => {
  // Trigger animations after mount
  ready.value = true
  loadHomeArticles()

  const [announcementRes, aiStatusRes] = await Promise.allSettled([
    cachedFetch('home:announcements', () => request.get('/api/announcements'), 120000),
    checkAiStatus(),
  ])
  if (announcementRes.status === 'fulfilled') {
    notices.value = announcementRes.value || []
  }
  if (aiStatusRes.status === 'fulfilled') {
    aiEnabled.value = aiStatusRes.value?.configured === true
  }
})

let abortAi = null

onBeforeUnmount(() => {
  if (abortAi) {
    abortAi()
    abortAi = null
  }
})

// Intent detection
const intentPatterns = computed(() => [
  { to: '/articles', icon: '📖', label: t('home.viewArticlesLabel'), keywords: ['文章', '博客', '笔记', '帖子', '阅读', 'article', 'blog', 'post', 'read'] },
  { to: '/projects', icon: '💻', label: t('home.viewProjectsLabel'), keywords: ['作品集', '项目', '作品', 'demo', 'portfolio', 'project'] },
  { to: '/archive', icon: '🔍', label: t('home.archiveLabel'), keywords: ['归档', '存档', '历史', '时间线', 'archive', 'timeline', 'history'] },
  { to: '/about', icon: '💡', label: t('home.aboutLabel'), keywords: ['关于', '联系', '博主', '联系方式', '站长', '介绍', 'about', 'contact', 'author'] }
])

function detectIntent(query) {
  const q = query.toLowerCase()
  const matched = []
  for (const p of intentPatterns.value) {
    if (p.keywords.some(kw => q.includes(kw))) {
      matched.push({ to: p.to, icon: p.icon, label: p.label })
    }
  }
  return matched
}

function switchAiMode(mode) {
  aiMode.value = mode
  aiResponse.value = ''
  aiThinking.value = ''
  aiError.value = ''
  aiNavIntents.value = []
  if (mode === 'search') {
    articleSort.value = 'search'
  } else if (articleSort.value === 'search') {
    articleSort.value = 'latest'
  }
}

function handleAiSubmit() {
  if (!aiQuery.value.trim()) return
  if (aiMode.value === 'search') {
    handleArticleSearch()
  } else {
    handleAiChat()
  }
}

async function handleAiChat() {
  if (!aiQuery.value.trim() || aiLoading.value) return

  // Detect intent before sending to AI
  const intents = detectIntent(aiQuery.value)
  if (intents.length) {
    aiNavIntents.value = intents
  } else {
    aiNavIntents.value = []
  }

  aiLoading.value = true
  aiResponse.value = ''
  aiThinking.value = ''
  thinkingExpanded.value = false
  aiError.value = ''
  searchResults.value = []
  abortAi = aiChatStream(aiQuery.value, {
    onThinking(content) {
      aiThinking.value += content
      thinkingExpanded.value = true
    },
    onChunk(content) {
      aiResponse.value += content
    },
    onDone() {
      aiLoading.value = false
    },
    onError(e) {
      aiError.value = e.message || t('home.aiServiceUnavailable')
      aiLoading.value = false
    }
  })
}

async function handleArticleSearch() {
  if (!aiQuery.value.trim() || searchLoading.value) return
  searchLoading.value = true
  aiError.value = ''
  aiResponse.value = ''
  aiThinking.value = ''
  aiNavIntents.value = []
  // Auto-switch to search tab
  articleSort.value = 'search'
  try {
    const data = await smartSearch(aiQuery.value)
    searchResults.value = data?.content || []
    if (!searchResults.value.length) {
      aiError.value = t('home.noRelatedArticles')
    }
  } catch (e) {
    aiError.value = e.message || t('home.searchFailed')
  } finally {
    searchLoading.value = false
  }
}

function clearSearchResults() {
  searchResults.value = []
  aiError.value = ''
}

// Notice detail
const noticeDetail = ref(null)
const modalRef = ref(null)
function showNotice(n) {
  noticeDetail.value = n
}
function onNoticeMaskMouseDown(e) {
  if (e.button === 0 && !e.ctrlKey && !e.metaKey && !e.shiftKey && !e.altKey) {
    noticeDetail.value = null
  }
}
watch(noticeDetail, (val) => {
  if (val) nextTick(() => modalRef.value?.focus())
})
</script>

<style scoped>
/* Notice Modal */
.notice-modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(4px);
}
.modal-enter-active { transition: all 0.25s ease-out; }
.modal-leave-active { transition: all 0.2s ease-in; }
.modal-enter-from { opacity: 0; }
.modal-leave-to { opacity: 0; }
.modal-enter-from .notice-modal { transform: translateY(20px) scale(0.96); opacity: 0; }
.modal-leave-to .notice-modal { transform: translateY(10px) scale(0.98); opacity: 0; }
.notice-modal {
  background: #fff;
  border-radius: 16px;
  width: 90%;
  max-width: 460px;
  box-shadow: 0 24px 48px rgba(0, 0, 0, 0.12);
  overflow: hidden;
  position: relative;
  transition: all 0.25s ease-out;
}
/* Notice Modal - TicketingSystem style */
.notice-modal {
  background: #fff;
  border-radius: 16px;
  width: 90%;
  max-width: 620px;
  box-shadow: 0 24px 48px rgba(0, 0, 0, 0.12);
  overflow: hidden;
  position: relative;
  transition: all 0.25s ease-out;
}
.notice-modal-close {
  position: absolute;
  top: 18px;
  right: 16px;
  width: 32px;
  height: 32px;
  border: none;
  background: rgba(0, 0, 0, 0.04);
  border-radius: 8px;
  font-size: 1.2rem;
  color: #94a3b8;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  line-height: 1;
  z-index: 1;
}
.notice-modal-close:hover {
  background: rgba(0, 0, 0, 0.08);
  color: #334155;
}
.notice-modal-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px 28px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-bottom: 1px solid #e2e8f0;
}
.notice-modal-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.4rem;
  flex-shrink: 0;
}
.notice-modal-icon.info { background: #e0f2fe; }
.notice-modal-icon.feature { background: #ecfdf5; }
.notice-modal-icon.update { background: #fef3c7; }
.notice-modal-title-wrap {
  flex: 1;
  min-width: 0;
}
.notice-modal-title {
  font-size: 1.25rem;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 4px;
  line-height: 1.4;
  padding-right: 2rem;
}
.notice-modal-subtitle {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 0.8rem;
  color: #94a3b8;
}
.notice-modal-tag {
  font-size: 0.75rem;
  padding: 0.12rem 0.5rem;
  border-radius: 4px;
  font-weight: 600;
  letter-spacing: 0.02em;
}
.notice-modal-tag.info { background: #e0f2fe; color: #0369a1; }
.notice-modal-tag.feature { background: #ecfdf5; color: #047857; }
.notice-modal-tag.update { background: #fef3c7; color: #b45309; }
.notice-modal-date {
  font-size: 0.75rem;
  color: #94a3b8;
}
.notice-modal-body {
  padding: 28px;
  max-height: 60vh;
  overflow-y: auto;
}
.notice-modal-body p {
  font-size: 0.9rem;
  color: #475569;
  line-height: 1.85;
  margin: 0;
}
.notice-modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 28px;
  border-top: 1px solid #e2e8f0;
  background: #f8fafc;
}
.notice-modal-btn {
  padding: 0.5rem 1.5rem;
  background: var(--color-primary);
  color: #fff;
  border: none;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}
.notice-modal-btn:hover {
  background: var(--color-primary-hover);
  box-shadow: 0 2px 8px rgba(30, 94, 182, 0.25);
}

/* Content Grid */
.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 246px;
  gap: 24px;
  align-items: start;
}

/* AI Search - Purple gradient style */
.ai-search-section {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.04), rgba(139, 92, 246, 0.04));
  border: 1px solid rgba(59, 130, 246, 0.15);
  border-radius: var(--radius-lg);
  padding: 1.25rem 1.5rem;
  margin-bottom: 1.25rem;
}
.ai-search-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 0.9rem;
  font-weight: 600;
  margin-bottom: 0.75rem;
  color: #3b82f6;
}
.ai-header-left {
  display: flex;
  align-items: center;
  gap: 0.4rem;
}
.ai-mode-toggle {
  display: flex;
  gap: 2px;
  background: rgba(59, 130, 246, 0.08);
  border-radius: 8px;
  padding: 2px;
}
.ai-mode-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 12px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #3b82f6;
  font-size: 0.78rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
}
.ai-mode-btn:hover {
  background: rgba(59, 130, 246, 0.12);
}
.ai-mode-btn.active {
  background: #fff;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
  color: #2563eb;
}
/* Nav Cards */
.ai-nav-cards {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  flex-wrap: wrap;
}
.ai-nav-card {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  background: rgba(59, 130, 246, 0.06);
  border: 1px solid rgba(59, 130, 246, 0.15);
  border-radius: 8px;
  text-decoration: none;
  color: #2563eb;
  font-size: 0.82rem;
  font-weight: 500;
  transition: all 0.2s;
}
.ai-nav-card:hover {
  background: rgba(59, 130, 246, 0.12);
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateY(-1px);
}
.ai-nav-icon { font-size: 1rem; }
.ai-nav-arrow {
  opacity: 0.5;
  transition: transform 0.2s;
}
.ai-nav-card:hover .ai-nav-arrow {
  transform: translateX(2px);
  opacity: 0.8;
}
/* AI Loader Icon */
.ai-loader {
  --color-one: #ffbf48;
  --color-two: #be4a1d;
  --color-three: #ffbf4780;
  --color-four: #bf4a1d80;
  --color-five: #ffbf4740;
  --time-animation: 2s;
  --size: 0.2;
  position: relative;
  width: 50px;
  height: 50px;
  border-radius: 50%;
  transform: scale(var(--size));
  box-shadow:
    0 0 25px 0 var(--color-three),
    0 20px 50px 0 var(--color-four);
  animation: ai-colorize calc(var(--time-animation) * 3) ease-in-out infinite;
  flex-shrink: 0;
}
.ai-loader::before {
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
.ai-loader-box {
  width: 100px;
  height: 100px;
  background: linear-gradient(180deg, var(--color-one) 30%, var(--color-two) 70%);
  mask: url(#ai-clipping);
  -webkit-mask: url(#ai-clipping);
}
.ai-loader svg {
  position: absolute;
}
.ai-loader svg #ai-clipping {
  filter: contrast(15);
  animation: ai-roundness calc(var(--time-animation) / 2) linear infinite;
}
.ai-loader svg #ai-clipping polygon {
  filter: blur(7px);
}
.ai-loader svg #ai-clipping polygon:nth-child(1) {
  transform-origin: 75% 25%;
  transform: rotate(90deg);
}
.ai-loader svg #ai-clipping polygon:nth-child(2) {
  transform-origin: 50% 50%;
  animation: ai-rotation var(--time-animation) linear infinite reverse;
}
.ai-loader svg #ai-clipping polygon:nth-child(3) {
  transform-origin: 50% 60%;
  animation: ai-rotation var(--time-animation) linear infinite;
  animation-delay: calc(var(--time-animation) / -3);
}
.ai-loader svg #ai-clipping polygon:nth-child(4) {
  transform-origin: 40% 40%;
  animation: ai-rotation var(--time-animation) linear infinite reverse;
}
.ai-loader svg #ai-clipping polygon:nth-child(5) {
  transform-origin: 40% 40%;
  animation: ai-rotation var(--time-animation) linear infinite reverse;
  animation-delay: calc(var(--time-animation) / -2);
}
.ai-loader svg #ai-clipping polygon:nth-child(6) {
  transform-origin: 60% 40%;
  animation: ai-rotation var(--time-animation) linear infinite;
}
.ai-loader svg #ai-clipping polygon:nth-child(7) {
  transform-origin: 60% 40%;
  animation: ai-rotation var(--time-animation) linear infinite;
  animation-delay: calc(var(--time-animation) / -1.5);
}
@keyframes ai-rotation {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
@keyframes ai-roundness {
  0% { filter: contrast(15); }
  20% { filter: contrast(3); }
  40% { filter: contrast(3); }
  60% { filter: contrast(15); }
  100% { filter: contrast(15); }
}
@keyframes ai-colorize {
  0% { filter: hue-rotate(0deg); }
  20% { filter: hue-rotate(-30deg); }
  40% { filter: hue-rotate(-60deg); }
  60% { filter: hue-rotate(-90deg); }
  80% { filter: hue-rotate(-45deg); }
  100% { filter: hue-rotate(0deg); }
}
/* Ask AI Input */
.ask-ai-wrapper {
  width: 100%;
  position: relative;
}
.ask-ai-wrapper .ai-input-container {
  position: relative;
  display: flex;
  align-items: center;
  background: #fff;
  border: 2px solid #d0d5dd;
  border-radius: 12px;
  padding: 10px 14px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: all 0.5s cubic-bezier(0.65, 0, 0.35, 1);
  overflow: hidden;
}
.ask-ai-wrapper .ai-input {
  flex-grow: 1;
  background: transparent;
  border: none;
  outline: none;
  font-family: inherit;
  font-size: 0.9rem;
  color: #333;
  padding: 6px 10px;
  width: 100%;
  position: relative;
  z-index: 2;
  transition: color 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.ask-ai-wrapper .ai-input::placeholder {
  color: #999;
  font-style: normal;
}
.ask-ai-wrapper .ai-input:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}
.ask-ai-wrapper .icon-container {
  position: relative;
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  transition: all 0.5s cubic-bezier(0.7, -0.5, 0.3, 1.5);
  cursor: pointer;
  z-index: 2;
}
.ask-ai-wrapper .ai-icon-svg path {
  fill: #4a4a4a;
  transform-origin: center;
  transition: all 0.5s cubic-bezier(0.4, 0, 0.2, 1);
}
.ask-ai-wrapper .underline-effect {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 0;
  height: 2px;
  background: var(--color-primary);
  transition: all 0.6s cubic-bezier(0.25, 0.8, 0.25, 1);
  z-index: 1;
}
.ask-ai-wrapper .ripple-circle {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  background: rgba(9, 105, 218, 0.08);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  transition: all 0.7s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 0;
}
.ask-ai-wrapper .floating-dots {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 1;
}
.ask-ai-wrapper .floating-dots span {
  position: absolute;
  width: 3px;
  height: 3px;
  background: var(--color-primary);
  border-radius: 50%;
  opacity: 0;
  transition: opacity 0.3s ease, transform 0.6s cubic-bezier(0.7, -0.5, 0.3, 1.5);
}
.ask-ai-wrapper .bg-fade {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(9, 105, 218, 0.03), rgba(9, 105, 218, 0.06));
  opacity: 0;
  transition: all 0.5s cubic-bezier(0.25, 0.8, 0.25, 1);
  z-index: 0;
}
/* Hover & Focus states */
.ask-ai-wrapper .ai-input-container:hover,
.ask-ai-wrapper .ai-input-container:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 4px 16px rgba(9, 105, 218, 0.15);
}
.ask-ai-wrapper .ai-input-container:hover .icon-container,
.ask-ai-wrapper .ai-input-container:focus-within .icon-container {
  transform: translateY(-2px) scale(1.1);
}
.ask-ai-wrapper .ai-input-container:hover .ai-icon-svg path,
.ask-ai-wrapper .ai-input-container:focus-within .ai-icon-svg path {
  fill: var(--color-primary);
  transform: scale(1.1) rotate(5deg);
  animation: aiIconBounce 0.5s infinite alternate cubic-bezier(0.7, -0.5, 0.3, 1.5);
}
.ask-ai-wrapper .ai-input-container:hover .underline-effect,
.ask-ai-wrapper .ai-input-container:focus-within .underline-effect {
  width: 100%;
}
.ask-ai-wrapper .ai-input-container:hover .ripple-circle,
.ask-ai-wrapper .ai-input-container:focus-within .ripple-circle {
  width: 200px;
  height: 200px;
}
.ask-ai-wrapper .ai-input-container:hover .floating-dots span,
.ask-ai-wrapper .ai-input-container:focus-within .floating-dots span {
  opacity: 1;
  animation: aiFloatUp 1.2s infinite cubic-bezier(0.65, 0, 0.35, 1);
}
.ask-ai-wrapper .ai-input-container:hover .bg-fade,
.ask-ai-wrapper .ai-input-container:focus-within .bg-fade {
  opacity: 1;
}
.ask-ai-wrapper .ai-input:focus {
  color: var(--color-primary);
}
@keyframes aiIconBounce {
  0% { transform: scale(1.1) translateY(1px); }
  100% { transform: scale(1.1) translateY(-1px); }
}
@keyframes aiFloatUp {
  0% { transform: translate(var(--x), var(--y)) scale(1); opacity: 0; }
  50% { transform: translate(var(--x), calc(var(--y) - 15px)) scale(1.3); opacity: 1; }
  100% { transform: translate(var(--x), calc(var(--y) - 30px)) scale(1); opacity: 0; }
}
.ask-ai-wrapper .floating-dots span:nth-child(1) { --x: 10px; --y: 10px; animation-delay: 0s; }
.ask-ai-wrapper .floating-dots span:nth-child(2) { --x: -5px; --y: 5px; animation-delay: 0.2s; }
.ask-ai-wrapper .floating-dots span:nth-child(3) { --x: 15px; --y: 0px; animation-delay: 0.4s; }
.ask-ai-wrapper .floating-dots span:nth-child(4) { --x: -10px; --y: 15px; animation-delay: 0.6s; }

/* AI Loading Bars */
.ai-loading-bars {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
  width: 24px;
  height: 24px;
}
.ai-loading-bars span {
  width: 3px;
  height: 16px;
  background: var(--color-primary);
  border-radius: 2px;
  animation: aiBarScale 0.9s ease-in-out infinite;
}
.ai-loading-bars span:nth-child(2) { animation-delay: -0.8s; background: #49a84c; }
.ai-loading-bars span:nth-child(3) { animation-delay: -0.7s; background: #f6bb02; }
.ai-loading-bars span:nth-child(4) { animation-delay: -0.6s; background: #f6bb02; }
.ai-loading-bars span:nth-child(5) { animation-delay: -0.5s; background: #2196f3; }
@keyframes aiBarScale {
  0%, 40%, 100% { transform: scaleY(0.15); }
  20% { transform: scaleY(1); }
}
.ai-response {
  margin-top: 1rem;
  border-radius: var(--radius-lg);
  border: 1px solid rgba(59, 130, 246, 0.15);
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.03), rgba(59, 130, 246, 0.03));
  backdrop-filter: blur(8px);
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(59, 130, 246, 0.06), 0 0 0 1px rgba(255, 255, 255, 0.5) inset;
  animation: aiResponseIn 0.4s cubic-bezier(0.22, 1, 0.36, 1);
}
@keyframes aiResponseIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}
.ai-response-header {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.65rem 1rem;
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.08), rgba(59, 130, 246, 0.08));
  border-bottom: 1px solid rgba(59, 130, 246, 0.1);
  font-size: 0.82rem;
  font-weight: 600;
  color: #3b82f6;
  letter-spacing: 0.02em;
}
.ai-response-icon {
  width: 15px;
  height: 15px;
  color: #3b82f6;
  flex-shrink: 0;
}
.ai-response-body {
  padding: 0.75rem 1rem;
}
.ai-response-body :deep(.md-editor) {
  background: transparent;
  border: none;
}
.ai-response-body :deep(.md-editor-preview) {
  font-size: 0.875rem;
  line-height: 1.75;
}
.ai-response-body :deep(.md-editor-preview h1),
.ai-response-body :deep(.md-editor-preview h2),
.ai-response-body :deep(.md-editor-preview h3) {
  margin-top: 0.85rem;
  margin-bottom: 0.5rem;
  padding-bottom: 0.3rem;
  border-bottom: 1px solid rgba(59, 130, 246, 0.08);
}
.ai-response-body :deep(.md-editor-preview pre) {
  border-radius: var(--radius-sm);
  font-size: 0.82rem;
  border: 1px solid rgba(59, 130, 246, 0.1);
  background: rgba(241, 245, 249, 0.6);
}
.ai-response-body :deep(.md-editor-preview code) {
  font-size: 0.82rem;
}
.ai-response-body :deep(.md-editor-preview p) {
  margin-bottom: 0.6rem;
}
.ai-response-body :deep(.md-editor-preview ul),
.ai-response-body :deep(.md-editor-preview ol) {
  padding-left: 1.25rem;
  margin-bottom: 0.6rem;
}
.ai-response-body :deep(.md-editor-preview li) {
  margin-bottom: 0.2rem;
}
.ai-response-body :deep(.md-editor-preview blockquote) {
  border-left: 3px solid #3b82f6;
  padding: 0.35rem 0.85rem;
  margin: 0.6rem 0;
  background: rgba(59, 130, 246, 0.04);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  color: var(--color-text-secondary);
}
.ai-response-body :deep(.md-editor-preview table) {
  border: 1px solid rgba(59, 130, 246, 0.12);
  border-radius: var(--radius-sm);
  overflow: hidden;
}
.ai-response-body :deep(.md-editor-preview th) {
  background: rgba(59, 130, 246, 0.06);
  font-weight: 600;
}
/* Thinking section */
.ai-thinking {
  margin-top: 1rem;
  border: 1px solid rgba(139, 92, 246, 0.18);
  border-radius: var(--radius-lg);
  overflow: hidden;
  background: linear-gradient(135deg, rgba(139, 92, 246, 0.02), rgba(59, 130, 246, 0.02));
  box-shadow: 0 1px 8px rgba(139, 92, 246, 0.05);
  animation: aiResponseIn 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}
.ai-thinking-header {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.6rem 1rem;
  background: linear-gradient(135deg, rgba(139, 92, 246, 0.06), rgba(59, 130, 246, 0.06));
  font-size: 0.82rem;
  font-weight: 600;
  color: #2563eb;
  cursor: pointer;
  user-select: none;
  transition: background var(--transition-fast);
}
.ai-thinking-header:hover {
  background: linear-gradient(135deg, rgba(139, 92, 246, 0.1), rgba(59, 130, 246, 0.1));
}
.thinking-icon {
  font-size: 1rem;
}
.thinking-label {
  letter-spacing: 0.02em;
}
.thinking-pulse {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #3b82f6;
  animation: pulse-dot 1.5s ease-in-out infinite;
}
@keyframes pulse-dot {
  0%, 100% { opacity: 0.4; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1.2); }
}
.thinking-toggle {
  margin-left: auto;
  font-size: 0.72rem;
  font-weight: 500;
  color: var(--color-text-tertiary);
  padding: 0.15rem 0.5rem;
  border-radius: 999px;
  background: rgba(139, 92, 246, 0.06);
  transition: all var(--transition-fast);
}
.thinking-toggle:hover {
  background: rgba(139, 92, 246, 0.12);
  color: #2563eb;
}
.thinking-slide-enter-active,
.thinking-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.22, 1, 0.36, 1);
  overflow: hidden;
}
.thinking-slide-enter-from,
.thinking-slide-leave-to {
  opacity: 0;
  max-height: 0;
  padding-top: 0;
  padding-bottom: 0;
}
.thinking-slide-enter-to,
.thinking-slide-leave-from {
  opacity: 1;
  max-height: 500px;
}
.ai-thinking-content {
  padding: 0.6rem 1rem;
}
.ai-thinking-content :deep(.md-editor) {
  background: transparent;
  border: none;
}
.ai-thinking-content :deep(.md-editor-preview) {
  font-size: 0.82rem;
  line-height: 1.7;
  color: var(--color-text-secondary);
}
.ai-thinking-content :deep(.md-editor-preview p) {
  margin-bottom: 0.4rem;
}
.ai-thinking-content :deep(.md-editor-preview pre) {
  font-size: 0.78rem;
  background: rgba(241, 245, 249, 0.5);
  border: 1px solid rgba(139, 92, 246, 0.08);
}

/* Error section */
.ai-error {
  margin-top: 0.75rem;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.82rem;
  color: #dc2626;
  padding: 0.6rem 1rem;
  background: linear-gradient(135deg, rgba(207, 34, 46, 0.04), rgba(239, 68, 68, 0.04));
  border-radius: var(--radius-lg);
  border: 1px solid rgba(207, 34, 46, 0.15);
  box-shadow: 0 1px 6px rgba(207, 34, 46, 0.05);
  animation: aiResponseIn 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}
.ai-error-icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
  color: #dc2626;
}

/* Search Empty State */
.search-empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 3rem 1rem;
  text-align: center;
}
.search-empty-icon {
  width: 48px;
  height: 48px;
  color: #d1d5db;
  margin-bottom: 1rem;
}
.search-empty-text {
  font-size: 1rem;
  font-weight: 600;
  color: #6b7280;
  margin-bottom: 0.5rem;
}
.search-empty-hint {
  font-size: 0.85rem;
  color: #9ca3af;
}
.search-results-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.75rem;
  font-size: 0.88rem;
  color: #6b7280;
}
.search-clear-btn {
  background: none;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 4px 12px;
  font-size: 0.8rem;
  color: #9ca3af;
  cursor: pointer;
  transition: all 0.2s;
}
.search-clear-btn:hover {
  color: #ef4444;
  border-color: #fca5a5;
  background: #fef2f2;
}

/* Search results */
.article-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.empty {
  color: var(--color-text-tertiary);
  text-align: center;
  padding: 2rem;
}

/* Sidebar */
.sidebar-col {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.night .search-empty-icon {
  color: #4a5568;
}
.night .search-empty-text {
  color: #a0aec0;
}
.night .search-empty-hint {
  color: #718096;
}
.night .search-results-header {
  color: #a0aec0;
}
.night .search-clear-btn {
  border-color: rgba(255, 255, 255, 0.15);
  color: #718096;
}
.night .search-clear-btn:hover {
  color: #fc8181;
  border-color: rgba(252, 129, 129, 0.3);
  background: rgba(252, 129, 129, 0.1);
}
/* Responsive */
@media (max-width: 768px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
  .ai-search-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 0.5rem;
  }
  .ai-mode-toggle {
    width: 100%;
  }
  .ai-mode-btn {
    flex: 1;
    justify-content: center;
  }
}

</style>
<style scoped src="../styles/journal-feed.css"></style>
