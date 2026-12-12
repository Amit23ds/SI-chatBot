
export type ChatStatus =
  | 'OK'
  | 'BLOCKED'
  | 'FALLBACK'
  | 'UNAVAILABLE'

export type MessageRole = 'USER' | 'ASSISTANT'

export type RiskTolerance = 'LOW' | 'MEDIUM' | 'HIGH'

export interface InvestmentOpportunity {
  id: string
  name: string
  unitPrice: number
  unitsLeft: number
  expectedReturnPercent: string
  risk: 'Low' | 'Medium' | 'High'
  lockInMonths: number
  exit: string
}

export interface InvestmentFilters {
  risk?: 'Low' | 'Medium' | 'High'
  availableOnly?: boolean
  maxLockInMonths?: number
}

export interface Conversation {
  id: string
  title: string
  createdAt: string
  updatedAt: string
}

export interface ConversationMessage {
  id: number
  role: MessageRole
  content: string
  status: ChatStatus | null
  createdAt: string
}

export interface ChatRequest {
  message: string
  conversationId?: string | null
}

export interface ChatResponse {
  message: string
  status: ChatStatus
  conversationId: string | null
}

export interface InvestorPreferences {
  budget: number | null
  maxRisk: RiskTolerance | null
  maxLockInMonths: number | null
}

export interface ApiProblem {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  code?: string
  errors?: string[]
}

export interface HealthResponse {
  status: string
}
