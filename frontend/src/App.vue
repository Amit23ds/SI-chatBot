
<script setup lang="ts">
import { ref } from 'vue'

const backendStatus = ref('Not checked')
const checking = ref(false)

async function checkBackend() {
  checking.value = true

  try {
    const response = await fetch('/actuator/health')

    if (!response.ok) {
      throw new Error('Backend unavailable')
    }

    const data = await response.json()

    backendStatus.value =
      data.status === 'UP' ? 'Connected' : 'Unhealthy'
  } catch {
    backendStatus.value = 'Disconnected'
  } finally {
    checking.value = false
  }
}
</script>

<template>
  <main class="welcome">
    <div class="brand">SMARTINVEST</div>

    <h1>Compass AI</h1>

    <p>Your intelligent investment decision assistant.</p>

    <div class="connection">
      Backend status:
      <strong>{{ backendStatus }}</strong>
    </div>

    <button :disabled="checking" @click="checkBackend">
      {{ checking ? 'Checking...' : 'Check backend connection' }}
    </button>

    <footer>

    </footer>
  </main>
</template>
