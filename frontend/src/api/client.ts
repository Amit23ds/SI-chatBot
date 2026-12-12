
import type {
  ApiProblem,
  ChatRequest,
  ChatResponse,
  Conversation,
  ConversationMessage,
  HealthResponse,
  InvestmentFilters,
  InvestmentOpportunity,
  InvestorPreferences,
} from '@/types'

const BASE_URL = '/api/v1'

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly code?: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

function isChatResponse(
  data: unknown,
): data is ChatResponse {
  if (typeof data !== 'object' || data === null) {
    return false
  }

  const response = data as Partial<ChatResponse>

  return (
    typeof response.message === 'string' &&
    typeof response.status === 'string' &&
    ['OK', 'BLOCKED', 'FALLBACK', 'UNAVAILABLE']
      .includes(response.status) &&
    (
      response.conversationId === null ||
      typeof response.conversationId === 'string'
    )
  )
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  acceptChatErrors = false,
): Promise<T> {
  const headers = new Headers(options.headers)

  headers.set('Accept', 'application/json')

  if (options.body != null) {
    headers.set('Content-Type', 'application/json')
  }

  let response: Response

  try {
    response = await fetch(path, {
      ...options,
      headers,
    })
  } catch {
    throw new ApiError(
      'Unable to connect to the backend.',
      0,
      'NETWORK_ERROR',
    )
  }

  if (response.status === 204) {
    return undefined as T
  }

  let data: unknown

  try {
    data = await response.json()
  } catch {
    throw new ApiError(
      'The server returned an invalid response.',
      response.status,
      'INVALID_RESPONSE',
    )
  }

  if (!response.ok) {
    if (
      acceptChatErrors &&
      isChatResponse(data) &&
      (
        (response.status === 400 &&
          data.status === 'BLOCKED') ||
        (response.status === 503 &&
          data.status === 'UNAVAILABLE')
      )
    ) {
      return data as T
    }

    const problem: ApiProblem =
      typeof data === 'object' && data !== null
        ? (data as ApiProblem)
        : {}

    throw new ApiError(
      response.status >= 500
        ? 'The server is temporarily unavailable.'
        : problem.detail ||
          problem.title ||
          'The request could not be completed.',
      response.status,
      problem.code,
    )
  }

  return data as T
}

export const investmentApi = {
  list(
    filters: InvestmentFilters = {},
  ): Promise<InvestmentOpportunity[]> {
    const params = new URLSearchParams()

    if (filters.risk !== undefined) {
      params.set('risk', filters.risk)
    }

    if (filters.availableOnly !== undefined) {
      params.set(
        'availableOnly',
        String(filters.availableOnly),
      )
    }

    if (filters.maxLockInMonths !== undefined) {
      params.set(
        'maxLockInMonths',
        String(filters.maxLockInMonths),
      )
    }

    const query = params.toString()

    return request<InvestmentOpportunity[]>(
      `${BASE_URL}/investments${query ? `?${query}` : ''}`,
    )
  },

  get(id: string): Promise<InvestmentOpportunity> {
    return request<InvestmentOpportunity>(
      `${BASE_URL}/investments/${encodeURIComponent(id)}`,
    )
  },
}

export const conversationApi = {
  create(): Promise<Conversation> {
    return request<Conversation>(
      `${BASE_URL}/conversations`,
      { method: 'POST' },
    )
  },

  list(): Promise<Conversation[]> {
    return request<Conversation[]>(
      `${BASE_URL}/conversations`,
    )
  },

  get(id: string): Promise<Conversation> {
    return request<Conversation>(
      `${BASE_URL}/conversations/${encodeURIComponent(id)}`,
    )
  },

  getMessages(
    id: string,
  ): Promise<ConversationMessage[]> {
    return request<ConversationMessage[]>(
      `${BASE_URL}/conversations/${encodeURIComponent(id)}/messages`,
    )
  },

  delete(id: string): Promise<void> {
    return request<void>(
      `${BASE_URL}/conversations/${encodeURIComponent(id)}`,
      { method: 'DELETE' },
    )
  },
}

export const chatApi = {
  async send(payload: ChatRequest): Promise<ChatResponse> {
    const response = await request<unknown>(
      `${BASE_URL}/chat`,
      {
        method: 'POST',
        body: JSON.stringify(payload),
      },
      true,
    )

    if (!isChatResponse(response)) {
      throw new ApiError(
        'Invalid chatbot response.',
        200,
        'INVALID_RESPONSE',
      )
    }

    return response
  },
}

export const preferenceApi = {
  get(
    conversationId: string,
  ): Promise<InvestorPreferences> {
    return request<InvestorPreferences>(
      `${BASE_URL}/conversations/${encodeURIComponent(conversationId)}/preferences`,
    )
  },

  save(
    conversationId: string,
    preferences: InvestorPreferences,
  ): Promise<InvestorPreferences> {
    return request<InvestorPreferences>(
      `${BASE_URL}/conversations/${encodeURIComponent(conversationId)}/preferences`,
      {
        method: 'PUT',
        body: JSON.stringify(preferences),
      },
    )
  },

  clear(
    conversationId: string,
  ): Promise<InvestorPreferences> {
    return this.save(conversationId, {
      budget: null,
      maxRisk: null,
      maxLockInMonths: null,
    })
  },
}

export const healthApi = {
  check(): Promise<HealthResponse> {
    return request<HealthResponse>('/actuator/health')
  },
}
