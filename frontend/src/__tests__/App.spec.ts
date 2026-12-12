
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import App from '../App.vue'

describe('SmartInvest Compass App', () => {
  it('renders the application branding', () => {
    const wrapper = mount(App)

    expect(wrapper.text()).toContain('SMARTINVEST')
    expect(wrapper.text()).toContain('Compass AI')

    wrapper.unmount()
  })

  it('renders the backend connection button', () => {
    const wrapper = mount(App)

    expect(wrapper.get('button').text()).toBe(
      'Connect to backend',
    )

    wrapper.unmount()
  })

  it('displays the initial backend status', () => {
    const wrapper = mount(App)

    expect(wrapper.text()).toContain('Backend status:')
    expect(wrapper.text()).toContain('Not checked')

    wrapper.unmount()
  })
})
