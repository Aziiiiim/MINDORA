import { setupServer } from 'msw/node'

/** Network-level API mock shared by all tests; each test registers the handlers it needs. */
export const server = setupServer()
