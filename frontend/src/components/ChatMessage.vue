
<script setup lang="ts">
import type {
  DisplayMessage,
} from '@/composables/useChat'

defineProps<{
  message: DisplayMessage
}>()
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

        <div class="message-text">
          {{ message.content }}
        </div>
      </div>
    </div>
  </article>
</template>
