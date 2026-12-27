<template>
  <div class="main-layout" :data-page="route.name" :class="{ night: isNight, 'is-journal': isJournal, 'is-section': isSection, 'is-not-found': isNotFound }">
    <MidnightSky v-if="!isCosmos" :isNight="isNight" />
    <SakuraFall v-if="petals && !isCosmos && !['ArticleDetail', 'MomentDetail', 'ProjectDetail'].includes(route.name)" />
    <Transition name="back-fade">
      <button v-show="canGoBack" class="back-btn" @click="goBack" :title="$t('nav.back')">
        <div class="back-btn-box">
          <span class="back-btn-elem">
            <svg viewBox="0 0 46 40" xmlns="http://www.w3.org/2000/svg"><path d="M46 20.038c0-.7-.3-1.5-.8-2.1l-16-17c-1.1-1-3.2-1.4-4.4-.3-1.2 1.1-1.2 3.3 0 4.4l11.3 11.9H3c-1.7 0-3 1.3-3 3s1.3 3 3 3h33.1l-11.3 11.9c-1 1-1.2 3.3 0 4.4 1.2 1.1 3.3.8 4.4-.3l16-17c.5-.5.8-1.1.8-1.9z"/></svg>
          </span>
          <span class="back-btn-elem">
            <svg viewBox="0 0 46 40" xmlns="http://www.w3.org/2000/svg"><path d="M46 20.038c0-.7-.3-1.5-.8-2.1l-16-17c-1.1-1-3.2-1.4-4.4-.3-1.2 1.1-1.2 3.3 0 4.4l11.3 11.9H3c-1.7 0-3 1.3-3 3s1.3 3 3 3h33.1l-11.3 11.9c-1 1-1.2 3.3 0 4.4 1.2 1.1 3.3.8 4.4-.3l16-17c.5-.5.8-1.1.8-1.9z"/></svg>
          </span>
        </div>
      </button>
    </Transition>
    <header class="header" :class="{ docked: isSection || (isJournal && scrolled) }">
      <div class="header-accent"></div>
      <div class="container">
        <router-link v-if="isJournal" class="journal-logo" to="/" :aria-label="$t('nav.brand')">
          <svg viewBox="0 0 44 46" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <g transform="rotate(-22 22 23)">
              <path d="M3 23a19 18 0 0 1 38 0q-5-6-10 0-9-6-18 0-5-6-10 0Z" fill="currentColor" fill-opacity=".18"/>
              <path d="M13 23Q14 9 22 5q8 5 9 18M22 5V2m0 19v17a4 4 0 0 1-8 0"/>
            </g>
            <path d="m5 34-1 3m8-7-1 3m21-8-1 3"/>
          </svg>
          Yuzhon
        </router-link>
        <div v-else class="logo">
          <GhostAnimation />
          <router-link to="/" class="logo-text">{{ $t('nav.brand') }}</router-link>
        </div>
        <router-link v-if="authStore.isLoggedIn" to="/admin" class="admin-entry-btn" :title="$t('nav.goToAdmin')">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="18" x="3" y="3" rx="2"/><path d="M9 3v18"/><path d="m16 15-3-3 3-3"/></svg>
          <span>{{ $t('nav.adminPanel') }}</span>
        </router-link>
        <button class="mobile-toggle" :aria-label="$t('nav.home')" :aria-expanded="mobileOpen" @click="mobileOpen = !mobileOpen" :class="{ active: mobileOpen }">
          <span></span><span></span><span></span>
        </button>
        <nav class="nav" :class="{ open: mobileOpen }">
          <div class="nav-tabs">
            <router-link v-for="(tab, i) in navTabs" :key="tab.to" :to="tab.to"
              class="nav-tab" :class="{ active: activeTab === i }"
              @click="mobileOpen = false">
              {{ tab.label }}
            </router-link>
            <span class="nav-glider" :style="{ transform: `translateX(${activeTab * 100}%)` }"></span>
          </div>
          <div class="nav-actions">
            <router-link to="/favorites" class="nav-search" @click="mobileOpen = false" :title="$t('nav.favorites')">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>
            </router-link>
            <button class="nav-search" @click="openRssModal" :title="$t('nav.rss')">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M4 11a9 9 0 0 1 9 9h-3a6 6 0 0 0-6-6z"/><path d="M4 4a16 16 0 0 1 16 16h-3A13 13 0 0 0 4 4z"/><circle cx="5" cy="19" r="2"/></svg>
            </button>
            <button class="nav-search" @click="openSearch" :title="$t('nav.search') + ' (Ctrl K)'" :aria-label="$t('nav.search')">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></svg>
            </button>
            <button class="lang-switch" @click="toggleLocale" :title="$t('nav.switchLang')">
              {{ locale === 'zh-CN' ? 'EN' : '中' }}
            </button>
            <button v-if="!isCosmos" class="nav-search petals-toggle" :aria-pressed="petals"
              :aria-label="$t('nav.sakura')" :title="$t('nav.sakura')" @click="togglePetals">
              <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path v-for="i in 5" :key="i" :transform="'rotate('+ i*72 +' 12 12)'"
                  d="M12 11C9 9 7 4 10 1L12 3L14 1C17 4 15 9 12 11Z"/>
                <circle cx="12" cy="12" r="2" fill="#f5c269"/>
              </svg>
            </button>
            <label class="theme-switch" :title="$t('nav.toggleTheme')">
              <input type="checkbox" :checked="!isNight" @change="toggleNight" />
              <span class="theme-slider">
                <div class="theme-star theme-star_1"></div>
                <div class="theme-star theme-star_2"></div>
                <div class="theme-star theme-star_3"></div>
                <svg viewBox="0 0 16 16" class="theme-cloud">
                  <path transform="matrix(.77976 0 0 .78395-299.99-418.63)" fill="#fff" d="m391.84 540.91c-.421-.329-.949-.524-1.523-.524-1.351 0-2.451 1.084-2.485 2.435-1.395.526-2.388 1.88-2.388 3.466 0 1.874 1.385 3.423 3.182 3.667v.034h12.73v-.006c1.775-.104 3.182-1.584 3.182-3.395 0-1.747-1.309-3.186-2.994-3.379.007-.106.011-.214.011-.322 0-2.707-2.271-4.901-5.072-4.901-2.073 0-3.856 1.202-4.643 2.925"></path>
                </svg>
              </span>
            </label>
          </div>
        </nav>
      </div>
    </header>
    <main class="main" :class="{ 'is-cosmos': isCosmos }">
      <div class="container">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <keep-alive :include="cachedPages" :max="8">
              <component :is="Component" />
            </keep-alive>
          </transition>
        </router-view>
      </div>
    </main>
    <footer v-if="!isCosmos" class="footer">
      <div class="container">
        <div class="footer-content">
          <div class="footer-brand">
            <span class="footer-logo">{{ $t('nav.brand') }}</span>
            <p>{{ $t('about.intro') }}</p>
          </div>
          <div class="footer-links">
            <div class="footer-col">
              <h4>{{ $t('nav.home') }}</h4>
              <router-link to="/">{{ $t('nav.home') }}</router-link>
              <router-link to="/articles">{{ $t('nav.articles') }}</router-link>
              <router-link to="/photowall">{{ $t('nav.photowall') }}</router-link>
              <router-link to="/projects">{{ $t('nav.projects') }}</router-link>
              <router-link to="/game-library">{{ $t('gameLibrary.nav') }}</router-link>
            </div>
            <div class="footer-col">
              <h4>{{ $t('nav.about') }}</h4>
              <router-link to="/archive">{{ $t('nav.archive') }}</router-link>
              <router-link to="/moments">{{ $t('nav.moments') }}</router-link>
              <router-link to="/about">{{ $t('nav.about') }}</router-link>
              <router-link to="/favorites">{{ $t('nav.favorites') }}</router-link>
            </div>
          </div>
        </div>
      </div>
    </footer>
    <FloatingPlayer />
    <AiAssistant v-if="!isCosmos" />
    <CommandPalette v-if="!isCosmos" ref="palette" />
    <KickNotification />

    <!-- 邮件订阅弹窗 -->
    <Teleport to="body">
      <Transition name="rss-fade">
        <div v-if="rssVisible" class="rss-overlay" @click.self="closeRss">
          <div class="rss-modal" role="dialog" aria-modal="true">
            <button class="rss-close" @click="closeRss" :aria-label="$t('common.close')">&times;</button>
            <div class="rss-icon">📮</div>
            <h3 class="rss-title">{{ $t('rss.title') }}</h3>

            <!-- 未订阅：输入邮箱 -->
            <template v-if="rssState === 'form'">
              <p class="rss-desc">{{ $t('rss.desc') }}</p>
              <p v-if="subscriberCount > 0" class="rss-count">{{ $t('rss.subscriberCount', { n: subscriberCount }) }}</p>
              <form class="rss-form" @submit.prevent="submitSubscribe">
                <input v-model="rssEmail" type="email" required :placeholder="$t('rss.emailPlaceholder')" class="rss-input" />
                <button type="submit" class="rss-done" :disabled="subscribing">{{ subscribing ? '...' : $t('rss.subscribeBtn') }}</button>
              </form>
              <div v-if="rssError" class="rss-error">{{ rssError }}</div>
            </template>

            <!-- 订阅成功（已直接激活） -->
            <template v-else-if="rssState === 'done'">
              <p class="rss-desc">{{ $t('rss.doneDesc') }}</p>
              <button class="rss-done" @click="closeRss">{{ $t('rss.gotIt') }}</button>
            </template>

            <!-- 待邮箱确认 -->
            <template v-else-if="rssState === 'pending'">
              <p class="rss-desc">{{ $t('rss.confirmSent') }}</p>
              <p class="rss-desc">{{ $t('rss.confirmDesc') }}</p>
              <button class="rss-done" @click="closeRss">{{ $t('rss.gotIt') }}</button>
            </template>

            <!-- 出错 -->
            <template v-else>
              <p class="rss-desc">{{ $t('rss.failDesc') }}</p>
              <button class="rss-done" @click="rssState = 'form'">{{ $t('rss.retry') }}</button>
            </template>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, defineAsyncComponent, provide } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { provideFocusClock } from '../composables/useFocusClock'
const CommandPalette = defineAsyncComponent(() => import('../components/CommandPalette.vue'))
const AiAssistant = defineAsyncComponent(() => import('../components/AiAssistant.vue'))
import GhostAnimation from '../components/GhostAnimation.vue'
import MidnightSky from '../components/MidnightSky.vue'
import SakuraFall from '../components/SakuraFall.vue'
import KickNotification from '../components/KickNotification.vue'
const FloatingPlayer = defineAsyncComponent(() => import('../components/FloatingPlayer.vue'))
import { useAuthStore } from '../stores/auth'
import request from '../utils/request'

const { locale } = useI18n()
const route = useRoute()
const router = useRouter()

// 邮件订阅弹窗
const rssVisible = ref(false)
const rssState = ref('form') // form | pending | done | fail
const rssEmail = ref('')
const rssError = ref('')
const subscribing = ref(false)
const subscriberCount = ref(0)

async function openRssModal() {
  rssState.value = 'form'
  rssEmail.value = ''
  rssError.value = ''
  rssVisible.value = true
  try {
    const data = await request.get('/api/subscription/count')
    subscriberCount.value = data ?? 0
  } catch {
    subscriberCount.value = 0
  }
}

function closeRss() {
  rssVisible.value = false
}

async function submitSubscribe() {
  const email = rssEmail.value.trim()
  if (!email || !/^[\w.%+-]+@[\w.-]+\.[A-Za-z]{2,}$/.test(email)) {
    rssError.value = '邮箱格式不正确'
    return
  }
  subscribing.value = true
  rssError.value = ''
  try {
    const result = await request.post('/api/subscription', { email })
    rssState.value = result?.pendingApproval ? 'pending' : 'done'
  } catch (e) {
    rssError.value = e?.response?.data?.message || '订阅失败，请稍后再试'
  } finally {
    subscribing.value = false
  }
}
const authStore = useAuthStore()
const mobileOpen = ref(false)
const palette = ref(null)
function openSearch() {
  mobileOpen.value = false
  if (palette.value) palette.value.open()
  else router.push('/search')
}

const cachedPages = ['Home', 'Articles', 'Archive', 'Moments', 'Friends', 'Projects', 'PhotoWall', 'Music', 'Announcements', 'Search']

function toggleLocale() {
  const next = locale.value === 'zh-CN' ? 'en-US' : 'zh-CN'
  locale.value = next
  localStorage.setItem('locale', next)
}

// Night mode detection
const isNight = ref(false)
provide('journalNight', isNight)
const petals = ref(localStorage.getItem('journal.petals') !== 'off')
function togglePetals() {
  petals.value = !petals.value
  localStorage.setItem('journal.petals', petals.value ? 'on' : 'off')
}
let nightTimer = null

function applyNight(val) {
  isNight.value = val
  document.body.classList.toggle('body-night', val)
}

function checkTime() {
  const saved = localStorage.getItem('theme')
  if (saved === 'dark') { applyNight(true); return }
  if (saved === 'light') { applyNight(false); return }
  const h = new Date().getHours()
  applyNight(h >= 19 || h < 6)
}

function toggleNight(e) {
  const val = !e.target.checked
  applyNight(val)
  localStorage.setItem('theme', val ? 'dark' : 'light')
}

onMounted(() => {
  document.body.classList.add('paper-plane')
  checkTime()
  nightTimer = setInterval(checkTime, 60000)
  // Start kick notification polling if logged in
  if (authStore.isLoggedIn) {
    authStore.startKickPolling()
  }
})
onBeforeUnmount(() => {
  clearInterval(nightTimer)
  document.body.classList.remove('body-night', 'paper-plane')
})

const { t } = useI18n()
provideFocusClock(minutes => ElMessage.success(t('desk.finished', { minutes })))

const navTabs = computed(() => [
  { to: '/', label: t('nav.home') },
  { to: '/articles', label: t('nav.articles') },
  { to: '/music', label: t('nav.music') },
  { to: '/photowall', label: t('nav.photowall') },
  { to: '/projects', label: t('nav.projects') },
  { to: '/game-library', label: t('gameLibrary.nav') },
  { to: '/archive', label: t('nav.archive') },
  { to: '/moments', label: t('nav.moments') },
  { to: '/friends', label: t('nav.friends') },
  { to: '/about', label: t('nav.about') },
  { to: '/cosmos', label: t('nav.cosmos') },
])

const activeTab = computed(() => {
  const path = route.path
  if (path === '/') return 0
  const idx = navTabs.value.findIndex((t, i) => i > 0 && path.startsWith(t.to))
  return idx >= 0 ? idx : 0
})

const sections = ['Articles', 'Music', 'PhotoWall', 'Projects', 'GameLibrary', 'Archive', 'Moments', 'Friends', 'About', 'ArticleDetail', 'ProjectDetail', 'MomentDetail']
const isSection = computed(() => sections.includes(route.name))
const isJournal = computed(() => isSection.value || route.name === 'Home' || route.name === 'Cosmos')
const scrolled = ref(false)
function updateHeader() { scrolled.value = window.scrollY > 55 }
onMounted(() => {
  updateHeader()
  window.addEventListener('scroll', updateHeader, { passive: true })
})
onBeforeUnmount(() => window.removeEventListener('scroll', updateHeader))

const isCosmos = computed(() => route.name === 'Cosmos')
const isNotFound = computed(() => route.name === 'NotFound')
const canGoBack = computed(() => isSection.value || !isJournal.value)

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/')
  }
}
</script>

<style scoped>
.main-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-accent {
  height: 2px;
  background: linear-gradient(to right, var(--color-primary), #3b82f6, var(--color-primary));
}
.header .container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1.5rem;
  height: 56px;
}
.logo {
  font-size: 1.05rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  letter-spacing: -0.01em;
}
.logo-text {
  color: var(--color-text);
  text-decoration: none;
  transition: color var(--transition-fast);
}
.logo-text:hover {
  color: var(--color-primary);
}
.nav {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.nav-actions {
  display: flex;
  align-items: center;
  gap: 0.4rem;
}
.nav-tabs {
  display: flex;
  position: relative;
  background: #fff;
  box-shadow: 0 0 1px 0 rgba(24, 94, 224, 0.15), 0 4px 10px 0 rgba(24, 94, 224, 0.1);
  padding: 0.35rem;
  border-radius: 99px;
}
.nav-tabs * {
  z-index: 2;
}
.nav-tab {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 30px;
  padding: 0 0.85rem;
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  font-weight: 500;
  border-radius: 99px;
  cursor: pointer;
  text-decoration: none;
  transition: color 0.15s ease-in;
  white-space: nowrap;
  position: relative;
  z-index: 2;
}
.nav-tab:hover {
  color: var(--color-text);
}
.nav-tab.active {
  color: #185ee0;
}
.nav-glider {
  position: absolute;
  height: 30px;
  width: calc(100% / 10);
  left: 0;
  top: 0.35rem;
  background: #e6eef9;
  z-index: 1;
  border-radius: 99px;
  transition: transform 0.25s ease-out;
}
.nav-search {
  display: flex;
  align-items: center;
  padding: 0.4rem 0.5rem;
  background: none;
  border: none;
  color: var(--color-text-secondary);
  transition: color var(--transition-fast);
}
.nav-search:hover {
  color: var(--color-primary);
  background: transparent;
}

/* Language Switch */
.lang-switch {
  background: none;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 2px 8px;
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all var(--transition-fast);
  flex-shrink: 0;
  line-height: 1.4;
}
.lang-switch:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
.night .lang-switch {
  border-color: rgba(255, 255, 255, 0.15);
  color: #a0aec0;
}
.night .lang-switch:hover {
  border-color: #5a9bff;
  color: #5a9bff;
}

/* Admin entry button */
.admin-entry-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  font-size: 0.75rem;
  color: var(--color-text-secondary);
  text-decoration: none;
  transition: all 0.2s;
  white-space: nowrap;
}
.admin-entry-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
.night .admin-entry-btn {
  border-color: rgba(255, 255, 255, 0.15);
  color: #a0aec0;
}
.night .admin-entry-btn:hover {
  border-color: #5a9bff;
  color: #5a9bff;
}

/* Theme Switch */
.theme-switch {
  font-size: 17px;
  position: relative;
  display: inline-block;
  width: 4em;
  height: 2.2em;
  border-radius: 30px;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1);
  flex-shrink: 0;
  cursor: pointer;
}
.theme-switch input {
  opacity: 0;
  width: 0;
  height: 0;
}
.theme-slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #2a2a2a;
  transition: 0.4s;
  border-radius: 30px;
  overflow: hidden;
}
.theme-slider:before {
  position: absolute;
  content: "";
  height: 1.2em;
  width: 1.2em;
  border-radius: 20px;
  left: 0.5em;
  bottom: 0.5em;
  transition: 0.4s;
  transition-timing-function: cubic-bezier(0.81, -0.04, 0.38, 1.5);
  box-shadow: inset 8px -4px 0px 0px #fff;
}
.theme-switch input:checked + .theme-slider {
  background-color: #00a6ff;
}
.theme-switch input:checked + .theme-slider:before {
  transform: translateX(1.8em);
  box-shadow: inset 15px -4px 0px 15px #ffcf48;
}
.theme-star {
  background-color: #fff;
  border-radius: 50%;
  position: absolute;
  width: 5px;
  transition: all 0.4s;
  height: 5px;
}
.theme-star_1 { left: 2.5em; top: 0.5em; }
.theme-star_2 { left: 2.2em; top: 1.2em; }
.theme-star_3 { left: 3em; top: 0.9em; }
.theme-switch input:checked ~ .theme-slider .theme-star {
  opacity: 0;
}
.theme-cloud {
  width: 3.5em;
  position: absolute;
  bottom: -1.4em;
  left: -1.1em;
  opacity: 0;
  transition: all 0.4s;
}
.theme-switch input:checked ~ .theme-slider .theme-cloud {
  opacity: 1;
}

.mobile-toggle {
  display: none;
  flex-direction: column;
  gap: 5px;
  background: none;
  border: none;
  padding: 4px;
}
.mobile-toggle span {
  display: block;
  width: 18px;
  height: 2px;
  background: var(--color-text);
  border-radius: 1px;
  transition: all var(--transition-fast);
}
.mobile-toggle.active span:nth-child(1) {
  transform: rotate(45deg) translate(5px, 5px);
}
.mobile-toggle.active span:nth-child(2) {
  opacity: 0;
}
.mobile-toggle.active span:nth-child(3) {
  transform: rotate(-45deg) translate(5px, -5px);
}
.main {
  flex: 1;
  padding: 1.5rem 0 3rem;
  position: relative;
  z-index: 1;
}
.main.is-cosmos {
  padding-bottom: 0;
}
.main .container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1.5rem;
}
/* Back button */
.back-btn {
  position: fixed;
  top: 72px;
  left: calc((100vw - 1200px) / 2 - 52px);
  z-index: 90;
  display: block;
  width: 48px;
  height: 48px;
  overflow: hidden;
  outline: none;
  background-color: transparent;
  cursor: pointer;
  border: 0;
  padding: 0;
}
.back-btn:before,
.back-btn:after {
  content: "";
  position: absolute;
  border-radius: 50%;
  inset: 6px;
}
.back-btn:before {
  border: 3px solid var(--color-border);
  transition: opacity 0.4s cubic-bezier(0.77, 0, 0.175, 1) 80ms,
    transform 0.5s cubic-bezier(0.455, 0.03, 0.515, 0.955) 80ms;
}
.back-btn:after {
  border: 3px solid var(--color-primary);
  transform: scale(1.3);
  transition: opacity 0.4s cubic-bezier(0.165, 0.84, 0.44, 1),
    transform 0.5s cubic-bezier(0.25, 0.46, 0.45, 0.94);
  opacity: 0;
}
.back-btn:hover:before,
.back-btn:focus:before {
  opacity: 0;
  transform: scale(0.7);
  transition: opacity 0.4s cubic-bezier(0.165, 0.84, 0.44, 1),
    transform 0.5s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}
.back-btn:hover:after,
.back-btn:focus:after {
  opacity: 1;
  transform: scale(1);
  transition: opacity 0.4s cubic-bezier(0.77, 0, 0.175, 1) 80ms,
    transform 0.5s cubic-bezier(0.455, 0.03, 0.515, 0.955) 80ms;
}
.back-btn-box {
  display: flex;
  position: absolute;
  top: 0;
  left: 0;
}
.back-btn-elem {
  display: block;
  width: 18px;
  height: 18px;
  margin: 15px 15px 0 15px;
  transform: rotate(180deg);
  fill: var(--color-text-secondary);
  transition: fill var(--transition-fast);
}
.back-btn:hover .back-btn-elem {
  fill: var(--color-primary);
}
.back-btn:hover .back-btn-box,
.back-btn:focus .back-btn-box {
  transition: 0.4s;
  transform: translateX(-48px);
}
.back-fade-enter-active,
.back-fade-leave-active {
  transition: opacity 0.25s ease;
}
.back-fade-enter-from,
.back-fade-leave-to {
  opacity: 0;
}
@media (max-width: 1200px) {
  .back-btn {
    left: 12px;
    top: 68px;
  }
}
@media (max-width: 768px) {
  .back-btn {
    display: none;
  }
}

/* Footer */
.footer {
  position: relative;
  z-index: 1;
  background: var(--color-footer-bg);
  color: var(--color-footer-text);
  padding: 0;
  margin-top: auto;
}
.footer .container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1.5rem;
}
.footer-content {
  display: flex;
  justify-content: space-between;
  padding: 2.5rem 0 2rem;
  gap: 2rem;
}
.footer-brand {
  max-width: 320px;
}
.footer-logo {
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-footer-heading);
  display: block;
  margin-bottom: 0.5rem;
}
.footer-brand p {
  font-size: 0.825rem;
  line-height: 1.6;
  color: var(--color-footer-text);
}
.footer-links {
  display: flex;
  gap: 3.5rem;
}
.footer-col h4 {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--color-footer-heading);
  margin-bottom: 0.75rem;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}
.footer-col a {
  display: block;
  color: var(--color-footer-text);
  font-size: 0.85rem;
  padding: 0.25rem 0;
  transition: color var(--transition-fast);
}
.footer-col a:hover {
  color: var(--color-footer-heading);
}
@media (max-width: 1199px) {
  .mobile-toggle {
    display: flex;
  }
  .nav {
    display: none;
    position: absolute;
    top: 58px;
    left: 0;
    right: 0;
    background: rgba(255, 255, 255, 0.98);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    flex-direction: column;
    align-items: center;
    padding: 0.75rem;
    box-shadow: var(--shadow-md);
    border-bottom: 1px solid var(--color-border-light);
    gap: 0.5rem;
    max-height: calc(100vh - 58px);
    overflow-y: auto;
  }
  .nav.open {
    display: flex;
  }
  .nav-tabs {
    width: 100%;
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
    scrollbar-width: none;
    padding: 0.3rem;
    justify-content: flex-start;
  }
  .nav-tabs::-webkit-scrollbar {
    display: none;
  }
  .nav-actions {
    justify-content: center;
    flex-wrap: wrap;
    width: 100%;
  }
  .nav-tab {
    flex: 0 0 auto;
    font-size: 0.78rem;
    padding: 0 0.7rem;
    height: 30px;
    white-space: nowrap;
  }
  .nav-glider {
    display: none;
  }
  .header .container {
    padding: 0 1rem;
  }
}
@media (max-width: 768px) {
  .main .container {
    padding: 0 0.5rem;
  }
  .footer-content {
    flex-direction: column;
    gap: 1.5rem;
  }
  .footer-links {
    gap: 2rem;
  }
}

/* ===== Night Theme ===== */
.night {
  --color-bg: #0d1b2a;
  --color-bg-muted: #1b2838;
  --color-text: #e0e0e0;
  --color-text-secondary: #a0aec0;
  --color-text-tertiary: #718096;
  --color-border: rgba(255, 255, 255, 0.1);
  --color-border-light: rgba(255, 255, 255, 0.06);
  --color-primary: #5a9bff;
  --color-primary-hover: #7db3ff;
  --color-primary-glow: rgba(90, 155, 255, 0.15);
  --color-accent-blue: rgba(90, 155, 255, 0.1);
  --shadow-card-hover: 0 8px 24px rgba(0, 0, 0, 0.3);
}
.night .header {
  background: rgba(13, 27, 42, 0.9);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}
.night .header-accent {
  background: linear-gradient(to right, #2a5298, #3b82f6, #2a5298);
}
.night .logo-text {
  color: #e0e0e0;
}
.night .logo-text:hover {
  color: #5a9bff;
}
.night .nav-tabs {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 1px 0 rgba(255, 255, 255, 0.08), 0 4px 10px 0 rgba(0, 0, 0, 0.2);
}
.night .nav-tab {
  color: #a0aec0;
}
.night .nav-tab:hover {
  color: #e0e0e0;
}
.night .nav-tab.active {
  color: #5a9bff;
}
.night .nav-glider {
  background: rgba(90, 155, 255, 0.15);
}
.night .nav-search {
  color: #93c5fd;
}
.night .nav-search:hover {
  color: #bfdbfe;
}
.night .mobile-toggle span {
  background: #a0aec0;
}
.night .main {
  color: #e0e0e0;
}
.night .footer {
  backdrop-filter: blur(12px);
  border-top: 1px solid var(--color-footer-border);
}
.night .back-btn-elem {
  fill: #a0aec0;
}
.night .back-btn:hover .back-btn-elem {
  fill: #5a9bff;
}
.night .back-btn:before {
  border-color: rgba(255, 255, 255, 0.15);
}
.night .back-btn:after {
  border-color: #3b82f6;
}
/* Night nav mobile */
@media (max-width: 1199px) {
  .night .nav {
    background: rgba(13, 27, 42, 0.98);
    border-bottom-color: rgba(255, 255, 255, 0.06);
  }
}

/* ===== 404 Page ===== */
.is-not-found .main {
  padding: 0;
}
.is-not-found .main .container {
  max-width: none;
  padding: 0;
}
.is-not-found .footer {
  display: none;
}
</style>

<style scoped src="../styles/journal-shell.css"></style>
<style src="../styles/journal-sections.css"></style>
<style src="../styles/journal-reading.css"></style>
<style>
.main-layout .nav-actions .petals-toggle[aria-pressed=true] { color:#ff9fb6 !important }
.petals-toggle svg { width:19px; height:19px }
@media(prefers-reduced-motion:reduce), (forced-colors:active) {
  .main-layout .nav-actions .petals-toggle { display:none }
}
/* PaperPlane Cursors v1.3 · 小城子. Use the native 32px frames and their CUR hotspots.
   Scope to the public layout's lifetime so teleported dialogs and the footer match. */
@media (hover: hover) and (pointer: fine) and (forced-colors: none) {
  body.paper-plane {
    cursor: url('../assets/paper-plane/default.png') 2 2, auto;
  }
  /* Keep state rules equally specific so dragging and disabled states win over links. */
  body.paper-plane :where(a[href], button:enabled, summary, select:enabled, [role=button], [role=link],
    input:is([type=checkbox], [type=radio]), .clickable, .theme-switch, .theme-slider,
    .album-card, .photo-item, .tactical-point, .flask, .shelf-label-row, .summary-row,
    .sprite-container, .lyric-line, .fp-disc, .fp-middle, .dropdown-menu, .profile-card, .fan-btn) {
    cursor: url('../assets/paper-plane/link.png') 2 2, pointer !important;
  }
  body.paper-plane :is(.cir-search, textarea, input:not([type]), input:is([type=text], [type=search], [type=email],
    [type=url], [type=tel], [type=password], [type=number]), [contenteditable=true]) {
    cursor: url('../assets/paper-plane/text.png') 16 16, text;
  }
  body.paper-plane :is(abbr[title], [role=tooltip]) {
    cursor: url('../assets/paper-plane/help.png') 2 2, help;
  }
  body.paper-plane :where(.crop-container canvas, .fan-actions .drag-dot:active,
    .cyber-cat-wrapper.is-dragging, .cyber-cat-wrapper.is-dragging .sprite-container) {
    cursor: url('../assets/paper-plane/move.png') 16 16, move !important;
  }
  body.paper-plane :is(:disabled, [aria-disabled=true]) {
    cursor: url('../assets/paper-plane/not-allowed.png') 16 16, not-allowed !important;
  }
  body.paper-plane :is(.stream-tail button:disabled, button[aria-busy=true]) { cursor: wait !important }
}
</style>

<style>
/* Page transition - must be unscoped to apply to child components */
.page-enter-from,
.page-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
.page-enter-active {
  transition: opacity 0.3s ease-out, transform 0.3s ease-out;
}
.page-leave-active {
  transition: opacity 0.15s ease-in, transform 0.15s ease-in;
}

/* RSS 订阅弹窗 */
.rss-overlay {
  position: fixed;
  inset: 0;
  z-index: 9999;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}
.rss-modal {
  width: 100%;
  max-width: 440px;
  background: var(--color-bg, #fff);
  border: 1px solid var(--color-border-light);
  border-radius: 16px;
  padding: 24px;
  position: relative;
  text-align: center;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
}
.rss-close {
  position: absolute;
  top: 12px;
  right: 14px;
  border: none;
  background: none;
  font-size: 22px;
  color: var(--color-text-tertiary);
  cursor: pointer;
}
.rss-icon { font-size: 36px; margin-bottom: 8px; }
.rss-title { font-size: 18px; font-weight: 700; margin-bottom: 6px; }
.rss-desc { font-size: 13px; color: var(--color-text-secondary); margin-bottom: 14px; }
.rss-count { font-size: 12px; color: var(--color-primary); font-weight: 600; margin-bottom: 10px; }
.rss-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 8px;
}
.rss-input {
  width: 100%;
  padding: 11px 14px;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  background: var(--color-bg-muted);
  color: var(--color-text);
  font-size: 14px;
  outline: none;
  box-sizing: border-box;
  transition: border-color 0.2s;
}
.rss-input:focus { border-color: var(--color-primary); }
.rss-error {
  font-size: 12px;
  color: #ef4444;
  margin-top: 6px;
}
.rss-done {
  width: 100%;
  padding: 10px;
  border: none;
  border-radius: 10px;
  background: var(--color-primary);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s;
}
.rss-done:hover { opacity: 0.85; }
.rss-done:disabled { opacity: 0.6; cursor: not-allowed; }
.rss-fade-enter-active, .rss-fade-leave-active { transition: opacity 0.25s ease; }
.rss-fade-enter-from, .rss-fade-leave-to { opacity: 0; }

/* RSS 弹窗暗色适配 */
.night .rss-modal {
  background: #1b2838;
  border-color: rgba(255, 255, 255, 0.08);
}
.night .rss-desc { color: #a0aec0; }
.night .rss-close { color: #94a3b8; }
</style>

<style src="../styles/vistas.css"></style>
