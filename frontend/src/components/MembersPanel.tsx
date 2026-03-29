import { useState } from 'react'
import { UserPlus, Trash2, Crown, Shield, User2, Loader2, Mail } from 'lucide-react'
import type { Project } from '../types'
import { useProjectMembers, useInviteMember, useRemoveMember } from '../hooks/useApi'
import { useAppSelector } from '../store'

interface MembersPanelProps {
  project: Project
  projectId: number
}

const ROLE_CONFIG: Record<string, { label: string; icon: React.ElementType; style: string }> = {
  OWNER:  { label: 'Owner',  icon: Crown,  style: 'text-amber-400 bg-amber-400/10 border border-amber-400/20' },
  MEMBER: { label: 'Member', icon: Shield, style: 'text-blue-400 bg-blue-400/10 border border-blue-400/20' },
  VIEWER: { label: 'Viewer', icon: User2,  style: 'text-gray-400 bg-gray-400/10 border border-gray-400/20' },
}

export default function MembersPanel({ project, projectId }: MembersPanelProps) {
  const currentUser = useAppSelector((s) => s.auth.user)
  const [email, setEmail]     = useState('')
  const [showForm, setShowForm] = useState(false)

  const { data: members, isLoading } = useProjectMembers(projectId)
  const invite = useInviteMember(projectId)
  const remove = useRemoveMember(projectId)

  const isOwner = project.owner.id === currentUser?.id

  const handleInvite = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!email.trim()) return
    await invite.mutateAsync(email.trim())
    setEmail('')
    setShowForm(false)
  }

  return (
    <div className="max-w-2xl space-y-6 animate-fade-in">
      {/* Header row */}
      <div className="flex items-center justify-between">
        <div>
          <h3 className="text-lg font-semibold text-white">Team Members</h3>
          <p className="text-sm text-gray-500 mt-0.5">
            {members?.length ?? 0} {members?.length === 1 ? 'person' : 'people'} in this project
          </p>
        </div>
        {isOwner && (
          <button
            onClick={() => { setShowForm((s) => !s); setEmail('') }}
            className="btn-primary flex items-center gap-2 text-sm"
          >
            <UserPlus size={16} />
            Invite Member
          </button>
        )}
      </div>

      {/* Invite form */}
      {isOwner && showForm && (
        <div className="card p-5 border border-primary-500/30 animate-slide-up">
          <h4 className="text-sm font-semibold text-white mb-3 flex items-center gap-2">
            <Mail size={15} className="text-primary-400" />
            Invite by email
          </h4>
          <form onSubmit={handleInvite} className="flex gap-3">
            <input
              id="invite-email-input"
              type="email"
              autoFocus
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="colleague@example.com"
              className="input flex-1 text-sm"
            />
            <button
              type="submit"
              disabled={invite.isPending || !email.trim()}
              className="btn-primary px-4 text-sm disabled:opacity-50 flex items-center gap-2"
            >
              {invite.isPending
                ? <><Loader2 size={14} className="animate-spin" /> Inviting…</>
                : 'Invite'}
            </button>
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="btn-secondary px-4 text-sm"
            >
              Cancel
            </button>
          </form>
          <p className="text-xs text-gray-500 mt-2">
            The user must already have a DevCollab account.
          </p>
        </div>
      )}

      {/* Member list */}
      {isLoading ? (
        <div className="flex items-center justify-center py-16">
          <Loader2 size={24} className="animate-spin text-primary-400" />
        </div>
      ) : (
        <div className="card overflow-hidden">
          <div className="divide-y divide-surface-800">
            {(members ?? []).map((member) => {
              const RoleCfg = ROLE_CONFIG[member.role] ?? ROLE_CONFIG.MEMBER
              const RoleIcon = RoleCfg.icon
              const isSelf   = member.user.id === currentUser?.id
              const isThisOwner = member.role === 'OWNER'

              return (
                <div
                  key={member.id}
                  className="flex items-center gap-4 px-5 py-4 hover:bg-surface-800/50 transition-colors"
                >
                  {/* Avatar */}
                  <div className="w-10 h-10 rounded-full bg-gradient-to-br from-primary-500 to-accent-purple
                                  flex items-center justify-center text-white font-bold text-sm flex-shrink-0">
                    {member.user.name.charAt(0).toUpperCase()}
                  </div>

                  {/* Info */}
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="text-sm font-medium text-white truncate">{member.user.name}</p>
                      {isSelf && (
                        <span className="text-xs text-gray-500">(you)</span>
                      )}
                    </div>
                    <p className="text-xs text-gray-500 truncate">{member.user.email}</p>
                    {member.joinedAt && (
                      <p className="text-xs text-gray-600 mt-0.5">
                        Joined {new Date(member.joinedAt).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })}
                      </p>
                    )}
                  </div>

                  {/* Role badge */}
                  <span className={`flex items-center gap-1.5 text-xs font-medium px-2.5 py-1 rounded-full flex-shrink-0 ${RoleCfg.style}`}>
                    <RoleIcon size={11} />
                    {RoleCfg.label}
                  </span>

                  {/* Remove button — owner sees it for non-owner members only */}
                  {isOwner && !isThisOwner && !isSelf && (
                    <button
                      onClick={() => {
                        if (confirm(`Remove ${member.user.name} from this project?`)) {
                          remove.mutate(member.user.id)
                        }
                      }}
                      disabled={remove.isPending}
                      title="Remove member"
                      className="p-2 rounded-lg text-gray-500 hover:text-red-400 hover:bg-red-400/10 transition-all flex-shrink-0 disabled:opacity-40"
                    >
                      {remove.isPending
                        ? <Loader2 size={15} className="animate-spin" />
                        : <Trash2 size={15} />}
                    </button>
                  )}
                </div>
              )
            })}
          </div>
        </div>
      )}
    </div>
  )
}
