import { useState, useEffect, useMemo, useRef } from 'react'
import { Link } from 'react-router-dom'
import { Plus, FolderKanban, CheckCircle2, Clock, Users, TrendingUp, AlertTriangle } from 'lucide-react'
import { useProjects, useCreateProject } from '../hooks/useApi'
import { useWebSocket } from '../hooks/useWebSocket'
import { useQueryClient } from '@tanstack/react-query'
import { useAppSelector } from '../store'
import type { Project } from '../types'

function StatCard({ label, value, icon: Icon, color }: {
  label: string; value: number | string; icon: React.ElementType; color: string
}) {
  return (
    <div className="card p-5">
      <div className="flex items-center justify-between mb-3">
        <p className="text-sm text-gray-400">{label}</p>
        <div className={`w-9 h-9 rounded-lg ${color} flex items-center justify-center`}>
          <Icon size={18} />
        </div>
      </div>
      <p className="text-3xl font-bold text-white">{value}</p>
    </div>
  )
}

function ProjectCard({ project }: { project: Project }) {
  const progress = project.taskCount > 0
    ? Math.round((project.completedTaskCount / project.taskCount) * 100)
    : 0

  const statusColors: Record<string, string> = {
    ACTIVE: 'bg-green-500/20 text-green-400',
    ARCHIVED: 'bg-gray-500/20 text-gray-400',
    COMPLETED: 'bg-blue-500/20 text-blue-400',
  }

  return (
    <Link to={`/projects/${project.id}`} className="card-hover block p-5 group">
      <div className="flex items-start justify-between mb-4">
        <div className="flex-1 min-w-0">
          <h3 className="font-semibold text-white mb-1 truncate group-hover:text-primary-400 transition-colors">
            {project.name}
          </h3>
          <p className="text-sm text-gray-500 line-clamp-2">{project.description || 'No description'}</p>
        </div>
        <span className={`ml-3 px-2.5 py-1 rounded-full text-xs font-medium flex-shrink-0 ${statusColors[project.status] || ''}`}>
          {project.status}
        </span>
      </div>

      {/* Progress bar */}
      <div className="mb-4">
        <div className="flex justify-between text-xs text-gray-500 mb-1.5">
          <span>{project.completedTaskCount}/{project.taskCount} tasks</span>
          <span className="font-medium">{progress}%</span>
        </div>
        <div className="h-1.5 bg-surface-800 rounded-full overflow-hidden">
          <div
            className="h-full bg-gradient-to-r from-primary-500 to-accent-purple rounded-full transition-all duration-500"
            style={{ width: `${progress}%` }}
          />
        </div>
      </div>

      {/* Footer */}
      <div className="flex items-center justify-between">
        <div className="flex -space-x-2">
          {project.members.slice(0, 4).map((member) => (
            <div key={member.id}
                 className="w-7 h-7 rounded-full border-2 border-surface-900 bg-gradient-to-br from-primary-500 to-accent-purple
                            flex items-center justify-center text-white text-xs font-bold"
                 title={member.user.name}>
              {member.user.name.charAt(0).toUpperCase()}
            </div>
          ))}
          {project.members.length > 4 && (
            <div className="w-7 h-7 rounded-full border-2 border-surface-900 bg-surface-700 
                            flex items-center justify-center text-gray-400 text-xs">
              +{project.members.length - 4}
            </div>
          )}
        </div>
        <p className="text-xs text-gray-600">
          {new Date(project.createdAt).toLocaleDateString()}
        </p>
      </div>
    </Link>
  )
}

export default function DashboardPage() {
  const qc = useQueryClient()
  const { data: projects, isLoading, isError, refetch } = useProjects()
  const createProject = useCreateProject()
  const user = useAppSelector((s) => s.auth.user)
  const [showNewProject, setShowNewProject] = useState(false)
  const [newProject, setNewProject] = useState({ name: '', description: '' })
  const creating = useRef(false)

  // ─── Real-time Synchronization ─────────────────────────────────────
  const projectIds = useMemo(() => projects?.map((p) => p.id) || [], [projects])
  const { onTaskEvent } = useWebSocket(projectIds)

  useEffect(() => {
    const unsubscribe = onTaskEvent((event) => {
      // Refresh the projects list to update stats and cards
      qc.invalidateQueries({ queryKey: ['projects'] })
      // And specifically the project that changed if needed
      if (Number(event.projectId)) {
        qc.invalidateQueries({ queryKey: ['projects', Number(event.projectId)] })
      }
    })
    return unsubscribe
  }, [onTaskEvent, qc])
  // ───────────────────────────────────────────────────────────────────

  const totalTasks = projects?.reduce((sum, p) => sum + p.taskCount, 0) ?? 0
  const completedTasks = projects?.reduce((sum, p) => sum + p.completedTaskCount, 0) ?? 0
  const totalMembers = new Set(projects?.flatMap((p) => p.members.map((m) => m.user.id))).size

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault()
    // isPending only disables the button after the next render, so a quick second click would submit again.
    if (creating.current) return
    creating.current = true
    try {
      await createProject.mutateAsync(newProject)
      setNewProject({ name: '', description: '' })
      setShowNewProject(false)
    } finally {
      creating.current = false
    }
  }

  return (
    <div className="max-w-7xl mx-auto space-y-8 animate-fade-in">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-white">
            Good morning, <span className="gradient-text">{user?.name?.split(' ')[0]}</span> 👋
          </h1>
          <p className="text-gray-400 mt-1">Here's what's happening with your projects</p>
        </div>
        <button onClick={() => setShowNewProject(true)} className="btn-primary flex items-center gap-2">
          <Plus size={18} /> New Project
        </button>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Total Projects" value={projects?.length ?? 0} icon={FolderKanban} color="bg-primary-500/20 text-primary-400" />
        <StatCard label="Total Tasks" value={totalTasks} icon={Clock} color="bg-yellow-500/20 text-yellow-400" />
        <StatCard label="Completed" value={completedTasks} icon={CheckCircle2} color="bg-green-500/20 text-green-400" />
        <StatCard label="Collaborators" value={totalMembers} icon={Users} color="bg-purple-500/20 text-purple-400" />
      </div>

      {/* New Project modal */}
      {showNewProject && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-50 p-4 animate-fade-in">
          <div className="card w-full max-w-md p-6 animate-slide-up">
            <h2 className="text-lg font-semibold text-white mb-5">Create new project</h2>
            <form onSubmit={handleCreate} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-300 mb-1.5">Project name *</label>
                <input type="text" required value={newProject.name}
                       onChange={(e) => setNewProject({ ...newProject, name: e.target.value })}
                       className="input" placeholder="My awesome project" />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-300 mb-1.5">Description</label>
                <textarea value={newProject.description}
                          onChange={(e) => setNewProject({ ...newProject, description: e.target.value })}
                          className="input min-h-[80px] resize-none" placeholder="What are you building?" />
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowNewProject(false)} className="btn-secondary flex-1">Cancel</button>
                <button type="submit" disabled={createProject.isPending} className="btn-primary flex-1">
                  {createProject.isPending ? 'Creating...' : 'Create Project'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Projects Grid */}
      {isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="card p-5 h-48 animate-pulse">
              <div className="h-4 bg-surface-800 rounded mb-3 w-3/4" />
              <div className="h-3 bg-surface-800 rounded mb-2 w-full" />
              <div className="h-3 bg-surface-800 rounded w-2/3" />
            </div>
          ))}
        </div>
      ) : isError ? (
        <div className="card p-12 text-center">
          <AlertTriangle size={48} className="text-red-400 mx-auto mb-4" />
          <h3 className="text-lg font-semibold text-white mb-2">Couldn't load your projects</h3>
          <p className="text-gray-500 mb-6">Check your connection and try again.</p>
          <button onClick={() => refetch()} className="btn-primary inline-flex items-center gap-2">
            Retry
          </button>
        </div>
      ) : projects && projects.length > 0 ? (
        <div>
          <h2 className="text-lg font-semibold text-white mb-4 flex items-center gap-2">
            <TrendingUp size={18} className="text-primary-400" />
            Your Projects
          </h2>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {projects.map((p) => <ProjectCard key={p.id} project={p} />)}
          </div>
        </div>
      ) : (
        <div className="card p-12 text-center">
          <FolderKanban size={48} className="text-gray-600 mx-auto mb-4" />
          <h3 className="text-lg font-semibold text-white mb-2">No projects yet</h3>
          <p className="text-gray-500 mb-6">Create your first project to start collaborating</p>
          <button onClick={() => setShowNewProject(true)} className="btn-primary inline-flex items-center gap-2">
            <Plus size={16} /> Create Project
          </button>
        </div>
      )}
    </div>
  )
}
