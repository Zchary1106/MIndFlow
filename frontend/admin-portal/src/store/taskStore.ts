import { create } from 'zustand'
import type { Task, TaskExecution, TaskStatistics } from '@/types'

interface TaskState {
  tasks: Task[]
  currentTask: Task | null
  executions: TaskExecution[]
  statistics: TaskStatistics | null
  loading: boolean
  total: number
  pageNum: number
  pageSize: number

  // Filters
  typeFilter: string
  statusFilter: string
  nameFilter: string

  // Actions
  setTasks: (tasks: Task[], total: number) => void
  setCurrentTask: (task: Task | null) => void
  setExecutions: (executions: TaskExecution[]) => void
  setStatistics: (statistics: TaskStatistics) => void
  setLoading: (loading: boolean) => void
  setPageNum: (pageNum: number) => void
  setPageSize: (pageSize: number) => void
  setTypeFilter: (type: string) => void
  setStatusFilter: (status: string) => void
  setNameFilter: (name: string) => void
  clearFilters: () => void
  updateTask: (id: number, data: Partial<Task>) => void
  removeTask: (id: number) => void
  addTask: (task: Task) => void
}

export const useTaskStore = create<TaskState>((set) => ({
  tasks: [],
  currentTask: null,
  executions: [],
  statistics: null,
  loading: false,
  total: 0,
  pageNum: 1,
  pageSize: 10,
  typeFilter: '',
  statusFilter: '',
  nameFilter: '',

  setTasks: (tasks, total) =>
    set({ tasks, total }),

  setCurrentTask: (task) =>
    set({ currentTask: task }),

  setExecutions: (executions) =>
    set({ executions }),

  setStatistics: (statistics) =>
    set({ statistics }),

  setLoading: (loading) =>
    set({ loading }),

  setPageNum: (pageNum) =>
    set({ pageNum }),

  setPageSize: (pageSize) =>
    set({ pageSize, pageNum: 1 }),

  setTypeFilter: (type) =>
    set({ typeFilter: type, pageNum: 1 }),

  setStatusFilter: (status) =>
    set({ statusFilter: status, pageNum: 1 }),

  setNameFilter: (name) =>
    set({ nameFilter: name, pageNum: 1 }),

  clearFilters: () =>
    set({ typeFilter: '', statusFilter: '', nameFilter: '', pageNum: 1 }),

  updateTask: (id, data) =>
    set((state) => ({
      tasks: state.tasks.map((t) =>
        t.id === id ? { ...t, ...data } : t
      ),
      currentTask:
        state.currentTask?.id === id
          ? { ...state.currentTask, ...data }
          : state.currentTask,
    })),

  removeTask: (id) =>
    set((state) => ({
      tasks: state.tasks.filter((t) => t.id !== id),
      total: state.total - 1,
    })),

  addTask: (task) =>
    set((state) => ({
      tasks: [task, ...state.tasks],
      total: state.total + 1,
    })),
}))
