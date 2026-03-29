import { useState } from 'react'
import { Sparkles, Code2, RefreshCw, CheckCircle, AlertCircle, Copy, Loader2 } from 'lucide-react'
import { useSuggestTasks, useReviewCode } from '../hooks/useApi'
import type { Project, TaskSuggestions, CodeReview, TaskSuggestion } from '../types'
import toast from 'react-hot-toast'

interface AIPanelProps {
  project: Project
}

const SEVERITY_COLORS = {
  HIGH: 'text-red-400 bg-red-500/10 border-red-500/30',
  MEDIUM: 'text-yellow-400 bg-yellow-500/10 border-yellow-500/30',
  LOW: 'text-blue-400 bg-blue-500/10 border-blue-500/30',
}

const PRIORITY_COLORS: Record<string, string> = {
  HIGH: 'text-orange-400 bg-orange-500/10', MEDIUM: 'text-yellow-400 bg-yellow-500/10',
  LOW: 'text-gray-400 bg-gray-500/10', URGENT: 'text-red-400 bg-red-500/10',
}

export default function AIPanel({ project }: AIPanelProps) {
  const [activeTab, setActiveTab] = useState<'tasks' | 'review'>('tasks')
  const [suggestions, setSuggestions] = useState<TaskSuggestions | null>(null)
  const [codeReview, setCodeReview] = useState<CodeReview | null>(null)
  const [code, setCode] = useState('')
  const [language, setLanguage] = useState('javascript')

  const suggestTasksMutation = useSuggestTasks()
  const reviewCodeMutation = useReviewCode()

  const handleSuggestTasks = async () => {
    const result = await suggestTasksMutation.mutateAsync({
      projectName: project.name,
      projectDescription: project.description || '',
      existingTasks: [],
    })
    try {
      const parsed = JSON.parse(result.result)
      if (parsed.error) {
        toast.error(parsed.error)
        return
      }
      setSuggestions(parsed)
    } catch (err) {
      console.error('AI Parsing Error:', err, '\nRaw Output:', result.result)
      toast.error('Received malformed response from AI.')
      setSuggestions({ suggestions: [] })
    }
  }

  const handleReviewCode = async () => {
    if (!code.trim()) { toast.error('Please paste some code first'); return }
    const result = await reviewCodeMutation.mutateAsync({ code, language })
    try {
      const parsed = JSON.parse(result.result)
      if (parsed.error) {
        toast.error(parsed.error)
        return
      }
      setCodeReview(parsed)
    } catch (err) {
      console.error('AI Parsing Error:', err, '\nRaw Output:', result.result)
      toast.error('Received malformed response from AI.')
      setCodeReview({ summary: 'Analysis failed.', score: 0, issues: [], strengths: [], recommendations: [] })
    }
  }

  return (
    <div className="card flex flex-col h-full">
      {/* Header */}
      <div className="p-5 border-b border-surface-800">
        <div className="flex items-center gap-2 mb-4">
          <div className="w-8 h-8 bg-gradient-to-br from-accent-purple to-primary-500 rounded-lg flex items-center justify-center">
            <Sparkles size={16} className="text-white" />
          </div>
          <div>
            <h3 className="font-semibold text-white">AI Assistant</h3>
            <p className="text-xs text-gray-500">Powered by Gemini</p>
          </div>
        </div>
        <div className="flex gap-1 bg-surface-800 rounded-lg p-1">
          <button onClick={() => setActiveTab('tasks')}
                  className={`flex-1 py-1.5 text-xs font-medium rounded-md flex items-center justify-center gap-1.5 transition-all
                    ${activeTab === 'tasks' ? 'bg-primary-600 text-white' : 'text-gray-400 hover:text-white'}`}>
            <Sparkles size={12} /> Task Suggestions
          </button>
          <button onClick={() => setActiveTab('review')}
                  className={`flex-1 py-1.5 text-xs font-medium rounded-md flex items-center justify-center gap-1.5 transition-all
                    ${activeTab === 'review' ? 'bg-primary-600 text-white' : 'text-gray-400 hover:text-white'}`}>
            <Code2 size={12} /> Code Review
          </button>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto p-5">
        {activeTab === 'tasks' && (
          <div className="space-y-4">
            <p className="text-sm text-gray-400">
              Get AI-generated task suggestions based on your project's name and description.
            </p>
            <button onClick={handleSuggestTasks} disabled={suggestTasksMutation.isPending}
                    className="btn-primary w-full flex items-center justify-center gap-2">
              {suggestTasksMutation.isPending ? (
                <><Loader2 size={16} className="animate-spin" /> Generating...</>
              ) : (
                <><Sparkles size={16} /> Suggest Tasks</>
              )}
            </button>

            {suggestions && (
              <div className="space-y-3 animate-fade-in">
                <h4 className="text-sm font-semibold text-white">Suggestions for "{project.name}"</h4>
                {suggestions.suggestions.map((s: TaskSuggestion, i: number) => (
                  <div key={i} className="p-3 bg-surface-800 rounded-lg border border-surface-700 hover:border-surface-600 transition-all">
                    <div className="flex items-start justify-between gap-2 mb-1.5">
                      <p className="text-sm font-medium text-white">{s.title}</p>
                      <span className={`text-xs px-1.5 py-0.5 rounded-full font-medium flex-shrink-0 ${PRIORITY_COLORS[s.priority] || ''}`}>
                        {s.priority}
                      </span>
                    </div>
                    <p className="text-xs text-gray-400 mb-2">{s.description}</p>
                    <div className="flex items-center gap-1.5 text-xs text-gray-500">
                      <CheckCircle size={10} />
                      <span>~{s.estimatedHours}h estimated</span>
                    </div>
                  </div>
                ))}
                <button onClick={handleSuggestTasks} className="btn-ghost w-full text-sm flex items-center justify-center gap-1.5">
                  <RefreshCw size={14} /> Regenerate
                </button>
              </div>
            )}
          </div>
        )}

        {activeTab === 'review' && (
          <div className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-gray-300 mb-1.5">Language</label>
              <select value={language} onChange={(e) => setLanguage(e.target.value)} className="input text-sm">
                {['javascript', 'typescript', 'python', 'java', 'go', 'rust', 'kotlin', 'swift'].map((l) => (
                  <option key={l} value={l}>{l.charAt(0).toUpperCase() + l.slice(1)}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-300 mb-1.5">Paste your code</label>
              <textarea
                value={code}
                onChange={(e) => setCode(e.target.value)}
                className="input font-mono text-xs resize-none"
                rows={8}
                placeholder="// Paste code here..."
              />
            </div>
            <button onClick={handleReviewCode} disabled={reviewCodeMutation.isPending}
                    className="btn-primary w-full flex items-center justify-center gap-2">
              {reviewCodeMutation.isPending ? (
                <><Loader2 size={16} className="animate-spin" /> Reviewing...</>
              ) : (
                <><Code2 size={16} /> Review Code</>
              )}
            </button>

            {codeReview && (
              <div className="space-y-4 animate-fade-in">
                {/* Score */}
                <div className="p-4 bg-surface-800 rounded-lg border border-surface-700">
                  <div className="flex items-center justify-between mb-2">
                    <h4 className="text-sm font-semibold text-white">Code Quality Score</h4>
                    <span className={`text-2xl font-bold ${
                      codeReview.score >= 80 ? 'text-green-400' : codeReview.score >= 60 ? 'text-yellow-400' : 'text-red-400'
                    }`}>{codeReview.score}/100</span>
                  </div>
                  <div className="h-2 bg-surface-700 rounded-full overflow-hidden">
                    <div className={`h-full rounded-full transition-all ${
                      codeReview.score >= 80 ? 'bg-green-500' : codeReview.score >= 60 ? 'bg-yellow-500' : 'bg-red-500'
                    }`} style={{ width: `${codeReview.score}%` }} />
                  </div>
                  <p className="text-xs text-gray-400 mt-2">{codeReview.summary}</p>
                </div>

                {/* Issues */}
                {codeReview.issues.length > 0 && (
                  <div>
                    <h4 className="text-sm font-semibold text-white mb-2 flex items-center gap-1.5">
                      <AlertCircle size={14} className="text-red-400" /> Issues ({codeReview.issues.length})
                    </h4>
                    <div className="space-y-2">
                      {codeReview.issues.map((issue, i) => (
                        <div key={i} className={`p-3 rounded-lg border text-xs ${SEVERITY_COLORS[issue.severity] || ''}`}>
                          <div className="flex items-center gap-2 mb-1">
                            <span className="font-semibold">{issue.severity}</span>
                            <span className="text-gray-500">•</span>
                            <span>{issue.type}</span>
                          </div>
                          <p className="mb-1 text-gray-300">{issue.description}</p>
                          <p className="text-gray-400">💡 {issue.suggestion}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                {/* Strengths */}
                {codeReview.strengths.length > 0 && (
                  <div>
                    <h4 className="text-sm font-semibold text-green-400 mb-2 flex items-center gap-1.5">
                      <CheckCircle size={14} /> Strengths
                    </h4>
                    <ul className="space-y-1">
                      {codeReview.strengths.map((s, i) => (
                        <li key={i} className="text-xs text-gray-400 flex items-start gap-1.5">
                          <span className="text-green-400 mt-0.5">•</span> {s}
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  )
}
