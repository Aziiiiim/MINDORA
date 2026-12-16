import { useId, useState, type FormEvent, type ReactNode } from 'react'
import { errorMessage } from '@/api/client'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { useCreateDomain } from './api'

export function AddDomainDialog({ trigger }: { trigger: ReactNode }) {
  const [open, setOpen] = useState(false)
  const createDomain = useCreateDomain()
  const nameId = useId()
  const descriptionId = useId()

  function handleOpenChange(next: boolean) {
    setOpen(next)
    if (!next) {
      createDomain.reset()
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    createDomain.mutate(
      { name: String(form.get('name')), description: String(form.get('description')) },
      { onSuccess: () => handleOpenChange(false) },
    )
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogTrigger asChild>{trigger}</DialogTrigger>
      <DialogContent>
        <form onSubmit={handleSubmit} className="grid gap-5">
          <DialogHeader>
            <DialogTitle className="font-heading text-xl">Add a domain</DialogTitle>
            <DialogDescription>A subject you want to study, such as a language or a field of engineering.</DialogDescription>
          </DialogHeader>

          <div className="grid gap-2">
            <Label htmlFor={nameId}>Name</Label>
            <Input id={nameId} name="name" required maxLength={100} autoComplete="off" placeholder="Bahasa Indonesia" />
          </div>

          <div className="grid gap-2">
            <Label htmlFor={descriptionId}>
              Description <span className="font-normal text-muted-foreground">(optional)</span>
            </Label>
            <Textarea id={descriptionId} name="description" maxLength={1000} rows={3} />
          </div>

          {createDomain.isError && (
            <p role="alert" className="text-sm text-destructive">
              {errorMessage(createDomain.error)}
            </p>
          )}

          <DialogFooter>
            <Button type="submit" className="h-10 px-4" disabled={createDomain.isPending}>
              {createDomain.isPending ? 'Adding…' : 'Add domain'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
