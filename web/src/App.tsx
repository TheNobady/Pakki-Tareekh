import { MotionConfig } from 'motion/react'
import { Link, Route, Routes } from 'react-router'
import { BoardPage } from './pages/BoardPage'
import { DriverPage } from './pages/DriverPage'
import { FarmerPage } from './pages/FarmerPage'
import { RacePage } from './pages/RacePage'
import { FrontPage } from './pages/FrontPage'
import { StartPage } from './pages/StartPage'
import { mainButton } from './ui/buttonStyle'
import { Layout } from './ui/Layout'
import { Message } from './ui/Message'

/** With reduced motion on, MotionConfig makes things fade in place instead of moving. */
export function App() {
  return (
    <MotionConfig reducedMotion="user">
      <Layout>
        <Routes>
          <Route path="/" element={<FrontPage />} />
          <Route path="/new" element={<StartPage />} />
          <Route path="/season/:id" element={<BoardPage />} />
          <Route path="/season/:id/race" element={<RacePage />} />
          <Route path="/f/:token" element={<FarmerPage />} />
          <Route path="/d/:token" element={<DriverPage />} />
          <Route
            path="*"
            element={
              <Message title="This page does not exist">
                <Link to="/" className={mainButton}>
                  Go to the start page
                </Link>
              </Message>
            }
          />
        </Routes>
      </Layout>
    </MotionConfig>
  )
}
