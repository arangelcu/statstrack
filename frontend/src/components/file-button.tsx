import { Upload } from 'lucide-react'
import { useRef } from 'react'
import { Button } from '@/components/ui/button'

interface Props { label: string; onFile: (file: File) => void; disabled?: boolean }

/** A button that opens the file picker for an .xlsx and hands the chosen file to the caller. */
export function FileButton({ label, onFile, disabled }: Props) {
  const ref = useRef<HTMLInputElement>(null)
  return (<>
    <input ref={ref} type="file" accept=".xlsx" className="hidden" data-testid="file-input"
      onChange={(e) => { const f = e.target.files?.[0]; if (f) onFile(f); e.target.value = '' }} />
    <Button type="button" variant="outline" size="sm" disabled={disabled} onClick={() => ref.current?.click()}><Upload size={14} />{label}</Button>
  </>)
}
