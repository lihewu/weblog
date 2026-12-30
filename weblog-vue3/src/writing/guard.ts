import type { InjectionKey } from 'vue'

export interface EditState {
  busy: boolean
  dirty: boolean
}

export const editState: InjectionKey<EditState> = Symbol('editState')

export function mayLeave(state: EditState) {
  if (state.busy) return false
  return !state.dirty || window.confirm('还有未保存的内容，离开后会丢失。确认离开吗？')
}
