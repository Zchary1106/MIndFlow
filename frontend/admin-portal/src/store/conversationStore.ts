import { create } from 'zustand'
import { persist } from 'zustand/middleware'

// 消息类型
export interface Message {
  id: string
  type: 'user' | 'assistant'
  content: string
  timestamp: string
  sources?: SourceDocument[]
  model?: string
  tokensUsed?: number
  responseTimeMs?: number
  rating?: number
  isStreaming?: boolean
}

export interface SourceDocument {
  documentId: number
  documentTitle: string
  snippet: string
  similarity: number
}

// 会话类型
export interface Conversation {
  id: string
  title: string
  messages: Message[]
  model: string
  createdAt: string
  updatedAt: string
}

interface ConversationState {
  // 所有会话
  conversations: Conversation[]
  // 当前活跃会话ID
  activeConversationId: string | null
  
  // Actions
  createConversation: (model?: string) => string
  deleteConversation: (id: string) => void
  setActiveConversation: (id: string | null) => void
  addMessage: (conversationId: string, message: Message) => void
  updateMessage: (conversationId: string, messageId: string, updates: Partial<Message>) => void
  updateConversationTitle: (conversationId: string, title: string) => void
  clearConversation: (conversationId: string) => void
  getActiveConversation: () => Conversation | null
  getConversationContext: (conversationId: string, maxMessages?: number) => string
}

// 生成会话标题（基于第一条用户消息）
const generateTitle = (content: string): string => {
  const maxLength = 30
  const cleaned = content.replace(/\n/g, ' ').trim()
  return cleaned.length > maxLength 
    ? cleaned.substring(0, maxLength) + '...' 
    : cleaned
}

export const useConversationStore = create<ConversationState>()(
  persist(
    (set, get) => ({
      conversations: [],
      activeConversationId: null,

      createConversation: (model = 'claude') => {
        const id = `conv-${Date.now()}`
        const newConversation: Conversation = {
          id,
          title: '新对话',
          messages: [],
          model,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        }
        
        set((state) => ({
          conversations: [newConversation, ...state.conversations],
          activeConversationId: id,
        }))
        
        return id
      },

      deleteConversation: (id) => {
        set((state) => {
          const filtered = state.conversations.filter((c) => c.id !== id)
          const newActiveId = state.activeConversationId === id
            ? (filtered[0]?.id || null)
            : state.activeConversationId
          
          return {
            conversations: filtered,
            activeConversationId: newActiveId,
          }
        })
      },

      setActiveConversation: (id) => {
        set({ activeConversationId: id })
      },

      addMessage: (conversationId, message) => {
        set((state) => ({
          conversations: state.conversations.map((conv) => {
            if (conv.id !== conversationId) return conv
            
            const updatedMessages = [...conv.messages, message]
            
            // 如果是第一条用户消息，自动生成标题
            let title = conv.title
            if (conv.title === '新对话' && message.type === 'user' && conv.messages.length === 0) {
              title = generateTitle(message.content)
            }
            
            return {
              ...conv,
              title,
              messages: updatedMessages,
              updatedAt: new Date().toISOString(),
            }
          }),
        }))
      },

      updateMessage: (conversationId, messageId, updates) => {
        set((state) => ({
          conversations: state.conversations.map((conv) => {
            if (conv.id !== conversationId) return conv
            
            return {
              ...conv,
              messages: conv.messages.map((msg) =>
                msg.id === messageId ? { ...msg, ...updates } : msg
              ),
              updatedAt: new Date().toISOString(),
            }
          }),
        }))
      },

      updateConversationTitle: (conversationId, title) => {
        set((state) => ({
          conversations: state.conversations.map((conv) =>
            conv.id === conversationId
              ? { ...conv, title, updatedAt: new Date().toISOString() }
              : conv
          ),
        }))
      },

      clearConversation: (conversationId) => {
        set((state) => ({
          conversations: state.conversations.map((conv) =>
            conv.id === conversationId
              ? { ...conv, messages: [], title: '新对话', updatedAt: new Date().toISOString() }
              : conv
          ),
        }))
      },

      getActiveConversation: () => {
        const state = get()
        return state.conversations.find((c) => c.id === state.activeConversationId) || null
      },

      // 获取对话上下文（用于多轮对话）
      getConversationContext: (conversationId, maxMessages = 10) => {
        const conversation = get().conversations.find((c) => c.id === conversationId)
        if (!conversation) return ''
        
        // 获取最近的消息作为上下文
        const recentMessages = conversation.messages.slice(-maxMessages)
        
        return recentMessages
          .map((msg) => {
            const role = msg.type === 'user' ? 'Human' : 'Assistant'
            return `${role}: ${msg.content}`
          })
          .join('\n\n')
      },
    }),
    {
      name: 'mindflow-conversations',
      partialize: (state: ConversationState) => ({
        conversations: state.conversations.slice(0, 50), // 最多保存50个会话
        activeConversationId: state.activeConversationId,
      }),
    }
  )
)
