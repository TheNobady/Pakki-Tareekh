import '@fontsource/mukta/400.css'
import '@fontsource/mukta/700.css'
import '@fontsource/yatra-one/400.css'
import './index.css'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './App'

const queryClient = new QueryClient({
  defaultOptions: {
    // A season changes only when this page changes it, so there is no need to load it again.
    // On an error, show "Try again" at once instead of retrying in silence.
    queries: { staleTime: Infinity, retry: false, networkMode: 'always' },
    // 'always' means try even when offline. The default waits in silence, and the button never comes back.
    mutations: { networkMode: 'always' },
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
