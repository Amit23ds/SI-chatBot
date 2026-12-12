
import {
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest'

import {
  mount,
  flushPromises,
} from '@vue/test-utils'

import PreferencePanel from '@/components/PreferencePanel.vue'
import App from '@/App.vue'

import {
  preferenceApi,
  conversationApi,
  chatApi,
} from '@/api/client'

import type {
  InvestorPreferences,
  Conversation,
} from '@/types'

vi.mock('@/api/client', () => ({
  preferenceApi: {
    get: vi.fn<typeof preferenceApi.get>(),
    save: vi.fn<typeof preferenceApi.save>(),
    clear: vi.fn<typeof preferenceApi.clear>(),
  },

  conversationApi: {
    list: vi.fn<typeof conversationApi.list>(),
    create: vi.fn<typeof conversationApi.create>(),
    getMessages:
      vi.fn<typeof conversationApi.getMessages>(),
    delete: vi.fn<typeof conversationApi.delete>(),
  },

  chatApi: {
    send: vi.fn<typeof chatApi.send>(),
  },
}))

describe('Investor preference panel', () => {
  const conversationId =
    '11111111-1111-4111-8111-111111111111'

  const emptyPreferences: InvestorPreferences = {
    budget: null,
    maxRisk: null,
    maxLockInMonths: null,
  }

  const savedPreferences: InvestorPreferences = {
    budget: 100000,
    maxRisk: 'LOW',
    maxLockInMonths: 24,
  }

  const conversation: Conversation = {
    id: conversationId,
    title: 'Investment assessment',
    createdAt: '2026-12-13T00:00:00Z',
    updatedAt: '2026-12-13T01:00:00Z',
  }

  const getMock = vi.mocked(preferenceApi.get)
  const saveMock = vi.mocked(preferenceApi.save)
  const clearMock = vi.mocked(preferenceApi.clear)

  beforeEach(() => {
    vi.resetAllMocks()

    getMock.mockResolvedValue(emptyPreferences)

    saveMock.mockImplementation(
      async (_id, preferences) => preferences,
    )

    clearMock.mockResolvedValue(emptyPreferences)

    vi.mocked(conversationApi.list)
      .mockResolvedValue([conversation])

    vi.mocked(conversationApi.getMessages)
      .mockResolvedValue([])
  })

  async function mountReady() {
    const wrapper = mount(PreferencePanel, {
      props: {
        conversationId,
      },
    })

    await flushPromises()

    return wrapper
  }

  it('loads saved investor preferences', async () => {
    getMock.mockResolvedValueOnce(savedPreferences)

    const wrapper = await mountReady()

    expect(getMock).toHaveBeenCalledWith(
      conversationId,
    )

    expect(
      (
        wrapper.get('#investor-budget')
          .element as HTMLInputElement
      ).value,
    ).toBe('100000')

    expect(
      wrapper.get('select').element.value,
    ).toBe('LOW')

    expect(
      (
        wrapper.get('#investor-lock-in')
          .element as HTMLInputElement
      ).value,
    ).toBe('24')

    wrapper.unmount()
  })

  it('saves preferences and preserves zero months', async () => {
    const wrapper = await mountReady()

    await wrapper.get('#investor-budget')
      .setValue('100000.50')

    await wrapper.get('#investor-risk')
      .setValue('LOW')

    await wrapper.get('#investor-lock-in')
      .setValue('0')

    await wrapper.get('form').trigger('submit')

    await flushPromises()

    expect(saveMock).toHaveBeenCalledWith(
      conversationId,
      {
        budget: 100000.5,
        maxRisk: 'LOW',
        maxLockInMonths: 0,
      },
    )

    expect(wrapper.text()).toContain(
      'Preferences saved.',
    )

    wrapper.unmount()
  })

  it('clears saved preferences', async () => {
    getMock.mockResolvedValueOnce(savedPreferences)

    const wrapper = await mountReady()

    await wrapper
      .get('.preference-actions .secondary-button')
      .trigger('click')

    await flushPromises()

    expect(clearMock).toHaveBeenCalledWith(
      conversationId,
    )

    expect(
      (
        wrapper.get('#investor-budget')
          .element as HTMLInputElement
      ).value,
    ).toBe('')

    expect(
      wrapper.get('select').element.value,
    ).toBe('')

    expect(wrapper.text()).toContain(
      'Saved preferences cleared.',
    )

    wrapper.unmount()
  })

  it('rejects invalid budget and lock-in values', async () => {
    const wrapper = await mountReady()

    await wrapper.get('#investor-budget')
      .setValue('-1000')

    await wrapper.get('form').trigger('submit')

    expect(wrapper.get('[role="alert"]').text())
      .toContain('Enter a positive budget')

    expect(saveMock).not.toHaveBeenCalled()

    await wrapper.get('#investor-budget')
      .setValue('100000')

    await wrapper.get('#investor-lock-in')
      .setValue('2.5')

    await wrapper.get('form').trigger('submit')

    expect(wrapper.get('[role="alert"]').text())
      .toContain('non-negative whole number')

    expect(saveMock).not.toHaveBeenCalled()

    wrapper.unmount()
  })

  it('prevents accidental overwrite after a loading failure', async () => {
    getMock.mockRejectedValueOnce(
      new Error('Unable to load preferences'),
    )

    const wrapper = await mountReady()

    expect(wrapper.get('[role="alert"]').text())
      .toContain('Unable to load preferences')

    expect(wrapper.find('form').exists())
      .toBe(false)

    getMock.mockResolvedValueOnce(savedPreferences)

    await wrapper.get('.secondary-button')
      .trigger('click')

    await flushPromises()

    expect(wrapper.find('form').exists())
      .toBe(true)

    expect(
      (
        wrapper.get('#investor-budget')
          .element as HTMLInputElement
      ).value,
    ).toBe('100000')

    wrapper.unmount()
  })

  it('preserves entered values when saving fails', async () => {
    saveMock.mockRejectedValueOnce(
      new Error('Unable to save preferences'),
    )

    const wrapper = await mountReady()

    await wrapper.get('#investor-budget')
      .setValue('75000')

    await wrapper.get('form').trigger('submit')

    await flushPromises()

    expect(wrapper.get('[role="alert"]').text())
      .toContain('Unable to save preferences')

    expect(
      (
        wrapper.get('#investor-budget')
          .element as HTMLInputElement
      ).value,
    ).toBe('75000')

    wrapper.unmount()
  })

  it('integrates preferences with the active chat', async () => {
    vi.mocked(chatApi.send).mockResolvedValueOnce({
      message: 'Investment assessment.',
      status: 'OK',
      conversationId,
    })

    const wrapper = mount(App)

    await flushPromises()

    await wrapper.get('.preferences-button:not(.catalog-button)')
      .trigger('click')

    await flushPromises()

    expect(getMock).toHaveBeenCalledWith(
      conversationId,
    )

    expect(
      wrapper.get('.new-chat-button')
        .attributes('disabled'),
    ).toBeDefined()

    await wrapper.get('#investor-budget')
      .setValue('100000')

    await wrapper.get('#investor-risk')
      .setValue('LOW')

    await wrapper.get('#investor-lock-in')
      .setValue('24')

    await wrapper.get('.preference-form')
      .trigger('submit')

    await flushPromises()

    expect(saveMock).toHaveBeenCalledWith(
      conversationId,
      savedPreferences,
    )

    await wrapper
      .get('button[aria-label="Close preferences"]')
      .trigger('click')

    expect(
      wrapper.find('.preference-panel').exists(),
    ).toBe(false)

    await wrapper.get('.composer textarea')
      .setValue(
        'Which investments match my preferences?',
      )

    await wrapper.get('.composer')
      .trigger('submit')

    await flushPromises()

    expect(chatApi.send).toHaveBeenCalledWith({
      message: 'Which investments match my preferences?',
      conversationId,
    })

    wrapper.unmount()
  })
})
