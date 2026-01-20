import { useEffect, useCallback } from 'react'

type KeyHandler = (event: KeyboardEvent) => void

interface HotkeyOptions {
  ctrl?: boolean
  shift?: boolean
  alt?: boolean
  meta?: boolean
}

/**
 * 全局快捷键 Hook
 * 
 * @example
 * useHotkey('k', () => setOpen(true), { ctrl: true })
 */
export const useHotkey = (
  key: string,
  handler: KeyHandler,
  options: HotkeyOptions = {}
) => {
  const { ctrl = false, shift = false, alt = false, meta = false } = options

  const handleKeyDown = useCallback(
    (event: KeyboardEvent) => {
      // 检查修饰键
      const ctrlMatch = ctrl ? event.ctrlKey || event.metaKey : !event.ctrlKey && !event.metaKey
      const shiftMatch = shift ? event.shiftKey : !event.shiftKey
      const altMatch = alt ? event.altKey : !event.altKey
      
      // 检查按键
      if (
        event.key.toLowerCase() === key.toLowerCase() &&
        ctrlMatch &&
        shiftMatch &&
        altMatch
      ) {
        // 不在输入框中触发（除非明确需要）
        const target = event.target as HTMLElement
        const isInput = target.tagName === 'INPUT' || 
                       target.tagName === 'TEXTAREA' || 
                       target.isContentEditable

        // Ctrl+K 是特殊情况，即使在输入框中也应该触发
        if (ctrl && key.toLowerCase() === 'k') {
          event.preventDefault()
          handler(event)
          return
        }

        if (!isInput) {
          event.preventDefault()
          handler(event)
        }
      }
    },
    [key, ctrl, shift, alt, meta, handler]
  )

  useEffect(() => {
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [handleKeyDown])
}

/**
 * 多快捷键 Hook
 */
export const useHotkeys = (
  hotkeys: Array<{
    key: string
    handler: KeyHandler
    options?: HotkeyOptions
  }>
) => {
  useEffect(() => {
    const handlers: Array<(event: KeyboardEvent) => void> = []

    hotkeys.forEach(({ key, handler, options = {} }) => {
      const { ctrl = false, shift = false, alt = false } = options

      const handleKeyDown = (event: KeyboardEvent) => {
        const ctrlMatch = ctrl ? event.ctrlKey || event.metaKey : !event.ctrlKey && !event.metaKey
        const shiftMatch = shift ? event.shiftKey : !event.shiftKey
        const altMatch = alt ? event.altKey : !event.altKey

        if (
          event.key.toLowerCase() === key.toLowerCase() &&
          ctrlMatch &&
          shiftMatch &&
          altMatch
        ) {
          const target = event.target as HTMLElement
          const isInput = target.tagName === 'INPUT' || 
                         target.tagName === 'TEXTAREA' || 
                         target.isContentEditable

          if (ctrl && key.toLowerCase() === 'k') {
            event.preventDefault()
            handler(event)
            return
          }

          if (!isInput) {
            event.preventDefault()
            handler(event)
          }
        }
      }

      handlers.push(handleKeyDown)
      window.addEventListener('keydown', handleKeyDown)
    })

    return () => {
      handlers.forEach((handler) => {
        window.removeEventListener('keydown', handler)
      })
    }
  }, [hotkeys])
}

export default useHotkey
