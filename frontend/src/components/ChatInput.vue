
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
        rows="1"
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
          !modelValue.trim() ||
          modelValue.length > 4000
        "
      >
        {{ loading ? '…' : '↑' }}
      </button>
    </div>

    <div class="composer-meta">
      <span>
        Enter to send · Shift + Enter for a new line
      </span>

      <span>{{ modelValue.length }}/4000</span>
    </div>
  </form>
</template>

<style scoped>
.composer-field {
  padding: 8px 10px;
  align-items: center;
}

.composer textarea {
  width: 100%;
  height: 46px;
  min-height: 46px;
  max-height: 120px;
  padding: 12px 8px;
  resize: vertical;
  overflow-y: auto;
  font-size: 14px;
  line-height: 1.5;
}

.send-button {
  width: 38px;
  height: 38px;
  font-size: 23px;
}

@media (max-width: 600px) {
  .composer textarea {
    font-size: 16px;
  }

  .composer-meta {
    flex-wrap: wrap;
  }
}
</style>
