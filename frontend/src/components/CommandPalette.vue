<template>
  <Teleport to="body">
    <dialog ref="box" :aria-label="t('nav.search')" @click.self="close" @close="clear">
      <div class="panel">
        <header>
          <button v-for="scope in ['site','web']" :key="scope" :aria-pressed="mode===scope" @click="switchTo(scope)">
            <svg v-if="scope==='web'" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><ellipse cx="12" cy="12" rx="4" ry="9"/><path d="M3 12h18"/></svg>
            <svg v-else viewBox="0 0 24 24"><path d="M3 5q5-2 9 1 5-3 9-1v14q-5-2-9 1-5-3-9-1zM12 6v14"/></svg>
            {{ t('finder.'+scope) }}
          </button>
          <button class="close" :aria-label="t('finder.close')" @click="close">×</button>
        </header>
        <form @submit.prevent="submit">
          <svg viewBox="0 0 24 24"><circle cx="10" cy="10" r="7"/><path d="m16 16 5 5"/></svg>
          <input ref="inputRef" v-model="query" maxlength="120" autocomplete="off" type="text"
            :placeholder="placeholder" :aria-label="placeholder" autofocus
            @keydown.down.prevent="move(1)" @keydown.up.prevent="move(-1)"
            @keydown.enter="onEnter" />
          <button :disabled="!query.trim() || loading">{{ t('finder.search') }}</button>
        </form>
        <div class="topics" v-if="!query.trim()">
          <small>{{ t('finder.tips') }}</small>
          <button v-for="word in ['Spring Boot','Vue','Redis']" :key="word" @click="fill(word)">{{ word }}</button>
        </div>
        <p v-if="mode==='web'" class="privacy">{{ t('finder.note') }}</p>
        <div class="results" ref="list">
          <p v-if="loading || error" role="status">{{ t('finder.'+(loading?'busy':error)) }}</p>
          <p v-else-if="searched && !hits.length" role="status">{{ t('cmd.noResults') }}</p>
          <p v-if="provider">{{ t('finder.provider',{name:provider}) }}</p>
          <template v-for="(item,i) in items" :key="item.path || item.url">
            <small v-if="item.group && items[i-1]?.group!==item.group">{{ item.group }}</small>
            <a :href="item.url || router.resolve(item.path).href" :target="item.url ? '_blank' : undefined"
              rel="noopener noreferrer" :class="{ active: i===activeIndex }"
              @focus="activeIndex=i" @mousemove="activeIndex=i" @click="visit($event,item)">
              <span v-if="item.icon" v-html="item.icon"></span>
              <span v-else class="index">{{ String(i+1).padStart(2,'0') }}</span>
              <div><b>{{ item.label }}</b><span v-if="item.detail">{{ item.detail }}</span></div>
              <span class="arrow">{{ item.url ? '↗' : '→' }}</span>
            </a>
          </template>
        </div>
        <footer><span>{{ items.length ? t('finder.keys') : t('finder.enter') }}</span><kbd>Esc</kbd></footer>
      </div>
    </dialog>
  </Teleport>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const { t, locale } = useI18n()
const authStore = useAuthStore()
const box = ref(null), list = ref(null), inputRef = ref(null)
const mode = ref('site'), query = ref(''), hits = ref([]), provider = ref('')
const activeIndex = ref(0), loading = ref(false), error = ref(''), searched = ref(false)
const placeholder = computed(() => t(mode.value==='site'?'finder.local':'finder.external'))
let pending, timer

const commands = computed(() => {
  const list = [
    { icon: '&#x1F3E0;', label: t('cmd.home'), path: '/', group: t('cmd.groupPublic'), shortcut: '', keywords: 'home 首页' },
    { icon: '&#x1F4DD;', label: t('cmd.articles'), path: '/articles', group: t('cmd.groupPublic'), shortcut: '', keywords: 'articles 文章 博客 blog' },
    { icon: '&#x1F4BC;', label: t('cmd.projects'), path: '/projects', group: t('cmd.groupPublic'), shortcut: '', keywords: 'projects 作品 项目 portfolio' },
    { icon: '&#x1F3AE;', label: t('gameLibrary.nav'), path: '/game-library', group: t('cmd.groupPublic'), shortcut: '', keywords: 'games library steam 游戏 游戏库' },
    { icon: '&#x1F5BC;', label: t('cmd.photowall'), path: '/photowall', group: t('cmd.groupPublic'), shortcut: '', keywords: 'photowall 照片墙 相册 gallery 图库' },
    { icon: '&#x1F4D6;', label: t('cmd.archive'), path: '/archive', group: t('cmd.groupPublic'), shortcut: '', keywords: 'archive 归档 时间线 timeline' },
    { icon: '&#x1F464;', label: t('cmd.about'), path: '/about', group: t('cmd.groupPublic'), shortcut: '', keywords: 'about 关于' },
  ]

  if (authStore.isLoggedIn) {
    list.push(
      { icon: '&#x1F4CA;', label: t('cmd.dashboard'), path: '/admin', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'dashboard 仪表盘 控制台' },
      { icon: '&#x270F;', label: t('cmd.writeArticle'), path: '/admin/articles/create', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'create 写文章 新建 new article' },
      { icon: '&#x1F4DD;', label: t('cmd.articleManage'), path: '/admin/articles', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'articles 文章管理' },
      { icon: '&#x1F3F7;', label: t('cmd.categoryManage'), path: '/admin/categories', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'categories 分类' },
      { icon: '&#x1F3F7;', label: t('cmd.tagManage'), path: '/admin/tags', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'tags 标签' },
      { icon: '&#x1F4BC;', label: t('cmd.projectManage'), path: '/admin/projects', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'projects 项目管理' },
      { icon: '&#x1F4E2;', label: t('cmd.announcementManage'), path: '/admin/announcements', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'announcements 公告' },
      { icon: '&#x1F5BC;', label: t('cmd.photowallManage'), path: '/admin/photowall', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'photowall 照片墙 相册 gallery' },
      { icon: '&#x2699;', label: t('cmd.siteSettings'), path: '/admin/settings', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'settings 设置 配置' },
    )
    if (authStore.isSuperAdmin) {
      list.push(
        { icon: '&#x1F916;', label: t('cmd.aiSettings'), path: '/admin/ai-settings', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'ai 人工智能 设置 config' },
        { icon: '&#9729;', label: t('cmd.ossSettings'), path: '/admin/oss-settings', group: t('cmd.groupAdmin'), shortcut: '', keywords: 'oss 阿里云 存储 配置 upload' },
      )
    }
  }
  return list
})

const filtered = computed(() => {
  if (!query.value) return commands.value
  const q = query.value.toLowerCase()
  return commands.value.filter(c =>
    c.label.toLowerCase().includes(q) ||
    c.group.toLowerCase().includes(q) ||
    c.keywords.toLowerCase().includes(q)
  )
})

const items = computed(() => mode.value==='web' ? hits.value : [...hits.value, ...filtered.value])
function clear() {
  clearTimeout(timer)
  pending?.abort()
  hits.value = []
  provider.value = error.value = ''
  searched.value = loading.value = false
  activeIndex.value = 0
}
function open() {
  clear()
  query.value = ''
  mode.value = 'site'
  box.value.showModal()
  inputRef.value.focus()
}
function close() { box.value?.close() }
function fill(word) { query.value = word; inputRef.value.focus() }
function switchTo(scope) { mode.value = scope; inputRef.value.focus() }
defineExpose({ open })

watch([query,mode], () => {
  clear()
  // Only the local article index is searched as the user types.
  if (query.value.trim() && mode.value==='site' && box.value?.open) {
    timer = setTimeout(submit, 300)
  }
}, {flush:'sync'})

async function submit() {
  const keyword = query.value.trim()
  if (!keyword || loading.value) return
  clear()
  pending = new AbortController()
  const controller = pending
  const web = mode.value==='web'
  loading.value = true
  try {
    const url = web ? '/api/site/web-search' : '/api/articles?size=6&keyword='+encodeURIComponent(keyword)
    const response = await fetch(url, {
      signal: AbortSignal.any([controller.signal,AbortSignal.timeout(12500)]),
      ...(web ? {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({query:keyword})} : {})
    })
    if (response.status===429) throw new Error('limited')
    if (!response.ok) throw new Error()
    const { code, data } = await response.json()
    if (controller.signal.aborted) return
    if (code!==200) throw new Error()
    if (web) {
      provider.value = data.provider
      hits.value = data.items.filter(hit=>/^https?:\/\//i.test(hit.url)).map(hit=>({
        label:hit.title, url:hit.url, detail:new URL(hit.url).hostname+' · '+hit.snippet
      }))
    } else {
      hits.value = data.content.map(post=>({
        path:{ name:'ArticleDetail', params:{ slug:post.slug || post.id } },
        label:locale.value==='en-US' && post.titleEn || post.title, group:t('cmd.articles'),
        detail:[post.categoryName,post.createdAt?.slice(0,10)].filter(Boolean).join(' · ')
      }))
    }
    searched.value = true
    activeIndex.value = 0
    list.value.scrollTop = 0
  } catch(e) {
    if (!controller.signal.aborted) error.value = e.message==='limited' ? 'limited' : 'failed'
  } finally {
    if (!controller.signal.aborted) loading.value = false
  }
}

function move(delta) {
  const n = items.value.length
  if (!n) return
  activeIndex.value = (activeIndex.value + delta + n) % n
  nextTick(()=>list.value?.querySelector('a.active')?.scrollIntoView({block:'nearest'}))
}
function visit(e,item) {
  if (item.url || e.ctrlKey || e.metaKey || e.shiftKey) return
  e.preventDefault()
  close()
  router.push(item.path)
}
function onEnter(e) {
  if (e.isComposing) return
  e.preventDefault()
  if (loading.value) return
  const active = list.value.querySelector('a.active')
  if (active) active.click()
  else submit()
}
function globalKeydown(e) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase()==='k') {
    e.preventDefault()
    if (box.value.open) close()
    else if (!document.querySelector('dialog[open]')) open()
  } else if (e.key==='/' && !e.ctrlKey && !e.metaKey && !e.altKey && !e.isComposing &&
      !document.querySelector('dialog[open]') && !e.target.isContentEditable &&
      !e.target.closest?.('input,textarea,select')) {
    e.preventDefault()
    open()
  }
}
watch(()=>router.currentRoute.value.fullPath, close)
onMounted(()=>document.addEventListener('keydown', globalKeydown))
onBeforeUnmount(()=>{ clear(); document.removeEventListener('keydown', globalKeydown) })
</script>

<style scoped>
dialog {
  width:min(620px,94vw); max-width:none; padding:0; margin:clamp(30px,14dvh,160px) auto auto;
  border:1px solid #d1f4ed73; border-radius:24px; color:#183c44;
  background:linear-gradient(145deg,#fafffd,#ebf6f4); box-shadow:0 38px 120px #031e3880
}
dialog::backdrop { background:#061f36a1; backdrop-filter:blur(13px) saturate(.82) }
.panel { display:flex; flex-direction:column; max-height:78dvh; padding:18px; gap:13px }
header, form, .topics, footer, button, a { display:flex; align-items:center; gap:8px }
button,input { font:inherit; color:inherit; border:0; background:none }
button { cursor:pointer; justify-content:center; border-radius:18px; padding:8px 15px; font-size:14px }
button:disabled { opacity:.55; cursor:default }
svg { width:18px; height:18px; fill:none; stroke:currentColor; stroke-linecap:round; stroke-width:1.7; flex:none }
header button[aria-pressed=true],form button { color:white; background:#106361 }
header .close { margin-left:auto; padding:0; width:34px; height:34px; font-size:24px }
form { background:#fff; border:1px solid #8dbbb5; border-radius:17px; padding:9px 10px 9px 16px; box-shadow:0 6px 20px #0a403610 }
form:focus-within { box-shadow:0 0 0 3px #3c979022 }
input { flex:1; min-width:0; outline:none; font-size:16px; padding:5px }
.topics { flex-wrap:wrap }
.topics button, kbd, .close { padding:5px 10px; background:#176b6310; font-size:12px }
.topics button:hover,.close:hover { background:#176b6326 }
small,p,footer { color:#466665; font-size:12px; margin:0 }
.results { overflow:auto; overscroll-behavior:contain; scrollbar-width:thin; min-height:0 }
.results:empty { display:none }
.results small,.results p { display:block; padding:7px 10px }
.panel .results a { padding:10px 12px; font-size:14px; color:inherit !important; border-radius:12px; text-decoration:none; gap:14px }
.active { background:#cfe9e3 }
a div { flex:1; min-width:0 }
a b,a div span { display:block; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; font-weight:550 }
a div span { font-size:12px; color:#466665; margin-top:4px; font-weight:400 }
.index, .arrow { color:#216963; font:14px Georgia }
footer { border-top:1px solid #32807828; padding-top:9px; justify-content:space-between }
kbd { border-radius:7px }
@media(prefers-reduced-motion:no-preference) {
  dialog[open] { animation:focus-in .34s cubic-bezier(.2,.85,.25,1.15) }
  .results a { animation:focus-in .25s ease-out }
  @keyframes focus-in { from { opacity:0; transform:translateY(12px) scale(.98) } }
}
@media(max-width:500px) { .panel { padding:12px; gap:9px } .topics { gap:3px } .topics button { padding:6px } }
</style>
