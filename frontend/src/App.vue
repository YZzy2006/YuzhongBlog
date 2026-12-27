<template>
  <el-config-provider :locale="epLocale">
    <div id="route-progress-bar"></div>
    <router-view />
    <footer class="site-footer" v-if="hasFooterContent">
      <div class="footer-line">
        <span v-if="copyright" @click="onCopyrightClick" style="user-select:none">{{ copyright }}</span>
        <span v-if="copyright && icpNumber" class="footer-sep">|</span>
        <a v-if="icpNumber" href="https://beian.miit.gov.cn/" target="_blank" rel="noopener noreferrer">{{ icpNumber }}</a>
        <span v-if="(copyright || icpNumber) && policeNumber" class="footer-sep">|</span>
        <a v-if="policeNumber" href="https://beian.mps.gov.cn/" target="_blank" rel="noopener noreferrer">{{ policeNumber }}</a>
      </div>
    </footer>
    <div v-if="!isAdminRoute" class="cyber-cat-desktop" :class="{ 'pet-docked': dockPet && !petOpen }"
      @keydown.esc="petOpen = false">
      <button v-if="dockPet" type="button" class="pet-handle" :aria-expanded="petOpen"
        :aria-label="$t(petOpen ? 'pet.fold' : 'pet.expand')" :title="$t(petOpen ? 'pet.fold' : 'pet.expand')"
        @click="petOpen = !petOpen">
        <svg v-if="petOpen" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M6 18 18 6"/></svg>
      </button>
      <CyberCat v-if="petDeferred" :inert="dockPet && !petOpen" />
      <div v-else class="pet-skeleton" aria-hidden="true"><span class="pet-skeleton-paw">🐾</span></div>
    </div>
    <RippleEffect v-if="!isAdminRoute" />
  </el-config-provider>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { defineAsyncComponent } from 'vue'
const CyberCat = defineAsyncComponent(() => import('./components/CyberCat.vue'))
import RippleEffect from './components/RippleEffect.vue'
import { useRoute, useRouter } from 'vue-router'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import enUs from 'element-plus/dist/locale/en.mjs'
import { initLocale } from './i18n'

const locale = localStorage.getItem('locale') || 'zh-CN'
const epLocale = computed(() => locale === 'en-US' ? enUs : zhCn)

const route = useRoute()
const router = useRouter()
const dockPet = computed(() => ['Home','Cosmos','ArticleDetail','MomentDetail','ProjectDetail','Music'].includes(route.name))
const petOpen = ref(false)
watch(() => route.name, () => { petOpen.value = false })
const isAdminRoute = computed(() => route.path.startsWith('/admin'))

// 宠物组件较重（精灵图 2MB+），固定延迟后挂载，首屏优先显示内容
const petDeferred = ref(false)
function deferPetLoad() {
  setTimeout(() => { petDeferred.value = true }, 2500)
}
onMounted(deferPetLoad)

// Secret: 5 rapid clicks on copyright → login page
let copyrightClicks = 0
let copyrightTimer = null
function onCopyrightClick() {
  copyrightClicks++
  clearTimeout(copyrightTimer)
  if (copyrightClicks >= 5) {
    copyrightClicks = 0
    router.push('/admin/login')
    return
  }
  copyrightTimer = setTimeout(() => { copyrightClicks = 0 }, 1500)
}

const icpNumber = ref('粤ICP备2026044688号')
const policeNumber = ref('')
const copyright = ref('© 2026 雨中的研发日志')

const hasFooterContent = computed(() => icpNumber.value || policeNumber.value || copyright.value)

async function fetchSiteInfo() {
  try {
    const res = await fetch('/api/site/info')
    const json = await res.json()
    if (json.code === 200 && json.data?.extraSettings) {
      const s = json.data.extraSettings
      const host = (window.location.hostname || '').toLowerCase()
      const preview = ['localhost', '127.0.0.1', '[::1]'].includes(host)
      const domain = host.includes('rainmeet') || preview ? 'rainmeet' : host.includes('shunjumc') ? 'shunjumc' : ''
      const field = domain ? '_' + domain : ''
      const icp = s['icp_number' + field]
      const police = s['police_number' + field]
      if (icp) icpNumber.value = icp
      else if (s.icp_number) icpNumber.value = s.icp_number
      if (police) policeNumber.value = police
      else if (s.police_number) policeNumber.value = s.police_number
      if (s.copyright) copyright.value = s.copyright
    }
  } catch {
    // Keep the default copyright and ICP when settings are unavailable.
  }
}

let siteInfoFetched = false
if (!isAdminRoute.value) {
  fetchSiteInfo()
  siteInfoFetched = true
}

// Switch locale when route changes (admin vs frontend)
watch(() => route.path, (path) => {
  const isAdmin = path.startsWith('/admin')
  initLocale(isAdmin)
  if (!isAdmin && !siteInfoFetched) {
    fetchSiteInfo()
    siteInfoFetched = true
  }
}, { immediate: true })
</script>

<style>
.site-footer {
  position: relative;
  z-index: 1;
  text-align: center;
  padding: 1.5rem 1rem;
  font-size: 0.75rem;
  background: var(--color-footer-bg, #1e293b);
  color: var(--color-footer-text, #94a3b8);
  border-top: 1px solid var(--color-footer-border, rgba(255, 255, 255, 0.08));
}
.footer-line {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.footer-sep {
  opacity: 0.4;
}
@media (max-width: 560px) {
  .footer-line { flex-direction: column; gap: 0.35rem; }
  .footer-sep { display: none; }
}
.site-footer a {
  color: var(--color-footer-text, #94a3b8);
  text-decoration: none;
  transition: color 0.2s;
}
.site-footer a:hover {
  color: var(--color-footer-heading, #e2e8f0);
}
body.body-night .site-footer {
  background: var(--color-footer-bg, rgba(10, 20, 35, 0.95));
  color: var(--color-footer-text, #a0aec0);
}
body.body-night .site-footer a {
  color: var(--color-footer-text, #a0aec0);
}
body.body-night .site-footer a:hover {
  color: var(--color-footer-heading, #e0e0e0);
}

.cyber-cat-desktop {
  display: none;
}

/* 宠物加载前的轻量骨架占位（与宠物容器同位置，避免布局跳动） */
.pet-skeleton {
  position: fixed;
  bottom: 7rem;
  right: 5rem;
  z-index: 9998;
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.35);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  font-size: 26px;
  animation: petSkeletonPulse 1.8s ease-in-out infinite;
}
.pet-skeleton-paw { opacity: 0.75; }
@keyframes petSkeletonPulse {
  0%, 100% { transform: scale(1); opacity: 0.9; }
  50% { transform: scale(0.9); opacity: 0.55; }
}

@media (min-width: 768px) {
  .cyber-cat-desktop {
    display: block;
  }
}

#route-progress-bar {
  display: none;
  position: fixed;
  top: 0;
  left: 0;
  height: 2px;
  background: linear-gradient(90deg, #3b82f6, #60a5fa);
  z-index: 99999;
  transition: width 0.3s ease-out;
  border-radius: 0 2px 2px 0;
}
.pet-handle {
  position: fixed;
  right: 8px;
  bottom: 7rem;
  z-index: 10000;
  cursor: pointer;
  border-radius: 50%;
  width: clamp(36px, 3.7vw, 52px);
  aspect-ratio: 1;
  background: #14344e75;
  border: 1px solid #ffffff61;
  color: white;
}
.pet-handle svg { width: 50%; fill: none; stroke: currentColor; stroke-width: 2; }
.pet-handle:focus-visible { outline: 3px solid #7bdfd8; }
.cyber-cat-desktop.pet-docked .pet-handle { background: transparent; }
.cyber-cat-desktop.pet-docked :is(.cyber-cat-wrapper, .pet-skeleton) {
  right: 8px;
  bottom: 7rem;
  width: clamp(36px, 3.7vw, 52px);
  height: clamp(36px, 3.7vw, 52px);
  overflow: hidden;
  background: #14344e75;
  backdrop-filter: blur(10px);
  border-radius: 50%;
  transform: none !important;
  pointer-events: none;
  animation: none;
}
.cyber-cat-desktop.pet-docked .sprite-container { width: 100%; min-height: 0; height: 100%; }
.cyber-cat-desktop.pet-docked .sprite-canvas { max-width: 95%; max-height: 95%; object-fit: contain; }
.cyber-cat-desktop.pet-docked :is(.action-buttons,.bubble-area,.chat-input-form) { display: none; }
</style>
