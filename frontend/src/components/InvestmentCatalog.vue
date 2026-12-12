
<script setup lang="ts">
import { onMounted, ref } from 'vue'

import { investmentApi } from '@/api/client'

import type {
  InvestmentOpportunity,
} from '@/types'

const emit = defineEmits<{
  close: []
  ask: [message: string]
}>()

const investments = ref<InvestmentOpportunity[]>([])
const loading = ref(false)
const error = ref('')

async function loadInvestments() {
  if (loading.value) return

  loading.value = true
  error.value = ''

  try {
    investments.value = await investmentApi.list()
  } catch (exception) {
    error.value =
      exception instanceof Error
        ? exception.message
        : 'Unable to load investment opportunities.'
  } finally {
    loading.value = false
  }
}

function formatAmount(amount: number) {
  return amount.toLocaleString('en-IN', {
    maximumFractionDigits: 2,
  })
}

function askAboutInvestment(id: string) {
  emit(
    'ask',
    `Explain ${id}, including its expected returns, risks, affordability and exit conditions.`,
  )
}

onMounted(() => {
  void loadInvestments()
})
</script>

<template>
  <section
    class="investment-catalog"
    aria-labelledby="catalog-title"
  >
    <div class="catalog-header">
      <div>
        <span class="catalog-eyebrow">
          SMARTINVEST MARKETPLACE
        </span>

        <h2 id="catalog-title">
          Investment opportunities
        </h2>

        <p>
          Explore available information before
          making an investment decision.
        </p>
      </div>

      <button
        class="catalog-close"
        type="button"
        aria-label="Close investment catalog"
        @click="emit('close')"
      >
        ×
      </button>
    </div>

    <p v-if="loading" role="status">
      Loading investment opportunities...
    </p>

    <div
      v-else-if="error"
      class="catalog-error"
      role="alert"
    >
      <p>{{ error }}</p>

      <button
        class="catalog-retry"
        type="button"
        @click="loadInvestments"
      >
        Retry
      </button>
    </div>

    <p
      v-else-if="investments.length === 0"
      class="catalog-empty"
    >
      No investment opportunities found.
    </p>

    <div v-else class="catalog-grid">
      <article
        v-for="investment in investments"
        :key="investment.id"
        class="investment-card"
      >
        <div class="investment-top">
          <span class="investment-id">
            {{ investment.id }}
          </span>

          <span
            class="risk-label"
            :class="`risk-${investment.risk.toLowerCase()}`"
          >
            {{ investment.risk }} stated risk
          </span>
        </div>

        <h3>{{ investment.name }}</h3>

        <dl class="investment-metrics">
          <div>
            <dt>Unit price</dt>
            <dd>{{ formatAmount(investment.unitPrice) }}</dd>
          </div>

          <div>
            <dt>Expected return</dt>
            <dd>{{ investment.expectedReturnPercent }}%</dd>
          </div>

          <div>
            <dt>Available units</dt>
            <dd>{{ investment.unitsLeft }}</dd>
          </div>

          <div>
            <dt>Lock-in</dt>
            <dd>{{ investment.lockInMonths }} months</dd>
          </div>
        </dl>

        <div class="investment-exit">
          <strong>Exit and risk details</strong>
          <p>{{ investment.exit }}</p>
        </div>

        <p
          v-if="investment.unitsLeft === 0"
          class="sold-out"
        >
          No units currently available.
        </p>

        <button
          class="investment-ask"
          type="button"
          @click="askAboutInvestment(investment.id)"
        >
          Ask Compass AI about {{ investment.id }} →
        </button>
      </article>
    </div>

    <p class="catalog-disclaimer">
      Fictional investment data. Expected returns
      are not guaranteed and capital may be lost.
      Currency and return period are unspecified.
      Lock-in expiry does not guarantee liquidity.
    </p>
  </section>
</template>

<style scoped>
.investment-catalog {
  width: 100%;
  max-width: 1000px;
  margin: 0 auto;
}

.catalog-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 18px;
  margin-bottom: 24px;
}

.catalog-eyebrow {
  color: var(--accent);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2px;
}

.catalog-header h2 {
  margin: 12px 0;
  font-size: clamp(24px, 4vw, 32px);
}

.catalog-header p,
.catalog-empty {
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
}

.catalog-close {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
  color: var(--text);
  font-size: 22px;
}

.catalog-grid {
  display: grid;
  grid-template-columns:
    repeat(auto-fit, minmax(min(100%, 300px), 1fr));
  gap: 18px;
}

.investment-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: 20px;
  border: 1px solid var(--border);
  border-radius: 16px;
  background: var(--surface);
}

.investment-top {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.investment-id {
  color: var(--muted);
  font-size: 11px;
}

.risk-label {
  font-size: 11px;
  font-weight: 600;
}

.risk-low {
  color: #5eead4;
}

.risk-medium {
  color: #fcd34d;
}

.risk-high {
  color: #fca5a5;
}

.investment-card h3 {
  margin: 18px 0;
  font-size: 17px;
  line-height: 1.5;
}

.investment-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px 12px;
  margin: 0 0 22px;
}

.investment-metrics dt {
  margin-bottom: 6px;
  color: var(--muted);
  font-size: 11px;
}

.investment-metrics dd {
  margin: 0;
  color: var(--text);
  font-size: 16px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.investment-exit {
  flex: 1;
  padding: 14px 0;
  border-top: 1px solid var(--border);
}

.investment-exit strong {
  font-size: 12px;
}

.investment-exit p {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
}

.investment-ask,
.catalog-retry {
  padding: 12px;
  border: 1px solid #24504b;
  border-radius: 9px;
  background: #12312f;
  color: #99f6e4;
  font-size: 12px;
  font-weight: 600;
}

.investment-ask:hover {
  background: #134e4a;
}

.catalog-error {
  padding: 16px;
  border: 1px solid #7f1d1d;
  border-radius: 12px;
  background: #35191f;
  color: #fca5a5;
  font-size: 13px;
}

.sold-out {
  color: #fcd34d;
  font-size: 12px;
}

.catalog-disclaimer {
  margin: 24px 0;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.8;
  text-align: center;
}
</style>
