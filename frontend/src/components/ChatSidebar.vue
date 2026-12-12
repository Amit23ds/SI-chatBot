
<script setup lang="ts">
import type { Conversation } from '@/types'

defineProps<{
  conversations: Conversation[]
  activeId: string | null
  busy: boolean
}>()

const emit = defineEmits<{
  create: []
  select: [id: string]
  remove: [id: string]
  close: []
}>()

function formatDate(value: string) {
  return new Date(value).toLocaleDateString(
    'en-IN',
    {
      day: 'numeric',
      month: 'short',
    },
  )
}
</script>

<template>
  <aside class="chat-sidebar" aria-label="Saved conversations">
    <div class="sidebar-brand">
      <div>
        <strong>SMARTINVEST</strong>
        <span>Compass AI</span>
      </div>

      <button
        class="sidebar-close"
        aria-label="Close sidebar"
        @click="emit('close')"
      >
        ×
      </button>
    </div>

    <button
      class="new-chat-button"
      :disabled="busy"
      @click="emit('create')"
    >
      + New chat
    </button>

    <div class="sidebar-label">
      Recent conversations
    </div>

    <div class="conversation-list">
      <p
        v-if="conversations.length === 0"
        class="empty-history"
      >
        No saved conversations.
        Start a new chat to explore investments.
      </p>

      <div
        v-for="conversation in conversations"
        :key="conversation.id"
        class="conversation-item"
        :class="{
          active: conversation.id === activeId,
        }"
      >
        <button
          class="conversation-select"
          :disabled="busy"
          :title="conversation.title"
          :aria-current="
            conversation.id === activeId
              ? 'true'
              : undefined
          "
          @click="emit('select', conversation.id)"
        >
          <span class="conversation-title">
            {{ conversation.title }}
          </span>

          <span class="conversation-date">
            {{ formatDate(conversation.updatedAt) }}
          </span>
        </button>

        <button
          class="conversation-delete"
          :disabled="busy"
          :aria-label="`Delete ${conversation.title}`"
          title="Delete conversation"
          @click="emit('remove', conversation.id)"
        >
          ×
        </button>
      </div>
    </div>

    <div class="sidebar-footer">
      <strong>Compass AI</strong>
      <span>Fictional data · Assessment only</span>
    </div>
  </aside>
</template>

<style scoped>
.chat-sidebar {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
  min-height: 0;
  padding: 20px 14px;
  background: var(--surface);
  border-right: 1px solid var(--border);
}

.sidebar-brand {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 8px 14px;
}

.sidebar-brand strong {
  display: block;
  color: var(--accent);
  font-size: 12px;
  letter-spacing: 2px;
}

.sidebar-brand span {
  display: block;
  margin-top: 5px;
  color: var(--muted);
  font-size: 12px;
}

.sidebar-close {
  display: none;
  border: none;
  background: transparent;
  color: var(--text);
  font-size: 24px;
}

.new-chat-button {
  width: 100%;
  padding: 12px;
  border: none;
  border-radius: 10px;
  background: var(--accent-dark);
  color: white;
  font-size: 14px;
  font-weight: 600;
  text-align: left;
}

.new-chat-button:hover:not(:disabled) {
  background: #0d9488;
}

.sidebar-label {
  padding: 8px 8px 0;
  color: var(--muted);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 1px;
}

.conversation-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.empty-history {
  padding: 8px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
}

.conversation-item {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 5px;
  border: 1px solid transparent;
  border-radius: 9px;
}

.conversation-item:hover {
  background: var(--surface-hover);
}

.conversation-item.active {
  background: #263449;
  border-color: #36506a;
}

.conversation-select {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
  padding: 12px 9px;
  border: none;
  background: transparent;
  color: var(--text);
  text-align: left;
}

.conversation-title {
  display: block;
  width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

.conversation-date {
  color: var(--muted);
  font-size: 11px;
}

.conversation-delete {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  margin-right: 5px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--muted);
  font-size: 19px;
}

.conversation-delete:hover:not(:disabled) {
  background: #451a1a;
  color: #fca5a5;
}

.sidebar-footer {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 8px 4px;
  border-top: 1px solid var(--border);
  font-size: 12px;
}

.sidebar-footer span {
  color: var(--muted);
  font-size: 10px;
}

@media (max-width: 760px) {
  .sidebar-close {
    display: block;
  }
}
</style>
