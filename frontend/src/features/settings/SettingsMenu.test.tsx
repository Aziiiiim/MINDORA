import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { SettingsMenu } from './SettingsMenu'
import { applyTheme } from './theme'

describe('SettingsMenu', () => {
  beforeEach(() => {
    localStorage.clear()
    applyTheme('light')
  })
  afterEach(() => applyTheme('light'))

  it('switches to the dark theme and remembers it', async () => {
    const user = userEvent.setup()
    render(<SettingsMenu />)

    await user.click(screen.getByRole('button', { name: 'Settings' }))
    expect(screen.getByRole('menuitemradio', { name: 'Light' })).toBeChecked()
    await user.click(screen.getByRole('menuitemradio', { name: 'Dark' }))

    expect(document.documentElement).toHaveClass('dark')
    expect(localStorage.getItem('mindora.theme')).toBe('dark')
  })

  it('goes back to the light theme', async () => {
    applyTheme('dark')
    const user = userEvent.setup()
    render(<SettingsMenu />)

    await user.click(screen.getByRole('button', { name: 'Settings' }))
    await user.click(screen.getByRole('menuitemradio', { name: 'Light' }))

    expect(document.documentElement).not.toHaveClass('dark')
    expect(localStorage.getItem('mindora.theme')).toBe('light')
  })

  it('keeps its keys away from the page shortcuts', async () => {
    const onKeyDown = vi.fn()
    window.addEventListener('keydown', onKeyDown)
    const user = userEvent.setup()
    render(<SettingsMenu />)

    screen.getByRole('button', { name: 'Settings' }).focus()
    await user.keyboard('{Enter}')
    expect(screen.getByRole('menu')).toBeInTheDocument()
    await user.keyboard('3')

    window.removeEventListener('keydown', onKeyDown)
    expect(onKeyDown).not.toHaveBeenCalled()
  })
})
