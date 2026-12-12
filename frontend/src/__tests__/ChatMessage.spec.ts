
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ChatMessage from '@/components/ChatMessage.vue'

describe('ChatMessage Markdown rendering', () => {
  it('renders bold assistant text', () => {
    const wrapper = mount(ChatMessage, {
      props: {
        message: {
          id: '1',
          role: 'ASSISTANT',
          content: '**Risk Category:** High',
          status: 'OK',
        },
      },
    })

    expect(wrapper.get('strong').text())
      .toBe('Risk Category:')

    wrapper.unmount()
  })

  it('renders Markdown lists', () => {
    const wrapper = mount(ChatMessage, {
      props: {
        message: {
          id: '2',
          role: 'ASSISTANT',
          content: '* Low risk\n* High risk',
          status: 'OK',
        },
      },
    })

    expect(wrapper.findAll('li')).toHaveLength(2)

    wrapper.unmount()
  })

  it('keeps user messages as plain text', () => {
    const wrapper = mount(ChatMessage, {
      props: {
        message: {
          id: '3',
          role: 'USER',
          content: '**Hello**',
          status: null,
        },
      },
    })

    expect(wrapper.find('strong').exists())
      .toBe(false)

    expect(wrapper.text()).toContain('**Hello**')

    wrapper.unmount()
  })

  it('prevents unsafe HTML and external images', () => {
    const wrapper = mount(ChatMessage, {
      props: {
        message: {
          id: '4',
          role: 'ASSISTANT',
          content:
            '<script>alert(1)</script>\n\n' +
            '![image](https://example.com/image.png)',
          status: 'OK',
        },
      },
    })

    expect(wrapper.find('script').exists())
      .toBe(false)

    expect(wrapper.find('img').exists())
      .toBe(false)

    wrapper.unmount()
  })
})
