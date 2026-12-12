
import { ref } from 'vue'

import { chatApi } from '@/api/client'

import type {
  ChatStatus,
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

  const messages = ref<DisplayMessage[]>([])

  const loading = ref(false)

  const error = ref('')

  let nextMessageId = 0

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

  async function sendMessage(
    message: string,
  ): Promise<boolean> {
    const text = message.trim()

    if (
      !text ||
      loading.value ||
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

      return true
    } catch (exception) {
      messages.value = messages.value.filter(
        (message) => message.id !== userMessageId,
      )

      error.value =
        exception instanceof Error
          ? exception.message
          : 'Unable to complete the request.'

      return false
    } finally {
      loading.value = false
    }
  }

  return {
    conversationId,
    messages,
    loading,
    error,
    sendMessage,
  }
}
