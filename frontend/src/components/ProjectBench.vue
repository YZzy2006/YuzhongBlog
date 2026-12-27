<template>
  <div class="bench" v-if="selected">
    <div class="directory" :aria-label="$t('projects.title')" role="group">
      <button v-for="item in items" :key="item.id" :aria-pressed="item.id === selected.id" @click="picked = item.id">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 6Q3 4 5 4H10L13 7H20Q21 7 21 9V18Q21 20 19 20H5Q3 20 3 18ZM3 10H21"/></svg>
        <span>{{ item.name }}</span>
      </button>
    </div>
    <section class="preview" :key="selected.id">
      <div class="window">
        <div class="chrome"><i></i><i></i><i></i><b>{{ selected.name }}</b></div>
        <router-link :to="'/projects/'+selected.id" :aria-label="selected.name">
          <ArticleCover :custom="shot || selected.coverImage" :preset="projectArt[selected.id % projectArt.length]" />
          <span>↗</span>
        </router-link>
      </div>
      <div class="spec">
        <router-link :to="'/projects/'+selected.id"><h2>{{ selected.name }}</h2></router-link>
        <p>{{ stripMarkdown(selected.subtitle || selected.description || '') }}</p>
        <div class="tools"><span v-for="tech in tags" :key="tech">{{ tech }}</span></div>
        <div class="shots" v-if="shots.length">
          <button v-for="url in shots" :key="url" :aria-pressed="url===shot" @click="shot = shot===url ? '' : url">
            <img :src="ossImg(url)" :alt="selected.name" @error="broken.add(url)" loading="lazy">
          </button>
        </div>
        <router-link class="more" :to="'/projects/'+selected.id">{{ $t('gallery.openProject') }} ↗</router-link>
      </div>
    </section>
  </div>
</template>
<script setup>
import { ref, computed, watch } from 'vue'
import ArticleCover from './ArticleCover.vue'
import { projectArt } from '../utils/articleCovers'
import { stripMarkdown } from '../utils/stripMarkdown'
import { ossImg } from '../utils/oss'
const props = defineProps({ items:Array, screenshots:Function, technologies:Function })
const picked = ref(null)
const selected = computed(() => props.items.find(item => item.id === picked.value) || props.items[0])
const broken = ref(new Set())
const shot = ref('')
watch(selected, () => { shot.value = '' })
const shots = computed(() => props.screenshots(selected.value).filter(url => !broken.value.has(url)).slice(0,5))
const tags = computed(() => [...new Set(props.technologies(selected.value.techStack))])
</script>
<style scoped>
.bench { display:grid; grid-template-columns:minmax(175px,24%) 1fr; border-radius:22px; overflow:hidden; background:var(--surface); border:1px solid var(--line); margin-bottom:26px }
.directory { display:flex; flex-direction:column; padding:12px; gap:5px; background:linear-gradient(150deg,#1c3a4b,#0c1d31); max-height:440px; overflow:auto; scrollbar-width:thin }
.directory button { color:#d1dfe7; font-size:14px; border:1px solid transparent; background:none; border-radius:11px; display:flex; gap:10px; align-items:center; text-align:left; padding:13px 10px; cursor:pointer }
.directory svg { width:21px; flex:none; stroke:#9fcac9; stroke-width:1.6; fill:none }
.directory span { overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
.directory button:hover { background:#ffffff12 }
.directory button[aria-pressed=true] { background:#d6fff71f; border-color:#85cfcb52; color:white }
.directory button[aria-pressed=true] svg { fill:#80d4cd55 }
.preview { padding:clamp(16px,2vw,32px); display:grid; gap:24px; align-items:center; grid-template-columns:1.15fr 1fr; background:radial-gradient(circle at 15% 5%,var(--glint),transparent 60%); min-width:0 }
.window { min-width:0; border-radius:12px; overflow:hidden; background:#142736; box-shadow:0 15px 30px #07182c35,0 0 0 1px #88aab766; transform:perspective(940px) rotateY(7deg) rotateX(2deg) }
.chrome { display:flex; align-items:center; gap:6px; padding:12px }
.chrome i { width:8px; height:8px; border-radius:50%; background:#ed9078; flex:none }
.chrome i:nth-child(2) { background:#ffd69d }
.chrome i:nth-child(3) { background:#70d3bc }
.chrome b { font:12px/1.5 system-ui; color:#dbe7f4; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; margin:auto }
.window a { display:block; position:relative }
.window a span { position:absolute; right:12px; bottom:12px; border-radius:50%; background:#0c1d31bf; color:white; display:grid; place-items:center; width:36px; height:36px }
.window .article-cover { aspect-ratio:1.45 }
.window :deep([data-cover=upload] img) { object-fit:contain }
.spec { min-width:0; overflow-wrap:anywhere }
.spec a { color:var(--ink); text-decoration:none }
.spec h2 { font-size:clamp(19px,1.65vw,26px); line-height:1.4 }
.spec p { margin:12px 0; font-size:14px; line-height:1.75; color:var(--muted); display:-webkit-box; -webkit-line-clamp:4; -webkit-box-orient:vertical; overflow:hidden }
.tools,.shots { display:flex; gap:6px; flex-wrap:wrap }
.tools span { font:12px/1.45 system-ui; border-radius:5px; padding:3px 7px; color:var(--tint); background:var(--glint) }
.shots button { padding:0; margin-top:12px; border:2px solid var(--line); border-radius:6px; overflow:hidden; width:16%; cursor:pointer }
.shots button[aria-pressed=true] { border-color:var(--tint) }
.shots img { width:100%; aspect-ratio:1.25; object-fit:cover; display:block }
.spec .more { display:inline-block; margin-top:20px; color:var(--tint); font-size:14px; font-weight:600 }
@media(max-width:960px){ .preview { grid-template-columns:1fr } .window .article-cover { aspect-ratio:2.2 } .directory { max-height:560px } }
@media(max-width:720px){ .bench { grid-template-columns:minmax(0,1fr) } .directory { flex-direction:row; padding:8px; scroll-snap-type:x proximity } .directory button { flex:none; padding:8px 11px; max-width:75%; scroll-snap-align:start } .window { transform:none } .preview { gap:16px } }
@media(prefers-reduced-motion:no-preference) {
 .preview { animation:unfold .36s ease-out }
 .window { transition:transform .45s }
 .window:hover { transform:perspective(940px) rotateY(0) }
 @keyframes unfold { from { opacity:.45; transform:translateY(6px) } }
}
</style>
