import { Component, type ReactNode } from 'react'
import { mainButton } from './buttonStyle'
import { Message } from './Message'

/**
 * If a page has a bug and can't be drawn, this shows instead of a blank page.
 * React can only catch such an error in a class.
 */
export class CrashScreen extends Component<{ children: ReactNode }, { crashed: boolean }> {
  state = { crashed: false }

  static getDerivedStateFromError() {
    return { crashed: true }
  }

  render() {
    if (!this.state.crashed) return this.props.children
    return (
      <Message title="This page stopped working">
        <p role="alert">The season is safe on the server. Load the page again to continue.</p>
        <button className={mainButton} onClick={() => window.location.reload()}>
          Load the page again
        </button>
      </Message>
    )
  }
}
