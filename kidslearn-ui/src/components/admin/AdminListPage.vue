<template>
  <section class="admin-list-page" :class="{ 'admin-list-page--compact': compactResults }" data-layout="list">
    <div class="admin-list-page__heading"><slot name="heading" /></div>
    <div v-if="$slots.filters" class="admin-list-page__filters"><slot name="filters" /></div>
    <slot name="before-results" />
    <section class="admin-list-page__results" aria-label="列表结果"><slot /></section>
    <slot name="overlays" />
  </section>
</template>

<script setup lang="ts">
defineProps<{ compactResults?: boolean }>()
</script>

<style scoped>
.admin-list-page { display:flex;flex-direction:column;gap:var(--admin-section-gap);width:100%;min-width:0;min-height:0;height:100%;overflow:auto; }
.admin-list-page__heading,.admin-list-page__filters { min-width:0;flex:none; }
.admin-list-page__heading :deep(.admin-page-header),.admin-list-page__filters :deep(.admin-filter-bar) { margin-bottom:0; }
.admin-list-page__results { display:flex;flex:1;flex-direction:column;min-height:230px;min-width:0;padding:var(--admin-list-padding);border-radius:var(--radius-card);border:1px solid var(--admin-border);box-shadow:var(--admin-shadow);background:var(--admin-surface);overflow:auto;overscroll-behavior:contain; }
.admin-list-page--compact .admin-list-page__results { flex:0 0 auto;min-height:0;overflow:visible; }
.admin-list-page__results :deep(.el-table) { width:100%;border:1px solid var(--admin-border);border-radius:var(--radius-control); }
.admin-list-page__results :deep(.el-table th.el-table__cell) { font-size:12px; }
.admin-list-page__results :deep(.el-pagination) { margin-top:var(--space-3)!important;justify-content:flex-end;flex:none; }
@media(max-width:767px) {
 .admin-list-page { overflow:visible;height:auto; }
 .admin-list-page__results { overflow:visible;min-height:0; }
 .admin-list-page__results :deep(.el-pagination) { justify-content:flex-start!important; }
}
</style>
