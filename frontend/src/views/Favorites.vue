<template>
  <div class="favorites-page">
    <h1 class="page-title fade-in-up">我的收藏</h1>
    <p class="page-desc fade-in-up fade-in-up-delay-1">收藏的文章保存在本地浏览器，无需登录</p>

    <div v-if="favorites.length" class="fav-list fade-in-up">
      <div v-for="f in favorites" :key="f.id" class="fav-item" @click="go(f.slug)">
        <div class="fav-cover-wrap">
          <img v-if="f.coverImage" :src="ossImg(f.coverImage)" class="fav-cover" :alt="f.title" loading="lazy" />
          <div v-else class="fav-cover fav-cover-empty">📄</div>
        </div>
        <div class="fav-info">
          <div class="fav-title">{{ f.title }}</div>
          <div class="fav-meta">{{ (f.createdAt || '').substring(0, 10) }}</div>
        </div>
        <button class="fav-remove" @click.stop="remove(f.id)" title="取消收藏">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
        </button>
      </div>
    </div>

    <p v-else class="empty fade-in-up">
      <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" style="margin: 0 auto 8px; display: block; opacity: .4"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>
      还没有收藏文章，浏览文章时点收藏即可
    </p>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useFavorites } from '../composables/useFavorites'
import { ossImg } from '../utils/oss'

const router = useRouter()
const { favorites, remove } = useFavorites()

function go(slug) {
  if (slug) router.push(`/articles/${slug}`)
}
</script>

<style scoped>
.page-title {
  font-size: 1.5rem;
  font-weight: 700;
  margin-bottom: 0.25rem;
}
.page-desc {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  margin-bottom: 1.5rem;
}
.fav-list {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}
.fav-item {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  padding: 0.7rem 0.9rem;
  background: var(--color-bg);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  cursor: pointer;
  transition: all var(--transition-fast);
}
.fav-item:hover {
  box-shadow: var(--shadow-card-hover);
  transform: translateY(-2px);
}
.fav-cover-wrap {
  width: 84px;
  height: 56px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
}
.fav-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.fav-cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-bg-muted);
  font-size: 1.2rem;
}
.fav-info {
  flex: 1;
  min-width: 0;
}
.fav-title {
  font-size: 0.95rem;
  font-weight: 500;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.fav-meta {
  font-size: 0.75rem;
  color: var(--color-text-tertiary);
  margin-top: 2px;
}
.fav-remove {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border: none;
  background: none;
  color: var(--color-text-tertiary);
  cursor: pointer;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all var(--transition-fast);
}
.fav-remove:hover {
  background: var(--color-bg-muted);
  color: var(--color-danger, #ef4444);
}
.empty {
  color: var(--color-text-tertiary);
  text-align: center;
  padding: 2.5rem 0;
  font-size: 0.9rem;
}
</style>
