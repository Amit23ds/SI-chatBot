
<script setup lang="ts">
import {
  computed,
  nextTick,
  onMounted,
  ref,
  watch,
} from 'vue'

import ChatInput from '@/components/ChatInput.vue'
import ChatMessage from '@/components/ChatMessage.vue'
import ChatSidebar from '@/components/ChatSidebar.vue'
import PreferencePanel from '@/components/PreferencePanel.vue'
import InvestmentCatalog from '@/components/InvestmentCatalog.vue'

import { useChat } from '@/composables/useChat'

const {
  conversationId,
  conversations,
  messages,
  loading,
  navigating,
  busy,
  error,
  initialize,
  createConversation,
  selectConversation,
  deleteConversation,
  sendMessage,
} = useChat()

const draft = ref('')
const sidebarOpen = ref(false)
const preferencesOpen = ref(false)
const catalogOpen = ref(false)

const interactionBusy = computed(
  () => busy.value || preferencesOpen.value || catalogOpen.value,
)

const chatArea = ref<HTMLElement | null>(null)

const suggestions = [
  {
    icon: '◈',
    title: 'Explore opportunities',
    description: 'Discover available investments',
    prompt: 'What investment opportunities are available?',
  },
  {
    icon: '⇄',
    title: 'Compare investments',
    description: 'Understand risks and trade-offs',
    prompt: 'Compare OPP-101 and OPP-102, including their exit conditions.',
  },
  {
    icon: '⊞',
    title: 'Check affordability',
    description: 'Explore what your budget allows',
    prompt: 'I have a budget of 100000. How many units of OPP-101 can I afford?',
  },
  {
    icon: '◎',
    title: 'Understand risks',
    description: 'Learn about liquidity and capital loss',
    prompt: 'What are the risks and exit conditions of OPP-103?',
  },
]

onMounted(() => {
  void initialize()
})

function openCatalog() {
  if (interactionBusy.value) return

  catalogOpen.value = true
  sidebarOpen.value = false
}

async function askFromCatalog(message: string) {
  catalogOpen.value = false
  await submit(message)
}

function openPreferences() {
  if (interactionBusy.value || !conversationId.value) return

  preferencesOpen.value = true
  sidebarOpen.value = false
}

function closePreferences() {
  preferencesOpen.value = false
}

async function submit(message = draft.value) {
  if (interactionBusy.value || !message.trim()) {
    return
  }

  const text = message.trim()

  draft.value = ''

  const success = await sendMessage(text)

  if (!success && !draft.value) {
    draft.value = text
  }
}

async function handleNewChat() {
  if (interactionBusy.value) return

  if (await createConversation()) {
    draft.value = ''
    sidebarOpen.value = false
  }
}

async function handleSelect(id: string) {
  if (interactionBusy.value) return

  if (id === conversationId.value) {
    sidebarOpen.value = false
    return
  }

  if (await selectConversation(id)) {
    draft.value = ''
    sidebarOpen.value = false
  }
}

async function handleDelete(id: string) {
  if (interactionBusy.value) return

  const confirmed = window.confirm(
    'Delete this conversation and its saved preferences? This cannot be undone.',
  )

  if (!confirmed) return

  const deletingActive =
    id === conversationId.value

  const deleted = await deleteConversation(id)

  if (deleted && deletingActive) {
    draft.value = ''
  }
}

watch(
  [
    conversationId,
    () => messages.value.length,
    loading,
    preferencesOpen,
    catalogOpen,
  ],
  async () => {
    await nextTick()

    if (chatArea.value) {
      chatArea.value.scrollTop =
        (preferencesOpen.value || catalogOpen.value)
          ? 0
          : chatArea.value.scrollHeight
    }
  },
)
</script>

<template>
  <div class="workspace">
    <button
      v-if="sidebarOpen"
      class="sidebar-backdrop"
      aria-label="Close conversation navigation"
      @click="sidebarOpen = false"
    ></button>

    <div
      id="conversation-navigation"
      class="sidebar-wrapper"
      :class="{ 'sidebar-open': sidebarOpen }"
    >
      <ChatSidebar
        :conversations="conversations"
        :active-id="conversationId"
        :busy="interactionBusy"
        @create="handleNewChat"
        @select="handleSelect"
        @remove="handleDelete"
        @close="sidebarOpen = false"
      />
    </div>

    <div class="app-shell">
      <header class="app-header">
        <div class="brand-group">
          <button
            class="menu-button"
            aria-label="Open conversations"
            aria-controls="conversation-navigation"
            :aria-expanded="sidebarOpen"
            :disabled="preferencesOpen || catalogOpen"
            @click="sidebarOpen = true"
          >
            ☰
          </button>

          <div
            class="brand-icon"
            aria-hidden="true"
          >
            ✦
          </div>

          <div>
            <h1>SmartInvest Compass</h1>
            <p>AI investment decision assistant</p>
          </div>
        </div>

        <div class="header-actions">
          <button
            class="preferences-button catalog-button"
            type="button"
            :disabled="interactionBusy"
            @click="openCatalog"
          >
            ◈ Explore
          </button>
          <button
            class="preferences-button"
            type="button"
            :disabled="
              busy ||
              preferencesOpen ||
              catalogOpen ||
              !conversationId
            "
            :title="
              conversationId
                ? 'Edit investor preferences'
                : 'Start a new chat to set preferences'
            "
            @click="openPreferences"
          >
            ⚙ Preferences
          </button>

          <span class="demo-label">
            Fictional data
          </span>
        </div>
      </header>

      <main
        ref="chatArea"
        class="chat-area"
      >
        <InvestmentCatalog
          v-if="catalogOpen"
          @close="catalogOpen = false"
          @ask="askFromCatalog"
        />

        <PreferencePanel
          v-else-if="preferencesOpen && conversationId"
          :key="conversationId"
          :conversation-id="conversationId"
          @close="closePreferences"
        />

        <div
          v-else-if="navigating"
          class="history-loading"
          role="status"
        >
          Loading conversation...
        </div>

        <div
          v-else-if="messages.length === 0"
          class="welcome-screen"
        >
          <div
            class="welcome-icon"
            aria-hidden="true"
          >
            ✦
          </div>

          <span class="eyebrow">
            YOUR INVESTMENT COMPANION
          </span>

          <h2>Invest with clarity.</h2>

          <p class="welcome-description">
            Understand investment opportunities,
            compare risks and explore your options
            before making a decision.
          </p>

          <div class="suggestion-grid">
            <button
              v-for="suggestion in suggestions"
              :key="suggestion.title"
              class="suggestion-card"
              :disabled="interactionBusy"
              @click="submit(suggestion.prompt)"
            >
              <span class="suggestion-icon">
                {{ suggestion.icon }}
              </span>

              <strong>{{ suggestion.title }}</strong>

              <span>
                {{ suggestion.description }}
              </span>
            </button>
          </div>
        </div>

        <section
          v-else
          class="message-list"
          role="log"
          aria-label="Conversation"
          aria-live="polite"
        >
          <ChatMessage
            v-for="message in messages"
            :key="message.id"
            :message="message"
          />

          <div
            v-if="loading"
            class="typing-indicator"
            role="status"
          >
            <span class="typing-dot"></span>
            <span class="typing-dot"></span>
            <span class="typing-dot"></span>

            <span class="typing-label">
              Compass AI is working...
            </span>
          </div>
        </section>
      </main>

      <div class="composer-container">
        <div
          v-if="error"
          class="error-banner"
          role="alert"
        >
          {{ error }}
          Check the conversation before retrying.
        </div>

        <ChatInput
          v-model="draft"
          :loading="interactionBusy"
          @send="submit()"
        />

        <footer class="financial-disclaimer">
          Assessment purpose only. Fictional investment data.
          Returns are not guaranteed and capital may be lost.
          Currency and return period are unspecified.
        </footer>
      </div>
    </div>
  </div>
</template>

<style scoped>
.workspace {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
}

.sidebar-wrapper {
  min-height: 0;
}

.app-shell {
  min-width: 0;
}

.menu-button {
  display: none;
  flex-shrink: 0;
  padding: 7px;
  border: 1px solid var(--border);
  border-radius: 7px;
  background: var(--surface);
  color: var(--text);
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  flex-shrink: 0;
}

.preferences-button {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
  color: var(--text);
  font-size: 12px;
  font-weight: 600;
}

.preferences-button:hover:not(:disabled) {
  background: var(--surface-hover);
  border-color: var(--accent-dark);
}

.sidebar-backdrop {
  display: none;
}

.history-loading {
  display: grid;
  place-items: center;
  min-height: 150px;
  color: var(--muted);
  font-size: 14px;
}

@media (max-width: 760px) {
  .workspace {
    grid-template-columns: minmax(0, 1fr);
  }

  .menu-button {
    display: block;
  }

  .sidebar-wrapper {
    display: none;
    position: fixed;
    inset: 0 auto 0 0;
    width: min(280px, 85vw);
    z-index: 30;
  }

  .sidebar-wrapper.sidebar-open {
    display: block;
  }

  .sidebar-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    border: none;
    background: rgb(0 0 0 / 60%);
    z-index: 20;
  }

  .brand-group {
    gap: 8px;
  }

  .brand-icon {
    display: none;
  }

  .header-actions {
    gap: 6px;
  }

  .preferences-button {
    padding: 7px 9px;
    font-size: 11px;
  }
}

@media (max-width: 520px) {
  .header-actions .demo-label {
    display: none;
  }
}
@media (max-width: 600px) {
  .app-header {
    flex-wrap: wrap;
  }

  .header-actions {
    flex-wrap: wrap;
  }
}
</style>
