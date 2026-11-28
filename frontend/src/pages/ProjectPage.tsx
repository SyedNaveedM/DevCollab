import { useState, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { ArrowLeft, Kanban, List, MessageSquare, Activity, Sparkles, Users, Loader2 } from 'lucide-react'
import { useProject, useTasks } from '../hooks/useApi'
import { useWebSocket } from '../hooks/useWebSocket'
import { useQueryClient } from '@tanstack/react-query'
import { parseISO } from 'date-fns'
import KanbanBoard from '../components/KanbanBoard'
import ChatPanel from '../components/ChatPanel'
import AIPanel from '../components/AIPanel'
import TaskModal from '../components/TaskModal'
import MembersPanel from '../components/MembersPanel'
import type { Task } from '../types'

type Tab = 'kanban' | 'list' | 'chat' | 'activity' | 'ai' | 'members'

const TABS: { id: Tab; label: string; icon: React.ElementType }[] = [
  { id: 'kanban',  label: 'Kanban',  icon: Kanban },
  { id: 'list',    label: 'Tasks',   icon: List },
  { id: 'chat',    label: 'Chat',    icon: MessageSquare },
  { id: 'activity',label: 'Activity',icon: Activity },
  { id: 'ai',      label: 'AI',      icon: Sparkles },
  { id: 'members', label: 'Members', icon: Users },
]

const STATUS_COLORS: Record<string, string> = {
  TODO: 'badge-todo', IN_PROGRESS: 'badge-in-progress', IN_REVIEW: 'badge-in-review', DONE: 'badge-done'
}
const PRIORITY_COLORS: Record<string, string> = {
  LOW: 'badge-low', MEDIUM: 'badge-medium', HIGH: 'badge-high', URGENT: 'badge-urgent'
}

export default function ProjectPage() {
  const { id } = useParams<{ id: string }>()
  const projectId = Number(id)
  const navigate = useNavigate()
  const qc = useQueryClient()

  const { data: project, isLoading: projectLoading } = useProject(projectId)
  const { data: tasks } = useTasks(projectId)
  const [activeTab, setActiveTab] = useState<Tab>('kanban')
  const [selectedTask, setSelectedTask] = useState<Task | null>(null)

  // WebSocket for real-time task updates
  const { onTaskEvent } = useWebSocket(projectId)
  useEffect(() => {
    const unsubscribe = onTaskEvent((event) => {
      // Refresh tasks, current project stats, and global project list
      qc.invalidateQueries({ queryKey: ['tasks', projectId] })
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      qc.invalidateQueries({ queryKey: ['projects'] })
    })
    return unsubscribe
  }, [onTaskEvent, projectId, qc])

  if (projectLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 size={32} className="text-primary-400 animate-spin" />
      </div>
    )
  }

  if (!project) return <div className="text-gray-400 text-center mt-16">Project not found</div>

  const completionPct = project.taskCount > 0
    ? Math.round((project.completedTaskCount / project.taskCount) * 100) : 0

  return (
    <div className="flex flex-col h-full max-w-full animate-fade-in">
      {/* Project Header */}
      <div className="mb-6">
        <button onClick={() => navigate('/dashboard')} className="btn-ghost text-sm flex items-center gap-1.5 mb-4 -ml-2">
          <ArrowLeft size={16} /> Dashboard
        </button>
        <div className="flex items-start justify-between flex-wrap gap-4">
          <div>
            <div className="flex items-center gap-3 mb-1">
              <h1 className="text-2xl font-bold text-white">{project.name}</h1>
              <span className={`${
                project.status === 'ACTIVE' ? 'bg-green-500/20 text-green-400' : 'bg-gray-500/20 text-gray-400'
              } px-2.5 py-0.5 rounded-full text-xs font-medium`}>{project.status}</span>
            </div>
            <p className="text-gray-400 text-sm">{project.description}</p>
          </div>
          <div className="flex items-center gap-4">
            {/* Member avatars */}
            <div className="flex -space-x-2">
              {project.members.slice(0, 5).map((m) => (
                <div key={m.id} title={m.user.name}
                     className="w-8 h-8 rounded-full border-2 border-surface-950 bg-gradient-to-br from-primary-500 to-accent-purple
                                flex items-center justify-center text-white text-xs font-bold">
                  {m.user.name.charAt(0).toUpperCase()}
                </div>
              ))}
            </div>
            {/* Progress */}
            <div className="text-right hidden md:block">
              <p className="text-xs text-gray-400">{completionPct}% complete</p>
              <div className="w-24 h-1.5 bg-surface-800 rounded-full mt-1">
                <div className="h-full bg-gradient-to-r from-primary-500 to-accent-purple rounded-full transition-all"
                     style={{ width: `${completionPct}%` }} />
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex gap-1 mb-6 bg-surface-900 border border-surface-800 rounded-xl p-1 w-fit">
        {TABS.map((tab) => {
          const Icon = tab.icon
          return (
            <button key={tab.id} onClick={() => setActiveTab(tab.id)}
                    className={`flex items-center gap-1.5 px-3 py-2 rounded-lg text-sm font-medium transition-all
                      ${activeTab === tab.id
                        ? 'bg-primary-600 text-white shadow-glow-primary'
                        : 'text-gray-400 hover:text-white hover:bg-surface-800'}`}>
              <Icon size={15} /> {tab.label}
            </button>
          )
        })}
      </div>

      {/* Tab Content */}
      <div className="flex-1 overflow-auto">
        {activeTab === 'kanban' && (
          <KanbanBoard tasks={tasks || []} projectId={projectId} onTaskClick={setSelectedTask} />
        )}

        {activeTab === 'list' && (
          <div className="card overflow-hidden">
            <table className="w-full">
              <thead>
                <tr className="border-b border-surface-800">
                  <th className="text-left text-xs font-semibold text-gray-400 uppercase tracking-wider px-4 py-3">Task</th>
                  <th className="text-left text-xs font-semibold text-gray-400 uppercase tracking-wider px-4 py-3 hidden md:table-cell">Status</th>
                  <th className="text-left text-xs font-semibold text-gray-400 uppercase tracking-wider px-4 py-3 hidden md:table-cell">Priority</th>
                  <th className="text-left text-xs font-semibold text-gray-400 uppercase tracking-wider px-4 py-3 hidden lg:table-cell">Assignee</th>
                  <th className="text-right text-xs font-semibold text-gray-400 uppercase tracking-wider px-4 py-3 hidden lg:table-cell">Due</th>
                </tr>
              </thead>
              <tbody>
                {(tasks || []).map((task) => (
                  <tr key={task.id} onClick={() => setSelectedTask(task)}
                      className="border-b border-surface-800 hover:bg-surface-800 cursor-pointer transition-colors">
                    <td className="px-4 py-3">
                      <p className="text-sm font-medium text-white hover:text-primary-400 transition-colors">{task.title}</p>
                      {task.description && <p className="text-xs text-gray-500 truncate max-w-xs mt-0.5">{task.description}</p>}
                    </td>
                    <td className="px-4 py-3 hidden md:table-cell">
                      <span className={STATUS_COLORS[task.status]}>{task.status.replace('_', ' ')}</span>
                    </td>
                    <td className="px-4 py-3 hidden md:table-cell">
                      <span className={PRIORITY_COLORS[task.priority]}>{task.priority}</span>
                    </td>
                    <td className="px-4 py-3 hidden lg:table-cell">
                      {task.assignee ? (
                        <div className="flex items-center gap-2">
                          <div className="w-6 h-6 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple 
                                          flex items-center justify-center text-white text-xs font-bold">
                            {task.assignee.name.charAt(0)}
                          </div>
                          <span className="text-sm text-gray-300">{task.assignee.name}</span>
                        </div>
                      ) : <span className="text-gray-600 text-sm">Unassigned</span>}
                    </td>
                    <td className="px-4 py-3 text-right hidden lg:table-cell">
                      {task.dueDate ? (
                        <span className="text-xs text-gray-400">{parseISO(task.dueDate).toLocaleDateString()}</span>
                      ) : <span className="text-gray-600 text-xs">—</span>}
                    </td>
                  </tr>
                ))}
                {(!tasks || tasks.length === 0) && (
                  <tr><td colSpan={5} className="text-center py-12 text-gray-500">No tasks yet</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}

        {activeTab === 'chat' && (
          <div className="h-[600px]">
            <ChatPanel projectId={projectId} />
          </div>
        )}

        {activeTab === 'activity' && (
          <ActivityTab projectId={projectId} />
        )}

        {activeTab === 'ai' && (
          <div className="max-w-2xl">
            <AIPanel project={project} />
          </div>
        )}

        {activeTab === 'members' && (
          <MembersPanel project={project} projectId={projectId} />
        )}
      </div>

      {/* Task Detail Modal */}
      {selectedTask && (
        <TaskModal task={selectedTask} project={project} onClose={() => setSelectedTask(null)} />
      )}
    </div>
  )
}

function ActivityTab({ projectId }: { projectId: number }) {
  const [activities, setActivities] = useState<import('../types').Activity[]>([])

  useEffect(() => {
    import('../api').then(({ activityApi }) => {
      activityApi.get(projectId).then((data) => setActivities(data.content)).catch(() => {})
    })
  }, [projectId])

  const ACTION_COLORS: Record<string, string> = {
    CREATED: 'text-green-400', UPDATED: 'text-blue-400', DELETED: 'text-red-400'
  }

  return (
    <div className="card p-6 max-w-2xl">
      <h3 className="font-semibold text-white mb-4">Recent Activity</h3>
      {activities.length === 0 ? (
        <p className="text-gray-500 text-sm text-center py-8">No activity yet</p>
      ) : (
        <div className="space-y-3">
          {activities.map((activity) => (
            <div key={activity.id} className="flex gap-3 items-start">
              <div className="w-7 h-7 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple
                              flex items-center justify-center text-white text-xs font-bold flex-shrink-0">
                {activity.actor?.name.charAt(0).toUpperCase() || '?'}
              </div>
              <div>
                <p className="text-sm text-gray-300">
                  <span className="text-white font-medium">{activity.actor?.name}</span>
                  {' '}
                  <span className={ACTION_COLORS[activity.action] || 'text-gray-400'}>{activity.action.toLowerCase()}</span>
                  {' '}{activity.entityType.toLowerCase()}{' '}
                  <span className="text-white">"{activity.entityName}"</span>
                </p>
                <p className="text-xs text-gray-600 mt-0.5">
                  {new Date(activity.createdAt).toLocaleString()}
                </p>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
