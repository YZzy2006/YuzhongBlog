<template>
  <router-link class="entry" :class="{ condensed: compact }" :to="{ name: 'ArticleDetail', params: { slug: article.slug || article.id } }">
    <div v-if="!compact" class="art">
      <ArticleCover :custom="article.coverImage" :preset="preset" />
      <div class="badges">
        <svg v-if="article.isTop" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 3 12 12-5 1-3 3-3-4-6 6 5-7-4-3 3-3Z"/></svg>
        <span v-if="article.categoryName">{{ article.categoryName }}</span>
      </div>
    </div>
    <div class="copy">
      <div class="meta">
        <span v-if="compact && article.categoryName" class="category">{{ article.categoryName }}</span>
        <time :datetime="article.createdAt">
          <svg aria-hidden="true" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4m8-4v4M3 11h18"/></svg>
          {{ relativeDate(article.createdAt) }}
        </time>
        <span v-if="article.viewCount" class="reads">
          <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M2 12q10-16 20 0-10 16-20 0Z"/><circle cx="12" cy="12" r="3"/></svg>
          {{ article.viewCount }} {{ $t('home.reads') }}
        </span>
      </div>
      <h3>{{ title }}</h3>
      <p v-if="!compact && summary">{{ summary }}</p>
      <div v-if="!compact && article.tags?.length" class="tags">
        <span v-for="tag in article.tags.slice(0, 3)" :key="tag.id || tag.name"># {{ tag.name }}</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { relativeDate } from '../utils/date'
import ArticleCover from './ArticleCover.vue'
defineProps({ article: Object, title: String, summary: String, compact: Boolean, preset: Object })
</script>

<style scoped>
.entry {
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
  color: var(--ink) !important;
  background: var(--glass);
  border: 1px solid var(--edge);
  backdrop-filter: blur(21px) saturate(1.25);
  box-shadow: var(--lift);
  border-radius: 22px;
  text-decoration: none;
  transition: border-color .3s, box-shadow .3s;
}
.art { position: relative; overflow: hidden; aspect-ratio: 2.48; background: #14566c; }
.art > *:first-child { width: 100%; height: 100%; display: block; object-fit: cover; transition: transform 1s cubic-bezier(.2,.7,.15,1); }
.badges { position: absolute; inset: 14px 16px auto; display: flex; align-items: center; gap: 7px; }
.badges span, .badges svg { background: #0e203580; backdrop-filter: blur(12px); color: white; border-radius: 24px; border: 1px solid #ffffff52; }
.badges span { padding: 4px 12px; font-size: 12px; }
.badges svg { width: 29px; padding: 5px; fill: #ffe1ad; }
.copy { padding: 18px 22px 21px; display: flex; flex: 1; flex-direction: column; gap: 9px; }
.meta, time, .reads, .tags { display: flex; align-items: center; gap: 12px; }
.meta, .tags { font-size: 12px; color: var(--muted); }
.category, .tags span, .badges span { white-space: nowrap; text-overflow: ellipsis; overflow: hidden; }
.category { color: var(--tint); font-weight: 700; max-width: 42%; }
time, .reads { flex-shrink: 0; gap: 5px; }
.reads { margin-left: auto; }
.meta svg { width: 15px; fill: none; stroke: currentColor; stroke-width: 1.7; }
h3, p { display: -webkit-box; -webkit-box-orient: vertical; overflow: hidden; overflow-wrap: anywhere; -webkit-line-clamp: 2; }
h3 { font-size: 19px; line-height: 1.5; transition: color .25s; }
p { margin: 0; font-size: 14px; line-height: 1.75; color: var(--muted); }
.tags { color: var(--tint); margin-top: auto; padding-top: 7px; }
.condensed { border-radius: 16px; }
.condensed .copy { padding: 16px 20px; }
.condensed h3 { font-size: 16px; }
.entry:is(:hover,:focus-visible) { border-color: white; box-shadow: 0 10px 36px #09223c42; }
.entry:is(:hover,:focus-visible) h3 { color: var(--tint); }
@media (prefers-reduced-motion: no-preference) {
  .entry:hover .art > :first-child { transform: scale(1.09); }
  @supports (animation-timeline: view()) {
    .art {
      animation: uncover linear both;
      animation-timeline: view();
      animation-range: entry 0% entry 55%;
    }
    @keyframes uncover { from { clip-path: inset(0 0 35% 0 round 0 0 50% 50%); } to { clip-path: inset(0); } }
  }
}
@media (min-width: 900px) {
  .condensed .copy { flex-direction: row-reverse; align-items: center; justify-content: space-between; gap: 20px; }
  .condensed .meta { max-width: 55%; flex-shrink: 0; }
}
@media (max-width: 480px) {
  .copy { padding: 16px; }
  h3 { font-size: 17px; }
  .meta { gap: 8px; }
}
</style>
