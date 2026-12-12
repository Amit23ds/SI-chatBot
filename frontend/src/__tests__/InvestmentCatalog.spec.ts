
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

import InvestmentCatalog from '@/components/InvestmentCatalog.vue'

import { investmentApi } from '@/api/client'

import type {
  InvestmentOpportunity,
} from '@/types'

vi.mock('@/api/client', () => ({
  investmentApi: {
    list: vi.fn<typeof investmentApi.list>(),
  },
}))

describe('Investment catalog', () => {
  const listMock = vi.mocked(investmentApi.list)

  const opportunity: InvestmentOpportunity = {
    id: 'OPP-101',
    name: 'Bengaluru Cold Storage Fund',
    unitPrice: 25000,
    unitsLeft: 40,
    expectedReturnPercent: '9-11',
    risk: 'Low',
    lockInMonths: 24,
    exit: 'Units can be sold back only after the lock-in, subject to buyer availability.',
  }

  beforeEach(() => {
    listMock.mockReset()
    listMock.mockResolvedValue([opportunity])
  })

  async function mountReady() {
    const wrapper = mount(InvestmentCatalog)

    await flushPromises()

    return wrapper
  }

  it('renders investment facts from the API', async () => {
    const wrapper = await mountReady()

    expect(listMock).toHaveBeenCalledTimes(1)

    expect(wrapper.text()).toContain(opportunity.name)
    expect(wrapper.text()).toContain('25,000')
    expect(wrapper.text()).toContain('9-11%')
    expect(wrapper.text()).toContain('Low stated risk')
    expect(wrapper.text()).toContain('24 months')
    expect(wrapper.text()).toContain(opportunity.exit)

    expect(
      wrapper.findAll('.investment-card'),
    ).toHaveLength(1)

    wrapper.unmount()
  })

  it('emits a question containing the correct opportunity ID', async () => {
    const wrapper = await mountReady()

    await wrapper.get('.investment-ask')
      .trigger('click')

    expect(wrapper.emitted('ask')).toEqual([
      [
        'Explain OPP-101, including its expected returns, risks, affordability and exit conditions.',
      ],
    ])

    wrapper.unmount()
  })

  it('displays errors and supports retrying', async () => {
    listMock.mockRejectedValueOnce(
      new Error('Backend unavailable'),
    )

    const wrapper = await mountReady()

    expect(wrapper.get('[role="alert"]').text())
      .toContain('Backend unavailable')

    await wrapper.get('.catalog-retry')
      .trigger('click')

    await flushPromises()

    expect(listMock).toHaveBeenCalledTimes(2)

    expect(
      wrapper.findAll('.investment-card'),
    ).toHaveLength(1)

    expect(
      wrapper.find('[role="alert"]').exists(),
    ).toBe(false)

    wrapper.unmount()
  })

  it('handles an empty investment catalog', async () => {
    listMock.mockResolvedValueOnce([])

    const wrapper = await mountReady()

    expect(wrapper.text()).toContain(
      'No investment opportunities found.',
    )

    expect(
      wrapper.findAll('.investment-card'),
    ).toHaveLength(0)

    wrapper.unmount()
  })

  it('supports closing the catalog', async () => {
    const wrapper = await mountReady()

    await wrapper.get('.catalog-close')
      .trigger('click')

    expect(wrapper.emitted('close')).toHaveLength(1)

    wrapper.unmount()
  })
})
