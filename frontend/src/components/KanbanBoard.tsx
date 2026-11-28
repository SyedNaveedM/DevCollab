import { useState, useEffect } from 'react'
import {
  DndContext, DragEndEvent, DragOverEvent, DragStartEvent,
  PointerSensor, useSensor, useSensors, DragOverlay, closestCorners, useDroppable
} from '@dnd-kit/core'
import { SortableContext, verticalListSortingStrategy, useSortable } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { Plus, MoreHorizontal, AlertCircle, Clock, CheckCircle, GitPullRequest, UserCircle, Calendar } from 'lucide-react'
import type { Task, TaskStatus } from '../types'
import { useUpdateTask, useCreateTask } from '../hooks/useApi'
import { useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import { parseISO } from 'date-fns'

const COLUMNS: { id: TaskStatus; label: string; color: string; icon: React.ElementType }[] = [
  { id: 'TODO', label: 'To Do', color: 'border-gray-600', icon: Clock },
  { id: 'IN_PROGRESS', label: 'In Progress', color: 'border-blue-500', icon: AlertCircle },
  { id: 'IN_REVIEW', label: 'In Review', color: 'border-purple-500', icon: GitPullRequest },
  { id: 'DONE', label: 'Done', color: 'border-green-500', icon: CheckCircle },
]

const PRIORITY_COLORS: Record<string, string> = {
  LOW: 'text-gray-400 bg-gray-500/10', MEDIUM: 'text-yellow-400 bg-yellow-500/10',
  HIGH: 'text-orange-400 bg-orange-500/10', URGENT: 'text-red-400 bg-red-500/10',
}

function TaskCard({ task, onClick }: { task: Task; onClick: () => void }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: task.id })
  const style = { transform: CSS.Transform.toString(transform), transition, opacity: isDragging ? 0.4 : 1 }

  return (
    <div ref={setNodeRef} style={style} {...attributes} {...listeners}
         className="task-card group" onClick={onClick}>
      <div className="flex items-start justify-between gap-2 mb-2">
        <h4 className="text-sm font-medium text-white leading-snug line-clamp-2 group-hover:text-primary-300 transition-colors">
          {task.title}
        </h4>
        <button className="opacity-0 group-hover:opacity-100 transition-opacity p-0.5 rounded text-gray-500 hover:text-gray-300">
          <MoreHorizontal size={14} />
        </button>
      </div>

      {task.description && (
        <p className="text-xs text-gray-500 mb-3 line-clamp-2">{task.description}</p>
      )}

      <div className="flex items-center justify-between mt-auto">
        <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${PRIORITY_COLORS[task.priority] || ''}`}>
          {task.priority}
        </span>
        <div className="flex items-center gap-2">
          {task.dueDate && (
            <span className="flex items-center gap-1 text-xs text-gray-500">
              <Calendar size={10} /> {parseISO(task.dueDate).toLocaleDateString('en', { month: 'short', day: 'numeric' })}
            </span>
          )}
          {task.assignee ? (
            <div className="w-6 h-6 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple 
                            flex items-center justify-center text-white text-xs font-bold"
                 title={task.assignee.name}>
              {task.assignee.name.charAt(0).toUpperCase()}
            </div>
          ) : (
            <UserCircle size={16} className="text-gray-600" />
          )}
        </div>
      </div>
    </div>
  )
}

function DroppableColumn({ id, className, children }: { id: TaskStatus; className: string; children: React.ReactNode }) {
  const { setNodeRef } = useDroppable({ id })
  return <div ref={setNodeRef} id={id} className={className}>{children}</div>
}

interface KanbanBoardProps {
  tasks: Task[]
  projectId: number
  onTaskClick: (task: Task) => void
}

export default function KanbanBoard({ tasks, projectId, onTaskClick }: KanbanBoardProps) {
  const updateTask = useUpdateTask(projectId)
  const createTask = useCreateTask(projectId)
  const qc = useQueryClient()

  const [localTasks, setLocalTasks] = useState<Task[]>(tasks)
  const [activeTask, setActiveTask] = useState<Task | null>(null)
  const [addingTo, setAddingTo] = useState<TaskStatus | null>(null)
  const [newTaskTitle, setNewTaskTitle] = useState('')

  useEffect(() => { setLocalTasks(tasks) }, [tasks])

  const sensors = useSensors(useSensor(PointerSensor, { activationConstraint: { distance: 8 } }))

  const getColumnTasks = (status: TaskStatus) =>
    localTasks.filter((t) => t.status === status).sort((a, b) => a.position - b.position)

  const handleDragStart = (event: DragStartEvent) => {
    const task = localTasks.find((t) => t.id === event.active.id)
    if (task) setActiveTask(task)
  }

  const handleDragOver = (event: DragOverEvent) => {
    const { active, over } = event
    if (!over) return
    const overId = over.id as string
    const activeTask = localTasks.find((t) => t.id === active.id)
    if (!activeTask) return

    // Check if dropped over a column
    const columnStatus = COLUMNS.find((c) => c.id === overId)?.id
    if (columnStatus && activeTask.status !== columnStatus) {
      setLocalTasks((prev) =>
        prev.map((t) => t.id === activeTask.id ? { ...t, status: columnStatus } : t)
      )
    }
  }

  const handleDragEnd = (event: DragEndEvent) => {
    const { active, over } = event
    setActiveTask(null)
    // handleDragOver already moved the card locally, so compare with the server's copy of the task.
    const task = tasks.find((t) => t.id === active.id)
    if (!over || !task) {
      setLocalTasks(tasks)
      return
    }

    const columnStatus = COLUMNS.find((c) => c.id === over.id)?.id || task.status
    const overTask = localTasks.find((t) => t.id === over.id)
    const newStatus = (overTask?.status || columnStatus) as TaskStatus

    if (task.status !== newStatus) {
      // The card already moved on screen; if the server refuses the move, put it back.
      updateTask.mutate(
        { taskId: task.id, data: { ...task, status: newStatus } },
        { onError: () => setLocalTasks(tasks) },
      )
    } else {
      setLocalTasks(tasks)
    }
  }

  const handleAddTask = async (status: TaskStatus) => {
    if (!newTaskTitle.trim()) return
    await createTask.mutateAsync({ title: newTaskTitle.trim(), status })
    setNewTaskTitle('')
    setAddingTo(null)
  }

  return (
    <DndContext sensors={sensors} collisionDetection={closestCorners}
                onDragStart={handleDragStart} onDragOver={handleDragOver} onDragEnd={handleDragEnd}>
      <div className="flex gap-4 overflow-x-auto pb-4 scrollbar-none min-h-[500px]">
        {COLUMNS.map((col) => {
          const colTasks = getColumnTasks(col.id)
          const ColIcon = col.icon
          return (
            <DroppableColumn key={col.id} id={col.id}
                             className={`kanban-column flex flex-col border-t-2 ${col.color}`}>
              {/* Column header */}
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2">
                  <ColIcon size={15} className="text-gray-400" />
                  <h3 className="text-sm font-semibold text-gray-200">{col.label}</h3>
                  <span className="w-5 h-5 rounded-full bg-surface-800 flex items-center justify-center 
                                   text-xs text-gray-400 font-medium">{colTasks.length}</span>
                </div>
                <button onClick={() => { setAddingTo(col.id); setNewTaskTitle('') }}
                        className="p-1 rounded text-gray-500 hover:text-white hover:bg-surface-700 transition-all">
                  <Plus size={14} />
                </button>
              </div>

              {/* Add task inline */}
              {addingTo === col.id && (
                <div className="mb-3 animate-slide-up">
                  <input autoFocus type="text" value={newTaskTitle}
                         onChange={(e) => setNewTaskTitle(e.target.value)}
                         onKeyDown={(e) => {
                           if (e.key === 'Enter') handleAddTask(col.id)
                           if (e.key === 'Escape') setAddingTo(null)
                         }}
                         className="input text-sm mb-2" placeholder="Task name... (Enter to create)" />
                  <div className="flex gap-2">
                    <button onClick={() => handleAddTask(col.id)} className="btn-primary text-xs py-1.5 flex-1">Add</button>
                    <button onClick={() => setAddingTo(null)} className="btn-secondary text-xs py-1.5">Cancel</button>
                  </div>
                </div>
              )}

              {/* Tasks */}
              <SortableContext items={colTasks.map((t) => t.id)} strategy={verticalListSortingStrategy}>
                <div className="space-y-2.5 flex-1">
                  {colTasks.map((task) => (
                    <TaskCard key={task.id} task={task} onClick={() => onTaskClick(task)} />
                  ))}
                </div>
              </SortableContext>

              {colTasks.length === 0 && addingTo !== col.id && (
                <div className="flex-1 flex items-center justify-center">
                  <p className="text-xs text-gray-600 text-center">Drop tasks here</p>
                </div>
              )}
            </DroppableColumn>
          )
        })}
      </div>

      <DragOverlay>
        {activeTask && (
          <div className="task-card opacity-90 shadow-2xl border-primary-500/50 rotate-1 scale-105">
            <h4 className="text-sm font-medium text-white">{activeTask.title}</h4>
          </div>
        )}
      </DragOverlay>
    </DndContext>
  )
}
