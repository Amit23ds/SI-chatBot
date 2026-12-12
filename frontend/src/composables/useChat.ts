
import { computed, ref } from 'vue'

import {
  chatApi,
  conversationApi,
} from '@/api/client'

import type {
  ChatStatus,
  Conversation,
  ConversationMessage,
  MessageRole,
} from '@/types'

export interface DisplayMessage {
  id: string
  role: MessageRole
  content: string
  status: ChatStatus | null
}

export function useChat() {
  const conversationId = ref<string | null>(null)

  const conversations = ref<Conversation[]>([])
  const messages = ref<DisplayMessage[]>([])

  const loading = ref(false)
  const navigating = ref(false)
  const error = ref('')

  const busy = computed(
    () => loading.value || navigating.value,
  )

  let nextMessageId = 0

  function setError(exception: unknown) {
    error.value =
      exception instanceof Error
        ? exception.message
        : 'Unable to complete the request.'
  }

  function addMessage(
    role: MessageRole,
    content: string,
    status: ChatStatus | null = null,
  ) {
    const id = `local-${++nextMessageId}`

    messages.value.push({
      id,
      role,
      content,
      status,
    })

    return id
  }

  function mapHistory(
    history: ConversationMessage[],
  ): DisplayMessage[] {
    return history.map((message) => ({
      id: `server-${message.id}`,
      role: message.role,
      content: message.content,
      status: message.status,
    }))
  }

  async function refreshConversations() {
    try {
      conversations.value =
        await conversationApi.list()
    } catch (exception) {
      setError(exception)
    }
  }

  async function initialize() {
    if (busy.value) return

    navigating.value = true
    error.value = ''

    try {
      conversations.value =
        await conversationApi.list()

      const latest = conversations.value[0]

      if (latest) {
        const history =
          await conversationApi.getMessages(latest.id)

        conversationId.value = latest.id
        messages.value = mapHistory(history)
      }
    } catch (exception) {
      setError(exception)
    } finally {
      navigating.value = false
    }
  }

  async function createConversation(): Promise<boolean> {
    if (busy.value) return false

    navigating.value = true
    error.value = ''

    try {
      const conversation =
        await conversationApi.create()

      conversationId.value = conversation.id
      messages.value = []

      conversations.value = [
        conversation,
        ...conversations.value.filter(
          (item) => item.id !== conversation.id,
        ),
      ]

      await refreshConversations()

      return true
    } catch (exception) {
      setError(exception)
      return false
    } finally {
      navigating.value = false
    }
  }

  async function selectConversation(
    id: string,
  ): Promise<boolean> {
    if (busy.value) return false

    if (id === conversationId.value) {
      return true
    }

    navigating.value = true
    error.value = ''

    try {
      const history =
        await conversationApi.getMessages(id)

      conversationId.value = id
      messages.value = mapHistory(history)

      return true
    } catch (exception) {
      setError(exception)
      return false
    } finally {
      navigating.value = false
    }
  }

  async function deleteConversation(
    id: string,
  ): Promise<boolean> {
    if (busy.value) return false

    navigating.value = true
    error.value = ''

    try {
      await conversationApi.delete(id)

      conversations.value =
        conversations.value.filter(
          (conversation) => conversation.id !== id,
        )

      if (conversationId.value === id) {
        conversationId.value = null
        messages.value = []
      }

      await refreshConversations()

      return true
    } catch (exception) {
      setError(exception)
      return false
    } finally {
      navigating.value = false
    }
  }

  async function sendMessage(
    message: string,
  ): Promise<boolean> {
    const text = message.trim()

    if (
      !text ||
      busy.value ||
      text.length > 4000
    ) {
      return false
    }

    error.value = ''
    loading.value = true

    const userMessageId = addMessage('USER', text)

    try {
      const response = await chatApi.send({
        message: text,
        conversationId: conversationId.value,
      })

      if (response.conversationId !== null) {
        conversationId.value =
          response.conversationId
      }

      addMessage(
        'ASSISTANT',
        response.message,
        response.status,
      )

      if (response.status !== 'BLOCKED') {
        await refreshConversations()
      }

      return true
    } catch (exception) {
      messages.value = messages.value.filter(
        (message) => message.id !== userMessageId,
      )

      setError(exception)

      return false
    } finally {
      loading.value = false
    }
  }

  return {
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
  }
}
