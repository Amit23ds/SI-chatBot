
<script setup lang="ts">
import { ref } from 'vue'

import {
  healthApi,
  investmentApi,
} from '@/api/client'

import type {
  InvestmentOpportunity,
} from '@/types'

const backendStatus = ref('Not checked')

const investments = ref<InvestmentOpportunity[]>([])

const loading = ref(false)

const error = ref('')

async function checkBackend() {
  loading.value = true
  error.value = ''

  try {
    const health = await healthApi.check()

    backendStatus.value =
      health.status === 'UP'
        ? 'Connected'
        : 'Unhealthy'

    investments.value = await investmentApi.list()
  } catch (exception) {
    backendStatus.value = 'Disconnected'
    investments.value = []

    error.value =
      exception instanceof Error
        ? exception.message
        : 'An unexpected error occurred.'
  } finally {
    loading.value = false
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

    <button
      :disabled="loading"
      @click="checkBackend"
    >
      {{ loading ? 'Connecting...' : 'Connect to backend' }}
    </button>

    <p v-if="error" style="color: #fca5a5">
      {{ error }}
    </p>

    <section v-if="investments.length">
      <h2>Available investment opportunities</h2>

      <article
        v-for="investment in investments"
        :key="investment.id"
        class="connection"
      >
        <strong>{{ investment.name }}</strong>

        <p>{{ investment.id }}</p>

        <p>
          Unit price:
          {{ investment.unitPrice.toLocaleString('en-IN') }}
        </p>

        <p>Stated risk: {{ investment.risk }}</p>

        <p>
          Expected returns:
          {{ investment.expectedReturnPercent }}%
        </p>

        <p>
          Lock-in: {{ investment.lockInMonths }} months
        </p>

        <p>{{ investment.exit }}</p>
      </article>
    </section>

    <footer>

    </footer>
  </main>
</template>
