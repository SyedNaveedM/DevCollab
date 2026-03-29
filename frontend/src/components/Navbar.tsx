import { Bell, Search } from 'lucide-react'
import { useAppSelector } from '../store'

export default function Navbar() {
  const user = useAppSelector((s) => s.auth.user)

  return (
    <header className="h-16 bg-surface-900/80 backdrop-blur-sm border-b border-surface-800 
                        flex items-center justify-between px-6 flex-shrink-0 z-30">
      {/* Search */}
      <div className="relative max-w-sm w-full">
        <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
        <input
          type="text"
          placeholder="Search projects, tasks..."
          className="w-full bg-surface-800 border border-surface-700 rounded-lg pl-9 pr-4 py-2 
                     text-sm text-white placeholder-gray-500
                     focus:outline-none focus:ring-2 focus:ring-primary-500/30 focus:border-primary-500
                     transition-all duration-200"
        />
      </div>

      {/* Right side */}
      <div className="flex items-center gap-3">
        <button className="relative p-2 rounded-lg text-gray-400 hover:text-white hover:bg-surface-800 transition-all">
          <Bell size={18} />
          <span className="absolute top-1.5 right-1.5 w-2 h-2 bg-primary-500 rounded-full" />
        </button>
        
        <div className="flex items-center gap-2.5 pl-3 border-l border-surface-700">
          <div className="w-8 h-8 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple 
                          flex items-center justify-center text-white text-sm font-bold">
            {user?.name.charAt(0).toUpperCase()}
          </div>
          <div className="hidden md:block">
            <p className="text-sm font-medium text-white">{user?.name}</p>
            <p className="text-xs text-gray-500">{user?.role}</p>
          </div>
        </div>
      </div>
    </header>
  )
}
