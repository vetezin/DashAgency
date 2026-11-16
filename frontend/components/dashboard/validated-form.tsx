'use client'

import { createContext, useContext, useRef, useState, type FormHTMLAttributes } from 'react'
import { fieldError, focusFirstInvalid } from '@/lib/form-validation'

const ValidationContext = createContext<Record<string, string>>({})
export function useFieldError(id: string) { return useContext(ValidationContext)[id] }

export function ValidatedForm({ children, onSubmit, ...props }: FormHTMLAttributes<HTMLFormElement>) {
  const [errors, setErrors] = useState<Record<string, string>>({})
  const attempted = useRef(false)
  return <ValidationContext.Provider value={errors}>
    <form {...props} noValidate onChangeCapture={event => {
      if (!attempted.current) return
      const field = event.target as unknown as HTMLInputElement
      if (!field.id || !('validity' in field)) return
      setErrors(current => ({ ...current, [field.id]: fieldError(field) }))
    }} onSubmit={event => {
      event.preventDefault()
      attempted.current = true
      const form = event.currentTarget
      const next: Record<string, string> = {}
      form?.querySelectorAll<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>('input, select, textarea').forEach(field => {
        const error = fieldError(field)
        if (error) next[field.id] = error
      })
      setErrors(next)
      if (Object.keys(next).length) {
        if (typeof requestAnimationFrame === 'function' && form) requestAnimationFrame(() => focusFirstInvalid(form))
        return
      }
      const result = onSubmit?.(event)
      // Domain validators render their own errors after this submit.
      if (typeof requestAnimationFrame === 'function' && form) requestAnimationFrame(() => focusFirstInvalid(form))
      return result
    }}>{children}</form>
  </ValidationContext.Provider>
}
