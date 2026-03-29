import { useEffect, useRef, useCallback } from 'react'
import { Client, IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useAppSelector } from '../store'
import type { ChatMessage } from '../types'

const WS_URL = (import.meta.env.VITE_WS_URL as string | undefined) || '/ws'

type TaskEventHandler = (event: { type: string; payload: any; projectId: number }) => void
type ChatHandler = (message: ChatMessage) => void

// Singleton STOMP client and global state to share one connection
let globalClient: Client | null = null
let connectionCount = 0
const taskHandlers = new Set<TaskEventHandler>()
const chatHandlers = new Set<ChatHandler>()

export function useWebSocket(projectIds?: number | number[]) {
  const token = useAppSelector((s) => s.auth.accessToken)

  useEffect(() => {
    if (!token) return

    // 1. Connection management (Singleton)
    if (!globalClient) {
      globalClient = new Client({
        webSocketFactory: () => new SockJS(WS_URL),
        connectHeaders: { Authorization: `Bearer ${token}` },
        reconnectDelay: 5000,
        onStompError: (frame) => console.error('STOMP error:', frame),
      })
      globalClient.activate()
    }
    connectionCount++

    // 2. Subscription management for the provided projectIds
    const subscriptions: { unsubscribe: () => void }[] = []
    const ids = Array.isArray(projectIds) ? projectIds : (projectIds ? [projectIds] : [])

    const setupSubscriptions = () => {
      if (!globalClient?.connected) return

      ids.forEach((id) => {
        const sub = globalClient!.subscribe(`/topic/projects/${id}`, (message: IMessage) => {
          try {
            const data = JSON.parse(message.body)
            const eventProjectId = data.projectId || id

            if (data.type && (data.type.startsWith('TASK_') || data.type.startsWith('PROJECT_'))) {
              taskHandlers.forEach((h) => h({ ...data, projectId: eventProjectId }))
            } else if (data.type && ['CHAT', 'JOIN', 'LEAVE', 'TYPING'].includes(data.type)) {
              chatHandlers.forEach((h) => h(data as ChatMessage))
            }
          } catch (err) {
            console.error('Error parsing WS message:', err)
          }
        })
        subscriptions.push(sub)

        // Announce join for project-specific subscriptions
        globalClient!.publish({
          destination: `/app/project/${id}/join`,
          body: JSON.stringify({}),
        })
      })
    }

    if (globalClient.connected) {
      setupSubscriptions()
    } else {
      const originalOnConnect = globalClient.onConnect
      globalClient.onConnect = (frame) => {
        if (originalOnConnect) originalOnConnect(frame)
        setupSubscriptions()
      }
    }

    // 3. Cleanup logic
    return () => {
      subscriptions.forEach((s) => s.unsubscribe())
      connectionCount--
      if (connectionCount === 0 && globalClient) {
        globalClient.deactivate()
        globalClient = null
      }
    }
  }, [projectIds, token])

  const sendChatMessage = useCallback((content: string, pId?: number) => {
    const targetId = pId || (typeof projectIds === 'number' ? projectIds : undefined)
    if (targetId && globalClient?.connected) {
      globalClient.publish({
        destination: `/app/project/${targetId}/chat`,
        body: JSON.stringify({ content }),
      })
    }
  }, [projectIds])

  const onTaskEvent = useCallback((handler: TaskEventHandler) => {
    taskHandlers.add(handler)
    return () => { taskHandlers.delete(handler) }
  }, [])

  const onChatMessage = useCallback((handler: ChatHandler) => {
    chatHandlers.add(handler)
    return () => { chatHandlers.delete(handler) }
  }, [])

  const isConnected = () => globalClient?.connected ?? false

  return { sendChatMessage, onTaskEvent, onChatMessage, isConnected }
}
