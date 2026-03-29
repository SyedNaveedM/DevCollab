import { Outlet } from 'react-router-dom'
import Sidebar from './Sidebar'
import Navbar from './Navbar'
import { useAppSelector } from '../store'

export default function Layout() {
  const sidebarOpen = useAppSelector((s) => s.ui.sidebarOpen)

  return (
    <div className="flex h-screen bg-surface-950 overflow-hidden">
      <Sidebar />
      <div className={`flex-1 flex flex-col overflow-hidden transition-all duration-300 ${sidebarOpen ? 'ml-64' : 'ml-16'}`}>
        <Navbar />
        <main className="flex-1 overflow-y-auto bg-mesh p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
