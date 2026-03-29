import { useState, useEffect, useRef } from 'react'
import { Send, MessageSquare, Users, Wifi, WifiOff } from 'lucide-react'
import type { ChatMessage } from '../types'
import { useWebSocket } from '../hooks/useWebSocket'
import { useAppSelector } from '../store'
import { format } from 'date-fns'

interface ChatPanelProps {
  projectId: number
}

export default function ChatPanel({ projectId }: ChatPanelProps) {
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [input, setInput] = useState('')
  const [connected, setConnected] = useState(false)
  const messagesEndRef = useRef<HTMLDivElement>(null)
  const user = useAppSelector((s) => s.auth.user)
  const { sendChatMessage, onChatMessage, isConnected } = useWebSocket(projectId)

  useEffect(() => {
    const timer = setInterval(() => setConnected(isConnected()), 1000)
    return () => clearInterval(timer)
  }, [isConnected])

  useEffect(() => {
    const unsubscribe = onChatMessage((msg) => {
      setMessages((prev) => [...prev, msg])
    })
    return unsubscribe
  }, [onChatMessage])

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSend = () => {
    if (!input.trim()) return
    sendChatMessage(input.trim())
    setInput('')
  }

  return (
    <div className="flex flex-col h-full bg-surface-900 rounded-xl border border-surface-800">
      {/* Header */}
      <div className="flex items-center justify-between p-4 border-b border-surface-800">
        <div className="flex items-center gap-2">
          <MessageSquare size={18} className="text-primary-400" />
          <h3 className="font-semibold text-white">Project Chat</h3>
        </div>
        <div className="flex items-center gap-2">
          {connected ? (
            <div className="flex items-center gap-1.5 text-xs text-green-400">
              <Wifi size={12} />
              <span>Live</span>
              <div className="w-1.5 h-1.5 bg-green-400 rounded-full animate-pulse" />
            </div>
          ) : (
            <div className="flex items-center gap-1.5 text-xs text-gray-500">
              <WifiOff size={12} />
              <span>Connecting...</span>
            </div>
          )}
        </div>
      </div>

      {/* Messages */}
      <div className="flex-1 overflow-y-auto p-4 space-y-3">
        {messages.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-center">
            <MessageSquare size={40} className="text-gray-700 mb-3" />
            <p className="text-sm text-gray-500">No messages yet</p>
            <p className="text-xs text-gray-600 mt-1">Start a conversation with your team</p>
          </div>
        ) : (
          messages.map((msg, i) => {
            const isOwn = msg.senderId === user?.id
            const isSystem = msg.type === 'JOIN' || msg.type === 'LEAVE'

            if (isSystem) {
              return (
                <div key={i} className="flex justify-center">
                  <span className="text-xs text-gray-600 bg-surface-800 px-3 py-1 rounded-full">
                    {msg.content}
                  </span>
                </div>
              )
            }

            return (
              <div key={i} className={`flex gap-2 ${isOwn ? 'flex-row-reverse' : ''} animate-fade-in`}>
                <div className="w-7 h-7 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple flex items-center
                                justify-center text-white text-xs font-bold flex-shrink-0 mt-1">
                  {msg.senderName.charAt(0).toUpperCase()}
                </div>
                <div className={`max-w-xs ${isOwn ? 'items-end' : 'items-start'} flex flex-col`}>
                  {!isOwn && (
                    <span className="text-xs text-gray-500 mb-1 ml-1">{msg.senderName}</span>
                  )}
                  <div className={`px-3 py-2 rounded-2xl text-sm ${
                    isOwn
                      ? 'bg-primary-600 text-white rounded-tr-sm'
                      : 'bg-surface-800 text-gray-200 rounded-tl-sm'
                  }`}>
                    {msg.content}
                  </div>
                  <span className="text-xs text-gray-600 mt-1 px-1">
                    {format(new Date(msg.timestamp), 'HH:mm')}
                  </span>
                </div>
              </div>
            )
          })
        )}
        <div ref={messagesEndRef} />
      </div>

      {/* Input */}
      <div className="p-4 border-t border-surface-800">
        <div className="flex gap-2">
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && handleSend()}
            placeholder="Type a message..."
            className="input flex-1 text-sm"
          />
          <button onClick={handleSend} disabled={!input.trim()}
                  className="btn-primary p-2.5 aspect-square disabled:opacity-50">
            <Send size={16} />
          </button>
        </div>
      </div>
    </div>
  )
}
