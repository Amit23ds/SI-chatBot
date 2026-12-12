
<script setup lang="ts">
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'

import type {
  DisplayMessage,
} from '@/composables/useChat'

const props = defineProps<{
  message: DisplayMessage
}>()

const markdown = new MarkdownIt({
  html: false,
  breaks: true,
  linkify: false,
  typographer: false,
})

const formattedContent = computed(() => {
  const html = markdown.render(
    props.message.content,
  )

  return DOMPurify.sanitize(html, {
    ALLOWED_TAGS: [
      'p', 'br', 'strong', 'em', 's',
      'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
      'ul', 'ol', 'li',
      'table', 'thead', 'tbody',
      'tr', 'th', 'td',
      'blockquote', 'pre', 'code', 'hr',
    ],
    ALLOWED_ATTR: ['start'],
    ALLOW_DATA_ATTR: false,
    ALLOW_ARIA_ATTR: false,
  })
})
</script>

<template>
  <article
    class="message-row"
    :class="{
      'message-user': message.role === 'USER',
      'message-assistant':
        message.role === 'ASSISTANT',
    }"
  >
    <div
      class="message-avatar"
      aria-hidden="true"
    >
      {{ message.role === 'USER' ? 'U' : '✦' }}
    </div>

    <div class="message-body">
      <div class="message-author">
        {{
          message.role === 'USER'
            ? 'You'
            : 'Compass AI'
        }}
      </div>

      <div
        class="message-bubble"
        :class="{
          'message-warning':
            message.status === 'BLOCKED' ||
            message.status === 'FALLBACK' ||
            message.status === 'UNAVAILABLE',
        }"
      >
        <span
          v-if="message.status === 'BLOCKED'"
          class="message-status"
        >
          Safety guardrail
        </span>

        <span
          v-else-if="message.status === 'FALLBACK'"
          class="message-status"
        >
          Safe fallback
        </span>

        <span
          v-else-if="message.status === 'UNAVAILABLE'"
          class="message-status"
        >
          Assistant unavailable
        </span>

        <div
          v-if="message.role === 'USER'"
          class="message-text"
        >
          {{ message.content }}
        </div>

        <!-- eslint-disable-next-line vue/no-v-html -->
        <div
          v-else
          class="message-text markdown-content"
          v-html="formattedContent"
        ></div>
      </div>
    </div>
  </article>
</template>

<style scoped>
.markdown-content {
  white-space: normal;
  overflow-x: auto;
  line-height: 1.8;
}

.markdown-content :deep(p) {
  margin: 0 0 12px;
}

.markdown-content :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-content :deep(strong) {
  color: #f1f5f9;
  font-weight: 700;
}

.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3),
.markdown-content :deep(h4) {
  margin: 18px 0 10px;
  color: #f1f5f9;
  line-height: 1.4;
}

.markdown-content :deep(h1) {
  font-size: 23px;
}

.markdown-content :deep(h2) {
  font-size: 20px;
}

.markdown-content :deep(h3) {
  font-size: 17px;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  margin: 10px 0 16px;
  padding-left: 24px;
}

.markdown-content :deep(li) {
  margin: 5px 0;
}

.markdown-content :deep(li::marker) {
  color: var(--accent);
}

.markdown-content :deep(table) {
  width: 100%;
  margin: 16px 0;
  border-collapse: collapse;
  font-size: 13px;
}

.markdown-content :deep(th),
.markdown-content :deep(td) {
  padding: 10px 12px;
  border: 1px solid var(--border);
  text-align: left;
  vertical-align: top;
}

.markdown-content :deep(th) {
  background: #263449;
  color: #f1f5f9;
  font-weight: 600;
}

.markdown-content :deep(blockquote) {
  margin: 14px 0;
  padding: 10px 16px;
  border-left: 3px solid var(--accent);
  background: #1e293b;
  color: var(--muted);
}

.markdown-content :deep(code) {
  padding: 2px 5px;
  border-radius: 4px;
  background: #263449;
  color: #5eead4;
  font-size: 0.9em;
}

.markdown-content :deep(pre) {
  padding: 14px;
  overflow-x: auto;
  border-radius: 8px;
  background: #0b1120;
}

.markdown-content :deep(pre code) {
  padding: 0;
  background: transparent;
}

.markdown-content :deep(hr) {
  margin: 18px 0;
  border: none;
  border-top: 1px solid var(--border);
}
</style>
