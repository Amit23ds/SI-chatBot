
<script setup lang="ts">
import { onMounted, ref } from 'vue'

import { preferenceApi } from '@/api/client'

import type {
  InvestorPreferences,
  RiskTolerance,
} from '@/types'

const props = defineProps<{
  conversationId: string
}>()

const emit = defineEmits<{
  close: []
}>()

const budget = ref('')
const maxRisk = ref<RiskTolerance | ''>('')
const maxLockInMonths = ref('')

const pending = ref(false)
const loaded = ref(false)
const error = ref('')
const success = ref('')

function applyPreferences(
  preferences: InvestorPreferences,
) {
  budget.value =
    preferences.budget === null
      ? ''
      : String(preferences.budget)

  maxRisk.value = preferences.maxRisk ?? ''

  maxLockInMonths.value =
    preferences.maxLockInMonths === null
      ? ''
      : String(preferences.maxLockInMonths)
}

function setError(exception: unknown) {
  error.value =
    exception instanceof Error
      ? exception.message
      : 'Unable to manage investor preferences.'
}

async function loadPreferences() {
  if (pending.value) return

  pending.value = true
  loaded.value = false
  error.value = ''
  success.value = ''

  try {
    const preferences = await preferenceApi.get(
      props.conversationId,
    )

    applyPreferences(preferences)
    loaded.value = true
  } catch (exception) {
    setError(exception)
  } finally {
    pending.value = false
  }
}

function buildPreferences(): InvestorPreferences {
  const budgetText = budget.value.trim()
  const lockInText = maxLockInMonths.value.trim()

  let parsedBudget: number | null = null
  let parsedLockIn: number | null = null

  if (budgetText) {
    parsedBudget = Number(budgetText)

    if (
      !/^\d+(\.\d{1,2})?$/.test(budgetText) ||
      !Number.isFinite(parsedBudget) ||
      parsedBudget <= 0 ||
      parsedBudget > 1_000_000_000_000
    ) {
      throw new Error(
        'Enter a positive budget up to 1,000,000,000,000 with at most two decimal places.',
      )
    }
  }

  if (lockInText) {
    parsedLockIn = Number(lockInText)

    if (
      !/^\d+$/.test(lockInText) ||
      !Number.isSafeInteger(parsedLockIn) ||
      parsedLockIn < 0 ||
      parsedLockIn > 2147483647
    ) {
      throw new Error(
        'Maximum lock-in must be a non-negative whole number of months.',
      )
    }
  }

  return {
    budget: parsedBudget,
    maxRisk: maxRisk.value || null,
    maxLockInMonths: parsedLockIn,
  }
}

async function savePreferences() {
  if (pending.value || !loaded.value) return

  error.value = ''
  success.value = ''
  pending.value = true

  try {
    const preferences = buildPreferences()

    const saved = await preferenceApi.save(
      props.conversationId,
      preferences,
    )

    applyPreferences(saved)

    success.value =
      'Preferences saved. Compass AI will use them in subsequent messages.'
  } catch (exception) {
    setError(exception)
  } finally {
    pending.value = false
  }
}

async function clearPreferences() {
  if (pending.value || !loaded.value) return

  error.value = ''
  success.value = ''
  pending.value = true

  try {
    const cleared = await preferenceApi.clear(
      props.conversationId,
    )

    applyPreferences(cleared)

    success.value = 'Saved preferences cleared.'
  } catch (exception) {
    setError(exception)
  } finally {
    pending.value = false
  }
}

onMounted(() => {
  void loadPreferences()
})
</script>

<template>
  <section
    class="preference-panel"
    aria-labelledby="preference-title"
  >
    <div class="preference-header">
      <div>
        <span class="preference-eyebrow">
          PERSONALIZE YOUR EXPERIENCE
        </span>

        <h2 id="preference-title">
          Investor preferences
        </h2>

        <p>
          Set optional preferences for this conversation.
        </p>
      </div>

      <button
        class="preference-close"
        type="button"
        aria-label="Close preferences"
        :disabled="pending"
        @click="emit('close')"
      >
        ×
      </button>
    </div>

    <p
      v-if="pending"
      class="preference-feedback"
      role="status"
    >
      Processing preferences...
    </p>

    <div
      v-if="error"
      class="preference-error"
      role="alert"
    >
      {{ error }}
    </div>

    <button
      v-if="!loaded && !pending"
      class="secondary-button"
      type="button"
      @click="loadPreferences"
    >
      Retry loading preferences
    </button>

    <form
      v-if="loaded"
      class="preference-form"
      novalidate
      @submit.prevent="savePreferences"
    >
      <fieldset :disabled="pending">
        <div class="preference-field">
          <label for="investor-budget">
            Investment budget
          </label>

          <input
            id="investor-budget"
            v-model="budget"
            type="text"
            inputmode="decimal"
            placeholder="e.g. 100000"
            maxlength="16"
            autocomplete="off"
          />

          <small>
            Optional. Currency is unspecified in
            the fictional dataset.
          </small>
        </div>

        <div class="preference-field">
          <label for="investor-risk">
            Maximum risk tolerance
          </label>

          <select
            id="investor-risk"
            v-model="maxRisk"
          >
            <option value="">
              Not specified
            </option>

            <option value="LOW">
              Low
            </option>

            <option value="MEDIUM">
              Medium
            </option>

            <option value="HIGH">
              High
            </option>
          </select>

          <small>
            The highest stated risk level you
            are comfortable considering.
          </small>
        </div>

        <div class="preference-field">
          <label for="investor-lock-in">
            Maximum lock-in period (months)
          </label>

          <input
            id="investor-lock-in"
            v-model="maxLockInMonths"
            type="text"
            inputmode="numeric"
            placeholder="e.g. 24"
            maxlength="10"
            autocomplete="off"
          />

          <small>
            Leave blank for no specified limit.
            Lock-in expiry does not guarantee liquidity.
          </small>
        </div>

        <div class="preference-notice">
          Preferences support investment comparisons
          and assessments. They do not guarantee
          suitability, safety or returns.
        </div>

        <div class="preference-actions">
          <button
            class="primary-button"
            type="submit"
          >
            Save preferences
          </button>

          <button
            class="secondary-button"
            type="button"
            @click="clearPreferences"
          >
            Clear preferences
          </button>
        </div>
      </fieldset>
    </form>

    <div
      v-if="success"
      class="preference-success"
      role="status"
    >
      {{ success }}
    </div>

    <p class="preference-footer">
      Preferences are stored for this conversation only.
      They will not affect your other conversations.
    </p>
  </section>
</template>

<style scoped>
.preference-panel {
  width: 100%;
  max-width: 640px;
  margin: 20px auto;
  padding: 26px;
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
}

.preference-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 24px;
}

.preference-eyebrow {
  color: var(--accent);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 1.5px;
}

.preference-header h2 {
  margin: 10px 0;
  font-size: 24px;
}

.preference-header p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.6;
}

.preference-close {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: transparent;
  color: var(--muted);
  font-size: 22px;
}

.preference-form fieldset {
  display: flex;
  flex-direction: column;
  gap: 22px;
  min-width: 0;
  margin: 0;
  padding: 0;
  border: none;
}

.preference-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.preference-field label {
  color: var(--text);
  font-size: 14px;
  font-weight: 600;
}

.preference-field input,
.preference-field select {
  width: 100%;
  padding: 13px;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: var(--background);
  color: var(--text);
  outline-offset: 3px;
}

.preference-field input:focus,
.preference-field select:focus {
  outline: 1px solid var(--accent);
}

.preference-field input::placeholder {
  color: var(--muted);
}

.preference-field small {
  color: var(--muted);
  font-size: 11px;
  line-height: 1.6;
}

.preference-notice {
  padding: 13px;
  border: 1px solid #24504b;
  border-radius: 9px;
  background: #12312f;
  color: #99f6e4;
  font-size: 12px;
  line-height: 1.6;
}

.preference-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.primary-button,
.secondary-button {
  padding: 11px 16px;
  border: 1px solid var(--border);
  border-radius: 9px;
  color: var(--text);
  font-size: 13px;
  font-weight: 600;
}

.primary-button {
  flex: 1;
  background: var(--accent-dark);
  border-color: var(--accent-dark);
  color: white;
}

.secondary-button {
  background: transparent;
}

.primary-button:hover:not(:disabled) {
  background: #0d9488;
}

.secondary-button:hover:not(:disabled) {
  background: var(--surface-hover);
}

.preference-feedback {
  color: var(--muted);
  font-size: 13px;
}

.preference-error,
.preference-success {
  margin: 14px 0;
  padding: 13px;
  border: 1px solid var(--border);
  border-radius: 9px;
  font-size: 13px;
  line-height: 1.6;
}

.preference-error {
  background: #35191f;
  border-color: #7f1d1d;
  color: #fca5a5;
}

.preference-success {
  background: #12312f;
  border-color: #24504b;
  color: #99f6e4;
}

.preference-footer {
  margin: 20px 0 0;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.6;
}

@media (max-width: 600px) {
  .preference-panel {
    margin: 0 auto;
    padding: 18px;
  }

  .preference-header h2 {
    font-size: 20px;
  }
}
</style>
