import { NavLink, useNavigate } from 'react-router-dom'
import { LayoutDashboard, FolderKanban, Menu, ChevronLeft, Sparkles, Settings, LogOut, Code2 } from 'lucide-react'
import { useAppDispatch, useAppSelector } from '../store'
import { toggleSidebar } from '../store/uiSlice'
import { logout } from '../store/authSlice'
import { useProjects } from '../hooks/useApi'
import { authApi } from '../api'
import { queryClient } from '../main'

export default function Sidebar() {
  const dispatch = useAppDispatch()
  const navigate = useNavigate()
  const sidebarOpen = useAppSelector((s) => s.ui.sidebarOpen)
  const user = useAppSelector((s) => s.auth.user)
  const refreshToken = useAppSelector((s) => s.auth.refreshToken)
  const { data: projects } = useProjects()

  const handleLogout = async () => {
    try {
      if (refreshToken) await authApi.logout(refreshToken)
    } finally {
      // Clear all cached data on logout
      queryClient.clear()
      dispatch(logout())
      navigate('/login')
    }
  }

  return (
    <div className={`fixed left-0 top-0 h-full bg-surface-900 border-r border-surface-800 
                     flex flex-col transition-all duration-300 z-40 
                     ${sidebarOpen ? 'w-64' : 'w-16'}`}>
      
      {/* Header */}
      <div className="flex items-center justify-between p-4 border-b border-surface-800 h-16">
        {sidebarOpen && (
          <div className="flex items-center gap-2 animate-fade-in">
            <div className="w-8 h-8 bg-gradient-to-br from-primary-500 to-accent-purple rounded-lg flex items-center justify-center">
              <Code2 size={16} className="text-white" />
            </div>
            <span className="font-bold text-white text-lg gradient-text">DevCollab</span>
          </div>
        )}
        <button onClick={() => dispatch(toggleSidebar())}
                className="p-1.5 rounded-lg text-gray-400 hover:text-white hover:bg-surface-800 transition-all ml-auto">
          {sidebarOpen ? <ChevronLeft size={18} /> : <Menu size={18} />}
        </button>
      </div>

      {/* Navigation */}
      <nav className="flex-1 overflow-y-auto p-3 space-y-1">
        <NavLink to="/dashboard" 
                 className={({ isActive }) => isActive ? 'sidebar-item-active flex' : 'sidebar-item flex'}>
          <LayoutDashboard size={18} className="flex-shrink-0" />
          {sidebarOpen && <span className="animate-fade-in">Dashboard</span>}
        </NavLink>

        {sidebarOpen && projects && projects.length > 0 && (
          <div className="mt-4">
            <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider px-3 mb-2">
              Projects
            </p>
            {projects.slice(0, 8).map((project) => (
              <NavLink
                key={project.id}
                to={`/projects/${project.id}`}
                className={({ isActive }) => isActive ? 'sidebar-item-active flex' : 'sidebar-item flex'}>
                <FolderKanban size={16} className="flex-shrink-0" />
                <span className="truncate animate-fade-in">{project.name}</span>
              </NavLink>
            ))}
          </div>
        )}
      </nav>

      {/* User Footer */}
      <div className="p-3 border-t border-surface-800 space-y-1">
        <button className="sidebar-item w-full">
          <Settings size={18} className="flex-shrink-0" />
          {sidebarOpen && <span>Settings</span>}
        </button>
        <button onClick={handleLogout} className="sidebar-item w-full text-red-400 hover:text-red-300 hover:bg-red-400/10">
          <LogOut size={18} className="flex-shrink-0" />
          {sidebarOpen && <span>Sign out</span>}
        </button>
        {sidebarOpen && user && (
          <div className="flex items-center gap-3 px-3 py-2 mt-2 animate-fade-in">
            <div className="w-8 h-8 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple flex items-center justify-center text-white text-sm font-bold flex-shrink-0">
              {user.name.charAt(0).toUpperCase()}
            </div>
            <div className="overflow-hidden">
              <p className="text-sm font-medium text-white truncate">{user.name}</p>
              <p className="text-xs text-gray-500 truncate">{user.email}</p>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
