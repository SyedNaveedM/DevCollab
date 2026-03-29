import { createSlice, PayloadAction } from '@reduxjs/toolkit'

interface UIState {
  sidebarOpen: boolean
  activeModal: string | null
  activeTaskId: number | null
}

const initialState: UIState = {
  sidebarOpen: true,
  activeModal: null,
  activeTaskId: null,
}

const uiSlice = createSlice({
  name: 'ui',
  initialState,
  reducers: {
    toggleSidebar: (state) => {
      state.sidebarOpen = !state.sidebarOpen
    },
    openModal: (state, action: PayloadAction<string>) => {
      state.activeModal = action.payload
    },
    closeModal: (state) => {
      state.activeModal = null
      state.activeTaskId = null
    },
    setActiveTask: (state, action: PayloadAction<number | null>) => {
      state.activeTaskId = action.payload
    },
  },
})

export const { toggleSidebar, openModal, closeModal, setActiveTask } = uiSlice.actions
export default uiSlice.reducer
