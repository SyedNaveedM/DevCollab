import { useState, useEffect } from 'react'
import { X, MessageSquare, Calendar, User, Flag, Trash2, Edit3, Check, Loader2 } from 'lucide-react'
import type { Task, Project } from '../types'
import { useComments, useAddComment, useUpdateTask, useDeleteTask, useTasks } from '../hooks/useApi'
import { useAppSelector } from '../store'
import { format, parseISO } from 'date-fns'

const STATUS_OPTIONS = ['TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE']
const PRIORITY_OPTIONS = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']

const STATUS_COLORS: Record<string, string> = {
  TODO: 'badge-todo', IN_PROGRESS: 'badge-in-progress', IN_REVIEW: 'badge-in-review', DONE: 'badge-done',
}
const PRIORITY_COLORS: Record<string, string> = {
  LOW: 'badge-low', MEDIUM: 'badge-medium', HIGH: 'badge-high', URGENT: 'badge-urgent',
}

interface TaskModalProps {
  task: Task
  project: Project
  onClose: () => void
}

export default function TaskModal({ task: openedTask, project, onClose }: TaskModalProps) {
  const user = useAppSelector((s) => s.auth.user)
  const { data: tasks } = useTasks(project.id)
  const task = tasks?.find((t) => t.id === openedTask.id) ?? openedTask
  const [editMode, setEditMode] = useState(false)
  const [editData, setEditData] = useState({ title: task.title, description: task.description || '', status: task.status, priority: task.priority })
  const [newComment, setNewComment] = useState('')

  const { data: comments } = useComments(task.id)
  const addComment = useAddComment(task.id)
  const updateTask = useUpdateTask(project.id)
  const deleteTask = useDeleteTask(project.id)

  useEffect(() => {
    const handler = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    document.addEventListener('keydown', handler)
    return () => document.removeEventListener('keydown', handler)
  }, [onClose])

  const handleSave = async () => {
    await updateTask.mutateAsync({ taskId: task.id, data: editData })
    setEditMode(false)
  }

  const handleDelete = async () => {
    if (confirm('Delete this task?')) {
      await deleteTask.mutateAsync(task.id)
      onClose()
    }
  }

  const handleAddComment = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!newComment.trim()) return
    await addComment.mutateAsync(newComment)
    setNewComment('')
  }

  return (
    <div className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center z-50 p-4 animate-fade-in"
         onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="bg-surface-900 border border-surface-700 rounded-2xl w-full max-w-2xl max-h-[90vh] flex flex-col shadow-2xl animate-slide-up">
        {/* Header */}
        <div className="flex items-start justify-between p-6 border-b border-surface-800">
          <div className="flex-1 pr-4">
            {editMode ? (
              <input value={editData.title} onChange={(e) => setEditData({ ...editData, title: e.target.value })}
                     className="input text-lg font-semibold w-full" />
            ) : (
              <h2 className="text-lg font-semibold text-white">{task.title}</h2>
            )}
            <div className="flex items-center gap-2 mt-2">
              <span className={STATUS_COLORS[task.status]}>{task.status.replace('_', ' ')}</span>
              <span className={PRIORITY_COLORS[task.priority]}>{task.priority}</span>
            </div>
          </div>
          <div className="flex items-center gap-2">
            {editMode ? (
              <>
                <button onClick={handleSave} disabled={updateTask.isPending}
                        className="btn-primary flex items-center gap-1 py-1.5 px-3 text-sm">
                  {updateTask.isPending ? <Loader2 size={14} className="animate-spin" /> : <Check size={14} />} Save
                </button>
                <button onClick={() => setEditMode(false)} className="btn-ghost py-1.5 px-3 text-sm">Cancel</button>
              </>
            ) : (
              <button onClick={() => {
                        setEditData({ title: task.title, description: task.description || '', status: task.status, priority: task.priority })
                        setEditMode(true)
                      }}
                      className="btn-secondary flex items-center gap-1 py-1.5 px-3 text-sm">
                <Edit3 size={14} /> Edit
              </button>
            )}
            <button onClick={handleDelete} className="btn-danger p-2"><Trash2 size={14} /></button>
            <button onClick={onClose} className="btn-ghost p-2"><X size={16} /></button>
          </div>
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto p-6 space-y-6">
          {/* Meta info */}
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-3">
              <div className="flex items-center gap-2 text-sm">
                <Flag size={14} className="text-gray-500" />
                {editMode ? (
                  <div className="flex gap-2 flex-wrap">
                    {STATUS_OPTIONS.map((s) => (
                      <button key={s} onClick={() => setEditData({ ...editData, status: s as typeof editData.status })}
                              className={`px-2 py-0.5 rounded text-xs border transition-all ${
                                editData.status === s ? 'border-primary-500 text-primary-400' : 'border-surface-600 text-gray-400'}`}>
                        {s.replace('_', ' ')}
                      </button>
                    ))}
                  </div>
                ) : (
                  <span className="text-gray-300">Status: <span className="text-white font-medium">{task.status.replace('_', ' ')}</span></span>
                )}
              </div>
              <div className="flex items-center gap-2 text-sm">
                <Flag size={14} className="text-gray-500" />
                {editMode ? (
                  <div className="flex gap-2 flex-wrap">
                    {PRIORITY_OPTIONS.map((p) => (
                      <button key={p} onClick={() => setEditData({ ...editData, priority: p as typeof editData.priority })}
                              className={`px-2 py-0.5 rounded text-xs border transition-all ${
                                editData.priority === p ? 'border-primary-500 text-primary-400' : 'border-surface-600 text-gray-400'}`}>
                        {p}
                      </button>
                    ))}
                  </div>
                ) : (
                  <span className="text-gray-300">Priority: <span className="text-white font-medium">{task.priority}</span></span>
                )}
              </div>
            </div>
            <div className="space-y-3 text-sm">
              {task.assignee && (
                <div className="flex items-center gap-2">
                  <User size={14} className="text-gray-500" />
                  <span className="text-gray-400">Assignee:</span>
                  <div className="flex items-center gap-1.5">
                    <div className="w-5 h-5 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple
                                    flex items-center justify-center text-white text-xs font-bold">
                      {task.assignee.name.charAt(0)}
                    </div>
                    <span className="text-white">{task.assignee.name}</span>
                  </div>
                </div>
              )}
              {task.dueDate && (
                <div className="flex items-center gap-2">
                  <Calendar size={14} className="text-gray-500" />
                  <span className="text-gray-400">Due:</span>
                  <span className="text-white">{format(parseISO(task.dueDate), 'MMM d, yyyy')}</span>
                </div>
              )}
              <div className="flex items-center gap-2">
                <Calendar size={14} className="text-gray-500" />
                <span className="text-gray-400">Created:</span>
                <span className="text-white">{format(new Date(task.createdAt), 'MMM d, yyyy')}</span>
              </div>
            </div>
          </div>

          {/* Description */}
          <div>
            <h4 className="text-sm font-semibold text-gray-300 mb-2">Description</h4>
            {editMode ? (
              <textarea value={editData.description}
                        onChange={(e) => setEditData({ ...editData, description: e.target.value })}
                        className="input resize-none text-sm" rows={4} placeholder="Add a description..." />
            ) : (
              <p className="text-sm text-gray-400 leading-relaxed">
                {task.description || <span className="italic text-gray-600">No description provided</span>}
              </p>
            )}
          </div>

          {/* Comments */}
          <div>
            <h4 className="text-sm font-semibold text-gray-300 mb-3 flex items-center gap-2">
              <MessageSquare size={14} /> Comments ({comments?.length ?? 0})
            </h4>

            {/* Add comment */}
            <form onSubmit={handleAddComment} className="flex gap-2 mb-4">
              <div className="w-7 h-7 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple 
                              flex items-center justify-center text-white text-xs font-bold flex-shrink-0 mt-1">
                {user?.name.charAt(0).toUpperCase()}
              </div>
              <div className="flex-1 flex gap-2">
                <input value={newComment} onChange={(e) => setNewComment(e.target.value)}
                       className="input text-sm flex-1" placeholder="Write a comment..." />
                <button type="submit" disabled={!newComment.trim() || addComment.isPending}
                        className="btn-primary px-3 text-sm disabled:opacity-50">
                  {addComment.isPending ? <Loader2 size={14} className="animate-spin" /> : 'Post'}
                </button>
              </div>
            </form>

            {/* Comment list */}
            <div className="space-y-3">
              {comments?.map((comment) => (
                <div key={comment.id} className="flex gap-2 animate-fade-in">
                  <div className="w-7 h-7 rounded-full bg-gradient-to-br from-accent-purple to-accent-teal 
                                  flex items-center justify-center text-white text-xs font-bold flex-shrink-0">
                    {comment.author.name.charAt(0).toUpperCase()}
                  </div>
                  <div className="flex-1 bg-surface-800 rounded-lg p-3">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-sm font-medium text-white">{comment.author.name}</span>
                      <span className="text-xs text-gray-500">{format(new Date(comment.createdAt), 'MMM d, HH:mm')}</span>
                    </div>
                    <p className="text-sm text-gray-300">{comment.content}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
