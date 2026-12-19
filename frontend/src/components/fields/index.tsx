import type { InputHTMLAttributes } from 'react'
import { Field, type FieldProps } from './field'
import { Input } from '@/components/ui/input'

type Base = FieldProps & Omit<InputHTMLAttributes<HTMLInputElement>, 'onChange' | 'value'>

export function TextField({ label, error, hint, className, onChange, value, ...rest }: Base & { value: string; onChange: (v: string) => void }) {
  return <Field label={label} error={error} hint={hint} className={className}>
    {(id) => <Input id={id} value={value} onChange={(e) => onChange(e.target.value)} aria-invalid={!!error} {...rest} />}
  </Field>
}

export function NumberField({ label, error, hint, className, onChange, value, ...rest }: Base & { value: number | null; onChange: (v: number | null) => void }) {
  return <Field label={label} error={error} hint={hint} className={className}>
    {(id) => <Input id={id} type="number" step="any" value={value ?? ''} onChange={(e) => onChange(e.target.value === '' ? null : Number(e.target.value))} {...rest} />}
  </Field>
}

export function DateField({ label, error, hint, className, onChange, value, ...rest }: Base & { value: string; onChange: (v: string) => void }) {
  return <Field label={label} error={error} hint={hint} className={className}>
    {(id) => <Input id={id} type="date" value={value} onChange={(e) => onChange(e.target.value)} {...rest} />}
  </Field>
}

export interface Option { value: string; label: string }

/** Native select styled like the other inputs: simple, accessible and testable. */
export function SelectField({ label, error, hint, className, value, onChange, options, placeholder }:
  FieldProps & { value: string; onChange: (v: string) => void; options: Option[]; placeholder?: string }) {
  return <Field label={label} error={error} hint={hint} className={className}>
    {(id) => (
      <select id={id} value={value} onChange={(e) => onChange(e.target.value)}
        className="h-9 w-full rounded-md border border-border bg-card px-2 text-sm focus-visible:ring-2 focus-visible:ring-primary">
        {placeholder !== undefined && <option value="">{placeholder}</option>}
        {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
      </select>
    )}
  </Field>
}
