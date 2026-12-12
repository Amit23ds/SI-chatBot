
<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'

import ChatInput from '@/components/ChatInput.vue'
import ChatMessage from '@/components/ChatMessage.vue'

import { useChat } from '@/composables/useChat'

const {
  messages,
  loading,
  error,
  sendMessage,
} = useChat()

const draft = ref('')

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

async function submit(message = draft.value) {
  if (loading.value || !message.trim()) {
    return
  }

  const text = message.trim()

  draft.value = ''

  const success = await sendMessage(text)

  if (!success && !draft.value) {
    draft.value = text
  }
}

watch(
  [() => messages.value.length, loading],
  async () => {
    await nextTick()

    if (chatArea.value) {
      chatArea.value.scrollTop =
        chatArea.value.scrollHeight
    }
  },
)
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="brand-group">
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

      <span class="demo-label">
        Fictional data
      </span>
    </header>

    <main
      ref="chatArea"
      class="chat-area"
    >
      <div
        v-if="messages.length === 0"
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
            :disabled="loading"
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
        Your request may not have completed.
      </div>

      <ChatInput
        v-model="draft"
        :loading="loading"
        @send="submit()"
      />

      <footer class="financial-disclaimer">
          Assessment purpose only. Fictional investment data. Returns are not guaranteed and capital may be lost. Currency and return period are unspecified.
      </footer>
    </div>
  </div>
</template>
