import { create } from 'zustand'
import type { Document } from '@/types'

interface DocumentState {
  documents: Document[]
  selectedDocuments: number[]
  currentDocument: Document | null
  loading: boolean
  total: number
  pageNum: number
  pageSize: number

  // Actions
  setDocuments: (documents: Document[], total: number) => void
  setCurrentDocument: (document: Document | null) => void
  setSelectedDocuments: (ids: number[]) => void
  toggleSelectDocument: (id: number) => void
  selectAllDocuments: () => void
  clearSelection: () => void
  setLoading: (loading: boolean) => void
  setPageNum: (pageNum: number) => void
  setPageSize: (pageSize: number) => void
  updateDocument: (id: number, data: Partial<Document>) => void
  removeDocument: (id: number) => void
}

export const useDocumentStore = create<DocumentState>((set, get) => ({
  documents: [],
  selectedDocuments: [],
  currentDocument: null,
  loading: false,
  total: 0,
  pageNum: 1,
  pageSize: 10,

  setDocuments: (documents, total) =>
    set({ documents, total }),

  setCurrentDocument: (document) =>
    set({ currentDocument: document }),

  setSelectedDocuments: (ids) =>
    set({ selectedDocuments: ids }),

  toggleSelectDocument: (id) =>
    set((state) => ({
      selectedDocuments: state.selectedDocuments.includes(id)
        ? state.selectedDocuments.filter((i) => i !== id)
        : [...state.selectedDocuments, id],
    })),

  selectAllDocuments: () =>
    set((state) => ({
      selectedDocuments: state.documents.map((d) => d.id),
    })),

  clearSelection: () =>
    set({ selectedDocuments: [] }),

  setLoading: (loading) =>
    set({ loading }),

  setPageNum: (pageNum) =>
    set({ pageNum }),

  setPageSize: (pageSize) =>
    set({ pageSize, pageNum: 1 }),

  updateDocument: (id, data) =>
    set((state) => ({
      documents: state.documents.map((d) =>
        d.id === id ? { ...d, ...data } : d
      ),
      currentDocument:
        state.currentDocument?.id === id
          ? { ...state.currentDocument, ...data }
          : state.currentDocument,
    })),

  removeDocument: (id) =>
    set((state) => ({
      documents: state.documents.filter((d) => d.id !== id),
      selectedDocuments: state.selectedDocuments.filter((i) => i !== id),
      total: state.total - 1,
    })),
}))
