
<script setup lang="ts">
const props = defineProps<{
  modelValue: string
  loading: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
  send: []
}>()

function handleInput(event: Event) {
  const target = event.target as HTMLTextAreaElement

  emit('update:modelValue', target.value)
}

function submit() {
  if (
    props.loading ||
    !props.modelValue.trim() ||
    props.modelValue.length > 4000
  ) {
    return
  }

  emit('send')
}

function handleKeydown(event: KeyboardEvent) {
  if (
    event.key === 'Enter' &&
    !event.shiftKey &&
    !event.isComposing
  ) {
    event.preventDefault()
    submit()
  }
}
</script>

<template>
  <form
    class="composer"
    @submit.prevent="submit"
  >
    <div class="composer-field">
      <textarea
        :value="modelValue"
        :disabled="loading"
        maxlength="4000"
        rows="2"
        placeholder="Ask about an investment..."
        aria-label="Your investment question"
        @input="handleInput"
        @keydown="handleKeydown"
      />

      <button
        class="send-button"
        type="submit"
        aria-label="Send message"
        :disabled="
          loading ||
          !modelValue.trim()
        "
      >
        {{ loading ? '…' : '↑' }}
      </button>
    </div>

    <div class="composer-meta">
      <span>Enter to send · Shift + Enter for a new line</span>

      <span>{{ modelValue.length }}/4000</span>
    </div>
  </form>
</template>
