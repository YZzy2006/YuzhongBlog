<template>
  <div class="about-page">
    <JournalVista scene="study" :title="$t('about.title')">
      <template #caption><AboutProfileCard :site="site" @open="profileVisible=true"/></template>
    </JournalVista>
    <AboutProfileModal v-model="profileVisible" />
    <div class="workbench">
    <div class="readme">
      <div class="editor-title" aria-hidden="true"><i></i>README.md</div>
      <p class="intro">{{ $t('about.intro') }}</p>
      <p>{{ $t('about.description') }}</p>
      <ul>
        <li>{{ $t('about.item1') }}</li>
        <li>{{ $t('about.item2') }}</li>
        <li>{{ $t('about.item3') }}</li>
      </ul>
    </div>

    <div class="toolbox">
      <h2>{{ $t('about.techStack') }}</h2>
      <StackDiagram />
    </div>

    </div>
    <div id="contact" class="contact-strip">
      <h2>{{ $t('about.contact') }}</h2>
      <p class="contact-text">{{ $t('about.contactText') }}</p>
      <div class="contact-list">
        <div class="contact-item" v-if="contacts.github">
          <span class="contact-label">{{ $t('about.github') }}</span>
          <a v-if="githubHref" :href="githubHref" target="_blank" rel="noopener noreferrer" class="contact-value contact-link">{{ contacts.github }}</a>
          <span v-else class="contact-value">{{ contacts.github }}</span>
        </div>
        <div class="contact-item" v-if="contacts.qqEmail">
          <span class="contact-label">{{ $t('about.qqEmail') }}</span>
          <a :href="'mailto:' + contacts.qqEmail" class="contact-value contact-link">{{ contacts.qqEmail }}</a>
        </div>
        <div class="contact-item" v-if="contacts.gmail">
          <span class="contact-label">Gmail</span>
          <a :href="'mailto:' + contacts.gmail" class="contact-value contact-link">{{ contacts.gmail }}</a>
        </div>
        <div class="contact-item" v-if="showOtherEmail">
          <span class="contact-label">{{ $t('about.email') }}</span>
          <a :href="'mailto:' + contacts.email" class="contact-value contact-link">{{ contacts.email }}</a>
        </div>
        <div class="contact-item" v-if="contacts.qq">
          <span class="contact-label">{{ $t('about.qq') }}</span>
          <span class="contact-value">{{ contacts.qq }}</span>
        </div>
        <div class="contact-item" v-if="contacts.wechat">
          <span class="contact-label">{{ $t('about.wechat') }}</span>
          <span class="contact-value">{{ contacts.wechat }}</span>
        </div>
        <div class="contact-item" v-if="!hasContacts">
          <span class="contact-value">{{ $t('about.tbd') }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import StackDiagram from '../components/StackDiagram.vue'
import JournalVista from '../components/JournalVista.vue'
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
const route = useRoute()
import AboutProfileCard from '../components/AboutProfileCard.vue'
import AboutProfileModal from '../components/AboutProfileModal.vue'
import request from '../utils/request'

import { normalizeContacts, safeContactLink } from '../utils/socialContacts'

const site = ref(null)
const profileVisible = ref(false)
const contacts = ref(normalizeContacts())
const githubHref = computed(() => safeContactLink(contacts.value.github))
const showOtherEmail = computed(() => contacts.value.email && ![contacts.value.qqEmail, contacts.value.gmail]
  .some(email => email.toLowerCase() === contacts.value.email.toLowerCase()))
const hasContacts = computed(() => Object.values(contacts.value).some(Boolean))

onMounted(async () => {
  if (route.hash === '#contact') document.getElementById('contact')?.scrollIntoView()
  try {
    const data = await request.get('/api/site/info')
    site.value = data
    const extra = data.extraSettings || {}
    contacts.value = normalizeContacts(extra)
  } catch { /* ignore */ }
})
</script>

<style scoped>
.workbench { width:min(88%,1840px); margin:clamp(26px,4vw,80px) auto; display:grid; grid-template-columns:minmax(0,2fr) minmax(0,3fr); gap:5vw; align-items:center }
.readme {
  color:var(--ink); background:var(--surface); border:1px solid var(--line); border-radius:15px;
  font-size:clamp(15px,1.04vw,20px); line-height:1.95; overflow:hidden;
  transform:perspective(1400px) rotateY(6deg) rotateZ(-1deg);
  box-shadow:-4px 7px 0 var(--line), 0 20px 52px #081e3426; padding:0 7% 6%;
}
.editor-title { font:15px/46px Consolas,monospace; color:#d5e4ea; background:#112434; border-bottom:1px solid #51748880; margin:0 -9% 6%; text-align:center }
.editor-title i { position:absolute; left:20px; top:18px; border-radius:50%; height:10px; width:10px; background:#fc8569; box-shadow:18px 0 #ffcf72,36px 0 #6cd5c5 }
.intro { font-weight:700; font-size:1.14em; margin-bottom:.6em }
.intro::before { content:'# '; color:var(--tint); font-family:monospace }
.readme ul { list-style:none; padding:0; margin-top:.6em }
.readme li::before { content:'–'; color:var(--tint); margin-right:.85em }
@media (prefers-reduced-motion:no-preference) and (hover:hover) {
  .readme { transition:transform .4s }
  .readme:hover { transform:perspective(1400px) rotateY(0) translateY(-4px) }
}
h2 { font-size:clamp(20px,1.55vw,28px); margin-bottom:14px; color:var(--ink) }
.contact-strip { width:min(88%,1840px); margin:auto; scroll-margin-top:90px; border-top:1px solid var(--line); padding:30px 0; line-height:2 }
.contact-list { display:flex; flex-wrap:wrap; gap:5px 32px }
.contact-label { margin-right:10px; color:var(--muted) }
.contact-value { overflow-wrap:anywhere; color:var(--tint) }
@media(max-width:1040px) {
  .workbench { grid-template-columns:100%; gap:42px; max-width:800px; margin-top:48px }
}
@media(max-width:740px) { .readme { transform:none; position:relative } }
</style>
